package com.box.app.data.backend

import com.box.app.R
import com.box.app.data.appText
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

object LogViewerRepository {
    data class Result<T>(
        val data: T? = null,
        val error: String? = null
    )

    suspend fun listLogFiles(): Result<List<String>> = withContext(Dispatchers.IO) {
        val runDir = BoxRuntimeRepository.paths().runDir.absolutePath
        val cmd = "for f in ${shQuote(runDir)}/*; do [ -f \"\$f\" ] || continue; b=\$(basename \"\$f\"); case \"\$b\" in *.log|*.LOG) echo \"\$b\";; esac; done"
        val result = RootShellExecutor.execute(cmd)
        if (!result.isSuccess && result.stdout.isBlank()) {
            return@withContext Result(error = result.stderr.ifBlank { appText(R.string.log_viewer_list_failed) })
        }
        val names = result.stdout.lineSequence()
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .filterNot { it.endsWith(".en.log", ignoreCase = true) }
            .filterNot { it.endsWith(".zh-CN.log", ignoreCase = true) }
            .distinct()
            .sorted()
            .toList()
        Result(data = names)
    }

    suspend fun readLogTail(fileName: String, maxLines: Int = 800): Result<String> = withContext(Dispatchers.IO) {
        val safe = sanitizeFileName(fileName)
            ?: return@withContext Result(error = appText(R.string.log_viewer_invalid_file_name))
        val path = "${BoxRuntimeRepository.paths().runDir.absolutePath}/${safe}"
        val cmd = "tail -n ${maxLines.coerceAtLeast(1)} ${shQuote(path)} 2>/dev/null || true"
        val result = RootShellExecutor.execute(cmd)
        if (result.isSuccess || result.stdout.isNotBlank()) {
            Result(data = result.stdout)
        } else {
            Result(error = result.stderr.ifBlank { appText(R.string.log_viewer_read_failed) })
        }
    }

    suspend fun deleteLogFile(fileName: String): Result<Unit> = withContext(Dispatchers.IO) {
        val safe = sanitizeFileName(fileName)
            ?: return@withContext Result(error = appText(R.string.log_viewer_invalid_file_name))
        val path = "${BoxRuntimeRepository.paths().runDir.absolutePath}/${safe}"
        val cmd = "if [ -f ${shQuote(path)} ]; then rm -f ${shQuote(path)}; else exit 1; fi"
        val result = RootShellExecutor.execute(cmd)
        if (result.isSuccess) {
            Result(data = Unit)
        } else {
            Result(error = result.stderr.ifBlank { appText(R.string.log_viewer_delete_failed) })
        }
    }

    private fun sanitizeFileName(raw: String): String? {
        val trimmed = raw.trim()
        if (trimmed.isBlank()) return null
        if (trimmed.contains('/') || trimmed.contains('\\')) return null
        if (trimmed.contains('\u0000')) return null
        if (!trimmed.lowercase().endsWith(".log")) return null
        return trimmed
    }

    private fun shQuote(raw: String): String {
        return "'" + raw.replace("'", "'\\''") + "'"
    }
}
