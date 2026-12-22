package com.box.app.data.backend

import android.util.Log
import com.box.app.BuildConfig
import com.box.app.data.ProxySelectorPreferences
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.ConcurrentHashMap

object ProxySelectorRepository {
    private const val TAG = "ProxySelectorDbg"
    private const val DEFAULT_DELAY_URL = ProxySelectorPreferences.DEFAULT_LATENCY_TEST_URL
    private const val IPV6_DELAY_URL = "https://ipv6.google.com/generate_204"
    private const val PROXY_DELAY_TIMEOUT_MS = 3000
    private const val GROUP_DELAY_TIMEOUT_MS = 3000
    private const val GROUP_DELAY_PARALLELISM = 20
    private const val IPV6_DELAY_TIMEOUT_MS = 2000
    private const val DELAY_HTTP_TIMEOUT_EXTRA_SECONDS = 3L
    private const val PROXY_JSON_MAP_CACHE_TTL_MS = 5000L
    private val cacheLock = Any()
    private val proxyJsonMapCacheLock = Any()
    @Volatile
    private var currentCoreName: String? = null
    private var cachedLoadResult: LoadResult? = null
    private var cachedProxyJsonMap: Map<String, JSONObject>? = null
    private var cachedProxyJsonMapLoadedAt: Long = 0L
    private val _trafficModeChanges = MutableStateFlow<TrafficMode?>(null)
    val trafficModeChanges: StateFlow<TrafficMode?> = _trafficModeChanges.asStateFlow()

    data class LoadResult(
        val status: ClashApiClient.ApiStatus = ClashApiClient.ApiStatus(),
        val trafficMode: TrafficMode? = null,
        val groups: List<ProxyGroup> = emptyList(),
        val proxyMap: Map<String, ProxyNode> = emptyMap(),
        val error: String? = null
    )

    data class ActionResult(
        val isSuccess: Boolean,
        val error: String? = null,
        val affectedCount: Int = 0
    )

    data class LatencyResult(
        val latencyMs: Int? = null,
        val ipv6Available: Boolean? = null,
        val resolvedProxyName: String? = null,
        val groupLatencies: Map<String, Int> = emptyMap(),
        val groupLatenciesByUrl: Map<String, Map<String, Int>> = emptyMap(),
        val groupIpv6Availability: Map<String, Boolean> = emptyMap(),
        val refreshedLoad: LoadResult? = null,
        val error: String? = null
    ) {
        val isSuccess: Boolean
            get() = error.isNullOrBlank()
    }

    data class ProxyGroup(
        val name: String,
        val type: String,
        val icon: String?,
        val testUrl: String?,
        val now: String?,
        val fixed: String?,
        val all: List<String>,
        val proxies: List<ProxyNode>,
        val selectable: Boolean,
        val automatic: Boolean,
        val hidden: Boolean
    )

    data class ProxyNode(
        val apiName: String,
        val name: String,
        val type: String,
        val icon: String?,
        val providerName: String?,
        val now: String?,
        val delayMs: Int?,
        val delayByUrl: Map<String, Int>,
        val ipv6Available: Boolean?,
        val alive: Boolean?,
        val udp: Boolean?
    )

    class TrafficMode private constructor(
        val apiValue: String
    ) {
        private val normalizedApiValue = apiValue.lowercase()

        val isGlobal: Boolean
            get() = normalizedApiValue == "global"

        override fun equals(other: Any?): Boolean {
            return other is TrafficMode && normalizedApiValue == other.normalizedApiValue
        }

        override fun hashCode(): Int = normalizedApiValue.hashCode()

        companion object {
            val Direct = TrafficMode("direct")
            val Rule = TrafficMode("rule")
            val Global = TrafficMode("global")
            val entries: List<TrafficMode> = listOf(Direct, Rule, Global)

            fun fromApiValue(value: String?): TrafficMode? {
                return value?.trim()?.takeIf { it.isNotEmpty() }?.let(::TrafficMode)
            }

            fun availableFromConfig(config: JSONObject?): List<TrafficMode> {
                val modeList = listOf("mode-list", "mode_list", "modeList")
                    .firstNotNullOfOrNull { key -> config?.optJSONArray(key) }
                val configuredModes = modeList
                    ?.let { values ->
                        buildList {
                            for (index in 0 until values.length()) {
                                fromApiValue(values.optString(index))?.let(::add)
                            }
                        }
                    }
                    .orEmpty()
                val currentMode = fromApiValue(config?.optString("mode"))
                val modes = if (configuredModes.isEmpty()) entries else configuredModes
                return buildList {
                    addAll(modes)
                    if (currentMode != null && currentMode !in modes) add(currentMode)
                }.distinct()
            }
        }
    }

    data class TrafficModeConfig(
        val currentMode: TrafficMode?,
        val availableModes: List<TrafficMode>
    )

    data class ProxyProvider(
        val name: String,
        val vehicleType: String,
        val type: String,
        val icon: String?,
        val updatedAt: String?,
        val subscriptionInfo: SubscriptionInfo?,
        val proxies: List<ProxyNode>
    ) {
        val updatable: Boolean
            get() = !vehicleType.equals("Compatible", ignoreCase = true) &&
                !vehicleType.equals("Inline", ignoreCase = true)
    }

    data class SubscriptionInfo(
        val upload: Long?,
        val download: Long?,
        val total: Long?,
        val expire: Long?
    )

    fun cachedLoad(): LoadResult? = synchronized(cacheLock) { cachedLoadResult }

