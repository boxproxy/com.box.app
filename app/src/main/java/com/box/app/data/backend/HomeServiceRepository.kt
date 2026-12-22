package com.box.app.data.backend

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

object HomeServiceRepository {
    private const val POLL_INTERVAL_MS = 2_000L

    data class Result<T>(
        val data: T? = null,
        val error: String? = null
    )

    data class ServiceInfo(
        val isRunning: Boolean,
        val pidText: String,
        val uptimeMinutes: Int?,
        val startedSec: Long? = null,
        val cpuUsagePercent: Float = 0f,
        val memoryPssMb: Int = 0,
        val memoryTotalMb: Int = 0
    )

    data class ServiceState(
        val loading: Boolean = true,
        val info: ServiceInfo = ServiceInfo(
            isRunning = false,
            pidText = "",
            uptimeMinutes = null
        )
    )

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val _state = MutableStateFlow(ServiceState())
    val state: StateFlow<ServiceState> = _state.asStateFlow()

    @Volatile
    private var started = false

    fun start() {
        if (started) return
        started = true
        scope.launch {
            while (isActive) {
                refreshState()
                delay(POLL_INTERVAL_MS)
            }
        }
    }

    suspend fun refreshState() {
        val result = loadServiceInfo()
        val info = result.data ?: ServiceInfo(false, "", null)
        _state.value = ServiceState(
            loading = false,
            info = info
        )
    }

    suspend fun loadServiceInfo(): Result<ServiceInfo> = withContext(Dispatchers.IO) {
        val result = BoxServiceStatusReader.loadServiceStatus()
        val status = result.data ?: BoxServiceStatusReader.ServiceStatus(
            isRunning = false,
            pidText = "",
            uptimeMinutes = null
        )
        Result(
            data = ServiceInfo(
                isRunning = status.isRunning,
                pidText = status.pidText,
                uptimeMinutes = status.uptimeMinutes,
                startedSec = status.startedSec,
                cpuUsagePercent = status.cpuUsagePercent,
                memoryPssMb = status.memoryPssMb,
                memoryTotalMb = status.memoryTotalMb
            ),
            error = result.error
        )
    }
}
