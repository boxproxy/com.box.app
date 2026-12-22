package com.box.app.data.backend

import android.content.Context
import com.box.app.AppApplication
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLDecoder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

object HomeSubscriptionRepository {
    private const val PREFS_NAME = "home_subscription_cache"
    private const val KEY_LOCAL_CACHE_JSON = "subscription_cache_local_json"

    data class SubscriptionItem(
        val name: String,
        val url: String,
        val expiryDate: String,
        val uploadBytes: Long,
        val downloadBytes: Long,
        val totalBytes: Long,
        val lastUpdatedAtMs: Long,
        val loading: Boolean,
        val nodes: List<SubscriptionNode> = emptyList()
    ) {
        val usedBytes: Long
            get() = uploadBytes + downloadBytes

        val remainingBytes: Long
            get() = (totalBytes - usedBytes).coerceAtLeast(0L)

        val progress: Float
            get() = if (totalBytes > 0L) {
                (usedBytes.toDouble() / totalBytes.toDouble()).toFloat().coerceIn(0f, 1f)
            } else {
                0f
            }
    }

    data class SubscriptionNode(
        val name: String,
        val type: String,
        val icon: String?,
        val delayMs: Int?,
        val alive: Boolean?,
        val udp: Boolean?,
        val testUrl: String? = null
    )

    data class SubscriptionState(
        val loading: Boolean = false,
        val refreshing: Boolean = false,
        val loaded: Boolean = true,
        val items: List<SubscriptionItem> = emptyList(),
        val usedBytes: Long = 0L,
        val totalBytes: Long = 0L,
        val remainingBytes: Long = 0L,
        val progress: Float = 0f,
        val errorMessage: String? = null,
        val useApiMode: Boolean = false
    )

    data class ApiStatus(
        val loading: Boolean = false,
        val available: Boolean = false,
        val host: String? = null,
        val port: Int? = null,
        val secret: String? = null,
        val error: String? = null
    ) {
        val endpointText: String
            get() = formatExternalControllerEndpoint(host, port)
    }

    data class RefreshResult(
        val success: Boolean,
        val changed: Boolean,
        val error: String? = null
    )

    data class LatencyResult(
        val success: Boolean,
        val delayMs: Int? = null,
        val updatedCount: Int = 0,
        val error: String? = null
    )

    private data class SubscriptionSource(
        val url: String,
        val fallbackName: String
    )

    private data class SubscriptionFlowInfo(
        val uploadBytes: Long,
        val downloadBytes: Long,
        val totalBytes: Long,
        val expireEpochSec: Long,
        val title: String? = null
    )

    private data class ApiProviderHealthCheck(
        val success: Boolean,
        val latencies: Map<String, Int>,
        val nodes: List<SubscriptionNode>,
        val error: String?
    )

    private data class ApiProviderSnapshot(
        val nodes: List<SubscriptionNode>,
        val testUrl: String?
    )

    private val refreshMutex = Mutex()
    private var localCachedState: SubscriptionState? = null
    private var cachedUrls: List<String> = emptyList()
    private var apiConfig: ClashApiClient.ApiConfig? = null

    private val _state = MutableStateFlow(SubscriptionState())
    val state: StateFlow<SubscriptionState> = _state.asStateFlow()

    private val _apiStatus = MutableStateFlow(ApiStatus())
    val apiStatus: StateFlow<ApiStatus> = _apiStatus.asStateFlow()

