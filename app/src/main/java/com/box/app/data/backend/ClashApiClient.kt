package com.box.app.data.backend

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Dispatcher
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

object ClashApiClient {
    private const val CONFIG_CACHE_TTL_MS = 30_000L
    private const val DEFAULT_CONNECT_TIMEOUT_SECONDS = 3L
    private const val DEFAULT_READ_TIMEOUT_SECONDS = 5L
    private const val DEFAULT_WRITE_TIMEOUT_SECONDS = 5L
    private const val DEFAULT_CALL_TIMEOUT_SECONDS = 7L
    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()
    private val okHttpClient = OkHttpClient.Builder()
        .connectTimeout(DEFAULT_CONNECT_TIMEOUT_SECONDS, TimeUnit.SECONDS)
        .readTimeout(DEFAULT_READ_TIMEOUT_SECONDS, TimeUnit.SECONDS)
        .writeTimeout(DEFAULT_WRITE_TIMEOUT_SECONDS, TimeUnit.SECONDS)
        .callTimeout(DEFAULT_CALL_TIMEOUT_SECONDS, TimeUnit.SECONDS)
        .build()
    private val clashControlClient = okHttpClient.newBuilder()
        .dispatcher(Dispatcher())
        .build()
    private val configCacheLock = Any()
    private var cachedConfigResult: ApiResult<ApiConfig>? = null
    private var cachedConfigLoadedAt: Long = 0L

    data class ApiConfig(
        val core: String,
        val host: String,
        val port: Int,
        val secret: String?
    )

    data class ApiStatus(
        val loading: Boolean = false,
        val available: Boolean = false,
        val core: String? = null,
        val host: String? = null,
        val port: Int? = null,
        val secret: String? = null,
        val error: String? = null
    ) {
        val endpoint: String
            get() = formatExternalControllerEndpoint(host, port)

        val hasSecret: Boolean
            get() = !secret.isNullOrBlank()
    }

    data class ApiResult<T>(
        val data: T? = null,
        val status: ApiStatus = ApiStatus(),
        val error: String? = null
    ) {
        val isSuccess: Boolean
            get() = error.isNullOrBlank()
    }

    suspend fun loadConfig(forceRefresh: Boolean = false): ApiResult<ApiConfig> = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        if (!forceRefresh) {
            synchronized(configCacheLock) {
                cachedConfigResult?.takeIf {
                    it.data != null && now - cachedConfigLoadedAt <= CONFIG_CACHE_TTL_MS
                }?.let { return@withContext it }
            }
        }

