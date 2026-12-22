package com.box.app.data.backend

import com.box.app.R
import com.box.app.data.appText
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale

object WifiMatchRepository {
    data class Result<T>(
        val data: T? = null,
        val error: String? = null
    )

    enum class WifiListMode(val settingValue: String) {
        Blacklist("blacklist"),
        Whitelist("whitelist");

        companion object {
            fun fromSettingValue(value: String?): WifiListMode {
                val normalized = value?.trim()?.lowercase(Locale.ROOT)
                return entries.firstOrNull { it.settingValue == normalized } ?: Blacklist
            }
        }
    }

    data class WifiMatchSettings(
        val networkControlEnabled: Boolean,
        val useOnWifiDisconnect: Boolean,
        val useOnWifiConnect: Boolean,
        val enableSsidMatching: Boolean,
        val enableNetworkControlLog: Boolean,
        val listMode: WifiListMode,
        val ssids: List<String>,
        val bssids: List<String>
    )

    suspend fun loadWifiMatchSettings(): Result<WifiMatchSettings> = withContext(Dispatchers.IO) {
        val record = BoxDatabaseStore.loadWifiMatchRecord()
        Result(
            data = WifiMatchSettings(
                networkControlEnabled = record.networkControlEnabled,
                useOnWifiDisconnect = record.useOnWifiDisconnect,
                useOnWifiConnect = record.useOnWifiConnect,
                enableSsidMatching = record.enableSsidMatching,
                enableNetworkControlLog = record.enableNetworkControlLog,
                listMode = WifiListMode.fromSettingValue(record.listMode),
                ssids = record.ssids,
                bssids = record.bssids
            )
        )
    }

    suspend fun saveWifiMatchSettings(settings: WifiMatchSettings): Result<Unit> = withContext(Dispatchers.IO) {
        BoxDatabaseStore.saveWifiMatchRecord(
            BoxDatabaseStore.WifiMatchRecord(
                networkControlEnabled = settings.networkControlEnabled,
                useOnWifiDisconnect = settings.useOnWifiDisconnect,
                useOnWifiConnect = settings.useOnWifiConnect,
                enableSsidMatching = settings.enableSsidMatching,
                enableNetworkControlLog = settings.enableNetworkControlLog,
                listMode = settings.listMode.settingValue,
                ssids = settings.ssids
                    .map { it.trim() }
                    .filter { it.isNotEmpty() }
                    .distinct(),
                bssids = settings.bssids
                    .map { it.trim().lowercase(Locale.ROOT) }
                    .filter { it.isNotEmpty() }
                    .distinct()
            )
        )
        Result(data = Unit)
    }

    suspend fun applyRuntime(): Result<Unit> = withContext(Dispatchers.IO) {
        val boxctl = BoxRuntimeRepository.prepareBoxctl()
        if (boxctl.data == null) {
            return@withContext Result(error = boxctl.error ?: appText(R.string.runtime_boxctl_unavailable))
        }

        val applyResult = RootShellExecutor.execute(
            BoxRuntimeRepository.command("wifi apply"),
            timeoutMs = 15_000L
        )
        if (!applyResult.isSuccess) {
            return@withContext Result(
                error = applyResult.stderr.ifBlank { applyResult.stdout }.ifBlank {
                    appText(R.string.wifi_match_apply_failed)
                }
            )
        }

        BoxRuntimeRepository.syncNetworkMonitor()

        Result(data = Unit)
    }
}
