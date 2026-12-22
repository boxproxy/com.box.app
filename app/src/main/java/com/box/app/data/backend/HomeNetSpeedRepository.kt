package com.box.app.data.backend

import android.net.TrafficStats
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File

object HomeNetSpeedRepository {
    private const val SAMPLE_INTERVAL_MS = 1_000L
    private const val HISTORY_MAX_POINTS = 180

    data class HistoryPoint(
        val x: Long,
        val y: Long
    )

    data class NetSpeedState(
        val loading: Boolean = true,
        val useClashApi: Boolean = false,
        val uploadBytesPerSec: Long = 0L,
        val downloadBytesPerSec: Long = 0L,
        val uploadText: String = "--",
        val downloadText: String = "--",
        val totalUploadBytes: Long? = null,
        val totalDownloadBytes: Long? = null,
        val totalUploadText: String = "-",
        val totalDownloadText: String = "-",
        val apiConnections: List<ApiConnection> = emptyList(),
        val uploadHistory: List<HistoryPoint> = emptyList(),
        val downloadHistory: List<HistoryPoint> = emptyList(),
        val refreshing: Boolean = false
    )

    data class ApiConnection(
        val id: String,
        val title: String,
        val trafficType: String,
        val inboundLabel: String,
        val ruleLabel: String,
        val uploadBytesPerSec: Long,
        val downloadBytesPerSec: Long,
        val uploadText: String,
        val downloadText: String,
        val totalUploadBytes: Long,
        val totalDownloadBytes: Long,
        val totalUploadText: String,
        val totalDownloadText: String,
        val sourceText: String,
        val destinationText: String,
        val chains: List<String>,
        val chainsText: String,
        val startedText: String,
        val host: String,
        val sniffHost: String = "",
        val destinationHost: String = "",
        val destinationIp: String = "",
        val remoteDestination: String = "",
        val destinationPort: String = "",
        val destinationType: String = "",
        val sourceIp: String = "",
        val sourcePort: String = "",
        val inboundName: String = "",
        val inboundUser: String = "",
        val inboundPort: String = "",
        val network: String = "",
        val connectionType: String = "",
        val rule: String = "",
        val rulePayload: String = "",
        val processName: String = "",
        val processPath: String = "",
        val uid: String = "",
        val startTimeText: String = ""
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
        val secretText: String
            get() = secret?.takeIf { it.isNotBlank() } ?: "--"
        val hasSecret: Boolean
            get() = !secret.isNullOrBlank()
    }

    data class ActionResult(
        val isSuccess: Boolean,
        val error: String? = null
    )

    data class DeviceTrafficSnapshot(
        val rxBytes: Long,
        val txBytes: Long,
        val timeMs: Long
    )

    private data class ApiTrafficStats(
        val downBytesPerSec: Long,
        val upBytesPerSec: Long,
        val totalDownloadBytes: Long?,
        val totalUploadBytes: Long?,
        val connections: List<ApiConnection>
    )

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val _state = MutableStateFlow(NetSpeedState())
    val state: StateFlow<NetSpeedState> = _state.asStateFlow()
    private val _apiStatus = MutableStateFlow(ApiStatus())
    val apiStatus: StateFlow<ApiStatus> = _apiStatus.asStateFlow()

    @Volatile
    private var started = false

    @Volatile
    private var useClashApi = false

    private var localLastSample: DeviceTrafficSnapshot? = null
    private var apiConfig: ClashApiClient.ApiConfig? = null
    private var apiLastDown = 0L
    private var apiLastUp = 0L
    private var apiLastTimeMs = 0L
    private var historyIndex = 0L
    private val previousConnectionsMap = mutableMapOf<String, Pair<Long, Long>>()

    fun start(initialUseClashApi: Boolean) {
        useClashApi = initialUseClashApi
        if (started) return
        started = true
        scope.launch {
            while (isActive) {
                refreshOnce()
                delay(SAMPLE_INTERVAL_MS)
            }
        }
    }