        val result = loadConfigUncached()
        if (result.data != null) {
            synchronized(configCacheLock) {
                cachedConfigResult = result
                cachedConfigLoadedAt = now
            }
        }
        result
    }

    fun invalidateConfigCache() {
        synchronized(configCacheLock) {
            cachedConfigResult = null
            cachedConfigLoadedAt = 0L
        }
    }

    private suspend fun loadConfigUncached(): ApiResult<ApiConfig> {
        val profile = BoxRuntimeRepository.loadProfile()
        val binName = BoxRuntimeRepository.normalizeCoreName(profile.coreName)
        val configPath = BoxRuntimeRepository.paths().startupConfigFile.absolutePath
        val loaded = when (binName) {
            "mihomo" -> loadMihomoConfig(binName, configPath)
            "sing-box" -> loadSingBoxConfig(binName, configPath)
            else -> null
        }

        return if (loaded == null) {
            ApiResult(status = ApiStatus(core = binName, error = "unsupported"), error = "unsupported")
        } else {
            ApiResult(
                data = loaded,
                status = ApiStatus(
                    available = true,
                    core = loaded.core,
                    host = loaded.host,
                    port = loaded.port,
                    secret = loaded.secret
                )
            )
        }
    }

    suspend fun getJson(
        path: String,
        readTimeoutSeconds: Long = DEFAULT_READ_TIMEOUT_SECONDS,
        callTimeoutSeconds: Long = DEFAULT_CALL_TIMEOUT_SECONDS,
        allowEmptyBody: Boolean = false,
        queryParameters: Map<String, String> = emptyMap()
    ): ApiResult<JSONObject> = withContext(Dispatchers.IO) {
        val configResult = loadConfig()
        val config = configResult.data
            ?: return@withContext ApiResult(status = configResult.status, error = configResult.error)

        runCatching {
            val response = apiHttpClient(
                readTimeoutSeconds = readTimeoutSeconds,
                callTimeoutSeconds = callTimeoutSeconds
            ).newCall(
                requestBuilder(config, path, queryParameters)
                    .get()
                    .build()
            ).execute()
            response.use {
                if (!it.isSuccessful) {
                    if (it.code == 401 || it.code == 403) invalidateConfigCache()
                    val error = httpErrorMessage(it.code, it.body.string().orEmpty())
                    return@withContext ApiResult<JSONObject>(
                        status = configResult.status.copy(available = false, error = error),
                        error = error
                    )
                }
                val body = it.body.string().orEmpty()
                if (body.isBlank()) {
                    if (allowEmptyBody) {
                        ApiResult<JSONObject>(data = JSONObject(), status = configResult.status)
                    } else {
                        ApiResult<JSONObject>(status = configResult.status, error = "empty")
                    }
                } else {
                    ApiResult<JSONObject>(data = JSONObject(body), status = configResult.status)
                }
            }
        }.getOrElse { error ->
            ApiResult(
                status = configResult.status.copy(available = false, error = error.message ?: "network"),
                error = error.message ?: "network"
            )
        }
    }

    suspend fun putJson(
        path: String,
        body: JSONObject? = null,
        readTimeoutSeconds: Long = DEFAULT_READ_TIMEOUT_SECONDS,
        callTimeoutSeconds: Long = DEFAULT_CALL_TIMEOUT_SECONDS
    ): ApiResult<JSONObject?> = withContext(Dispatchers.IO) {
        val configResult = loadConfig()
        val config = configResult.data
            ?: return@withContext ApiResult(status = configResult.status, error = configResult.error)

        runCatching {
            val requestBody = (body?.toString().orEmpty()).toRequestBody(jsonMediaType)
            val response = clashControlClient.newBuilder()
                .readTimeout(readTimeoutSeconds, TimeUnit.SECONDS)
                .callTimeout(callTimeoutSeconds, TimeUnit.SECONDS)
                .build()
                .newCall(
                requestBuilder(config, path)
                    .put(requestBody)
                    .build()
            ).execute()
            response.use {
                if (!it.isSuccessful) {
                    if (it.code == 401 || it.code == 403) invalidateConfigCache()
                    val error = httpErrorMessage(it.code, it.body.string().orEmpty())
                    return@withContext ApiResult<JSONObject?>(
                        status = configResult.status.copy(available = false, error = error),
                        error = error
                    )
                }
                val responseBody = it.body.string().orEmpty()
                val json = responseBody.takeIf { text -> text.isNotBlank() }?.let {
                    runCatching { JSONObject(it) }.getOrNull()
                }
                ApiResult<JSONObject?>(data = json, status = configResult.status)
            }
        }.getOrElse { error ->
            ApiResult(
                status = configResult.status.copy(available = false, error = error.message ?: "network"),
                error = error.message ?: "network"
            )
        }
    }

    suspend fun deleteJson(path: String): ApiResult<JSONObject?> = withContext(Dispatchers.IO) {
        val configResult = loadConfig()
        val config = configResult.data
            ?: return@withContext ApiResult(status = configResult.status, error = configResult.error)

        runCatching {
            val response = clashControlClient.newCall(
                requestBuilder(config, path)
                    .delete()
                    .build()
            ).execute()
            response.use {
                if (!it.isSuccessful) {
                    if (it.code == 401 || it.code == 403) invalidateConfigCache()
                    val error = httpErrorMessage(it.code, it.body.string().orEmpty())
                    return@withContext ApiResult<JSONObject?>(
                        status = configResult.status.copy(available = false, error = error),
                        error = error
                    )
                }
                val responseBody = it.body.string().orEmpty()
                val json = responseBody.takeIf { text -> text.isNotBlank() }?.let(::JSONObject)
                ApiResult<JSONObject?>(data = json, status = configResult.status)
            }
        }.getOrElse { error ->
            ApiResult(
                status = configResult.status.copy(available = false, error = error.message ?: "network"),
                error = error.message ?: "network"
            )
        }
    }

    suspend fun patchJson(path: String, body: JSONObject? = null): ApiResult<JSONObject?> = withContext(Dispatchers.IO) {
        val configResult = loadConfig()
        val config = configResult.data
            ?: return@withContext ApiResult(status = configResult.status, error = configResult.error)

        runCatching {
            val requestBody = (body?.toString().orEmpty()).toRequestBody(jsonMediaType)
            val response = clashControlClient.newCall(
                requestBuilder(config, path)
                    .patch(requestBody)
                    .build()
            ).execute()
            response.use {
                if (!it.isSuccessful) {
                    if (it.code == 401 || it.code == 403) invalidateConfigCache()
                    val error = httpErrorMessage(it.code, it.body.string().orEmpty())
                    return@withContext ApiResult<JSONObject?>(
                        status = configResult.status.copy(available = false, error = error),
                        error = error
                    )
                }
                val responseBody = it.body.string().orEmpty()
                val json = responseBody.takeIf { text -> text.isNotBlank() }?.let(::JSONObject)
                ApiResult<JSONObject?>(data = json, status = configResult.status)
            }
        }.getOrElse { error ->
            ApiResult(
                status = configResult.status.copy(available = false, error = error.message ?: "network"),
                error = error.message ?: "network"
            )
        }
    }

    fun encodePathSegment(segment: String): String {
        return URLEncoder.encode(segment, Charsets.UTF_8.name()).replace("+", "%20")
    }

    private suspend fun loadMihomoConfig(core: String, configPath: String): ApiConfig? {
        val externalControllerLine = RootShellExecutor.execute(
            "grep -m1 -E '^[[:space:]]*external-controller:' ${shQuote(configPath)} 2>/dev/null || true"
        ).stdout.lineSequence().firstOrNull().orEmpty().substringBefore('#').trim()
        val endpoint = parseExternalControllerEndpoint(externalControllerLine)
        val host = endpoint?.host
        val port = endpoint?.port
            ?: return null

        val secretLine = RootShellExecutor.execute(
            "grep -m1 -E '^[[:space:]]*secret:' ${shQuote(configPath)} 2>/dev/null || true"
        ).stdout.lineSequence().firstOrNull().orEmpty()
        val secret = ApiConfigLineParser.yamlScalarValue(secretLine, "secret")

        return ApiConfig(core = core, host = normalizeDisplayHost(host), port = port, secret = secret)
    }

    private suspend fun loadSingBoxConfig(core: String, configPath: String): ApiConfig? {
        val jsonText = RootShellExecutor.execute("cat ${shQuote(configPath)} 2>/dev/null || true").stdout
        if (jsonText.isBlank()) return null
        val clashApi = parseSingBoxClashApiConfig(jsonText) ?: return null
        return ApiConfig(
            core = core,
            host = normalizeDisplayHost(clashApi.endpoint.host),
            port = clashApi.endpoint.port ?: return null,
            secret = clashApi.secret
        )
    }

    private fun requestBuilder(
        config: ApiConfig,
        path: String,
        queryParameters: Map<String, String> = emptyMap()
    ): Request.Builder {
        val normalizedPath = path.trimStart('/')
        val host = formatHttpHost(config.host)
        val pathOnly = normalizedPath.substringBefore('?')
        val rawQuery = normalizedPath.substringAfter('?', missingDelimiterValue = "")
        val urlBuilder = "http://$host:${config.port}/".toHttpUrl().newBuilder()
        if (pathOnly.isNotBlank()) {
            pathOnly.split('/')
                .filter { it.isNotEmpty() }
                .forEach { segment ->
                    urlBuilder.addEncodedPathSegment(segment)
                }
        }
        rawQuery.takeIf { it.isNotBlank() }
            ?.split('&')
            .orEmpty()
            .forEach { pair ->
                if (pair.isBlank()) return@forEach
                val name = pair.substringBefore('=')
                val value = pair.substringAfter('=', missingDelimiterValue = "")
                urlBuilder.addEncodedQueryParameter(name, value)
            }
        queryParameters.forEach { (name, value) ->
            if (name.isNotBlank()) {
                urlBuilder.addQueryParameter(name, value)
            }
        }
        return Request.Builder()
            .url(urlBuilder.build())
            .also { builder ->
                if (!config.secret.isNullOrBlank()) {
                    builder.header("Authorization", "Bearer ${config.secret}")
                }
            }
    }

    private fun apiHttpClient(
        readTimeoutSeconds: Long,
        callTimeoutSeconds: Long
    ): OkHttpClient {
        if (
            readTimeoutSeconds == DEFAULT_READ_TIMEOUT_SECONDS &&
            callTimeoutSeconds == DEFAULT_CALL_TIMEOUT_SECONDS
        ) {
            return okHttpClient
        }
        return okHttpClient.newBuilder()
            .readTimeout(readTimeoutSeconds, TimeUnit.SECONDS)
            .callTimeout(callTimeoutSeconds, TimeUnit.SECONDS)
            .build()
    }

    private fun normalizeDisplayHost(host: String?): String {
        val normalized = host?.trim().orEmpty()
        return when (normalized) {
            "", "0.0.0.0", "::", "*", "[::]" -> "127.0.0.1"
            else -> normalized
        }
    }

    private fun httpErrorMessage(code: Int, body: String): String {
        val trimmed = body.trim()
        val backendMessage = runCatching {
            JSONObject(trimmed).optString("message").trim()
        }.getOrNull()?.takeIf { it.isNotBlank() }

        return backendMessage
            ?: trimmed.takeIf { it.isNotBlank() }?.take(240)
            ?: "http_$code"
    }

    private fun shQuote(raw: String): String {
        return "'" + raw.replace("'", "'\\''") + "'"
    }
}
