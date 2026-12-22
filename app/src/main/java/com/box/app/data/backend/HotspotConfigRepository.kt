package com.box.app.data.backend

import com.box.app.R
import com.box.app.data.appText
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale

object HotspotConfigRepository {
    data class Result<T>(
        val data: T? = null,
        val error: String? = null
    )

    enum class MacFilterMode(val settingValue: String) {
        Blacklist("blacklist"),
        Whitelist("whitelist");

        companion object {
            fun fromSettingValue(value: String?): MacFilterMode {
                val normalized = value?.trim()?.lowercase()
                return entries.firstOrNull { it.settingValue == normalized } ?: Blacklist
            }
        }
    }

    data class HotspotSettings(
        val macFilterEnabled: Boolean,
        val macFilterMode: MacFilterMode,
        val hotspotApInterfaces: List<String>,
        val macs: List<String>
    )

    private val macRegex = Regex("[0-9a-fA-F]{2}(:[0-9a-fA-F]{2}){5}")

    suspend fun loadHotspotSettings(): Result<HotspotSettings> = withContext(Dispatchers.IO) {
        val record = BoxDatabaseStore.loadHotspotRecord()

        Result(
            data = HotspotSettings(
                macFilterEnabled = record.macFilterEnabled,
                macFilterMode = MacFilterMode.fromSettingValue(record.macFilterMode),
                hotspotApInterfaces = record.hotspotApInterfaces,
                macs = record.macs
            )
        )
    }

    suspend fun saveHotspotSettings(settings: HotspotSettings): Result<Unit> = withContext(Dispatchers.IO) {
        val current = BoxDatabaseStore.loadHotspotRecord()
        BoxDatabaseStore.saveHotspotRecord(
            BoxDatabaseStore.HotspotRecord(
                macFilterEnabled = settings.macFilterEnabled,
                macFilterMode = settings.macFilterMode.settingValue,
                hotspotApInterfaces = normalizeInterfaces(settings.hotspotApInterfaces),
                blockedInterfaces = current.blockedInterfaces,
                macs = normalizeMacs(settings.macs)
            )
        )
        Result(data = Unit)
    }

    suspend fun applyRuntimeIfRunning(): Result<Unit> = withContext(Dispatchers.IO) {
        val status = BoxServiceStatusReader.loadServiceStatus().data
        if (status?.isRunning != true) {
            return@withContext Result(data = Unit)
        }

        val boxctl = BoxRuntimeRepository.prepareBoxctl()
        if (boxctl.data == null) {
            return@withContext Result(error = boxctl.error ?: appText(R.string.runtime_boxctl_unavailable))
        }

        val renewResult = RootShellExecutor.execute(
            BoxRuntimeRepository.command("mode renew"),
            timeoutMs = 15_000L
        )
        if (!renewResult.isSuccess) {
            return@withContext Result(
                error = renewResult.stderr.ifBlank { renewResult.stdout }.ifBlank {
                    appText(R.string.hotspot_config_apply_failed)
                }
            )
        }

        Result(data = Unit)
    }

    suspend fun loadHotspotClients(): Result<List<String>> = withContext(Dispatchers.IO) {
        val iwRes = RootShellExecutor.execute("iw dev 2>/dev/null")
        if (!iwRes.isSuccess) {
            return@withContext Result(error = iwRes.stderr.ifBlank { iwRes.stdout }.ifBlank {
                appText(R.string.hotspot_config_iw_failed)
            })
        }

        val apIfaces = parseSoftApIfacesFromIw(iwRes.stdout)
        if (apIfaces.isEmpty()) {
            return@withContext Result(data = emptyList())
        }

        val macs = linkedSetOf<String>()
        for (iface in apIfaces) {
            val stationRes = RootShellExecutor.execute("iw dev $iface station dump 2>/dev/null")
            if (stationRes.isSuccess) {
                val stations = parseStationDump(stationRes.stdout)
                if (stations.isNotEmpty()) {
                    macs.addAll(stations)
                    continue
                }
            }

            val neighRes = RootShellExecutor.execute("ip neigh show dev $iface 2>/dev/null")
            if (!neighRes.isSuccess) continue
            neighRes.stdout.lineSequence()
                .filterNot { it.contains(" FAILED") }
                .forEach { line ->
                    macRegex.findAll(line).forEach { match ->
                        macs.add(match.value.lowercase())
                    }
                }
        }

        Result(data = macs.toList().sorted())
    }

    private fun normalizeMacs(values: List<String>): List<String> {
        return values.asSequence()
            .map { it.trim().lowercase(Locale.ROOT) }
            .filter { macRegex.matches(it) }
            .distinct()
            .toList()
    }

    private fun normalizeInterfaces(values: List<String>): List<String> {
        return values.asSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
            .toList()
    }

    private fun parseSoftApIfacesFromIw(output: String): List<String> {
        var current: String? = null
        val ifaces = mutableListOf<String>()
        output.lineSequence().forEach { raw ->
            val line = raw.trim()
            when {
                line.startsWith("Interface ") -> {
                    current = line.removePrefix("Interface ").trim().ifBlank { null }
                }
                line == "type AP" -> {
                    val iface = current
                    if (iface != null) ifaces.add(iface)
                }
            }
        }
        return ifaces.distinct()
    }

    private fun parseStationDump(output: String): List<String> {
        return output.lineSequence()
            .map { it.trim() }
            .mapNotNull { line -> macRegex.find(line)?.value }
            .map { it.lowercase() }
            .distinct()
            .toList()
    }
}
