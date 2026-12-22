package com.box.app.data

import android.content.Context
import com.box.app.R
import com.box.app.data.backend.BoxDatabaseStore
import com.box.app.data.backend.BoxRuntimeRepository
import com.box.app.data.backend.RootShellExecutor
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileNotFoundException
import java.io.InputStream
import java.io.OutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

object AppBackupRepository {
    private const val BACKUP_VERSION = 3
    private const val KEY_FORMAT = "format"
    private const val KEY_VERSION = "version"
    private const val KEY_CREATED_AT = "created_at"
    private const val KEY_PREFERENCES = "preferences"
    private const val FORMAT = "boxapp.backup.zip"
    private const val ZIP_MANIFEST = "manifest.json"
    private const val ZIP_DATABASE = "database/box.db"
    private const val ZIP_FILES_PREFIX = "files/"

    private val preferenceNames = listOf(
        "boxapp_settings",
        "web_panel_preferences",
        "proxy_selector_preferences",
        "latency_settings",
        "app_icon_preferences",
        "api_config_reveal_preferences",
        "tools_app_management",
        "tools_core_update",
        "net_speed_connection_preferences",
        "home_ui_preferences",
        "home_subscription_cache",
        "tools_logs",
        "module_file_editor_prefs",
        "module_files_download_cache",
        "core_update_settings",
        "webui_update_cache"
    ).distinct()

    private val runtimeBackupDirectories = setOf(
        "mihomo",
        "sing-box",
        "xray",
        "v2fly",
        "hysteria"
    )
    private val runtimeBackupFiles = setOf(
        "run/state/cn_ip.txt",
        "run/state/cn_ipv6.txt"
    )
    private val runtimeBackupRoots = listOf(
        "run/state/cn_ip.txt",
        "run/state/cn_ipv6.txt",
        "mihomo",
        "sing-box",
        "xray",
        "v2fly",
        "hysteria"
    )

    suspend fun exportTo(context: Context, outputStream: OutputStream): Result<Unit> {
        val appContext = context.applicationContext
        var stagingRoot: File? = null
        return try {
            BoxRuntimeRepository.ensureDirs()
            stagingRoot = prepareRuntimeExportStaging(appContext)

            val manifest = JSONObject()
                .put(KEY_FORMAT, FORMAT)
                .put(KEY_VERSION, BACKUP_VERSION)
                .put(KEY_CREATED_AT, System.currentTimeMillis())
                .put(KEY_PREFERENCES, exportPreferences(appContext))

            ZipOutputStream(outputStream.buffered()).use { zip ->
                val writtenEntries = mutableSetOf<String>()
                zip.writeTextEntry(ZIP_MANIFEST, manifest.toString(2))
                writtenEntries += ZIP_MANIFEST

                val databaseFile = BoxDatabaseStore.databaseFile()
                if (databaseFile.isFile) {
                    zip.writeFileEntry(ZIP_DATABASE, databaseFile, writtenEntries)
                }

                exportRuntimeFilesWithWalk(zip, writtenEntries, stagingRoot)
            }
            Result.success(Unit)
        } catch (error: Throwable) {
            Result.failure(error)
        } finally {
            stagingRoot?.let { cleanupStaging(it) }
        }
    }

    suspend fun importFrom(context: Context, inputStream: InputStream): Result<Unit> {
        return try {
            val bytes = inputStream.readBytes()
            require(bytes.isZipArchive()) { appText(R.string.settings_backup_invalid_format) }
            importZipBackup(context.applicationContext, bytes)
            Result.success(Unit)
        } catch (error: Throwable) {
            Result.failure(error)
        }
    }