    fun invalidateLoadCache() {
        synchronized(cacheLock) { cachedLoadResult = null }
    }

    suspend fun load(includeSessionLatencyOverrides: Boolean = true): LoadResult = withContext(Dispatchers.IO) {
        val configResult = ClashApiClient.loadConfig()
        if (configResult.data == null) {
            currentCoreName = null
            return@withContext LoadResult(status = configResult.status, error = configResult.error)
        }
        currentCoreName = configResult.data.core

        val (proxiesResult, configsResult, providersResult) = coroutineScope {
            val proxies = async { ClashApiClient.getJson("/proxies") }
            val configs = async { ClashApiClient.getJson("/configs") }
            val providers = async { ClashApiClient.getJson("/providers/proxies") }
            Triple(proxies.await(), configs.await(), providers.await())
        }
        val proxiesJson = proxiesResult.data?.optJSONObject("proxies")
        val providersJson = providersResult.data?.optJSONObject("providers")
        val proxyJsonMap = buildProxyJsonMap(proxiesJson, providersJson)
        cacheProxyJsonMap(proxyJsonMap)
        val aliasResolver = LatencyAliasResolver(proxyJsonMap)
        val proxyMap = parseProxyMap(proxyJsonMap, aliasResolver)
        val groups = parseGroups(proxiesJson, proxyJsonMap, aliasResolver, proxyMap)

        val result = LoadResult(
            status = proxiesResult.status.copy(
                available = proxiesResult.error.isNullOrBlank(),
                error = proxiesResult.error
            ),
            trafficMode = TrafficMode.fromApiValue(configsResult.data?.optString("mode")),
            groups = groups,
            proxyMap = proxyMap,
            error = proxiesResult.error
        )
        if (result.error.isNullOrBlank() && result.groups.isNotEmpty()) {
            synchronized(cacheLock) { cachedLoadResult = result }
        }
        result.trafficMode?.let { _trafficModeChanges.value = it }
        result
    }

    suspend fun setTrafficMode(mode: TrafficMode): ActionResult {
        val result = ClashApiClient.patchJson("/configs", JSONObject().put("mode", mode.apiValue))
        if (result.isSuccess) {
            invalidateLoadCache()
            _trafficModeChanges.value = mode
        }
        return ActionResult(result.isSuccess, result.error)
    }

    suspend fun getTrafficMode(): TrafficMode? {
        return getTrafficModeConfig()?.currentMode
    }

    suspend fun getTrafficModeConfig(): TrafficModeConfig? {
        val result = ClashApiClient.getJson("/configs")
        val config = result.data ?: return null
        val currentMode = TrafficMode.fromApiValue(config.optString("mode"))
        currentMode?.let { _trafficModeChanges.value = it }
        return TrafficModeConfig(
            currentMode = currentMode,
            availableModes = TrafficMode.availableFromConfig(config)
        )
    }

    suspend fun selectProxy(group: String, proxyName: String): ActionResult {
        val path = "/proxies/${ClashApiClient.encodePathSegment(group)}"
        val result = ClashApiClient.putJson(path, JSONObject().put("name", proxyName))
        if (result.isSuccess) {
            invalidateProxyJsonMapCache()
            invalidateLoadCache()
        }
        return ActionResult(result.isSuccess, result.error)
    }

    suspend fun disconnectConnectionsForGroup(group: String): ActionResult = withContext(Dispatchers.IO) {
        val connectionsResult = ClashApiClient.getJson("/connections")
        val connections = connectionsResult.data?.optJSONArray("connections")
            ?: return@withContext ActionResult(
                isSuccess = connectionsResult.error.isNullOrBlank(),
                error = connectionsResult.error,
                affectedCount = 0
            )
        var affectedCount = 0
        var firstError: String? = null
        for (index in 0 until connections.length()) {
            val connection = connections.optJSONObject(index) ?: continue
            val id = connection.optString("id").trim()
            if (id.isBlank()) continue
            val chains = connection.optJSONArray("chains").toStringList()
            if (!chains.contains(group)) continue
            val result = ClashApiClient.deleteJson("/connections/${ClashApiClient.encodePathSegment(id)}")
            if (result.isSuccess) {
                affectedCount += 1
            } else if (firstError == null) {
                firstError = result.error
            }
        }
        ActionResult(
            isSuccess = firstError.isNullOrBlank(),
            error = firstError,
            affectedCount = affectedCount
        )
    }

    suspend fun testProxyLatency(
        proxyName: String,
        testUrl: String? = null
    ): LatencyResult {
        val proxyJsonMap = loadProxyJsonMap(forceRefresh = false)
        val delayUrl = configuredDelayUrl(testUrl)
        val result = testProxyMeasurement(
            proxyName = proxyName,
            proxyJsonMap = proxyJsonMap,
            delayUrl = delayUrl
        )
        return result
    }

    suspend fun testProxyConnectivity(
        proxyName: String,
        testUrl: String? = null,
        detectIpv6: Boolean = false
    ): LatencyResult {
        val proxyJsonMap = loadProxyJsonMap(forceRefresh = false)
        val delayUrl = configuredDelayUrl(testUrl)
        if (detectIpv6) {
            val (latencyResult, ipv6Result) = coroutineScope {
                val latencyDeferred = async {
                    testProxyMeasurement(
                        proxyName = proxyName,
                        proxyJsonMap = proxyJsonMap,
                        delayUrl = delayUrl
                    )
                }
                val ipv6Deferred = async { testProxyIpv6(proxyName, proxyJsonMap) }
                latencyDeferred.await() to ipv6Deferred.await()
            }
            return latencyResult.copy(
                ipv6Available = ipv6Result.ipv6Available,
                resolvedProxyName = latencyResult.resolvedProxyName
                    ?: ipv6Result.resolvedProxyName
            )
        }
        val latencyResult = testProxyMeasurement(
            proxyName = proxyName,
            proxyJsonMap = proxyJsonMap,
            delayUrl = delayUrl
        )
        return latencyResult
    }