    fun setUseClashApi(enabled: Boolean) {
        if (useClashApi == enabled) return
        useClashApi = enabled
        localLastSample = null
        apiLastDown = 0L
        apiLastUp = 0L
        apiLastTimeMs = 0L
        historyIndex = 0L
        previousConnectionsMap.clear()
        val currentApiStatus = _apiStatus.value
        _apiStatus.value = if (enabled) {
            currentApiStatus.copy(
                loading = true,
                available = currentApiStatus.available || apiConfig != null,
                host = currentApiStatus.host ?: apiConfig?.host,
                port = currentApiStatus.port ?: apiConfig?.port,
                secret = currentApiStatus.secret ?: apiConfig?.secret,
                error = null
            )
        } else {
            currentApiStatus.copy(loading = false)
        }
        _state.value = NetSpeedState(
            loading = true,
            useClashApi = enabled
        )
        if (enabled) {
            scope.launch {
                refreshOnce()
            }
        }
    }

    suspend fun closeConnection(connectionId: String): ActionResult = withContext(Dispatchers.IO) {
        val id = connectionId.trim()
        if (id.isBlank()) {
            return@withContext ActionResult(isSuccess = false, error = "connection_id")
        }
        val result = ClashApiClient.deleteJson("/connections/${ClashApiClient.encodePathSegment(id)}")
        if (result.isSuccess) {
            _state.value = _state.value.copy(
                apiConnections = _state.value.apiConnections.filterNot { it.id == id }
            )
        }
        ActionResult(isSuccess = result.isSuccess, error = result.error)
    }

    suspend fun closeConnections(connectionIds: Collection<String>): ActionResult = withContext(Dispatchers.IO) {
        val ids = connectionIds
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .distinct()
        if (ids.isEmpty()) {
            return@withContext ActionResult(isSuccess = false, error = "connection_id")
        }

        val currentIds = _state.value.apiConnections
            .map { it.id }
            .filter { it.isNotBlank() }
        val currentIdSet = currentIds.toSet()
        val requestedIdSet = ids.toSet()
        val closesAllCurrentConnections = currentIds.isNotEmpty() &&
            requestedIdSet.size == currentIdSet.size &&
            requestedIdSet.containsAll(currentIdSet)

        if (closesAllCurrentConnections) {
            val result = ClashApiClient.deleteJson("/connections")
            if (result.isSuccess) {
                previousConnectionsMap.clear()
                _state.value = _state.value.copy(apiConnections = emptyList())
            }
            return@withContext ActionResult(isSuccess = result.isSuccess, error = result.error)
        }

        val results = ids.map { id ->
            async {
                id to ClashApiClient.deleteJson("/connections/${ClashApiClient.encodePathSegment(id)}")
            }
        }.awaitAll()
        val successfulIds = results
            .filter { (_, result) -> result.isSuccess }
            .map { (id, _) -> id }
            .toSet()
        if (successfulIds.isNotEmpty()) {
            successfulIds.forEach(previousConnectionsMap::remove)
            _state.value = _state.value.copy(
                apiConnections = _state.value.apiConnections.filterNot { it.id in successfulIds }
            )
        }
        val firstError = results.firstOrNull { (_, result) -> !result.isSuccess }?.second?.error
        ActionResult(isSuccess = firstError == null, error = firstError)
    }

    suspend fun refresh() {
        _state.value = _state.value.copy(loading = true)
        refreshOnce()
    }

    suspend fun refreshData() {
        _state.value = _state.value.copy(refreshing = true)
        try {
            refreshOnce(markLoading = false, checkServiceState = true)
        } finally {
            _state.value = _state.value.copy(refreshing = false)
        }
    }

    private suspend fun refreshOnce(
        markLoading: Boolean = false,
        checkServiceState: Boolean = true
    ) {
        if (markLoading) {
            _state.value = _state.value.copy(loading = true)
        }
        if (useClashApi) {
            val apiState = readApiState(checkServiceState = checkServiceState)
            if (apiState != null) {
                _state.value = apiState
                return
            }
            _state.value = buildApiUnavailableState()
            return
        }
        _state.value = readLocalState()
    }