    private suspend fun importZipBackup(context: Context, bytes: ByteArray) {
        var manifest: JSONObject? = null
        var databaseBytes: ByteArray? = null
        val runtimeEntries = mutableListOf<RuntimeBackupBytes>()

        ZipInputStream(ByteArrayInputStream(bytes).buffered()).use { zip ->
            while (true) {
                val entry = zip.nextEntry ?: break
                val name = normalizeZipEntryName(entry.name)
                when {
                    name == ZIP_MANIFEST && !entry.isDirectory -> {
                        manifest = JSONObject(zip.readCurrentEntryText())
                    }
                    name == ZIP_DATABASE && !entry.isDirectory -> {
                        databaseBytes = zip.readCurrentEntryBytes()
                    }
                    name.startsWith(ZIP_FILES_PREFIX) -> {
                        val relativePath = name.removePrefix(ZIP_FILES_PREFIX)
                        if (relativePath.isNotBlank()) {
                            runtimeEntries += if (entry.isDirectory) {
                                RuntimeBackupBytes(relativePath, ByteArray(0), isDirectory = true)
                            } else {
                                RuntimeBackupBytes(relativePath, zip.readCurrentEntryBytes(), isDirectory = false)
                            }
                        }
                    }
                }
                zip.closeEntry()
            }
        }

        val root = requireNotNull(manifest) { appText(R.string.settings_backup_manifest_missing) }
        require(root.optString(KEY_FORMAT) == FORMAT) {
            appText(R.string.settings_backup_invalid_format)
        }

        root.optJSONObject(KEY_PREFERENCES)?.let { preferences ->
            importPreferences(context, preferences)
        }
        importDatabaseBytes(databaseBytes)
        importRuntimeFiles(runtimeEntries)
        BoxDatabaseStore.loadRuntimeProfile()
    }

    private fun exportPreferences(context: Context): JSONObject {
        val preferences = JSONObject()
        preferenceNames.forEach { name ->
            val prefs = context.getSharedPreferences(name, Context.MODE_PRIVATE)
            val entries = JSONObject()
            prefs.all.forEach { (key, value) ->
                entries.put(key, encodePreferenceValue(value))
            }
            preferences.put(name, entries)
        }
        return preferences
    }

    private fun importPreferences(context: Context, preferences: JSONObject) {
        preferenceNames.forEach { name ->
            if (!preferences.has(name)) return@forEach
            val entries = preferences.optJSONObject(name) ?: return@forEach
            val editor = context.getSharedPreferences(name, Context.MODE_PRIVATE).edit().clear()
            entries.keys().forEach { key ->
                putPreferenceValue(editor, key, entries.getJSONObject(key))
            }
            editor.apply()
        }
    }

    private fun encodePreferenceValue(value: Any?): JSONObject {
        val encoded = JSONObject()
        when (value) {
            is Boolean -> encoded.put("type", "boolean").put("value", value)
            is Int -> encoded.put("type", "int").put("value", value)
            is Long -> encoded.put("type", "long").put("value", value)
            is Float -> encoded.put("type", "float").put("value", value.toDouble())
            is String -> encoded.put("type", "string").put("value", value)
            is Set<*> -> {
                val array = JSONArray()
                value.filterIsInstance<String>().forEach { array.put(it) }
                encoded.put("type", "string_set").put("value", array)
            }
            else -> encoded.put("type", "string").put("value", value?.toString().orEmpty())
        }
        return encoded
    }

    private fun putPreferenceValue(
        editor: android.content.SharedPreferences.Editor,
        key: String,
        encoded: JSONObject
    ) {
        when (encoded.optString("type")) {
            "boolean" -> editor.putBoolean(key, encoded.optBoolean("value"))
            "int" -> editor.putInt(key, encoded.optInt("value"))
            "long" -> editor.putLong(key, encoded.optLong("value"))
            "float" -> editor.putFloat(key, encoded.optDouble("value").toFloat())
            "string" -> editor.putString(key, encoded.optString("value"))
            "string_set" -> {
                val array = encoded.optJSONArray("value") ?: JSONArray()
                editor.putStringSet(
                    key,
                    buildSet {
                        for (index in 0 until array.length()) {
                            add(array.optString(index))
                        }
                    }
                )
            }
        }
    }

    private fun importDatabaseBytes(bytes: ByteArray?) {
        if (bytes == null || bytes.isEmpty()) return

        val target = BoxDatabaseStore.databaseFile()
        target.parentFile?.mkdirs()
        target.writeBytes(bytes)
    }

    private fun exportRuntimeFilesWithWalk(
        zip: ZipOutputStream,
        writtenEntries: MutableSet<String>,
        stagingRoot: File
    ) {
        val entries = collectRuntimeBackupEntries(stagingRoot.absoluteFile)

        entries.forEach { entry ->
            val zipPath = "$ZIP_FILES_PREFIX${entry.relativePath}"
            if (entry.isDirectory) {
                zip.writeDirectoryEntry(zipPath, writtenEntries)
            } else {
                zip.writeFileEntry(zipPath, entry.file, writtenEntries)
            }
        }
    }

