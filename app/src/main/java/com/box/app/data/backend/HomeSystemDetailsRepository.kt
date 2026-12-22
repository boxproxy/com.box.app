package com.box.app.data.backend

import com.box.app.R
import com.box.app.data.appText
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object HomeSystemDetailsRepository {
    data class Result<T>(
        val data: T? = null,
        val error: String? = null
    )

    data class SystemDetails(
        val pidText: String,
        val coreVersionText: String,
        val cpuAffinityText: String,
        val currentCpuThreadText: String
    )

    suspend fun loadSystemDetails(): Result<SystemDetails> = withContext(Dispatchers.IO) {
        val paths = BoxRuntimeRepository.paths()
        val profile = BoxRuntimeRepository.loadProfile()
        val corePath = paths.coreFile(profile.coreName).absolutePath
        val cpuAssignmentText = profile.allowCpu
            .trim()
            .takeIf { profile.tasksetCpu && it.isNotEmpty() }
            ?: "-"
        val pid = BoxServiceStatusReader.currentCorePid()
            ?: return@withContext Result(error = appText(R.string.home_system_detail_service_stopped))

        val separator = "\n---SEP---\n"
        val command = """
            core_path=${BoxRuntimeRepository.shQuote(corePath)}
            core_version=""
            if [ -x "${'$'}core_path" ]; then
                core_version="${'$'}("${'$'}core_path" --version 2>/dev/null | head -n 1)"
                [ -z "${'$'}core_version" ] && core_version="${'$'}("${'$'}core_path" -v 2>/dev/null | head -n 1)"
                [ -z "${'$'}core_version" ] && core_version="${'$'}("${'$'}core_path" version 2>/dev/null | head -n 1)"
            fi
            echo "${'$'}core_version"
            echo '${separator}'
            echo ${BoxRuntimeRepository.shQuote(cpuAssignmentText)}
            echo '${separator}'
            current_cpu="${'$'}(awk '{print ${'$'}39}' /proc/$pid/stat 2>/dev/null | head -n 1)"
            [ -z "${'$'}current_cpu" ] && current_cpu="${'$'}(ps -o psr= -p $pid 2>/dev/null | head -n 1 | tr -d ' ')"
            echo "${'$'}current_cpu"
        """.trimIndent()

        val result = RootShellExecutor.execute(command)
        if (!result.isSuccess && result.stdout.isBlank()) {
            return@withContext Result(error = result.stderr.ifBlank { appText(R.string.home_system_detail_unavailable) })
        }

        val parts = result.stdout.split(separator)
        val coreVersionText = parts.getOrNull(0)?.trim().orEmpty().ifBlank { "-" }
        val currentCpuThreadText = parts.getOrNull(2)?.trim().orEmpty()
            .ifBlank { "-" }
            .let { value ->
                if (value != "-" && value.all(Char::isDigit)) {
                    appText(R.string.home_system_detail_cpu_value, value)
                } else {
                    value
                }
            }

        Result(
            data = SystemDetails(
                pidText = pid,
                coreVersionText = coreVersionText,
                cpuAffinityText = parts.getOrNull(1)?.trim().orEmpty().ifBlank { "-" },
                currentCpuThreadText = currentCpuThreadText
            )
        )
    }

}
