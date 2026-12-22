package com.box.app.data.backend

import java.net.NetworkInterface
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class BypassRulesInterfaceCandidate(
    val name: String,
    val isUp: Boolean
)

suspend fun loadBypassRulesInterfaceCandidates(): List<BypassRulesInterfaceCandidate> {
    return withContext(Dispatchers.IO) {
        runCatching {
            val interfaces = NetworkInterface.getNetworkInterfaces()?.toList().orEmpty()
            interfaces.asSequence()
                .mapNotNull { networkInterface ->
                    val name = networkInterface.name?.trim().orEmpty()
                    if (name.isBlank() || networkInterface.isLoopback) return@mapNotNull null
                    BypassRulesInterfaceCandidate(
                        name = name,
                        isUp = networkInterface.isUp
                    )
                }
                .distinctBy { it.name }
                .sortedWith(
                    compareByDescending<BypassRulesInterfaceCandidate> { it.isUp }
                        .thenBy { it.name }
                )
                .toList()
        }.getOrDefault(emptyList())
    }
}
