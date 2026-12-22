package com.box.app.data.backend

import android.content.Context
import com.box.app.AppApplication
import com.box.app.R
import com.box.app.data.appText
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit
import java.util.zip.ZipInputStream

object WebUiUpdateRepository {
    private const val PREFS_NAME = "webui_update_cache"
    private const val KEY_TARGET_PATH = "target_path"
    private const val KEY_DOWNLOAD_URL = "download_url"
    private const val DEFAULT_DOWNLOAD_URL =
        "https://github.com/Zephyruso/zashboard/releases/latest/download/dist.zip"

    data class Result(
        val isSuccess: Boolean,
        val output: String
    )

    data class UpdateRequest(
        val targetPath: String,
        val downloadUrl: String
    )

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .followRedirects(true)
            .followSslRedirects(true)
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .callTimeout(90, TimeUnit.SECONDS)
            .build()
    }

    fun loadCachedRequest(): UpdateRequest {
        val prefs = prefs()
        return UpdateRequest(
            targetPath = prefs.getString(KEY_TARGET_PATH, null)
                ?: File(BoxRuntimeRepository.paths().mihomoDir, "dashboard").absolutePath,
            downloadUrl = prefs.getString(KEY_DOWNLOAD_URL, null) ?: DEFAULT_DOWNLOAD_URL
        )
    }

    fun saveCachedRequest(request: UpdateRequest) {
        prefs().edit()
            .putString(KEY_TARGET_PATH, request.targetPath.trim())
            .putString(KEY_DOWNLOAD_URL, request.downloadUrl.trim())
            .apply()
    }

    suspend fun updateWebUi(request: UpdateRequest): Result = withContext(Dispatchers.IO) {
        val target = resolveTargetDirectory(request.targetPath)
            ?: return@withContext Result(false, appText(R.string.web_ui_update_invalid_target))
        val url = request.downloadUrl.trim()
        if (url.isBlank()) {
            return@withContext Result(false, appText(R.string.web_ui_update_url_empty))
        }

        val workDir = File(AppApplication.appContext.cacheDir, "webui_update")
        val zipFile = File(workDir, "webui.zip")
        val extractDir = File(workDir, "extract")

        runCatching {
            workDir.deleteRecursively()
            workDir.mkdirs()
            download(url, zipFile)
            unzip(zipFile, extractDir)
            val sourceRoot = selectContentRoot(extractDir)
                ?: return@withContext Result(false, appText(R.string.web_ui_update_archive_empty))
            replaceTarget(sourceRoot, target)
            Result(true, appText(R.string.web_ui_update_success, target.path))
        }.getOrElse { error ->
            Result(false, error.message?.takeIf { it.isNotBlank() } ?: appText(R.string.web_ui_update_failed))
        }.also {
            runCatching { workDir.deleteRecursively() }
        }
    }

    private fun download(url: String, target: File) {
        val request = Request.Builder()
            .url(DownloadUrlAccelerator.accelerate(url))
            .header("User-Agent", "boxapp")
            .get()
            .build()
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                error(appText(R.string.common_http_status, response.code))
            }
            val body = response.body
            target.parentFile?.mkdirs()
            FileOutputStream(target).use { output ->
                body.byteStream().use { input ->
                    input.copyTo(output)
                }
            }
        }
        if (!target.isFile || target.length() <= 0L) {
            error(appText(R.string.common_download_empty))
        }
    }

    private fun unzip(zipFile: File, targetDir: File) {
        targetDir.mkdirs()
        val targetRoot = targetDir.canonicalFile
        ZipInputStream(FileInputStream(zipFile)).use { zip ->
            while (true) {
                val entry = zip.nextEntry ?: break
                val entryTarget = File(targetRoot, entry.name).canonicalFile
                if (!isInside(entryTarget, targetRoot)) {
                    error(appText(R.string.web_ui_update_archive_unsafe_path, entry.name))
                }
                if (entry.isDirectory) {
                    entryTarget.mkdirs()
                } else {
                    entryTarget.parentFile?.mkdirs()
                    FileOutputStream(entryTarget).use { output ->
                        zip.copyTo(output)
                    }
                }
                zip.closeEntry()
            }
        }
    }

    private fun selectContentRoot(extractDir: File): File? {
        val indexHtml = extractDir
            .walkTopDown()
            .firstOrNull { it.isFile && it.name.equals("index.html", ignoreCase = true) }
        if (indexHtml != null) {
            return indexHtml.parentFile?.takeIf { hasChildren(it) }
        }

        val children = extractDir.listFiles().orEmpty()
            .filterNot { it.name == "__MACOSX" }
        val singleDirectory = children.singleOrNull()?.takeIf { it.isDirectory }
        return (singleDirectory ?: extractDir).takeIf { hasChildren(it) }
    }

    private suspend fun replaceTarget(sourceRoot: File, target: File) {
        target.mkdirs()
        val cleared = target.listFiles().orEmpty().all { child -> child.deleteRecursively() }
        if (!cleared) {
            clearTargetWithRoot(target)
        }
        sourceRoot.listFiles().orEmpty().forEach { child ->
            child.copyRecursivelyTo(File(target, child.name))
        }
    }

    private suspend fun clearTargetWithRoot(target: File) {
        val uid = AppApplication.appContext.applicationInfo.uid
        val path = shQuote(target.absolutePath)
        val command = listOf(
            "rm -rf $path",
            "mkdir -p $path",
            "chown $uid:$uid $path 2>/dev/null || true",
            "chmod u+rwx $path 2>/dev/null || true"
        )
        val result = RootShellExecutor.execute(command, timeoutMs = 30_000L)
        if (!result.isSuccess) {
            error(result.stderr.ifBlank { result.stdout }.ifBlank {
                appText(R.string.web_ui_update_clear_target_failed, target.path)
            })
        }
    }

    private fun resolveTargetDirectory(value: String): File? {
        val trimmed = value.trim()
        if (trimmed.isBlank() || trimmed.contains('\u0000')) return null
        val file = if (trimmed.startsWith("/")) {
            File(trimmed)
        } else {
            File(BoxRuntimeRepository.paths().homeDir, trimmed)
        }
        val canonical = runCatching { file.canonicalFile }.getOrElse { file.absoluteFile }
        return canonical.takeUnless { isDangerousTarget(it) }
    }

    private fun isDangerousTarget(file: File): Boolean {
        val path = file.path.trimEnd('/')
        val dangerous = setOf("", "/", "/data", "/data/adb", "/sdcard", "/storage", "/mnt")
        if (path in dangerous) return true
        val appCache = AppApplication.appContext.cacheDir.canonicalFile
        return path == appCache.path || path.startsWith("${appCache.path}/")
    }

    private fun hasChildren(file: File): Boolean {
        return file.listFiles()?.isNotEmpty() == true
    }

    private fun isInside(file: File, root: File): Boolean {
        val rootPath = root.path.trimEnd(File.separatorChar)
        val filePath = file.path
        return filePath == rootPath || filePath.startsWith("$rootPath${File.separator}")
    }

    private fun File.copyRecursivelyTo(target: File) {
        if (isDirectory) {
            target.mkdirs()
            listFiles().orEmpty().forEach { child ->
                child.copyRecursivelyTo(File(target, child.name))
            }
            return
        }

        target.parentFile?.mkdirs()
        inputStream().use { input ->
            FileOutputStream(target).use { output ->
                input.copyTo(output)
            }
        }
    }

    private fun prefs() = AppApplication.appContext
        .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private fun shQuote(value: String): String {
        return "'${value.replace("'", "'\\''")}'"
    }
}