    suspend fun testProxyIpv6(proxyName: String): LatencyResult {
        return testProxyIpv6(proxyName, loadProxyJsonMap(forceRefresh = true))
    }

    suspend fun testGroupLatency(
        group: String,
        testUrl: String? = null,
        detectIpv6: Boolean = false,
        onProgress: ((Map<String, Int>, String) -> Unit)? = null
    ): LatencyResult {
        val proxyJsonMap = loadProxyJsonMap(forceRefresh = true)
        val groupJson = proxyJsonMap[group] ?: return LatencyResult(error = "empty")
        val proxyNames = groupJson.optJSONArray("all").toStringList().distinct()
        if (proxyNames.isEmpty()) return LatencyResult(error = "empty")
        val groupType = groupJson.optString("type")
        val delayUrl = configuredDelayUrl(testUrl)
        val nestedGroupCount = proxyNames.count { proxyName ->
            proxyJsonMap[proxyName]?.isProxyGroup() == true
        }
        debugLog(
            "testGroupLatency group=$group type=$groupType nested=$nestedGroupCount/${proxyNames.size} " +
                "proxies=${proxyNames.debugPreview()} delayUrl=$delayUrl"
        )

        debugLog("testGroupLatency group=$group branch=per_node")

        return testGroupLatencyOneByOne(
            proxyNames = proxyNames,
            proxyJsonMap = proxyJsonMap,
            delayUrl = delayUrl,
            detectIpv6 = detectIpv6,
            onProgress = onProgress
        )
    }

    private suspend fun testGroupLatencyOneByOne(
        proxyNames: List<String>,
        proxyJsonMap: Map<String, JSONObject>,
        delayUrl: String,
        detectIpv6: Boolean,
        onProgress: ((Map<String, Int>, String) -> Unit)? = null
    ): LatencyResult {
        data class MeasurementTarget(
            val apiName: String,
            val resolvedName: String,
            val measurementUrl: String,
            val aliases: Set<String>
        )

        val groupLatencies = linkedMapOf<String, Int>()
        val groupLatenciesByUrl = linkedMapOf<String, LinkedHashMap<String, Int>>()
        val groupIpv6Availability = linkedMapOf<String, Boolean>()
        val limiter = Semaphore(GROUP_DELAY_PARALLELISM)
        val resultLock = Any()
        var firstError: String? = null
        val measurementTargets = proxyNames.map { proxyName ->
            val aliasChain = resolveProxyAliasChain(proxyName, proxyJsonMap)
            val resolvedTarget = aliasChain.lastOrNull().orEmpty().ifBlank { proxyName }
            MeasurementTarget(
                apiName = proxyName,
                resolvedName = resolvedTarget,
                measurementUrl = delayUrl,
                aliases = aliasChain.ifEmpty { listOf(proxyName) }.toCollection(linkedSetOf())
            )
        }
        debugLog(
            "testGroupLatencyOneByOne targets=" +
                measurementTargets.joinToString(
                    prefix = "[",
                    postfix = "]"
                ) { target ->
                    "${target.apiName}->${target.resolvedName}@${target.measurementUrl}<=${target.aliases.debugPreview()}"
                }
        )
        coroutineScope {
            measurementTargets.map { target ->
                async {
                    limiter.withPermit {
                        val (result, ipv6Result) = coroutineScope {
                            val latencyDeferred = async {
                                testProxyMeasurement(
                                    proxyName = target.apiName,
                                    proxyJsonMap = proxyJsonMap,
                                    delayUrl = target.measurementUrl,
                                    timeoutMs = GROUP_DELAY_TIMEOUT_MS
                                )
                            }
                            val ipv6Deferred = if (detectIpv6) async {
                                testProxyIpv6(
                                    proxyName = target.apiName,
                                    proxyJsonMap = proxyJsonMap
                                )
                            } else {
                                null
                            }
                            latencyDeferred.await() to ipv6Deferred?.await()
                        }
                        val partialLatencies = result.toLatencyAliasMap(
                            requestedNames = target.aliases,
                            includeFailureMarker = true
                        )
                        synchronized(resultLock) {
                            if (partialLatencies.isNotEmpty()) {
                                groupLatencies.putAll(partialLatencies)
                                groupLatenciesByUrl
                                    .getOrPut(target.measurementUrl) { linkedMapOf() }
                                    .putAll(partialLatencies)
                            }
                            ipv6Result?.ipv6Available?.let { available ->
                                target.aliases.forEach { aliasName ->
                                    groupIpv6Availability[aliasName] = available
                                }
                                val resolvedName = ipv6Result.resolvedProxyName
                                    ?.takeIf { it.isNotBlank() }
                                    ?: result.resolvedProxyName?.takeIf { it.isNotBlank() }
                                if (resolvedName != null) {
                                    groupIpv6Availability[resolvedName] = available
                                }
                            }
                            if (firstError == null && result.latencyMs == null && !result.error.isNullOrBlank()) {
                                firstError = result.error
                            }
                        }
                        debugLog(
                            "testGroupLatencyOneByOne measure api=${target.apiName} target=${target.resolvedName} " +
                                "url=${target.measurementUrl} " +
                                "aliases=${target.aliases.debugPreview()} latency=${result.latencyMs} " +
                                "resolved=${result.resolvedProxyName} ipv6=${ipv6Result?.ipv6Available} " +
                                "error=${result.error} partial=${partialLatencies.debugPreviewIntMap()}"
                        )
                        if (partialLatencies.isNotEmpty()) {
                            onProgress?.invoke(partialLatencies, target.measurementUrl)
                        }
                    }
                }
            }
            .awaitAll()
        }
        debugLog(
            "testGroupLatencyOneByOne done latencies=${groupLatencies.debugPreviewIntMap()} " +
                "ipv6=${groupIpv6Availability.debugPreviewBooleanMap()} firstError=$firstError"
        )
        return LatencyResult(
            groupLatencies = groupLatencies,
            groupLatenciesByUrl = groupLatenciesByUrl.mapValues { (_, latencies) ->
                latencies.toMap()
            },
            groupIpv6Availability = groupIpv6Availability,
            error = firstError.takeIf { groupLatencies.values.none { it > 0 } }
        )
    }