    private fun collectRuntimeBackupEntries(home: File): List<RuntimeBackupEntry> {
        val canonicalHome = home.canonicalFile
        val entries = mutableListOf<RuntimeBackupEntry>()

        runtimeBackupRoots.forEach { relative ->
            val root = File(home, relative)
            if (!root.exists()) return@forEach

            root.walkTopDown()
                .onFail { _, _ -> }
                .forEach { file ->
                    if (!file.exists()) return@forEach
                    assertRuntimePathInsideHome(canonicalHome, file)

                    val relativePath = relativeRuntimePath(home, file)
                    when {
                        file.isDirectory && file.canRead() && file.canExecute() -> {
                            entries += RuntimeBackupEntry(
                                relativePath = relativePath,
                                file = file,
                                isDirectory = true
                            )
                        }
                        file.isFile && file.canRead() -> {
                            entries += RuntimeBackupEntry(
                                relativePath = relativePath,
                                file = file,
                                isDirectory = false
                            )
                        }
                    }
                }
        }

        return entries.sortedWith(
            compareBy<RuntimeBackupEntry> { it.relativePath }
                .thenBy { if (it.isDirectory) 0 else 1 }
        )
    }

    private suspend fun importRuntimeFiles(files: List<RuntimeBackupBytes>) {
        val paths = BoxRuntimeRepository.paths()
        val home = paths.homeDir.canonicalFile
        clearManagedRuntimeFilesWithRoot(home)
        BoxRuntimeRepository.ensureDirs(paths)

        files.forEach { entry ->
            val target = resolveManagedRuntimePath(home, entry.relativePath) ?: return@forEach
            if (entry.isDirectory) {
                target.mkdirs()
            } else {
                target.parentFile?.mkdirs()
                target.outputStream().use { output ->
                    ByteArrayInputStream(entry.bytes).use { input ->
                        input.copyTo(output)
                    }
                }
            }
        }
    }

    private suspend fun prepareRuntimeExportStaging(context: Context): File {
        val paths = BoxRuntimeRepository.paths()
        val home = paths.homeDir.absoluteFile
        val stagingRoot = File(context.cacheDir, "box_backup/runtime_export")
        val uid = context.applicationInfo.uid
        val commands = mutableListOf(
            "rm -rf ${shQuote(stagingRoot.absolutePath)}",
            "mkdir -p ${shQuote(stagingRoot.absolutePath)}"
        )

        runtimeBackupRoots.forEach { relative ->
            val source = File(home, relative)
            val target = File(stagingRoot, relative)
            val sourcePath = shQuote(source.absolutePath)
            val targetPath = shQuote(target.absolutePath)
            val targetParent = shQuote(target.parentFile?.absolutePath.orEmpty())
            commands += """
                if [ -e $sourcePath ]; then
                  mkdir -p $targetParent
                  if [ -d $sourcePath ]; then
                    rm -rf $targetPath
                    mkdir -p $targetPath
                    cp -R $sourcePath/. $targetPath/ 2>/dev/null || true
                  else
                    cp -f $sourcePath $targetPath 2>/dev/null || true
                  fi
                fi
            """.trimIndent()
        }
        commands += "chown -R $uid:$uid ${shQuote(stagingRoot.absolutePath)} 2>/dev/null || true"
        commands += "chmod -R u+rwX ${shQuote(stagingRoot.absolutePath)} 2>/dev/null || true"

        val result = RootShellExecutor.execute(commands, timeoutMs = 60_000L)
        if (!result.isSuccess) {
            throw IllegalStateException(
                result.stderr.ifBlank { result.stdout }.ifBlank { appText(R.string.settings_backup_read_failed) }
            )
        }
        return stagingRoot
    }

    private suspend fun clearManagedRuntimeFilesWithRoot(home: File) {
        val commands = runtimeBackupRoots.mapNotNull { relative ->
            val target = resolveManagedRuntimePath(home, relative) ?: return@mapNotNull null
            "rm -rf ${shQuote(target.absolutePath)}"
        }
        if (commands.isEmpty()) return

        val result = RootShellExecutor.execute(commands, timeoutMs = 30_000L)
        if (!result.isSuccess) {
            throw IllegalStateException(
                result.stderr.ifBlank { result.stdout }.ifBlank { appText(R.string.settings_backup_cleanup_failed) }
            )
        }
    }

