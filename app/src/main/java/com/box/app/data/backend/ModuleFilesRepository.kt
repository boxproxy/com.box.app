package com.box.app.data.backend

import android.content.Context
import android.util.Base64
import com.box.app.AppApplication
import com.box.app.R
import com.box.app.data.appText
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.util.concurrent.TimeUnit
import kotlin.text.Charsets

object ModuleFilesRepository {
    const val STARTUP_CONFIG_RELATIVE_PATH = "run/state/startup-config"
    const val DEFAULT_DOWNLOAD_USER_AGENT = "boxproxy"

    val BOX_ROOT_DIR: String
        get() = BoxRuntimeRepository.paths().homeDir.absolutePath
    private val editableExtensions = setOf("json", "yaml", "yml", "sh", "txt")

    data class Result<T>(
        val data: T? = null,
        val error: String? = null
    )

    data class Entry(
        val name: String,
        val relativePath: String,
        val isDirectory: Boolean
    )

    enum class UnsupportedReason {
        TypeNotSupported,
        BinaryContent
    }

    data class FileMeta(
        val name: String,
        val relativePath: String,
        val sizeBytes: Long,
        val isEditable: Boolean
    )

    data class FileContent(
        val meta: FileMeta,
        val content: String? = null,
        val unsupportedReason: UnsupportedReason? = null
    )

    private val rootCanonical: File by lazy {
        runCatching { File(BOX_ROOT_DIR).canonicalFile }.getOrElse { File(BOX_ROOT_DIR).absoluteFile }
    }

    suspend fun listPath(relativePath: String): Result<List<Entry>> = withContext(Dispatchers.IO) {
        BoxRuntimeRepository.ensureDirs()
        val resolved = resolveWithinRoot(relativePath)
        val target = resolved.data ?: return@withContext Result(error = resolved.error ?: appText(R.string.common_invalid_path))

        val foldersResult = RootShellExecutor.execute(
            "find ${shQuote(target.path)} -maxdepth 1 -mindepth 1 -type d 2>/dev/null"
        )
        val filesResult = RootShellExecutor.execute(
            "find ${shQuote(target.path)} -maxdepth 1 -mindepth 1 -type f 2>/dev/null"
        )

        if (!foldersResult.isSuccess || !filesResult.isSuccess) {
            return@withContext Result(
                error = listOf(foldersResult.stderr, filesResult.stderr)
                    .firstOrNull { it.isNotBlank() }
                    ?: appText(R.string.module_files_list_failed)
            )
        }

        val folders = foldersResult.stdout.lineSequence()
            .mapNotNull { it.trim().takeIf(String::isNotBlank) }
            .mapNotNull { fullPath ->
                toEntry(fullPath = fullPath, isDirectory = true)
            }
            .toList()

        val files = filesResult.stdout.lineSequence()
            .mapNotNull { it.trim().takeIf(String::isNotBlank) }
            .mapNotNull { fullPath ->
                toEntry(fullPath = fullPath, isDirectory = false)
            }
            .toList()

        Result(
            data = (folders + files)
                .sortedWith(compareBy<Entry>({ !it.isDirectory }, { it.name.lowercase() }))
        )
    }

    suspend fun createItem(
        currentRelativeDir: String,
        name: String,
        isDirectory: Boolean
    ): Result<Unit> = withContext(Dispatchers.IO) {
        validateName(name)?.let { return@withContext Result(error = it) }

        val nextRelativePath = if (currentRelativeDir.isBlank()) {
            name.trim()
        } else {
            "${currentRelativeDir.trimEnd('/')}/${name.trim()}"
        }
        val resolved = resolveWithinRoot(nextRelativePath)
        val target = resolved.data ?: return@withContext Result(error = resolved.error ?: appText(R.string.common_invalid_path))

        val existsResult = RootShellExecutor.execute("ls -d ${shQuote(target.path)} 2>/dev/null")
        if (existsResult.isSuccess) {
            return@withContext Result(error = appText(R.string.common_already_exists))
        }

        val command = if (isDirectory) {
            "mkdir -p ${shQuote(target.path)}"
        } else {
            "touch ${shQuote(target.path)}"
        }
        val result = RootShellExecutor.execute(command)
        if (result.isSuccess) {
            Result(data = Unit)
        } else {
            Result(error = result.stderr.ifBlank { result.stdout }.ifBlank { appText(R.string.common_create_failed) })
        }
    }