    suspend fun updateProvider(providerName: String): ActionResult {
        val path = "/providers/proxies/${ClashApiClient.encodePathSegment(providerName)}"
        val result = ClashApiClient.putJson(path)
        if (result.isSuccess) {
            invalidateProxyJsonMapCache()
            invalidateLoadCache()
        }
        return ActionResult(result.isSuccess, result.error)
    }

    suspend fun healthCheckProvider(providerName: String): ActionResult {
        val path = "/providers/proxies/${ClashApiClient.encodePathSegment(providerName)}/healthcheck"
        val result = ClashApiClient.getJson(path)
        return ActionResult(result.isSuccess, result.error)
    }

    private fun parseProxyMap(
        proxyJsonMap: Map<String, JSONObject>,
        aliasResolver: LatencyAliasResolver
    ): Map<String, ProxyNode> {
        return proxyJsonMap.keys.associateWith { name ->
            parseProxyNode(name, proxyJsonMap[name], proxyJsonMap, aliasResolver)
        }
    }

    private fun parseGroups(
        proxiesJson: JSONObject?,
        proxyJsonMap: Map<String, JSONObject>,
        aliasResolver: LatencyAliasResolver,
        proxyMap: Map<String, ProxyNode>
    ): List<ProxyGroup> {
        if (proxiesJson == null) return emptyList()
        val groups = proxiesJson.keys().asSequence()
            .mapNotNull { name ->
                val item = proxiesJson.optJSONObject(name) ?: return@mapNotNull null
                val type = item.optString("type").ifBlank { "--" }
                val all = item.optJSONArray("all").toStringList()
                if (all.isEmpty()) return@mapNotNull null
                val groupTestUrl = configuredDelayUrl(item.optDelayTestUrl())
                ProxyGroup(
                    name = name,
                    type = type,
                    icon = item.optString("icon").trim().takeIf { it.isNotEmpty() },
                    testUrl = groupTestUrl,
                    now = item.optString("now")
                        .ifBlank { item.optString("Now") }
                        .takeIf { it.isNotBlank() },
                    fixed = item.optString("fixed")
                        .ifBlank { item.optString("Fixed") }
                        .takeIf { it.isNotBlank() },
                    all = all,
                    proxies = all.map { proxyName ->
                        proxyMap[proxyName] ?: ProxyNode(
                            apiName = proxyName,
                            name = proxyName,
                            type = "--",
                            icon = null,
                            providerName = null,
                            now = null,
                            delayMs = null,
                            delayByUrl = emptyMap(),
                            ipv6Available = null,
                            alive = null,
                            udp = null
                        )
                    },
                    selectable = type.isSelectableProxyGroupType(),
                    automatic = type.isAutomaticProxyGroupType(),
                    hidden = item.optNullableBoolean("hidden") == true
                )
            }
            .toList()

        val globalOrder = groups.firstOrNull { it.name == "GLOBAL" }
            ?.all
            .orEmpty()
        if (globalOrder.isEmpty()) return groups
        return groups.sortedWith(
            compareBy<ProxyGroup> { group ->
                val index = globalOrder.indexOf(group.name)
                if (index >= 0) index else Int.MAX_VALUE
            }.thenBy { it.name }
        )
    }

    private fun parseProviders(providersJson: JSONObject?): List<ProxyProvider> {
        if (providersJson == null) return emptyList()
        return providersJson.keys().asSequence()
            .mapNotNull { name ->
                val provider = providersJson.optJSONObject(name) ?: return@mapNotNull null
                val vehicleType = provider.optString("vehicleType").ifBlank { "--" }
                if (name.equals("default", ignoreCase = true) ||
                    vehicleType.equals("Compatible", ignoreCase = true)
                ) {
                    return@mapNotNull null
                }
                ProxyProvider(
                    name = name,
                    vehicleType = vehicleType,
                    type = provider.optString("type").ifBlank { "--" },
                    icon = provider.optString("icon").trim().takeIf { it.isNotEmpty() },
                    updatedAt = provider.optString("updatedAt").takeIf { it.isNotBlank() },
                    subscriptionInfo = parseSubscriptionInfo(provider.optJSONObject("subscriptionInfo")),
                    proxies = provider.optJSONArray("proxies").toProxyNodes()
                )
            }
            .sortedBy { it.name }
            .toList()
    }

