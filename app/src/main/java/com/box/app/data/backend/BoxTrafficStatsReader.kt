package com.box.app.data.backend

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

object BoxTrafficStatsReader {
    data class TrafficTotals(
        val totalUploadBytes: Long?,
        val totalDownloadBytes: Long?
    )

    private data class ApiConfig(
        val port: Int,
        val secret: String?
    )

    private val okHttpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(5, TimeUnit.SECONDS)
            .readTimeout(5, TimeUnit.SECONDS)
            .callTimeout(6, TimeUnit.SECONDS)
            .followRedirects(true)
            .build()
    }

    suspend fun loadTrafficTotals(checkServiceStatus: Boolean = true): TrafficTotals? = withContext(Dispatchers.IO) {
        if (checkServiceStatus) {
            val serviceStatus = BoxServiceStatusReader.loadServiceStatus().data
            if (serviceStatus?.isRunning != true) return@withContext null
        }

        val config = loadExternalControllerConfig() ?: return@withContext null
        val connectionsJson = fetchApiJson(config, "connections") ?: return@withContext null

        var totalDownload = connectionsJson.optFlexibleLong("downloadTotal")
            ?: connectionsJson.optFlexibleLong("totalDownload")
            ?: connectionsJson.optFlexibleLong("download_total")
        var totalUpload = connectionsJson.optFlexibleLong("uploadTotal")
            ?: connectionsJson.optFlexibleLong("totalUpload")
            ?: connectionsJson.optFlexibleLong("upload_total")

        if (totalDownload == null || totalUpload == null) {
            val connections = connectionsJson.optJSONArray("connections") ?: JSONArray()
            var summedDownload = 0L
            var summedUpload = 0L
            for (index in 0 until connections.length()) {
                val connection = connections.optJSONObject(index) ?: continue
                summedDownload += connection.optLong("download", 0L)
                summedUpload += connection.optLong("upload", 0L)
            }
            if (totalDownload == null) totalDownload = summedDownload
            if (totalUpload == null) totalUpload = summedUpload
        }

        TrafficTotals(
            totalUploadBytes = totalUpload,
            totalDownloadBytes = totalDownload
        )
    }

    private suspend fun loadExternalControllerConfig(): ApiConfig? {
        val profile = BoxRuntimeRepository.loadProfile()
        val binName = BoxRuntimeRepository.normalizeCoreName(profile.coreName)
        val configPath = BoxRuntimeRepository.paths().startupConfigFile.absolutePath

        return when (binName) {
            "mihomo" -> {
                val externalControllerLine = RootShellExecutor.execute(
                    "grep -m1 -E '^[[:space:]]*external-controller:' '$configPath' 2>/dev/null || true"
                ).stdout.lineSequence().firstOrNull().orEmpty().substringBefore('#').trim()
                val port = parseExternalControllerEndpoint(externalControllerLine)?.port
                    ?: return null

                val secretLine = RootShellExecutor.execute(
                    "grep -m1 -E '^[[:space:]]*secret:' '$configPath' 2>/dev/null || true"
                ).stdout.lineSequence().firstOrNull().orEmpty()
                val secret = ApiConfigLineParser.yamlScalarValue(secretLine, "secret")

                ApiConfig(port = port, secret = secret)
            }

            "sing-box" -> {
                val jsonText = RootShellExecutor.execute("cat '$configPath' 2>/dev/null || true").stdout
                if (jsonText.isBlank()) return null
                val clashApi = parseSingBoxClashApiConfig(jsonText) ?: return null
                ApiConfig(
                    port = clashApi.endpoint.port ?: return null,
                    secret = clashApi.secret
                )
            }

            else -> null
        }
    }

    private fun fetchApiJson(
        config: ApiConfig,
        path: String
    ): JSONObject? {
        val requestBuilder = Request.Builder()
            .get()
            .url("http://127.0.0.1:${config.port}/$path")
        if (!config.secret.isNullOrBlank()) {
            requestBuilder.header("Authorization", "Bearer ${config.secret}")
        }

        return try {
            okHttpClient.newCall(requestBuilder.build()).execute().use { response ->
                if (!response.isSuccessful) return null
                val body = response.body.string().orEmpty()
                if (body.isBlank()) return null
                JSONObject(body)
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun JSONObject.optFlexibleLong(key: String): Long? {
        if (!has(key)) return null
        val value = opt(key)
        return if (value is Number) {
            value.toLong()
        } else if (value is String) {
            value.toLongOrNull()
        } else {
            null
        }
    }

    private fun extractSettingValue(text: String, key: String): String? {
        val escapedKey = Regex.escape(key)
        return Regex("^$escapedKey=\"?(.*?)\"?$", setOf(RegexOption.MULTILINE))
            .find(text)
            ?.groupValues
            ?.getOrNull(1)
            ?.trim()
            ?.takeIf { it.isNotEmpty() }
    }
}