    suspend fun getFileMeta(relativePath: String): Result<FileMeta> = withContext(Dispatchers.IO) {
        val normalizedRelativePath = normalizeRelativePath(relativePath)
        val resolved = resolveWithinRoot(normalizedRelativePath)
        val target = resolved.data ?: return@withContext Result(error = resolved.error ?: appText(R.string.common_invalid_path))

        val typeResult = RootShellExecutor.execute(
            "if [ -f ${shQuote(target.path)} ]; then echo file; " +
                "elif [ -d ${shQuote(target.path)} ]; then echo dir; " +
                "else echo missing; fi"
        )
        if (!typeResult.isSuccess) {
            return@withContext Result(
                error = typeResult.stderr.ifBlank { typeResult.stdout }.ifBlank { appText(R.string.module_files_inspect_failed) }
            )
        }

        when (typeResult.stdout.trim()) {
            "missing" -> return@withContext Result(
                error = if (isStartupConfigPath(normalizedRelativePath)) {
                    appText(R.string.startup_config_missing)
                } else {
                    appText(R.string.module_files_missing)
                }
            )
            "dir" -> return@withContext Result(error = appText(R.string.module_files_selected_path_directory))
            "file" -> Unit
            else -> return@withContext Result(error = appText(R.string.module_files_unknown_state))
        }

        val sizeResult = RootShellExecutor.execute("wc -c < ${shQuote(target.path)} 2>/dev/null")
        if (!sizeResult.isSuccess) {
            return@withContext Result(
                error = sizeResult.stderr.ifBlank { sizeResult.stdout }.ifBlank { appText(R.string.module_files_read_size_failed) }
            )
        }

        val sizeBytes = sizeResult.stdout.trim().toLongOrNull()
            ?: return@withContext Result(error = appText(R.string.module_files_parse_size_failed))

        Result(
            data = FileMeta(
                name = target.name,
                relativePath = normalizedRelativePath,
                sizeBytes = sizeBytes,
                isEditable = isEditableByPolicy(normalizedRelativePath)
            )
        )
    }

    suspend fun readFile(relativePath: String): Result<FileContent> = withContext(Dispatchers.IO) {
        val metaResult = getFileMeta(relativePath)
        val meta = metaResult.data ?: return@withContext Result(error = metaResult.error ?: appText(R.string.module_files_load_failed))

        if (!meta.isEditable && !isViewOnlyByPolicy(meta.relativePath)) {
            return@withContext Result(
                data = FileContent(meta = meta, unsupportedReason = UnsupportedReason.TypeNotSupported)
            )
        }

        val resolved = resolveWithinRoot(meta.relativePath)
        val target = resolved.data ?: return@withContext Result(error = resolved.error ?: appText(R.string.common_invalid_path))
        val readResult = RootShellExecutor.execute("base64 ${shQuote(target.path)} 2>/dev/null")
        if (!readResult.isSuccess) {
            return@withContext Result(
                error = readResult.stderr.ifBlank { readResult.stdout }.ifBlank { appText(R.string.module_files_read_failed) }
            )
        }

        val decodedBytes = runCatching {
            Base64.decode(readResult.stdout.filterNot(Char::isWhitespace), Base64.DEFAULT)
        }.getOrNull() ?: return@withContext Result(error = appText(R.string.module_files_decode_failed))

        if (looksBinary(decodedBytes)) {
            return@withContext Result(
                data = FileContent(meta = meta, unsupportedReason = UnsupportedReason.BinaryContent)
            )
        }

        Result(
            data = FileContent(
                meta = meta,
                content = decodedBytes.toString(Charsets.UTF_8)
            )
        )
    }

