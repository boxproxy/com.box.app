package com.box.app.data.backend

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.Inet4Address
import java.net.NetworkInterface

object HomeIpRepository {

    data class LanIpInfo(
        val ip: String,
        val iface: String
    )

    data class LanIpState(
        val loading: Boolean = true,
        val data: LanIpInfo = LanIpInfo(ip = "-", iface = "-"),
        val loaded: Boolean = false
    )

    private val refreshMutex = Mutex()
    private val _state = MutableStateFlow(LanIpState())
    val state: StateFlow<LanIpState> = _state.asStateFlow()

    suspend fun ensureLoaded() {
        if (_state.value.loaded) return
        refresh()
    }

    suspend fun refresh() = refreshMutex.withLock {
        _state.value = _state.value.copy(loading = true)
        val data = getLanIpInfo()
        _state.value = LanIpState(
            loading = false,
            data = data,
            loaded = true
        )
    }

    suspend fun getLanIpInfo(): LanIpInfo = withContext(Dispatchers.IO) {
        try {
            val interfaces = NetworkInterface.getNetworkInterfaces() ?: return@withContext LanIpInfo(
                ip = "-",
                iface = "-"
            )
            for (networkInterface in interfaces.toList()) {
                if (!networkInterface.isUp || networkInterface.isLoopback) continue
                val ip = networkInterface.inetAddresses.toList()
                    .asSequence()
                    .filterIsInstance<Inet4Address>()
                    .mapNotNull { it.hostAddress }
                    .firstOrNull { it.isNotBlank() }
                    .orEmpty()
                if (ip.isNotBlank()) {
                    return@withContext LanIpInfo(
                        ip = ip,
                        iface = networkInterface.name?.takeIf { it.isNotBlank() } ?: "-"
                    )
                }
            }
            LanIpInfo(ip = "-", iface = "-")
        } catch (_: Exception) {
            LanIpInfo(ip = "-", iface = "-")
        }
    }
}