    private suspend fun cleanupStaging(stagingRoot: File) {
        if (!stagingRoot.exists()) return
        if (!stagingRoot.deleteRecursively()) {
            runCatching {
                RootShellExecutor.execute("rm -rf ${shQuote(stagingRoot.absolutePath)}")
            }
        }
    }

    private fun relativeRuntimePath(home: File, file: File): String {
        val homePath = home.absolutePath.replace('\\', '/').trimEnd('/')
        val filePath = file.absolutePath.replace('\\', '/')
        require(filePath == homePath || filePath.startsWith("$homePath/")) {
            appText(R.string.settings_backup_path_outside_app_data)
        }
        return filePath
            .removePrefix(homePath)
            .trimStart('/')
    }

    private fun assertRuntimePathInsideHome(home: File, file: File) {
        val homePath = home.canonicalPath.replace('\\', '/').trimEnd('/')
        val filePath = file.canonicalPath.replace('\\', '/')
        require(filePath == homePath || filePath.startsWith("$homePath/")) {
            appText(R.string.settings_backup_path_outside_app_data)
        }
    }

    private fun resolveManagedRuntimePath(home: File, rawPath: String): File? {
        val normalized = rawPath
            .replace('\\', '/')
            .trim()
            .trim('/')
        if (normalized.isBlank()) return null

        val segments = normalized.split('/')
        if (segments.any { it.isBlank() || it == "." || it == ".." }) return null
        val isManagedFile = normalized in runtimeBackupFiles
        val isManagedDirectoryChild = segments.first() in runtimeBackupDirectories
        if (!isManagedFile && !isManagedDirectoryChild) return null

        val target = File(home, segments.joinToString(File.separator)).canonicalFile
        val homePath = home.canonicalPath.trimEnd(File.separatorChar)
        return if (target.path == homePath || target.path.startsWith("$homePath${File.separator}")) {
            target
        } else {
            null
        }
    }

    private fun ByteArray.isZipArchive(): Boolean {
        return size >= 4 &&
            this[0] == 'P'.code.toByte() &&
            this[1] == 'K'.code.toByte() &&
            (this[2] == 3.toByte() || this[2] == 5.toByte() || this[2] == 7.toByte()) &&
            (this[3] == 4.toByte() || this[3] == 6.toByte() || this[3] == 8.toByte())
    }

    private fun normalizeZipEntryName(name: String): String {
        return name.replace('\\', '/').trimStart('/')
    }

    private fun ZipInputStream.readCurrentEntryBytes(): ByteArray {
        val output = ByteArrayOutputStream()
        copyTo(output)
        return output.toByteArray()
    }

    private fun ZipInputStream.readCurrentEntryText(): String {
        return readCurrentEntryBytes().toString(Charsets.UTF_8)
    }

    private fun ZipOutputStream.writeTextEntry(name: String, text: String) {
        putNextEntry(ZipEntry(name))
        write(text.toByteArray(Charsets.UTF_8))
        closeEntry()
    }

    private fun ZipOutputStream.writeDirectoryEntry(
        name: String,
        writtenEntries: MutableSet<String>
    ) {
        val entryName = name.trimEnd('/') + "/"
        if (!writtenEntries.add(entryName)) return
        putNextEntry(ZipEntry(entryName))
        closeEntry()
    }

    private fun ZipOutputStream.writeFileEntry(
        name: String,
        file: File,
        writtenEntries: MutableSet<String>
    ) {
        val entryName = name.trim('/')
        if (!writtenEntries.add(entryName)) return
        val input = try {
            file.inputStream()
        } catch (_: FileNotFoundException) {
            writtenEntries.remove(entryName)
            return
        } catch (error: Exception) {
            writtenEntries.remove(entryName)
            throw IllegalStateException(appText(R.string.settings_backup_file_read_failed, file.path), error)
        }

        putNextEntry(ZipEntry(entryName))
        try {
            input.use { input ->
                input.copyTo(this)
            }
        } catch (error: Exception) {
            throw IllegalStateException(appText(R.string.settings_backup_file_read_failed, file.path), error)
        } finally {
            closeEntry()
        }
    }

    private fun shQuote(value: String): String {
        return "'${value.replace("'", "'\\''")}'"
    }

    private data class RuntimeBackupEntry(
        val relativePath: String,
        val file: File,
        val isDirectory: Boolean
    )

    private data class RuntimeBackupBytes(
        val relativePath: String,
        val bytes: ByteArray,
        val isDirectory: Boolean = false
    )

}
