package com.box.app.data.backend

import com.box.app.R
import com.box.app.data.appText
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.util.concurrent.TimeUnit

object CnipUpdateRepository {
    data class Result(
        val isSuccess: Boolean,
        val output: String
    )

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .followRedirects(true)
            .followSslRedirects(true)
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(45, TimeUnit.SECONDS)
            .callTimeout(60, TimeUnit.SECONDS)
            .build()
    }

    suspend fun updateCnip(): Result = withContext(Dispatchers.IO) {
        val settings = CnipSettingsRepository.loadCnipSettings().data
            ?: return@withContext Result(false, appText(R.string.cnip_settings_load_failed))
        val tasks = buildList {
            if (settings.bypassIpv4) {
                add(DownloadTask("IPv4", settings.ipv4Url, settings.ipv4File))
            }
            if (settings.bypassIpv6) {
                add(DownloadTask("IPv6", settings.ipv6Url, settings.ipv6File))
            }
        }
        if (tasks.isEmpty()) {
            return@withContext Result(false, appText(R.string.cnip_update_not_enabled))
        }

        val results = tasks.map { task -> download(task) }
        val failed = results.filterNot { it.success }
        if (failed.isNotEmpty()) {
            return@withContext Result(
                isSuccess = false,
                output = failed.joinToString("\n") { "${it.name}: ${it.message}" }
            )
        }

        val applyResult = applyRulesIfRunning()
        if (!applyResult.isSuccess) {
            return@withContext Result(
                isSuccess = false,
                output = buildString {
                    append(results.joinToString("\n") { "${it.name}: ${it.message}" })
                    append("\n")
                    append(appText(R.string.cnip_update_apply_failed, applyResult.output))
                }
            )
        }

        Result(
            isSuccess = true,
            output = buildString {
                append(results.joinToString("\n") { "${it.name}: ${it.message}" })
                if (applyResult.output.isNotBlank()) {
                    append("\n")
                    append(applyResult.output)
                }
            }
        )
    }

    private fun download(task: DownloadTask): TaskResult {
        val url = task.url.trim()
        if (url.isBlank()) {
            return TaskResult(task.name, false, appText(R.string.cnip_update_url_empty))
        }
        val target = File(task.file.trim())
        if (target.path.isBlank()) {
            return TaskResult(task.name, false, appText(R.string.cnip_update_file_empty))
        }

        return try {
            val request = Request.Builder()
                .url(DownloadUrlAccelerator.accelerate(url))
                .header("User-Agent", "boxapp")
                .get()
                .build()
            val bytes = client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    return TaskResult(task.name, false, appText(R.string.common_http_status, response.code))
                }
                response.body.bytes()
            }
            if (bytes.isEmpty()) {
                return TaskResult(task.name, false, appText(R.string.common_download_empty))
            }

            target.parentFile?.mkdirs()
            val tmp = File(target.parentFile ?: File("."), ".${target.name}.download")
            tmp.writeBytes(bytes)
            if (target.exists()) {
                target.delete()
            }
            if (!tmp.renameTo(target)) {
                tmp.copyTo(target, overwrite = true)
                tmp.delete()
            }

            TaskResult(
                task.name,
                true,
                appText(R.string.cnip_update_file_updated, target.name, formatBytes(bytes.size.toLong()))
            )
        } catch (error: Exception) {
            TaskResult(task.name, false, error.message?.takeIf { it.isNotBlank() } ?: appText(R.string.common_download_failed))
        }
    }

    private suspend fun applyRulesIfRunning(): Result {
        val status = BoxServiceStatusReader.loadServiceStatus().data
        if (status?.isRunning != true) {
            return Result(true, appText(R.string.cnip_update_saved_service_stopped))
        }

        val boxctl = BoxRuntimeRepository.prepareBoxctl()
        if (boxctl.data == null) {
            return Result(false, boxctl.error ?: appText(R.string.runtime_boxctl_unavailable))
        }

        val reloadResult = RootShellExecutor.execute(
            BoxRuntimeRepository.command("cnip reload"),
            timeoutMs = 15_000L
        )
        if (!reloadResult.isSuccess) {
            return Result(
                false,
                reloadResult.stderr.ifBlank { reloadResult.stdout }.ifBlank {
                    appText(R.string.cnip_update_reload_failed)
                }
            )
        }

        return Result(true, appText(R.string.cnip_update_reloaded_service_running))
    }

    private fun formatBytes(bytes: Long): String {
        return when {
            bytes >= 1024L * 1024L -> "%.2f MiB".format(bytes / 1024.0 / 1024.0)
            bytes >= 1024L -> "%.2f KiB".format(bytes / 1024.0)
            else -> "$bytes B"
        }
    }

    private data class DownloadTask(
        val name: String,
        val url: String,
        val file: String
    )

    private data class TaskResult(
        val name: String,
        val success: Boolean,
        val message: String
    )
}
