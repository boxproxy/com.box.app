package com.box.app.data.backend

import com.box.app.R
import com.box.app.data.appText
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object WebUiPanelRepository {
    data class Result(
        val data: String? = null,
        val error: String? = null
    )

    suspend fun loadLocalPanelUrl(): Result = withContext(Dispatchers.IO) {
        val profile = BoxRuntimeRepository.loadProfile()
        val binName = BoxRuntimeRepository.normalizeCoreName(profile.coreName)
        val configPath = BoxRuntimeRepository.paths().startupConfigFile.absolutePath

        val port = when (binName) {
            "mihomo" -> loadYamlExternalControllerPort(configPath)
            "sing-box" -> loadSingBoxExternalControllerPort(configPath)
            else -> null
        } ?: return@withContext Result(error = appText(R.string.home_api_config_error_external_controller))

        Result(data = "http://127.0.0.1:$port/ui")
    }

    private suspend fun loadYamlExternalControllerPort(configPath: String): Int? {
        val result = RootShellExecutor.execute(
            "grep -m1 -E '^[[:space:]]*external-controller:' ${shQuote(configPath)} 2>/dev/null || true"
        )
        val line = result.stdout.lineSequence().firstOrNull().orEmpty().substringBefore('#').trim()
        return parseExternalControllerEndpoint(line)?.port
    }

    private suspend fun loadSingBoxExternalControllerPort(configPath: String): Int? {
        val result = RootShellExecutor.execute("cat ${shQuote(configPath)} 2>/dev/null || true")
        val jsonText = result.stdout
        if (jsonText.isBlank()) return null
        return parseSingBoxClashApiConfig(jsonText)?.endpoint?.port
    }

    private fun shQuote(value: String): String = "'" + value.replace("'", "'\\''") + "'"
}