    private fun parseProxyNode(
        fallbackName: String,
        json: JSONObject?,
        proxyJsonMap: Map<String, JSONObject> = emptyMap(),
        aliasResolver: LatencyAliasResolver = LatencyAliasResolver(proxyJsonMap)
    ): ProxyNode {
        val apiName = fallbackName
        val nodeName = json?.optString("name")?.takeIf { it.isNotBlank() } ?: fallbackName
        val isGroup = json?.isProxyGroup() == true
        val resolvedName = resolveNowProxyNodeName(apiName, proxyJsonMap)
        val latencyJson = proxyJsonMap[resolvedName]
        val selfDelayByUrl = json?.extraDelayMap().orEmpty()
        val resolvedDelayByUrl = if (isGroup && resolvedName != apiName) {
            latencyJson?.extraDelayMap().orEmpty()
        } else {
            emptyMap()
        }
        val apiDelayMs = if (isGroup) {
            latencyJson?.latestDelay()
        } else {
            json?.latestDelay() ?: latencyJson?.latestDelay()
        }
        val delayByUrl = buildMap {
            putAll(resolvedDelayByUrl)
            putAll(selfDelayByUrl.takeUnless { isGroup }.orEmpty())
        }
        val delayMs = delayByUrl[DEFAULT_DELAY_URL] ?: apiDelayMs
        val ipv6Delay = json?.latestExtraDelay(IPV6_DELAY_URL)
            ?: latencyJson?.latestExtraDelay(IPV6_DELAY_URL)
        val node = ProxyNode(
            apiName = apiName,
            name = nodeName,
            type = json?.optString("type")?.takeIf { it.isNotBlank() } ?: "--",
            icon = json?.optString("icon")?.trim()?.takeIf { it.isNotEmpty() },
            providerName = json?.optString("provider-name")?.takeIf { it.isNotBlank() }
                ?: json?.optString("providerName")?.takeIf { it.isNotBlank() },
            now = json?.optString("now")
                ?.ifBlank { json.optString("Now") }
                ?.takeIf { it.isNotBlank() },
            delayMs = delayMs,
            delayByUrl = delayByUrl,
            ipv6Available = ipv6Delay?.let { it > 0 },
            alive = json?.optNullableBoolean("alive"),
            udp = json?.optNullableBoolean("udp")
        )
        if (isGroup) {
                debugLog(
                    "parseProxyNode group=$nodeName now=${json.optString("now").ifBlank { json.optString("Now") }} " +
                    "resolved=$resolvedName selfDelay=${json.latestDelay()} " +
                    "resolvedDelay=${latencyJson?.latestDelay()} finalDelay=$delayMs " +
                    "delayByUrl=${delayByUrl.debugPreviewIntMap()}"
            )
        }
        return node
    }

    private fun parseSubscriptionInfo(json: JSONObject?): SubscriptionInfo? {
        if (json == null) return null
        return SubscriptionInfo(
            upload = json.optLongOrNull("Upload") ?: json.optLongOrNull("upload"),
            download = json.optLongOrNull("Download") ?: json.optLongOrNull("download"),
            total = json.optLongOrNull("Total") ?: json.optLongOrNull("total"),
            expire = json.optLongOrNull("Expire") ?: json.optLongOrNull("expire")
        )
    }

    private fun JSONObject.latestDelay(): Int? {
        return localLatestDelay()?.takeIf { it >= 0 }
    }

    private fun JSONObject.localLatestDelay(): Int? {
        (optJSONArray("history") ?: optJSONArray("History"))?.latestHistoryDelay()?.let { return it }
        return optDelayValue()
    }

    private fun JSONObject.latestExtraDelay(historyName: String): Int? {
        val extra = optJSONObject("extra") ?: optJSONObject("Extra") ?: return null
        val entry = extra.optJSONObject(historyName) ?: return null
        return entry.localLatestDelay()
    }

    private fun JSONObject.extraDelayMap(): Map<String, Int> {
        val extra = optJSONObject("extra") ?: optJSONObject("Extra") ?: return emptyMap()
        return extra.keys().asSequence()
            .mapNotNull { historyName ->
                val delay = extra.optJSONObject(historyName)?.localLatestDelay() ?: return@mapNotNull null
                historyName.normalizeDelayUrlOrNull()?.let { normalized ->
                    normalized to delay
                }
            }
            .filter { (_, delay) -> delay > 0 }
            .toMap()
    }

    private fun JSONArray.latestHistoryDelay(): Int? {
        for (index in length() - 1 downTo 0) {
            val item = opt(index)
            val delay = when (item) {
                is JSONObject -> item.optDelayValue()
                is Number -> item.toInt()
                is String -> item.toIntOrNull()
                else -> null
            }
            if (delay != null) return delay
        }
        return null
    }

    private fun JSONObject.optDelayValue(): Int? {
        return optIntOrNull("delay")
            ?: optIntOrNull("Delay")
            ?: optIntOrNull("latency")
            ?: optIntOrNull("Latency")
    }

    private fun JSONObject?.toProxyJsonMap(): Map<String, JSONObject> {
        if (this == null) return emptyMap()
        return keys().asSequence()
            .mapNotNull { name -> optJSONObject(name)?.let { name to it } }
            .toMap()
    }