    suspend fun writeFile(relativePath: String, content: String): Result<Unit> = withContext(Dispatchers.IO) {
        val metaResult = getFileMeta(relativePath)
        val meta = metaResult.data ?: return@withContext Result(error = metaResult.error ?: appText(R.string.module_files_load_failed))

        if (!meta.isEditable) {
            return@withContext Result(error = appText(R.string.module_files_edit_type_unsupported))
        }

        val resolved = resolveWithinRoot(meta.relativePath)
        val target = resolved.data ?: return@withContext Result(error = resolved.error ?: appText(R.string.common_invalid_path))
        val parentDir = target.parentFile ?: return@withContext Result(error = appText(R.string.common_invalid_path))
        val contentBytes = content.toByteArray(Charsets.UTF_8)
        val appTemp = File.createTempFile(
            "box_edit_",
            "_${target.name}",
            AppApplication.appContext.cacheDir
        )
        val tempFile = File(
            target.parentFile,
            ".${target.name}.boxapp-${System.currentTimeMillis()}.tmp"
        )

        try {
            appTemp.writeBytes(contentBytes)
            val result = RootShellExecutor.execute(
                listOf(
                    "rm -f ${shQuote(tempFile.path)}",
                    "cat ${shQuote(appTemp.path)} > ${shQuote(tempFile.path)}",
                    "if [ -e ${shQuote(target.path)} ]; then " +
                        "chmod --reference=${shQuote(target.path)} ${shQuote(tempFile.path)} 2>/dev/null || true; " +
                        "chown --reference=${shQuote(target.path)} ${shQuote(tempFile.path)} 2>/dev/null || true; " +
                        "else " +
                        "chmod 0644 ${shQuote(tempFile.path)} 2>/dev/null || true; " +
                        "chown --reference=${shQuote(parentDir.path)} ${shQuote(tempFile.path)} 2>/dev/null || true; " +
                        "fi",
                    "mv -f ${shQuote(tempFile.path)} ${shQuote(target.path)}"
                )
            )

            if (result.isSuccess) {
                Result(data = Unit)
            } else {
                RootShellExecutor.execute("rm -f ${shQuote(tempFile.path)}")
                Result(error = result.stderr.ifBlank { result.stdout }.ifBlank { appText(R.string.common_save_failed) })
            }
        } catch (e: Exception) {
            RootShellExecutor.execute("rm -f ${shQuote(tempFile.path)}")
            Result(error = e.message?.takeIf { it.isNotBlank() } ?: appText(R.string.common_save_failed))
        } finally {
            runCatching { appTemp.delete() }
        }
    }