    private val okHttpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(5, TimeUnit.SECONDS)
            .readTimeout(5, TimeUnit.SECONDS)
            .callTimeout(6, TimeUnit.SECONDS)
            .followRedirects(false)
            .build()
    }

    init {
        localCachedState = loadCachedState()
        if (localCachedState != null) {
            _state.value = localCachedState!!
            cachedUrls = localCachedState!!.items.map { it.url }
        }
    }

    suspend fun ensureLoaded(useApiMode: Boolean) {
        if (useApiMode) {
            if (!isApiServiceRunning()) {
                _apiStatus.value = ApiStatus(
                    loading = false,
                    available = false,
                    host = null,
                    port = null,
                    secret = null,
                    error = "service-stopped"
                )
                val current = _state.value
                if (!current.useApiMode || current.loading || current.items.isNotEmpty() || current.errorMessage != "service-stopped") {
                    _state.value = apiUnavailableState(error = "service-stopped")
                }
                return
            }
            if (
                _state.value.useApiMode &&
                _state.value.loaded &&
                _state.value.items.isNotEmpty() &&
                _state.value.errorMessage == null
            ) {
                return
            }
            refresh(useApiMode = true)
            return
        }

        val currentUrls = loadLocalUrls()
        if (_state.value.loaded && !_state.value.loading && !_state.value.useApiMode && _state.value.items.isNotEmpty()) {
            if (currentUrls == _state.value.items.map { it.url }) return
        }
        val cached = localCachedState
        if (cached != null && currentUrls == cachedUrls) {
            _state.value = cached
            return
        }
        refresh(useApiMode = false)
    }

    private fun apiUnavailableState(error: String): SubscriptionState = SubscriptionState(
        loading = false,
        refreshing = false,
        loaded = true,
        items = emptyList(),
        errorMessage = error,
        useApiMode = true
    )

    suspend fun refresh(useApiMode: Boolean) {
        refreshMutex.withLock {
            if (useApiMode) {
                refreshApiLocked()
            } else {
                refreshLocalLocked()
            }
        }
    }

    suspend fun refreshData(useApiMode: Boolean) {
        refreshMutex.withLock {
            if (useApiMode) {
                refreshApiDataLocked()
            } else {
                refreshLocalDataLocked()
            }
        }
    }

    suspend fun refreshItem(url: String, useApiMode: Boolean): RefreshResult {
        refreshMutex.withLock {
            if (useApiMode) {
                return refreshApiItemLocked(url)
            }

            val current = _state.value
            val target = current.items.firstOrNull { it.url == url } ?: return RefreshResult(
                success = false,
                changed = false
            )
            _state.value = current.copy(
                items = current.items.map { item ->
                    if (item.url == url) item.copy(loading = true) else item
                },
                useApiMode = false
            )

            val updated = buildLocalItem(
                source = SubscriptionSource(url = target.url, fallbackName = target.name),
                currentName = target.name
            )
            if (!updated.hasUsableLocalData()) {
                val restored = current.copy(
                    items = current.items.map { item ->
                        if (item.url == url) target.copy(loading = false) else item
                    },
                    errorMessage = "local-request",
                    useApiMode = false
                ).withSummary()
                _state.value = restored
                persistLocalCache(restored)
                return RefreshResult(success = false, changed = false)
            }
            val next = _state.value.copy(
                items = _state.value.items.map { item ->
                    if (item.url == url) updated else item
                },
                errorMessage = null,
                useApiMode = false
            ).withSummary()
            _state.value = next
            persistLocalCache(next)
            return RefreshResult(success = true, changed = true)
        }
    }

    suspend fun testApiNodeLatency(providerUrl: String, nodeName: String): LatencyResult {
        val providerName = providerUrl.apiProviderNameOrNull()
        if (providerName == null || nodeName.isBlank()) {
            return LatencyResult(success = false, error = "invalid")
        }

        val snapshot = fetchApiProviderSnapshot(providerName)
        val targetNode = snapshot.nodes.findSubscriptionNode(nodeName)
        val testUrl = targetNode?.testUrl ?: snapshot.testUrl
        val delayResult = ProxySelectorRepository.testProxyLatency(
            proxyName = nodeName,
            testUrl = testUrl
        )
        val measuredDelay = delayResult.latencyMs?.takeIf { it > 0 }
        if (measuredDelay != null) {
            val refreshed = fetchApiProviderSnapshot(providerName)
            if (refreshed.nodes.isNotEmpty()) {
                updateApiProviderNodes(
                    providerUrl,
                    refreshed.nodes.withApiNodeLatencies(
                        mapOf(
                            nodeName to measuredDelay,
                            delayResult.resolvedProxyName.orEmpty() to measuredDelay
                        )
                    )
                )
            } else {
                updateApiNodeLatencies(providerUrl, mapOf(nodeName to measuredDelay))
            }
            return LatencyResult(
                success = true,
                delayMs = measuredDelay,
                updatedCount = 1
            )
        }
        updateApiNodeLatencies(
            providerUrl,
            buildMap {
                put(nodeName, 0)
                delayResult.resolvedProxyName
                    ?.takeIf { it.isNotBlank() }
                    ?.let { resolvedName -> put(resolvedName, 0) }
            }
        )
        return LatencyResult(
            success = false,
            delayMs = 0,
            updatedCount = 1,
            error = delayResult.error.latencyToastError()
        )
    }

    suspend fun healthCheckApiProvider(providerUrl: String): LatencyResult {
        val providerName = providerUrl.apiProviderNameOrNull()
            ?: return LatencyResult(success = false, error = "invalid")
        val result = healthCheckApiProviderLatencies(providerName)
        val latencies = result.latencies
        if (result.nodes.isNotEmpty()) {
            updateApiProviderNodes(providerUrl, result.nodes)
        } else if (latencies.isNotEmpty()) {
            updateApiNodeLatencies(providerUrl, latencies)
        }
        return LatencyResult(
            success = result.success,
            updatedCount = if (result.nodes.isNotEmpty()) result.nodes.size else latencies.size,
            error = result.error
        )
    }

    private suspend fun healthCheckApiProviderLatencies(providerName: String): ApiProviderHealthCheck {
        val encodedProviderName = ClashApiClient.encodePathSegment(providerName)
        val result = ClashApiClient.getJson(
            path = "/providers/proxies/$encodedProviderName/healthcheck",
            readTimeoutSeconds = 45L,
            callTimeoutSeconds = 60L,
            allowEmptyBody = true
        )
        _apiStatus.value = result.status.toSubscriptionApiStatus()
        val snapshot = fetchApiProviderSnapshot(providerName)
        val nodes = snapshot.nodes
        return ApiProviderHealthCheck(
            success = result.isSuccess,
            latencies = result.data.toLatencyMap().ifEmpty {
                nodes.mapNotNull { node ->
                    node.delayMs?.let { delay -> node.name to delay }
                }.toMap()
            },
            nodes = nodes,
            error = result.error
        )
    }

    private suspend fun refreshLocalLocked() {
        val urls = loadLocalUrls()

        if (urls.isEmpty()) {
            val emptyState = SubscriptionState(
                loading = false,
                refreshing = false,
                loaded = true,
                items = emptyList(),
                errorMessage = null,
                useApiMode = false
            )
            _state.value = emptyState
            persistLocalCache(emptyState)
            return
        }

        val existing = _state.value.items.associateBy { it.url }
        _state.value = SubscriptionState(
            loading = true,
            refreshing = false,
            loaded = _state.value.loaded && !_state.value.useApiMode,
            items = urls.mapIndexed { index, url ->
                existing[url]?.copy(loading = true) ?: SubscriptionItem(
                    name = "Subscription ${index + 1}",
                    url = url,
                    expiryDate = "-",
                    uploadBytes = 0L,
                    downloadBytes = 0L,
                    totalBytes = 0L,
                    lastUpdatedAtMs = 0L,
                    loading = true
                )
            },
            errorMessage = null,
            useApiMode = false
        ).withSummary()

        val items = coroutineScope {
            urls.mapIndexed { index, url ->
                async {
                    buildLocalItem(
                        source = SubscriptionSource(url = url, fallbackName = "Subscription ${index + 1}"),
                        currentName = existing[url]?.name
                    )
                }
            }.map { it.await() }
        }

        _state.value = SubscriptionState(
            loading = false,
            refreshing = false,
            loaded = true,
            items = items,
            errorMessage = null,
            useApiMode = false
        ).withSummary()
        persistLocalCache(_state.value)
    }

    private suspend fun loadLocalUrls(): List<String> {
        val settings = SubscriptionRepository.loadSubscriptionSettings().data
        return settings?.mihomoUrls.orEmpty()
            .map { it.trim() }
            .filter { it.isNotBlank() }
    }

    private suspend fun isApiServiceRunning(): Boolean {
        return HomeServiceRepository.loadServiceInfo().data?.isRunning == true
    }

    private suspend fun ensureApiServiceRunning(): Boolean {
        if (isApiServiceRunning()) return true
        apiConfig = null
        _apiStatus.value = ApiStatus(
            loading = false,
            available = false,
            host = null,
            port = null,
            secret = null,
            error = "service-stopped"
        )
        return false
    }

    private suspend fun ensureApiStatusLoaded() {
        _apiStatus.value = _apiStatus.value.copy(loading = true, error = null)
        apiConfig = loadApiConfig()
    }

    private suspend fun refreshApiLocked() {
        if (!ensureApiServiceRunning()) {
            _state.value = apiUnavailableState(error = "service-stopped")
            return
        }
        val current = _state.value
        val existingApiItems = if (current.useApiMode) current.items else emptyList()
        _state.value = SubscriptionState(
            loading = true,
            refreshing = false,
            loaded = current.loaded && current.useApiMode,
            items = existingApiItems.map { it.copy(loading = true) },
            errorMessage = null,
            useApiMode = true
        ).withSummary()
        ensureApiStatusLoaded()
        val config = apiConfig
        if (config == null) {
            _state.value = SubscriptionState(
                loading = false,
                refreshing = false,
                loaded = true,
                items = emptyList(),
                errorMessage = "api-config",
                useApiMode = true
            )
            return
        }

        val providersResult = fetchApiProviders()
        val providersJson = providersResult.data
        if (providersJson == null) {
            _state.value = SubscriptionState(
                loading = false,
                refreshing = false,
                loaded = true,
                items = emptyList(),
                errorMessage = providersResult.error ?: "api-request",
                useApiMode = true
            )
            return
        }

        val items = parseApiSubscriptionItems(
            providersJson = providersJson
        )
        _state.value = SubscriptionState(
            loading = false,
            refreshing = false,
            loaded = true,
            items = items,
            errorMessage = null,
            useApiMode = true
        ).withSummary()
    }

    private suspend fun refreshApiDataLocked() {
        val current = _state.value
        _state.value = current.copy(
            refreshing = true,
            errorMessage = null,
            useApiMode = true
        ).withSummary()
        if (!ensureApiServiceRunning()) {
            _state.value = apiUnavailableState(error = "service-stopped")
            return
        }
        ensureApiStatusLoaded()
        val config = apiConfig
        if (config == null) {
            _state.value = _state.value.copy(
                loading = false,
                refreshing = false,
                loaded = true,
                errorMessage = "api-config",
                useApiMode = true
            ).withSummary()
            return
        }

        val providersResult = fetchApiProviders()
        val providersJson = providersResult.data
        if (providersJson == null) {
            _state.value = _state.value.copy(
                loading = false,
                refreshing = false,
                loaded = true,
                errorMessage = providersResult.error ?: "api-request",
                useApiMode = true
            ).withSummary()
            return
        }

        val items = parseApiSubscriptionItems(
            providersJson = providersJson
        )
        _state.value = SubscriptionState(
            loading = false,
            refreshing = false,
            loaded = true,
            items = items,
            errorMessage = null,
            useApiMode = true
        ).withSummary()
    }

    private suspend fun refreshApiItemLocked(url: String): RefreshResult {
        val current = _state.value
        val target = current.items.firstOrNull { it.url == url }
        if (target == null) {
            refreshApiLocked()
            return RefreshResult(success = false, changed = false)
        }

        _state.value = current.copy(
            items = current.items.map { item ->
                if (item.url == url) item.copy(loading = true) else item
            },
            useApiMode = true
        )

        if (!ensureApiServiceRunning()) {
            _state.value = _state.value.copy(
                items = _state.value.items.map { item ->
                    if (item.url == url) item.copy(loading = false) else item
                },
                errorMessage = "api-config",
                useApiMode = true
            )
            return RefreshResult(success = false, changed = false)
        }

        val config = apiConfig ?: loadApiConfig()?.also { apiConfig = it }
        if (config == null) {
            _state.value = _state.value.copy(
                items = _state.value.items.map { item ->
                    if (item.url == url) item.copy(loading = false) else item
                },
                errorMessage = "api-config",
                useApiMode = true
            )
            return RefreshResult(success = false, changed = false, error = "api-config")
        }

        val providerName = url.removePrefix("api://")
        val updateResult = refreshApiProvider(providerName)
        if (!updateResult.success) {
            val providerJson = fetchApiProviderJson(providerName)
            val updatedItem = providerJson?.let {
                buildApiSubscriptionItem(
                    providerName = providerName,
                    provider = it
                )
            }
            _state.value = _state.value.copy(
                loading = false,
                refreshing = false,
                loaded = true,
                items = _state.value.items.map { item ->
                    if (item.url == url) {
                        updatedItem ?: item.copy(loading = false)
                    } else {
                        item
                    }
                },
                errorMessage = updateResult.error,
                useApiMode = true
            ).withSummary()
            return RefreshResult(success = false, changed = false, error = updateResult.error)
        }

        val providersResult = fetchApiProviders()
        val providersJson = providersResult.data
        if (providersJson == null) {
            _state.value = _state.value.copy(
                loading = false,
                refreshing = false,
                loaded = true,
                items = _state.value.items.map { item ->
                    if (item.url == url) item.copy(loading = false) else item
                },
                errorMessage = providersResult.error ?: "api-request",
                useApiMode = true
            ).withSummary()
            return RefreshResult(
                success = false,
                changed = false,
                error = providersResult.error ?: "api-request"
            )
        }

        val items = parseApiSubscriptionItems(
            providersJson = providersJson
        )
        _state.value = SubscriptionState(
            loading = false,
            refreshing = false,
            loaded = true,
            items = items,
            errorMessage = null,
            useApiMode = true
        ).withSummary()
        return RefreshResult(success = true, changed = true)
    }

    private suspend fun buildLocalItem(
        source: SubscriptionSource,
        currentName: String? = null
    ): SubscriptionItem = withContext(Dispatchers.IO) {
        val info = getSubscriptionFlowInfo(source.url)
        val resolvedName = info?.title?.trim().orEmpty()
            .ifBlank { currentName.orEmpty() }
            .ifBlank { source.fallbackName }

        if (info == null) {
            return@withContext SubscriptionItem(
                name = resolvedName,
                url = source.url,
                expiryDate = "-",
                uploadBytes = 0L,
                downloadBytes = 0L,
                totalBytes = 0L,
                lastUpdatedAtMs = System.currentTimeMillis(),
                loading = false
            )
        }

        SubscriptionItem(
            name = resolvedName,
            url = source.url,
            expiryDate = formatExpireDate(info.expireEpochSec),
            uploadBytes = info.uploadBytes,
            downloadBytes = info.downloadBytes,
            totalBytes = info.totalBytes,
            lastUpdatedAtMs = System.currentTimeMillis(),
            loading = false
        )
    }

    private fun getSubscriptionFlowInfo(url: String): SubscriptionFlowInfo? {
        return fetchSubscriptionFlowInfoInternal(url = url, redirectsLeft = 3, bestTitle = null)
    }

    private fun fetchSubscriptionFlowInfoInternal(
        url: String,
        redirectsLeft: Int,
        bestTitle: String?
    ): SubscriptionFlowInfo? {
        val requestUrl = DownloadUrlAccelerator.accelerate(url)
        return try {
            val headRequest = Request.Builder()
                .url(requestUrl)
                .head()
                .header("User-Agent", "clash")
                .header("Accept", "*/*")
                .header("Cache-Control", "no-cache")
                .build()

            okHttpClient.newCall(headRequest).execute().use { response ->
                val title = parseSubscriptionTitleFromResponse(response) ?: bestTitle
                parseSubscriptionUserInfo(response.headers("subscription-userinfo").lastOrNull().orEmpty())
                    ?.let { return it.copy(title = title) }

                val nextUrl = resolveRedirectUrl(
                    base = response.request.url,
                    location = response.header("Location").orEmpty()
                )
                if (redirectsLeft > 0 && response.code in 300..399 && nextUrl != null) {
                    return fetchSubscriptionFlowInfoInternal(nextUrl, redirectsLeft - 1, title)
                }
            }

            val getRequest = Request.Builder()
                .url(requestUrl)
                .get()
                .header("User-Agent", "clash")
                .header("Accept", "*/*")
                .header("Cache-Control", "no-cache")
                .header("Range", "bytes=0-0")
                .build()

            okHttpClient.newCall(getRequest).execute().use { response ->
                val title = parseSubscriptionTitleFromResponse(response) ?: bestTitle
                parseSubscriptionUserInfo(response.headers("subscription-userinfo").lastOrNull().orEmpty())
                    ?.let { return it.copy(title = title) }

                val nextUrl = resolveRedirectUrl(
                    base = response.request.url,
                    location = response.header("Location").orEmpty()
                )
                if (redirectsLeft > 0 && response.code in 300..399 && nextUrl != null) {
                    return fetchSubscriptionFlowInfoInternal(nextUrl, redirectsLeft - 1, title)
                }
            }

            null
        } catch (_: Exception) {
            null
        }
    }

    private fun resolveRedirectUrl(base: HttpUrl, location: String): String? {
        val trimmed = location.trim()
        if (trimmed.isBlank()) return null
        trimmed.toHttpUrlOrNull()?.let { return it.toString() }
        return base.resolve(trimmed)?.toString()
    }

    private suspend fun loadApiConfig(): ClashApiClient.ApiConfig? {
        _apiStatus.value = _apiStatus.value.copy(loading = true, error = null)
        val result = ClashApiClient.loadConfig()
        _apiStatus.value = result.status.toSubscriptionApiStatus()
        return result.data
    }

    private suspend fun fetchApiProviders(): ClashApiClient.ApiResult<JSONObject> {
        val result = ClashApiClient.getJson(
            path = "/providers/proxies",
            readTimeoutSeconds = 20L,
            callTimeoutSeconds = 30L
        )
        _apiStatus.value = result.status.toSubscriptionApiStatus()
        return result
    }

    private fun ClashApiClient.ApiStatus.toSubscriptionApiStatus(): ApiStatus {
        return ApiStatus(
            loading = loading,
            available = available,
            host = host,
            port = port,
            secret = secret,
            error = error
        )
    }

    private fun parseSubscriptionTitleFromResponse(response: Response): String? {
        val profileTitle = response.header("profile-title")?.trim().orEmpty()
        if (profileTitle.isNotBlank()) return profileTitle

        val contentDisposition = response.header("Content-Disposition")?.trim().orEmpty()
        if (contentDisposition.isBlank()) return null

        val utf8Match = """filename\*=UTF-8''([^;\s]+)""".toRegex(RegexOption.IGNORE_CASE)
            .find(contentDisposition)
        if (utf8Match != null) {
            val encoded = utf8Match.groupValues[1].trim()
            return runCatching { URLDecoder.decode(encoded, "UTF-8") }.getOrElse { encoded }
        }

        val quotedMatch = """filename=\"([^\"]+)\""".toRegex(RegexOption.IGNORE_CASE)
            .find(contentDisposition)
        if (quotedMatch != null) return quotedMatch.groupValues[1].trim().takeIf { it.isNotBlank() }

        val plainMatch = """filename=([^;\s]+)""".toRegex(RegexOption.IGNORE_CASE)
            .find(contentDisposition)
        if (plainMatch != null) return plainMatch.groupValues[1].trim().takeIf { it.isNotBlank() }

        return null
    }

    private fun parseSubscriptionUserInfo(header: String): SubscriptionFlowInfo? {
        if (header.isBlank()) return null

        var upload = 0L
        var download = 0L
        var total = 0L
        var expire = 0L
        header.split(";").map { it.trim() }.forEach { part ->
            val kv = part.split("=")
            if (kv.size != 2) return@forEach
            val key = kv[0].trim().lowercase(Locale.getDefault())
            val value = kv[1].trim().toLongOrNull() ?: 0L
            when (key) {
                "upload" -> upload = value
                "download" -> download = value
                "total" -> total = value
                "expire" -> expire = value
            }
        }

        if (total <= 0L) return null
        return SubscriptionFlowInfo(
            uploadBytes = upload,
            downloadBytes = download,
            totalBytes = total,
            expireEpochSec = expire
        )
    }

    private suspend fun refreshApiProvider(providerName: String): RefreshResult {
        val encodedProviderName = ClashApiClient.encodePathSegment(providerName)
        val result = ClashApiClient.putJson(
            path = "/providers/proxies/$encodedProviderName",
            readTimeoutSeconds = 45L,
            callTimeoutSeconds = 60L
        )
        _apiStatus.value = result.status.toSubscriptionApiStatus()
        return RefreshResult(
            success = result.isSuccess,
            changed = result.isSuccess,
            error = result.error
        )
    }

    private suspend fun fetchApiProviderJson(providerName: String): JSONObject? {
        val encodedProviderName = ClashApiClient.encodePathSegment(providerName)
        val result = ClashApiClient.getJson("/providers/proxies/$encodedProviderName")
        _apiStatus.value = result.status.toSubscriptionApiStatus()
        return result.data
    }

    private suspend fun fetchApiProvidersJson(): JSONObject? {
        val result = fetchApiProviders()
        return result.data
    }

    private suspend fun fetchApiProviderSnapshot(providerName: String): ApiProviderSnapshot {
        val providerJson = fetchApiProvidersJson()
            ?.optJSONObject("providers")
            ?.optJSONObject(providerName)
            ?: fetchApiProviderJson(providerName)
        val testUrl = providerJson?.optDelayTestUrl()
        return ApiProviderSnapshot(
            nodes = providerJson?.optJSONArray("proxies").toSubscriptionNodes(testUrl),
            testUrl = testUrl
        )
    }

    private fun parseApiSubscriptionItems(
        providersJson: JSONObject
    ): List<SubscriptionItem> {
        val providers = providersJson.optJSONObject("providers") ?: providersJson
        val items = mutableListOf<SubscriptionItem>()
        val keys = providers.keys()
        while (keys.hasNext()) {
            val providerName = keys.next()
            val provider = providers.optJSONObject(providerName) ?: continue
            val item = buildApiSubscriptionItem(
                providerName = providerName,
                provider = provider
            ) ?: continue
            items += item
        }
        return items
    }

    private fun buildApiSubscriptionItem(
        providerName: String,
        provider: JSONObject
    ): SubscriptionItem? {
        if (!isVisibleApiProvider(providerName, provider)) return null
        val info = parseApiProviderFlowInfo(provider)
        val lastUpdatedAtMs = parseApiUpdatedAt(provider.optString("updatedAt"))
        return SubscriptionItem(
            name = provider.optString("name").trim().ifBlank { providerName },
            url = "api://$providerName",
            expiryDate = formatExpireDate(info?.expireEpochSec ?: 0L),
            uploadBytes = info?.uploadBytes ?: 0L,
            downloadBytes = info?.downloadBytes ?: 0L,
            totalBytes = info?.totalBytes ?: 0L,
            lastUpdatedAtMs = lastUpdatedAtMs,
            loading = false,
            nodes = provider.optJSONArray("proxies").toSubscriptionNodes(provider.optDelayTestUrl())
        )
    }

    private fun isVisibleApiProvider(providerName: String, provider: JSONObject): Boolean {
        val resolvedName = provider.optString("name").trim().ifBlank { providerName }
        val vehicleType = provider.optString("vehicleType")
        return !resolvedName.equals("default", ignoreCase = true) &&
            !providerName.equals("default", ignoreCase = true) &&
            !vehicleType.equals("Compatible", ignoreCase = true)
    }

    private fun parseApiProviderFlowInfo(provider: JSONObject): SubscriptionFlowInfo? {
        val subscriptionInfo = provider.optJSONObject("subscriptionInfo") ?: return null
        val upload = subscriptionInfo.optFlexibleLong("Upload")
            ?: subscriptionInfo.optFlexibleLong("upload")
            ?: 0L
        val download = subscriptionInfo.optFlexibleLong("Download")
            ?: subscriptionInfo.optFlexibleLong("download")
            ?: 0L
        val total = subscriptionInfo.optFlexibleLong("Total")
            ?: subscriptionInfo.optFlexibleLong("total")
            ?: 0L
        val expire = subscriptionInfo.optFlexibleLong("Expire")
            ?: subscriptionInfo.optFlexibleLong("expire")
            ?: 0L
        return SubscriptionFlowInfo(
            uploadBytes = upload,
            downloadBytes = download,
            totalBytes = total,
            expireEpochSec = expire,
            title = provider.optString("name").trim().ifBlank { null }
        )
    }

    private fun parseApiUpdatedAt(raw: String): Long {
        if (raw.isBlank() || raw == "0001-01-01T00:00:00Z") return 0L
        return runCatching {
            val normalized = raw
                .trim()
                .replace(Regex("\\.(\\d{3})\\d+"), ".$1")
            val patterns = listOf(
                "yyyy-MM-dd'T'HH:mm:ss.SSSXXX",
                "yyyy-MM-dd'T'HH:mm:ssXXX",
                "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
                "yyyy-MM-dd'T'HH:mm:ss'Z'",
                "yyyy-MM-dd'T'HH:mm:ss.SSS",
                "yyyy-MM-dd'T'HH:mm:ss"
            )
            patterns.firstNotNullOfOrNull { pattern ->
                runCatching {
                    SimpleDateFormat(pattern, Locale.US).apply {
                        if (pattern.endsWith("'Z'")) {
                            timeZone = java.util.TimeZone.getTimeZone("UTC")
                        }
                    }.parse(normalized)?.time
                }.getOrNull()
            } ?: 0L
        }.getOrDefault(0L)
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

    private fun JSONArray?.toSubscriptionNodes(providerTestUrl: String? = null): List<SubscriptionNode> {
        val array = this ?: return emptyList()
        return buildList {
            for (index in 0 until array.length()) {
                val item = array.optJSONObject(index) ?: continue
                val name = item.optString("name").trim()
                if (name.isBlank()) continue
                add(
                    SubscriptionNode(
                        name = name,
                        type = item.optString("type").trim().ifBlank { "--" },
                        icon = item.optString("icon").trim().takeIf { it.isNotBlank() },
                        delayMs = item.latestDelay(),
                        alive = item.optNullableBoolean("alive"),
                        udp = item.optNullableBoolean("udp"),
                        testUrl = item.optDelayTestUrl() ?: providerTestUrl
                    )
                )
            }
        }
    }

    private fun JSONObject.latestDelay(): Int? {
        return localLatestDelay()?.takeIf { it > 0 }
    }

    private fun JSONObject.localLatestDelay(): Int? {
        (optJSONArray("history") ?: optJSONArray("History"))?.latestHistoryDelay()?.let { return it }
        optJSONObject("extra")?.latestExtraDelay()?.let { return it }
        optJSONObject("Extra")?.latestExtraDelay()?.let { return it }
        return optIntOrNull("delay")
            ?: optIntOrNull("Delay")
            ?: optIntOrNull("latency")
            ?: optIntOrNull("Latency")
    }

    private fun JSONObject.latestExtraDelay(): Int? {
        var latest: Int? = null
        keys().asSequence().forEach { key ->
            val delay = optJSONObject(key)?.localLatestDelay()
            if (delay != null) latest = delay
        }
        return latest
    }

    private fun JSONArray.latestHistoryDelay(): Int? {
        for (index in length() - 1 downTo 0) {
            val item = opt(index)
            val delay = when (item) {
                is JSONObject -> item.optIntOrNull("delay")
                    ?: item.optIntOrNull("Delay")
                    ?: item.optIntOrNull("latency")
                    ?: item.optIntOrNull("Latency")
                is Number -> item.toInt()
                is String -> item.toIntOrNull()
                else -> null
            }
            if (delay != null) return delay
        }
        return null
    }

    private fun JSONObject?.toLatencyMap(): Map<String, Int> {
        val json = this ?: return emptyMap()
        val nested = json.optJSONObject("delay") ?: json.optJSONObject("Delay")
        if (nested != null) {
            val nestedMap = nested.toFlatLatencyMap()
            if (nestedMap.isNotEmpty()) return nestedMap
        }
        val flatMap = json.toFlatLatencyMap()
        if (flatMap.isNotEmpty()) return flatMap

        return buildMap {
            json.keys().asSequence().forEach { name ->
                val item = json.optJSONObject(name) ?: return@forEach
                val delay = item.optIntOrNull("delay")
                    ?: item.optIntOrNull("Delay")
                    ?: item.latestDelay()
                    ?: return@forEach
                if (delay > 0) put(name, delay)
            }
        }
    }

    private fun JSONObject.toFlatLatencyMap(): Map<String, Int> {
        return buildMap {
            keys().asSequence().forEach { name ->
                val delay = optIntOrNull(name) ?: return@forEach
                if (delay > 0 && !name.equals("delay", ignoreCase = true)) {
                    put(name, delay)
                }
            }
        }
    }

    private fun List<SubscriptionNode>.findSubscriptionNode(name: String): SubscriptionNode? {
        return firstOrNull { it.name == name } ?: firstOrNull { it.name.trim() == name.trim() }
    }

    private fun String?.normalizeDelayUrlOrNull(): String? {
        val trimmed = this?.trim().orEmpty()
        if (trimmed.isBlank()) return null
        return if (
            trimmed.startsWith("http://", ignoreCase = true) ||
            trimmed.startsWith("https://", ignoreCase = true)
        ) {
            trimmed
        } else {
            "https://$trimmed"
        }
    }

    private fun JSONObject.optDelayTestUrl(): String? {
        return optString("testUrl")
            .ifBlank { optString("url") }
            .ifBlank { optString("URL") }
            .ifBlank { optString("test-url") }
            .normalizeDelayUrlOrNull()
    }

    private fun List<SubscriptionNode>.withApiNodeLatencies(
        latencies: Map<String, Int>
    ): List<SubscriptionNode> {
        if (latencies.isEmpty()) return this
        return map { node ->
            val delay = latencies[node.name]
                ?: latencies.entries.firstOrNull { (name, _) -> name.trim() == node.name.trim() }?.value
            if (delay != null && delay > 0) node.copy(delayMs = delay) else node
        }
    }

    private fun String?.latencyToastError(): String? {
        val value = this?.trim().orEmpty()
        return value.takeIf {
            it.isNotEmpty() &&
                !it.equals("empty", ignoreCase = true) &&
                !it.startsWith("http_404", ignoreCase = true)
        }
    }

    private fun JSONObject.optIntOrNull(name: String): Int? {
        return if (has(name) && !isNull(name)) optInt(name) else null
    }

    private fun JSONObject.optNullableBoolean(name: String): Boolean? {
        return if (has(name) && !isNull(name)) optBoolean(name) else null
    }

    private fun String.apiProviderNameOrNull(): String? {
        return removePrefix("api://")
            .takeIf { startsWith("api://") && it.isNotBlank() }
    }

    private fun updateApiNodeLatencies(providerUrl: String, latencies: Map<String, Int>) {
        if (latencies.isEmpty()) return
        _state.value = _state.value.copy(
            items = _state.value.items.map { item ->
                if (item.url != providerUrl) {
                    item
                } else {
                    item.copy(
                        nodes = item.nodes.map { node ->
                            latencies[node.name]?.let { node.copy(delayMs = it) } ?: node
                        }
                    )
                }
            }
        ).withSummary()
    }

    private fun updateApiProviderNodes(providerUrl: String, nodes: List<SubscriptionNode>) {
        if (nodes.isEmpty()) return
        _state.value = _state.value.copy(
            items = _state.value.items.map { item ->
                if (item.url != providerUrl) {
                    item
                } else {
                    item.copy(nodes = nodes)
                }
            }
        ).withSummary()
    }

    private fun SubscriptionState.withSummary(): SubscriptionState {
        val meteredItems = items.filter { it.totalBytes > 0L }
        val usedBytes = meteredItems.sumOf { it.usedBytes }
        val totalBytes = meteredItems.sumOf { it.totalBytes }
        val remainingBytes = (totalBytes - usedBytes).coerceAtLeast(0L)
        val progress = if (totalBytes > 0L) {
            (usedBytes.toDouble() / totalBytes.toDouble()).toFloat().coerceIn(0f, 1f)
        } else {
            0f
        }
        return copy(
            usedBytes = usedBytes,
            totalBytes = totalBytes,
            remainingBytes = remainingBytes,
            progress = progress
        )
    }

    private fun SubscriptionItem.hasUsableLocalData(): Boolean {
        return expiryDate != "-" ||
            uploadBytes > 0L ||
            downloadBytes > 0L ||
            totalBytes > 0L
    }

    private fun loadCachedState(): SubscriptionState? {
        val prefs = AppApplication.appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val rawJson = prefs.getString(KEY_LOCAL_CACHE_JSON, null).orEmpty()
        if (rawJson.isBlank()) return null

        return runCatching {
            val root = JSONObject(rawJson)
            val itemsJson = root.optJSONArray("items") ?: JSONArray()
            val items = buildList {
                for (index in 0 until itemsJson.length()) {
                    val item = itemsJson.optJSONObject(index) ?: continue
                    val url = item.optString("url").trim()
                    if (url.isBlank()) continue
                    add(
                        SubscriptionItem(
                            name = item.optString("name").ifBlank { "Subscription ${index + 1}" },
                            url = url,
                            expiryDate = item.optString("expiryDate").ifBlank { "-" },
                            uploadBytes = item.optLong("uploadBytes"),
                            downloadBytes = item.optLong("downloadBytes"),
                            totalBytes = item.optLong("totalBytes"),
                            lastUpdatedAtMs = item.optLong("lastUpdatedAtMs"),
                            loading = false
                        )
                    )
                }
            }
            SubscriptionState(
                loading = false,
                refreshing = false,
                loaded = true,
                items = items,
                usedBytes = root.optLong("usedBytes"),
                totalBytes = root.optLong("totalBytes"),
                remainingBytes = root.optLong("remainingBytes"),
                progress = root.optDouble("progress", 0.0).toFloat().coerceIn(0f, 1f),
                errorMessage = null,
                useApiMode = false
            )
        }.getOrNull()
    }

    private suspend fun refreshLocalDataLocked() {
        val urls = loadLocalUrls()
        val current = _state.value
        val cached = localCachedState ?: loadCachedState()?.also { cachedState ->
            localCachedState = cachedState
            cachedUrls = cachedState.items.map { it.url }
        }
        _state.value = current.copy(
            refreshing = true,
            errorMessage = null,
            useApiMode = false
        ).withSummary()
        if (urls.isEmpty()) {
            val emptyState = SubscriptionState(
                loading = false,
                refreshing = false,
                loaded = true,
                items = emptyList(),
                errorMessage = null,
                useApiMode = false
            )
            _state.value = emptyState
            persistLocalCache(emptyState)
            return
        }

        if (cached != null && urls == cachedUrls) {
            _state.value = cached.copy(
                loading = false,
                refreshing = false,
                loaded = true,
                useApiMode = false
            ).withSummary()
            return
        }

        val existing = if (!current.useApiMode) {
            current.items.associateBy { it.url }
        } else {
            emptyMap()
        }
        val items = urls.mapIndexed { index, url ->
            existing[url]?.copy(loading = false) ?: SubscriptionItem(
                name = "Subscription ${index + 1}",
                url = url,
                expiryDate = "-",
                uploadBytes = 0L,
                downloadBytes = 0L,
                totalBytes = 0L,
                lastUpdatedAtMs = 0L,
                loading = false
            )
        }
        _state.value = SubscriptionState(
            loading = false,
            refreshing = false,
            loaded = true,
            items = items,
            errorMessage = null,
            useApiMode = false
        ).withSummary()
    }

    private fun persistLocalCache(state: SubscriptionState) {
        if (state.useApiMode) return
        val itemsJson = JSONArray().apply {
            state.items.forEach { item ->
                put(
                    JSONObject().apply {
                        put("name", item.name)
                        put("url", item.url)
                        put("expiryDate", item.expiryDate)
                        put("uploadBytes", item.uploadBytes)
                        put("downloadBytes", item.downloadBytes)
                        put("totalBytes", item.totalBytes)
                        put("lastUpdatedAtMs", item.lastUpdatedAtMs)
                    }
                )
            }
        }
        val payload = JSONObject().apply {
            put("items", itemsJson)
            put("usedBytes", state.usedBytes)
            put("totalBytes", state.totalBytes)
            put("remainingBytes", state.remainingBytes)
            put("progress", state.progress.toDouble())
        }.toString()

        AppApplication.appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_LOCAL_CACHE_JSON, payload)
            .apply()

        localCachedState = state.copy(loading = false, refreshing = false, loaded = true)
        cachedUrls = state.items.map { it.url }
    }

    fun formatBytes(bytes: Long): String {
        val safeBytes = bytes.coerceAtLeast(0L).toDouble()
        val units = listOf("B", "KB", "MB", "GB", "TB", "PB", "EB")
        var value = safeBytes
        var index = 0
        while (value >= 1024.0 && index < units.lastIndex) {
            value /= 1024.0
            index++
        }
        val decimals = when {
            index >= 3 -> 2
            index >= 2 -> 1
            else -> 0
        }
        return "%.${decimals}f %s".format(Locale.US, value, units[index])
            .replace(".0 ", " ")
            .replace(".00 ", " ")
    }

    fun formatUpdatedAt(timestampMs: Long): String {
        if (timestampMs <= 0L) return "-"
        return runCatching {
            SimpleDateFormat("MM-dd HH:mm", Locale.getDefault()).format(Date(timestampMs))
        }.getOrDefault("-")
    }

    private fun formatExpireDate(epochSec: Long): String {
        if (epochSec <= 0L) return "-"
        return runCatching {
            SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date(epochSec * 1000L))
        }.getOrDefault("-")
    }
}