    private fun buildApiUnavailableState(): NetSpeedState {
        val current = _state.value
        return current.copy(
            loading = false,
            refreshing = false,
            useClashApi = true,
            uploadBytesPerSec = 0L,
            downloadBytesPerSec = 0L,
            uploadText = "-",
            downloadText = "-",
            totalUploadBytes = null,
            totalDownloadBytes = null,
            totalUploadText = "-",
            totalDownloadText = "-",
            apiConnections = emptyList(),
            uploadHistory = emptyList(),
            downloadHistory = emptyList()
        )
    }

    private suspend fun readLocalState(): NetSpeedState {
        val now = readDeviceTrafficSnapshot()
        val current = _state.value
        if (now == null) {
            return current.copy(
                loading = false,
                refreshing = false,
                useClashApi = false,
                uploadText = "--",
                downloadText = "--"
            )
        }

        val previous = localLastSample
        localLastSample = now
        if (previous == null) {
            return current.copy(
            loading = false,
            refreshing = false,
            useClashApi = false,
            uploadBytesPerSec = 0L,
            downloadBytesPerSec = 0L,
            uploadText = formatSpeed(0.0),
                downloadText = formatSpeed(0.0)
            )
        }

        val dt = (now.timeMs - previous.timeMs).coerceAtLeast(1L)
        val downBps = ((now.rxBytes - previous.rxBytes).coerceAtLeast(0L) * 1000.0 / dt).toLong()
        val upBps = ((now.txBytes - previous.txBytes).coerceAtLeast(0L) * 1000.0 / dt).toLong()

        val pointX = nextHistoryX()
        return current.copy(
            loading = false,
            refreshing = false,
            useClashApi = false,
            uploadBytesPerSec = upBps,
            downloadBytesPerSec = downBps,
            uploadText = formatSpeed(upBps.toDouble()),
            downloadText = formatSpeed(downBps.toDouble()),
            totalUploadBytes = null,
            totalDownloadBytes = null,
            totalUploadText = "-",
            totalDownloadText = "-",
            apiConnections = emptyList(),
            uploadHistory = appendHistoryPoint(current.uploadHistory, pointX, upBps),
            downloadHistory = appendHistoryPoint(current.downloadHistory, pointX, downBps)
        )
    }

    private suspend fun readApiState(checkServiceState: Boolean = true): NetSpeedState? {
        if (checkServiceState) {
            val serviceInfo = HomeServiceRepository.loadServiceInfo().data
            if (serviceInfo?.isRunning != true) {
                val current = _apiStatus.value
                _apiStatus.value = current.copy(
                    loading = false,
                    available = false,
                    error = "service-stopped"
                )
                return null
            }
        }
        val traffic = getProxyTrafficFromApi() ?: return null
        val current = _state.value
        val pointX = nextHistoryX()
        return current.copy(
            loading = false,
            refreshing = false,
            useClashApi = true,
            uploadBytesPerSec = traffic.upBytesPerSec,
            downloadBytesPerSec = traffic.downBytesPerSec,
            uploadText = formatSpeed(traffic.upBytesPerSec.toDouble()),
            downloadText = formatSpeed(traffic.downBytesPerSec.toDouble()),
            totalUploadBytes = traffic.totalUploadBytes,
            totalDownloadBytes = traffic.totalDownloadBytes,
            totalUploadText = traffic.totalUploadBytes?.let(::formatBytes) ?: "-",
            totalDownloadText = traffic.totalDownloadBytes?.let(::formatBytes) ?: "-",
            apiConnections = traffic.connections,
            uploadHistory = appendHistoryPoint(current.uploadHistory, pointX, traffic.upBytesPerSec),
            downloadHistory = appendHistoryPoint(current.downloadHistory, pointX, traffic.downBytesPerSec)
        )
    }

    private fun nextHistoryX(): Long {
        historyIndex += 1L
        return historyIndex
    }

    private fun appendHistoryPoint(
        history: List<HistoryPoint>,
        x: Long,
        value: Long
    ): List<HistoryPoint> {
        return (history + HistoryPoint(x = x, y = value))
            .takeLast(HISTORY_MAX_POINTS)
    }