    suspend fun downloadFile(
        currentRelativeDir: String,
        url: String,
        fileName: String,
        userAgent: String = DEFAULT_DOWNLOAD_USER_AGENT
    ): Result<Unit> = withContext(Dispatchers.IO) {
        validateName(fileName)?.let { return@withContext Result(error = it) }

        val nextRelativePath = if (currentRelativeDir.isBlank()) {
            fileName.trim()
        } else {
            "${currentRelativeDir.trimEnd('/')}/${fileName.trim()}"
        }
        val resolved = resolveWithinRoot(nextRelativePath)
        val targetPath = resolved.data?.path
            ?: return@withContext Result(error = resolved.error ?: appText(R.string.common_invalid_path))

        try {
            val client = OkHttpClient.Builder()
                .followRedirects(true)
                .followSslRedirects(true)
                .connectTimeout(10, TimeUnit.SECONDS)
                .readTimeout(15, TimeUnit.SECONDS)
                .build()

            val req = Request.Builder()
                .url(DownloadUrlAccelerator.accelerate(url))
                .header("User-Agent", userAgent.trim().ifBlank { DEFAULT_DOWNLOAD_USER_AGENT })
                .get()
                .build()
            val body = client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@withContext Result(
                    error = appText(R.string.common_http_status_message, resp.code, resp.message)
                )
                resp.body.string()
            }

            val tmp = File.createTempFile("box_dl_", "_${fileName.trim()}")
            try {
                tmp.writeText(body)
                val cmd = "cat ${shQuote(tmp.absolutePath)} > ${shQuote(targetPath)}"
                val result = RootShellExecutor.execute(cmd)
                if (result.isSuccess) {
                    Result(data = Unit)
                } else {
                    Result(error = result.stderr.ifBlank { appText(R.string.common_write_failed) })
                }
            } finally {
                runCatching { tmp.delete() }
            }
        } catch (e: Exception) {
            Result(error = e.message?.takeIf { it.isNotBlank() } ?: appText(R.string.common_download_failed))
        }
    }

    suspend fun importFile(
        currentRelativeDir: String,
        fileName: String,
        content: ByteArray
    ): Result<Unit> = withContext(Dispatchers.IO) {
        validateName(fileName)?.let { return@withContext Result(error = it) }

        val nextRelativePath = if (currentRelativeDir.isBlank()) {
            fileName.trim()
        } else {
            "${currentRelativeDir.trimEnd('/')}/${fileName.trim()}"
        }
        val resolved = resolveWithinRoot(nextRelativePath)
        val target = resolved.data ?: return@withContext Result(error = resolved.error ?: appText(R.string.common_invalid_path))
        val parentDir = target.parentFile ?: return@withContext Result(error = appText(R.string.common_invalid_path))
        val appTemp = File.createTempFile("box_import_", "_${target.name}", AppApplication.appContext.cacheDir)
        val targetTemp = File(parentDir, ".${target.name}.boxapp-${System.currentTimeMillis()}.tmp")

        try {
            appTemp.writeBytes(content)
            val result = RootShellExecutor.execute(
                listOf(
                    "mkdir -p ${shQuote(parentDir.path)}",
                    "rm -f ${shQuote(targetTemp.path)}",
                    "cat ${shQuote(appTemp.path)} > ${shQuote(targetTemp.path)}",
                    "if [ -e ${shQuote(target.path)} ]; then " +
                        "chmod --reference=${shQuote(target.path)} ${shQuote(targetTemp.path)} 2>/dev/null || true; " +
                        "chown --reference=${shQuote(target.path)} ${shQuote(targetTemp.path)} 2>/dev/null || true; " +
                        "else " +
                        "chmod 0644 ${shQuote(targetTemp.path)} 2>/dev/null || true; " +
                        "chown --reference=${shQuote(parentDir.path)} ${shQuote(targetTemp.path)} 2>/dev/null || true; " +
                        "fi",
                    "mv -f ${shQuote(targetTemp.path)} ${shQuote(target.path)}"
                )
            )
            if (result.isSuccess) {
                Result(data = Unit)
            } else {
                RootShellExecutor.execute("rm -f ${shQuote(targetTemp.path)}")
                Result(error = result.stderr.ifBlank { result.stdout }.ifBlank { appText(R.string.module_files_import_failed) })
            }
        } catch (e: Exception) {
            RootShellExecutor.execute("rm -f ${shQuote(targetTemp.path)}")
            Result(error = e.message?.takeIf { it.isNotBlank() } ?: appText(R.string.module_files_import_failed))
        } finally {
            runCatching { appTemp.delete() }
        }
    }

    suspend fun exportFile(relativePath: String): Result<ByteArray> = withContext(Dispatchers.IO) {
        val metaResult = getFileMeta(relativePath)
        val meta = metaResult.data ?: return@withContext Result(error = metaResult.error ?: appText(R.string.module_files_inspect_failed))
        val resolved = resolveWithinRoot(meta.relativePath)
        val target = resolved.data ?: return@withContext Result(error = resolved.error ?: appText(R.string.common_invalid_path))
        val appTemp = File.createTempFile("box_export_", "_${target.name}", AppApplication.appContext.cacheDir)
        val appUid = AppApplication.appContext.applicationInfo.uid

        try {
            val result = RootShellExecutor.execute(
                "if cat ${shQuote(target.path)} > ${shQuote(appTemp.path)}; then " +
                    "chown $appUid:$appUid ${shQuote(appTemp.path)} 2>/dev/null || true; " +
                    "chmod 0644 ${shQuote(appTemp.path)} 2>/dev/null || true; " +
                    "else exit 1; fi"
            )
            if (!result.isSuccess) {
                return@withContext Result(
                    error = result.stderr.ifBlank { result.stdout }.ifBlank { appText(R.string.module_files_export_failed) }
                )
            }
            Result(data = appTemp.readBytes())
        } catch (e: Exception) {
            Result(error = e.message?.takeIf { it.isNotBlank() } ?: appText(R.string.module_files_export_failed))
        } finally {
            runCatching { appTemp.delete() }
        }
    }

    suspend fun deleteItem(relativePath: String): Result<Unit> = withContext(Dispatchers.IO) {
        val normalized = normalizeRelativePath(relativePath)
        if (normalized.isBlank()) return@withContext Result(error = appText(R.string.module_files_delete_root_failed))
        val resolved = resolveWithinRoot(normalized)
        val target = resolved.data ?: return@withContext Result(error = resolved.error ?: appText(R.string.common_invalid_path))
        val command = "rm -rf ${shQuote(target.path)}"
        val result = RootShellExecutor.execute(command)
        if (result.isSuccess) Result(data = Unit) else Result(error = result.stderr.ifBlank { appText(R.string.common_delete_failed) })
    }

    suspend fun renameItem(relativePath: String, newName: String): Result<Unit> = withContext(Dispatchers.IO) {
        validateName(newName)?.let { return@withContext Result(error = it) }
        val normalized = normalizeRelativePath(relativePath)
        if (normalized.isBlank()) return@withContext Result(error = appText(R.string.module_files_rename_root_failed))
        val resolved = resolveWithinRoot(normalized)
        val target = resolved.data ?: return@withContext Result(error = resolved.error ?: appText(R.string.common_invalid_path))
        val parentDir = target.parentFile ?: return@withContext Result(error = appText(R.string.common_invalid_path))
        val destPath = File(parentDir, newName.trim())
        val existsResult = RootShellExecutor.execute("ls -d ${shQuote(destPath.path)} 2>/dev/null")
        if (existsResult.isSuccess) return@withContext Result(error = appText(R.string.common_already_exists))
        val command = "mv ${shQuote(target.path)} ${shQuote(destPath.path)}"
        val result = RootShellExecutor.execute(command)
        if (result.isSuccess) Result(data = Unit) else Result(error = result.stderr.ifBlank { appText(R.string.common_rename_failed) })
    }

    suspend fun updateFile(relativePath: String, url: String): Result<Unit> = withContext(Dispatchers.IO) {
        val normalized = normalizeRelativePath(relativePath)
        if (normalized.isBlank()) return@withContext Result(error = appText(R.string.common_invalid_path))
        val resolved = resolveWithinRoot(normalized)
        val targetPath = resolved.data?.path
            ?: return@withContext Result(error = resolved.error ?: appText(R.string.common_invalid_path))

        try {
            val client = OkHttpClient.Builder()
                .followRedirects(true)
                .followSslRedirects(true)
                .connectTimeout(10, TimeUnit.SECONDS)
                .readTimeout(15, TimeUnit.SECONDS)
                .build()

            val req = Request.Builder().url(DownloadUrlAccelerator.accelerate(url)).get().build()
            val body = client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@withContext Result(
                    error = appText(R.string.common_http_status_message, resp.code, resp.message)
                )
                resp.body.string()
            }

            val tmp = File.createTempFile("box_update_", "_tmp")
            try {
                tmp.writeText(body)
                val cmd = "cat ${shQuote(tmp.absolutePath)} > ${shQuote(targetPath)}"
                val result = RootShellExecutor.execute(cmd)
                if (result.isSuccess) Result(data = Unit) else Result(error = result.stderr.ifBlank { appText(R.string.common_write_failed) })
            } finally {
                runCatching { tmp.delete() }
            }
        } catch (e: Exception) {
            Result(error = e.message?.takeIf { it.isNotBlank() } ?: appText(R.string.module_files_update_failed))
        }
    }

    fun buildDisplayPath(relativePath: String): String {
        return if (relativePath.isBlank()) BOX_ROOT_DIR else "$BOX_ROOT_DIR/$relativePath"
    }

    fun isStartupConfigPath(relativePath: String): Boolean {
        return normalizeRelativePath(relativePath) == STARTUP_CONFIG_RELATIVE_PATH
    }

    fun editorSyntaxPath(relativePath: String): String {
        if (!isStartupConfigPath(relativePath)) return relativePath
        return when (BoxRuntimeRepository.normalizeCoreName(BoxRuntimeRepository.loadProfile().coreName)) {
            "sing-box" -> "startup-config.json"
            else -> "startup-config.yaml"
        }
    }

    private fun validateName(name: String): String? {
        val trimmed = name.trim()
        if (trimmed.isBlank()) return appText(R.string.common_invalid_name)
        if (trimmed == "." || trimmed == "..") return appText(R.string.common_invalid_name)
        if (trimmed.contains('/')) return appText(R.string.common_invalid_name)
        if (trimmed.contains('\u0000')) return appText(R.string.common_invalid_name)
        return null
    }

    private fun resolveWithinRoot(relativeOrAbs: String): Result<File> {
        val target = when {
            relativeOrAbs.isBlank() -> rootCanonical
            relativeOrAbs.startsWith("/") -> File(relativeOrAbs)
            else -> File(rootCanonical, relativeOrAbs)
        }
        val canonical = runCatching { target.canonicalFile }.getOrElse { target.absoluteFile }
        val rootPath = rootCanonical.path
        val targetPath = canonical.path
        return if (targetPath == rootPath || targetPath.startsWith("$rootPath${File.separator}")) {
            Result(data = canonical)
        } else {
            Result(error = appText(R.string.common_invalid_path))
        }
    }

    private fun toEntry(fullPath: String, isDirectory: Boolean): Entry? {
        val canonical = runCatching { File(fullPath).canonicalFile }.getOrElse { File(fullPath).absoluteFile }
        val relativePath = when (val canonicalPath = canonical.path) {
            rootCanonical.path -> return null
            else -> canonicalPath.removePrefix("${rootCanonical.path}${File.separator}")
        }
        return Entry(
            name = canonical.name,
            relativePath = relativePath,
            isDirectory = isDirectory
        )
    }

    private fun shQuote(raw: String): String {
        return "'" + raw.replace("'", "'\\''") + "'"
    }

    private fun normalizeRelativePath(relativePath: String): String {
        return relativePath.trim().trim('/').removePrefix("./")
    }

    private fun isEditableByPolicy(relativePath: String): Boolean {
        val normalized = normalizeRelativePath(relativePath)
        val extension = normalized.substringAfterLast('.', "").lowercase()
        return extension in editableExtensions
    }

    private fun isViewOnlyByPolicy(relativePath: String): Boolean {
        return isStartupConfigPath(relativePath)
    }

    private fun looksBinary(bytes: ByteArray): Boolean {
        if (bytes.isEmpty()) return false

        val sampleSize = minOf(bytes.size, 4096)
        var suspicious = 0
        for (index in 0 until sampleSize) {
            val value = bytes[index].toInt() and 0xFF
            if (value == 0x00) return true
            if (value < 0x09 || value in 0x0E..0x1F || value == 0x7F) {
                suspicious++
            }
        }
        return suspicious * 5 > sampleSize
    }

    object DownloadUrlCache {
        private const val PREFS_NAME = "module_files_download_cache"
        private const val KEY_PREFIX = "url_"

        private fun prefs(context: Context) =
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

        fun save(context: Context, relativePath: String, url: String) {
            prefs(context).edit().putString(KEY_PREFIX + normalizeRelativePath(relativePath), url).apply()
        }

        fun get(context: Context, relativePath: String): String? =
            prefs(context).getString(KEY_PREFIX + normalizeRelativePath(relativePath), null)

        fun has(context: Context, relativePath: String): Boolean =
            get(context, relativePath) != null

        fun remove(context: Context, relativePath: String) {
            prefs(context).edit().remove(KEY_PREFIX + normalizeRelativePath(relativePath)).apply()
        }

        fun move(context: Context, oldRelativePath: String, newRelativePath: String) {
            val cachedUrl = get(context, oldRelativePath) ?: return
            prefs(context).edit()
                .remove(KEY_PREFIX + normalizeRelativePath(oldRelativePath))
                .putString(KEY_PREFIX + normalizeRelativePath(newRelativePath), cachedUrl)
                .apply()
        }
    }

    object DownloadUserAgentCache {
        private const val PREFS_NAME = "download_preferences"
        private const val KEY_USER_AGENT = "user_agent"

        private fun prefs(context: Context) =
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

        fun get(context: Context): String =
            prefs(context).getString(KEY_USER_AGENT, DEFAULT_DOWNLOAD_USER_AGENT)
                .orEmpty()
                .ifBlank { DEFAULT_DOWNLOAD_USER_AGENT }

        fun save(context: Context, userAgent: String) {
            prefs(context).edit()
                .putString(KEY_USER_AGENT, userAgent.trim().ifBlank { DEFAULT_DOWNLOAD_USER_AGENT })
                .apply()
        }
    }
}