    private fun buildProxyJsonMap(
        proxiesJson: JSONObject?,
        providersJson: JSONObject?
    ): Map<String, JSONObject> {
        val providerProxies = providersJson.toProviderProxyJsonMap()
        val proxies = proxiesJson.toProxyJsonMap()
        return buildMap {
            putAll(proxies)
            providerProxies.forEach { (name, providerProxy) ->
                val baseProxy = proxies[name]
                if (baseProxy == null) {
                    put(name, providerProxy)
                } else {
                    put(
                        name,
                        baseProxy
                            .withProviderNameFrom(providerProxy)
                            .withDelayTestUrlFrom(providerProxy.optDelayTestUrl())
                    )
                }
            }
        }
    }

    private fun JSONObject?.toProviderProxyJsonMap(): Map<String, JSONObject> {
        if (this == null) return emptyMap()
        return buildMap {
            keys().asSequence().forEach { providerName ->
                val provider = optJSONObject(providerName) ?: return@forEach
                val vehicleType = provider.optString("vehicleType")
                if (providerName.equals("default", ignoreCase = true) ||
                    vehicleType.equals("Compatible", ignoreCase = true)
                ) {
                    return@forEach
                }
                val providerTestUrl = provider.optDelayTestUrl()
                val proxies = provider.optJSONArray("proxies") ?: return@forEach
                for (index in 0 until proxies.length()) {
                    val proxy = proxies.optJSONObject(index) ?: continue
                    val name = proxy.optString("name").takeIf { it.isNotBlank() } ?: continue
                    put(name, proxy.withProviderName(providerName).withDelayTestUrlFrom(providerTestUrl))
                }
            }
        }
    }

    private fun JSONObject.withProviderName(providerName: String): JSONObject {
        if (optString("provider-name").isBlank() && optString("providerName").isBlank()) {
            return JSONObject(toString()).put("provider-name", providerName)
        }
        return this
    }

    private fun JSONObject.withProviderNameFrom(providerProxy: JSONObject): JSONObject {
        val providerName = providerProxy.optString("provider-name")
            .ifBlank { providerProxy.optString("providerName") }
            .takeIf { it.isNotBlank() } ?: return this
        return if (optString("provider-name").isBlank() && optString("providerName").isBlank()) {
            JSONObject(toString()).put("provider-name", providerName)
        } else {
            this
        }
    }

    private fun JSONObject.withDelayTestUrlFrom(testUrl: String?): JSONObject {
        val normalized = testUrl.normalizeDelayUrlOrNull() ?: return this
        return if (optDelayTestUrl() == null) {
            JSONObject(toString()).put("testUrl", normalized)
        } else {
            this
        }
    }

    private fun resolveNowProxyNodeName(
        name: String,
        proxyJsonMap: Map<String, JSONObject>
    ): String {
        if (name.isBlank()) return name
        val seen = mutableSetOf<String>()
        var currentName = name
        while (seen.add(currentName)) {
            val current = proxyJsonMap[currentName] ?: return currentName
            val now = current.optString("now")
                .ifBlank { current.optString("Now") }
                .takeIf { it.isNotBlank() }
                ?: return currentName
            if (now == currentName) return currentName
            currentName = now
        }
        return currentName
    }

    private fun resolveProxyAliasChain(
        name: String,
        proxyJsonMap: Map<String, JSONObject>
    ): List<String> {
        if (name.isBlank()) return emptyList()
        val chain = mutableListOf<String>()
        val seen = mutableSetOf<String>()
        var currentName = name
        while (seen.add(currentName)) {
            chain += currentName
            val current = proxyJsonMap[currentName] ?: break
            val now = current.optString("now")
                .ifBlank { current.optString("Now") }
                .takeIf { it.isNotBlank() }
                ?: break
            if (now == currentName) break
            currentName = now
        }
        return chain
    }

    private suspend fun loadProxyJsonMap(forceRefresh: Boolean = false): Map<String, JSONObject> {
        val now = System.currentTimeMillis()
        if (!forceRefresh) {
            val cached = synchronized(proxyJsonMapCacheLock) {
                cachedProxyJsonMap?.takeIf {
                    now - cachedProxyJsonMapLoadedAt <= PROXY_JSON_MAP_CACHE_TTL_MS
                }
            }
            if (cached != null) return cached
        }
        val loaded = loadProxyJsonMapUncached()
        if (loaded.isNotEmpty()) {
            cacheProxyJsonMap(loaded, loadedAt = now)
        }
        return loaded
    }

    private fun cacheProxyJsonMap(
        proxyJsonMap: Map<String, JSONObject>,
        loadedAt: Long = System.currentTimeMillis()
    ) {
        if (proxyJsonMap.isEmpty()) return
        synchronized(proxyJsonMapCacheLock) {
            cachedProxyJsonMap = proxyJsonMap
            cachedProxyJsonMapLoadedAt = loadedAt
        }
    }

    private suspend fun loadProxyJsonMapUncached(): Map<String, JSONObject> = coroutineScope {
        val proxies = async { ClashApiClient.getJson("/proxies").data?.optJSONObject("proxies") }
        val providers = async {
            ClashApiClient.getJson("/providers/proxies").data?.optJSONObject("providers")
        }
        buildProxyJsonMap(proxies.await(), providers.await())
    }