    private suspend fun getProxyTrafficFromApi(): ApiTrafficStats? {
        val config = apiConfig ?: loadApiConfig()?.also { apiConfig = it } ?: return null
        return try {
            val connectionsResult = ClashApiClient.getJson("/connections")
            _apiStatus.value = connectionsResult.status.toNetSpeedApiStatus()
            val connectionsJson = connectionsResult.data ?: return null
            val connections = connectionsJson.optJSONArray("connections")
            var totalDownload = connectionsJson.optFlexibleLong("downloadTotal")
                ?: connectionsJson.optFlexibleLong("totalDownload")
                ?: connectionsJson.optFlexibleLong("download_total")
            var totalUpload = connectionsJson.optFlexibleLong("uploadTotal")
                ?: connectionsJson.optFlexibleLong("totalUpload")
                ?: connectionsJson.optFlexibleLong("upload_total")
            val currentConnectionsMap = mutableMapOf<String, Pair<Long, Long>>()
            val connectionItems = mutableListOf<ApiConnection>()
            val currentTime = System.currentTimeMillis()
            val connectionDeltaTime = if (apiLastTimeMs > 0L) {
                (currentTime - apiLastTimeMs) / 1000.0
            } else {
                0.0
            }

            if (connections != null) {
                var summedDownload = 0L
                var summedUpload = 0L
                for (index in 0 until connections.length()) {
                    val connection = connections.optJSONObject(index) ?: continue
                    val download = connection.optLong("download", 0L)
                    val upload = connection.optLong("upload", 0L)
                    summedDownload += download
                    summedUpload += upload

                    val id = connection.optString("id").trim()
                    if (id.isNotBlank()) {
                        currentConnectionsMap[id] = download to upload
                    }

                    val metadata = connection.optJSONObject("metadata")
                    val sniffHost = metadata?.optString("sniffHost").orEmpty().trim()
                    val host = metadata?.optString("host").orEmpty().trim()
                    val destinationIp = metadata?.optString("destinationIP").orEmpty().trim()
                    val remoteDestination = metadata?.optString("remoteDestination").orEmpty().trim()
                    val sourceIp = metadata?.optString("sourceIP").orEmpty().trim()
                    val sourcePort = metadata?.optString("sourcePort").orEmpty().trim()
                    val destinationPort = metadata?.optString("destinationPort").orEmpty().trim()
                    val inboundName = metadata?.optString("inboundName").orEmpty().trim()
                    val inboundUser = metadata?.optString("inboundUser").orEmpty().trim()
                    val inboundPort = metadata?.optString("inboundPort").orEmpty().trim()
                    val type = metadata?.optString("type").orEmpty().trim()
                    val network = metadata?.optString("network").orEmpty().trim()
                    val processName = metadata?.optString("process").orEmpty().trim()
                    val processPath = metadata?.optString("processPath").orEmpty().trim()
                    val uid = metadata?.optString("uid").orEmpty().trim()
                    val rule = connection.optString("rule").trim()
                    val rulePayload = connection.optString("rulePayload").trim()
                    val chosenHost = sniffHost.ifBlank { host }
                    val destinationType = when {
                        sniffHost.isNotBlank() -> "sniffHost"
                        host.isNotBlank() -> "host"
                        remoteDestination.isNotBlank() -> "remote"
                        destinationIp.isNotBlank() -> "ip"
                        else -> "-"
                    }
                    val title = chosenHost
                        .ifBlank { destinationIp }
                        .ifBlank { remoteDestination }
                        .ifBlank { id.take(8) }

                    val previousTraffic = previousConnectionsMap[id]
                    val downSpeed = if (previousTraffic != null && connectionDeltaTime > 0.0) {
                        ((download - previousTraffic.first).coerceAtLeast(0L) / connectionDeltaTime).toLong()
                    } else {
                        0L
                    }
                    val upSpeed = if (previousTraffic != null && connectionDeltaTime > 0.0) {
                        ((upload - previousTraffic.second).coerceAtLeast(0L) / connectionDeltaTime).toLong()
                    } else {
                        0L
                    }

                    val chains = connection.optJSONArray("chains")
                        ?.let { jsonArray ->
                            buildList {
                                for (chainIndex in jsonArray.length() - 1 downTo 0) {
                                    val value = jsonArray.optString(chainIndex).trim()
                                    if (value.isNotBlank()) add(value)
                                }
                            }
                        }
                        .orEmpty()
                    val chainsText = chains.joinToString(" -> ")

                    connectionItems += ApiConnection(
                        id = id,
                        title = title,
                        trafficType = listOf(network.uppercase(), type.lowercase())
                            .filter { it.isNotBlank() }
                            .joinToString(" / "),
                        inboundLabel = inboundName.ifBlank { "-" },
                        ruleLabel = buildString {
                            append(rule.ifBlank { "-" })
                            if (rulePayload.isNotBlank()) {
                                append("=")
                                append(rulePayload)
                            }
                        },
                        uploadBytesPerSec = upSpeed,
                        downloadBytesPerSec = downSpeed,
                        uploadText = formatSpeed(upSpeed.toDouble()),
                        downloadText = formatSpeed(downSpeed.toDouble()),
                        totalUploadBytes = upload,
                        totalDownloadBytes = download,
                        totalUploadText = formatBytes(upload),
                        totalDownloadText = formatBytes(download),
                        sourceText = listOf(
                            sourceIp,
                            sourcePort.takeIf { it.isNotBlank() }?.let { ":$it" }.orEmpty()
                        ).joinToString("").ifBlank { "-" },
                        destinationText = listOf(
                            destinationIp.ifBlank { remoteDestination },
                            destinationPort.takeIf { it.isNotBlank() }?.let { ":$it" }.orEmpty()
                        ).joinToString("").ifBlank { "-" },
                        chains = chains,
                        chainsText = chainsText.ifBlank { "-" },
                        startedText = formatStartedTime(connection.optString("start")),
                        host = chosenHost,
                        sniffHost = sniffHost,
                        destinationHost = host,
                        destinationIp = destinationIp,
                        remoteDestination = remoteDestination,
                        destinationPort = destinationPort,
                        destinationType = destinationType,
                        sourceIp = sourceIp,
                        sourcePort = sourcePort,
                        inboundName = inboundName,
                        inboundUser = inboundUser,
                        inboundPort = inboundPort,
                        network = network,
                        connectionType = type,
                        rule = rule,
                        rulePayload = rulePayload,
                        processName = processName,
                        processPath = processPath,
                        uid = uid,
                        startTimeText = connection.optString("start").trim()
                    )
                }
                if (totalDownload == null) totalDownload = summedDownload
                if (totalUpload == null) totalUpload = summedUpload
            }

            val downSpeed: Long
            val upSpeed: Long
            if (apiLastTimeMs > 0L && totalDownload != null && totalUpload != null) {
                val deltaTime = (currentTime - apiLastTimeMs) / 1000.0
                if (deltaTime > 0.0) {
                    downSpeed = ((totalDownload - apiLastDown).coerceAtLeast(0L) / deltaTime).toLong()
                    upSpeed = ((totalUpload - apiLastUp).coerceAtLeast(0L) / deltaTime).toLong()
                } else {
                    downSpeed = 0L
                    upSpeed = 0L
                }
            } else {
                downSpeed = 0L
                upSpeed = 0L
            }

            if (totalDownload != null) apiLastDown = totalDownload
            if (totalUpload != null) apiLastUp = totalUpload
            apiLastTimeMs = currentTime
            previousConnectionsMap.clear()
            previousConnectionsMap.putAll(currentConnectionsMap)

            ApiTrafficStats(
                downBytesPerSec = downSpeed,
                upBytesPerSec = upSpeed,
                totalDownloadBytes = totalDownload,
                totalUploadBytes = totalUpload,
                connections = connectionItems.sortedWith(
                    compareByDescending<ApiConnection> { it.downloadBytesPerSec + it.uploadBytesPerSec }
                        .thenByDescending { it.totalDownloadBytes + it.totalUploadBytes }
                )
            )
        } catch (_: Exception) {
            apiConfig = null
            previousConnectionsMap.clear()
            _apiStatus.value = ApiStatus(
                loading = false,
                available = false,
                host = config.host,
                port = config.port,
                secret = config.secret,
                error = "traffic"
            )
            null
        }
    }