    private suspend fun testProxyLatencyOnly(
        proxyName: String,
        proxyJsonMap: Map<String, JSONObject>,
        delayUrl: String,
        timeoutMs: Int = PROXY_DELAY_TIMEOUT_MS
    ): LatencyResult {
        val targetName = resolveDelayRequestName(proxyName, proxyJsonMap)
        val providerName = providerDelayScopeName(targetName, proxyJsonMap)
        val result = requestProxyDelay(targetName, providerName, delayUrl, timeoutMs)
        val latencyMs = result.data?.optIntOrNull("delay")?.takeIf { it >= 0 }
        debugLog(
            "testProxyLatencyOnly proxy=$proxyName target=$targetName provider=$providerName url=$delayUrl " +
                "timeout=$timeoutMs delay=$latencyMs error=${result.error}"
        )
        return LatencyResult(
            latencyMs = latencyMs,
            resolvedProxyName = targetName,
            error = result.error
        )
    }

    private suspend fun testProxyMeasurement(
        proxyName: String,
        proxyJsonMap: Map<String, JSONObject>,
        delayUrl: String,
        timeoutMs: Int = PROXY_DELAY_TIMEOUT_MS
    ): LatencyResult = testProxyLatencyOnly(
        proxyName = proxyName,
        proxyJsonMap = proxyJsonMap,
        delayUrl = delayUrl,
        timeoutMs = timeoutMs
    )

    private suspend fun testProxyIpv6(
        proxyName: String,
        proxyJsonMap: Map<String, JSONObject>
    ): LatencyResult {
        val targetName = resolveDelayRequestName(proxyName, proxyJsonMap)
        val providerName = providerDelayScopeName(targetName, proxyJsonMap)
        val result = requestProxyDelay(targetName, providerName, IPV6_DELAY_URL, IPV6_DELAY_TIMEOUT_MS)
        val latencyMs = result.data?.optIntOrNull("delay")
        debugLog(
            "testProxyIpv6 proxy=$proxyName target=$targetName provider=$providerName " +
                "delay=$latencyMs error=${result.error}"
        )
        return LatencyResult(
            ipv6Available = latencyMs?.let { it > 0 } ?: false,
            resolvedProxyName = targetName,
            error = result.error
        )
    }

    private fun resolveDelayRequestName(
        proxyName: String,
        proxyJsonMap: Map<String, JSONObject>
    ): String {
        val normalized = proxyName.trim()
        if (normalized.isBlank()) return proxyName
        val proxyJson = proxyJsonMap[normalized] ?: return normalized
        return if (proxyJson.isProxyGroup()) {
            resolveNowProxyNodeName(normalized, proxyJsonMap).trim().ifEmpty { normalized }
        } else {
            normalized
        }
    }

    private fun LatencyResult.toLatencyAliasMap(
        requestedNames: Collection<String>,
        includeFailureMarker: Boolean = false
    ): Map<String, Int> {
        val latency = latencyMs?.takeIf { it > 0 } ?: if (includeFailureMarker) 0 else return emptyMap()
        return buildMap {
            requestedNames.forEach { requestedName ->
                put(requestedName, latency)
            }
            val resolvedName = resolvedProxyName?.takeIf { it.isNotBlank() }
            if (resolvedName != null) {
                put(resolvedName, latency)
            }
        }
    }

    private suspend fun requestProxyDelay(
        proxyName: String,
        providerName: String?,
        url: String,
        timeoutMs: Int
    ): ClashApiClient.ApiResult<JSONObject> {
        val encodedProxyName = ClashApiClient.encodePathSegment(proxyName)
        val path = providerName?.takeIf { it.isNotBlank() }?.let { provider ->
            "/providers/proxies/${ClashApiClient.encodePathSegment(provider)}/$encodedProxyName/healthcheck"
        } ?: "/proxies/$encodedProxyName/delay"
        val coreTimeoutSeconds = ((timeoutMs + 999) / 1000).toLong()
        val httpTimeoutSeconds = coreTimeoutSeconds + DELAY_HTTP_TIMEOUT_EXTRA_SECONDS
        val result = ClashApiClient.getJson(
            path = path,
            readTimeoutSeconds = httpTimeoutSeconds,
            callTimeoutSeconds = httpTimeoutSeconds + 2L,
            queryParameters = mapOf(
                "timeout" to timeoutMs.toString(),
                "url" to url
            )
        )
        if (result.isSuccess) {
            invalidateLoadCache()
        }
        return result
    }

    private fun providerDelayScopeName(
        proxyName: String,
        proxyJsonMap: Map<String, JSONObject>
    ): String? {
        if (isSingBoxCore()) return null
        return proxyJsonMap[proxyName].providerNameOrNull()
    }

    private fun JSONObject?.providerNameOrNull(): String? {
        val json = this ?: return null
        return json.optString("provider-name")
            .ifBlank { json.optString("providerName") }
            .takeIf { it.isNotBlank() }
    }

    private fun invalidateProxyJsonMapCache() {
        synchronized(proxyJsonMapCacheLock) {
            cachedProxyJsonMap = null
            cachedProxyJsonMapLoadedAt = 0L
        }
    }

    private fun JSONArray?.toStringList(): List<String> {
        if (this == null) return emptyList()
        return buildList {
            for (index in 0 until length()) {
                val value = optString(index).takeIf { it.isNotBlank() }
                if (value != null) add(value)
            }
        }
    }

    private fun JSONObject?.toLatencyMap(): Map<String, Int> {
        val json = this ?: return emptyMap()
        val nestedSource = json.optJSONObject("delay") ?: json.optJSONObject("Delay")
        if (nestedSource != null) {
            val nestedLatencies = nestedSource.toFlatLatencyMap()
            if (nestedLatencies.isNotEmpty()) return nestedLatencies
        }

        val directLatencies = json.toFlatLatencyMap()
        if (directLatencies.isNotEmpty()) return directLatencies

        return json.keys().asSequence()
            .mapNotNull { name ->
                val item = json.optJSONObject(name) ?: return@mapNotNull null
                val value = item.optIntOrNull("delay")
                    ?: item.optIntOrNull("Delay")
                    ?: item.latestDelay()
                    ?: return@mapNotNull null
                name to value
            }
            .filter { (_, delay) -> delay > 0 }
            .toMap()
    }