    private suspend fun loadApiConfig(): ClashApiClient.ApiConfig? {
        _apiStatus.value = _apiStatus.value.copy(loading = true, error = null)
        val result = ClashApiClient.loadConfig()
        _apiStatus.value = result.status.toNetSpeedApiStatus()
        return result.data
    }

    private fun ClashApiClient.ApiStatus.toNetSpeedApiStatus(): ApiStatus {
        return ApiStatus(
            loading = loading,
            available = available,
            host = host,
            port = port,
            secret = secret,
            error = error
        )
    }

    private fun JSONObject.optFlexibleDouble(key: String): Double? {
        if (!has(key)) return null
        val value = opt(key)
        return if (value is Number) {
            value.toDouble()
        } else if (value is String) {
            value.toDoubleOrNull()
        } else {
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

    fun readDeviceTrafficSnapshot(): DeviceTrafficSnapshot? {
        val trafficStatsSnapshot = readTrafficStatsSnapshot()
        if (trafficStatsSnapshot != null) {
            return trafficStatsSnapshot
        }
        return readProcNetDevSnapshot()
    }

    private fun readTrafficStatsSnapshot(): DeviceTrafficSnapshot? {
        val rx = TrafficStats.getTotalRxBytes()
        val tx = TrafficStats.getTotalTxBytes()
        if (rx == TrafficStats.UNSUPPORTED.toLong() || tx == TrafficStats.UNSUPPORTED.toLong()) {
            return null
        }
        if (rx < 0L || tx < 0L) {
            return null
        }
        return DeviceTrafficSnapshot(
            rxBytes = rx,
            txBytes = tx,
            timeMs = System.currentTimeMillis()
        )
    }

    private fun readProcNetDevSnapshot(): DeviceTrafficSnapshot? {
        val content = try {
            File("/proc/net/dev").readText()
        } catch (_: Exception) {
            ""
        }
        if (content.isBlank()) return null

        var rx = 0L
        var tx = 0L
        content.lines().forEach { line ->
            if (!line.contains(":")) return@forEach
            val trimmed = line.trim()
            if (trimmed.startsWith("lo:")) return@forEach
            val parts = trimmed.split(Regex("\\s+")).filter { it.isNotEmpty() }
            if (parts.size >= 10) {
                rx += parts[1].toLongOrNull() ?: 0L
                tx += parts[9].toLongOrNull() ?: 0L
            }
        }
        return DeviceTrafficSnapshot(
            rxBytes = rx,
            txBytes = tx,
            timeMs = System.currentTimeMillis()
        )
    }

    fun formatSpeed(bytesPerSec: Double): String {
        val safeValue = bytesPerSec.coerceAtLeast(0.0)
        val kb = safeValue / 1024.0
        val mb = kb / 1024.0
        return when {
            mb >= 1.0 -> String.format("%.1f MB/s", mb)
            kb >= 1.0 -> String.format("%.1f KB/s", kb)
            else -> String.format("%.0f B/s", safeValue)
        }
    }

    fun formatBytes(bytes: Long): String {
        val safeValue = bytes.coerceAtLeast(0L).toDouble()
        val kb = safeValue / 1024.0
        val mb = kb / 1024.0
        val gb = mb / 1024.0
        return when {
            gb >= 1.0 -> String.format("%.2f GB", gb)
            mb >= 1.0 -> String.format("%.0f MB", mb)
            kb >= 1.0 -> String.format("%.0f KB", kb)
            else -> "${bytes.coerceAtLeast(0L)} B"
        }
    }

    private fun formatStartedTime(raw: String): String {
        if (raw.isBlank()) return "-"
        return raw.substringAfter('T', raw)
            .substringBefore('.')
            .substringBefore('Z')
            .ifBlank { raw }
    }

}