    private fun JSONObject.toFlatLatencyMap(): Map<String, Int> {
        return keys().asSequence()
            .mapNotNull { name ->
                val value = optIntOrNull(name) ?: return@mapNotNull null
                name to value
            }
            .filter { (name, delay) ->
                delay > 0 && !name.equals("delay", ignoreCase = true)
            }
            .toMap()
    }

    private class LatencyAliasResolver(
        private val proxyJsonMap: Map<String, JSONObject>
    ) {
        private val parentsByChild: Map<String, Set<String>> = buildMap<String, LinkedHashSet<String>> {
            proxyJsonMap.forEach { (groupName, json) ->
                if (!json.isProxyGroup()) return@forEach
                json.optJSONArray("all").toStringList().forEach { childName ->
                    getOrPut(childName) { linkedSetOf() }.add(groupName)
                }
            }
        }
        private val cache = ConcurrentHashMap<String, Set<String>>()

        fun aliasNames(name: String): Set<String> {
            if (name.isBlank()) return emptySet()
            if (proxyJsonMap.isEmpty()) return setOf(name)
            return cache.getOrPut(name) { buildAliasNames(name) }
        }

        private fun selectedAliasChain(name: String): List<String> {
            return resolveProxyAliasChain(name, proxyJsonMap).drop(1)
        }

        private fun buildAliasNames(name: String): Set<String> {
            val queue = ArrayDeque<String>()
            val visited = linkedSetOf<String>()
            queue.add(name)
            selectedAliasChain(name).forEach(queue::add)
            while (queue.isNotEmpty()) {
                val current = queue.removeFirst()
                if (!visited.add(current)) continue
                selectedAliasChain(current).forEach { aliasName ->
                    if (aliasName !in visited) {
                        queue.add(aliasName)
                    }
                }
                parentsByChild[current].orEmpty().forEach { parentName ->
                    val parentAliasChain = selectedAliasChain(parentName)
                    if (current in parentAliasChain) {
                        queue.add(parentName)
                        parentAliasChain.forEach { aliasName ->
                            if (aliasName !in visited) {
                                queue.add(aliasName)
                            }
                        }
                    }
                }
            }
            return visited
        }
    }

    private fun JSONArray?.toProxyNodes(): List<ProxyNode> {
        if (this == null) return emptyList()
        return buildList {
            for (index in 0 until length()) {
                val item = optJSONObject(index) ?: continue
                add(parseProxyNode(item.optString("name").ifBlank { "--" }, item))
            }
        }
    }

    private fun JSONObject.optIntOrNull(name: String): Int? {
        return if (has(name) && !isNull(name)) optInt(name) else null
    }

    private fun JSONObject.optLongOrNull(name: String): Long? {
        return if (has(name) && !isNull(name)) optLong(name) else null
    }

    private fun JSONObject.optNullableBoolean(name: String): Boolean? {
        return if (has(name) && !isNull(name)) optBoolean(name) else null
    }

    private fun JSONObject.optDelayTestUrl(): String? {
        return optString("testUrl")
            .ifBlank { optString("url") }
            .ifBlank { optString("URL") }
            .ifBlank { optString("test-url") }
            .normalizeDelayUrlOrNull()
    }

    private fun JSONObject.isProxyGroup(): Boolean {
        return optJSONArray("all") != null
    }

    private fun debugLog(message: String) {
        if (BuildConfig.DEBUG) {
            Log.d(TAG, message)
        }
    }

    private fun Collection<String>.debugPreview(limit: Int = 12): String {
        val values = take(limit).joinToString(prefix = "[", postfix = "]")
        val suffix = if (size > limit) "...(${size - limit} more)" else ""
        return values + suffix
    }

    private fun Map<String, Int>.debugPreviewIntMap(limit: Int = 12): String {
        val values = entries.take(limit).joinToString(prefix = "[", postfix = "]") { (key, value) ->
            "$key=$value"
        }
        val suffix = if (size > limit) "...(${size - limit} more)" else ""
        return values + suffix
    }

    private fun Map<String, Boolean>.debugPreviewBooleanMap(limit: Int = 12): String {
        val values = entries.take(limit).joinToString(prefix = "[", postfix = "]") { (key, value) ->
            "$key=$value"
        }
        val suffix = if (size > limit) "...(${size - limit} more)" else ""
        return values + suffix
    }

    private fun configuredDelayUrl(preferredUrl: String? = null): String {
        return preferredUrl.normalizeDelayUrlOrNull() ?: DEFAULT_DELAY_URL
    }

    fun isSingBoxCore(): Boolean {
        return currentCoreName.equals("sing-box", ignoreCase = true)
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

    private fun String.isSelectableProxyGroupType(): Boolean {
        return when (normalizedProxyGroupType()) {
            "selector", "urltest", "fallback", "smart" -> true
            else -> false
        }
    }

    private fun String.isAutomaticProxyGroupType(): Boolean {
        return when (normalizedProxyGroupType()) {
            "urltest", "fallback", "loadbalance", "smart" -> true
            else -> false
        }
    }

    private fun String.normalizedProxyGroupType(): String =
        filter { it.isLetterOrDigit() }.lowercase()
}
