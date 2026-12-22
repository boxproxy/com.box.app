package com.box.app.data.backend

import com.box.app.AppApplication
import com.box.app.R
import com.box.app.data.appText
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object CnipSettingsRepository {
    data class Result<T>(
        val data: T? = null,
        val error: String? = null
    )

    data class CnipSettings(
        val bypassCnip: Boolean,
        val mode: CnipMode,
        val bypassIpv4: Boolean,
        val bypassIpv6: Boolean,
        val forceProxyApps: List<String>,
        val ipv4File: String,
        val ipv4Url: String,
        val ipv6File: String,
        val ipv6Url: String
    )

    enum class CnipMode(val value: String) {
        Ipset("ipset"),
        Ebpf("ebpf");

        companion object {
            fun fromValue(value: String?): CnipMode {
                return entries.firstOrNull { it.value == value?.trim()?.lowercase() } ?: Ipset
            }
        }
    }

    suspend fun loadCnipSettings(): Result<CnipSettings> = withContext(Dispatchers.IO) {
        val profile = BoxRuntimeRepository.loadProfile()
        val cnip = BoxDatabaseStore.loadCnipRecord()

        Result(
            data = CnipSettings(
                bypassCnip = profile.bypassCn,
                mode = CnipMode.fromValue(cnip.mode),
                bypassIpv4 = cnip.bypassIpv4,
                bypassIpv6 = cnip.bypassIpv6,
                forceProxyApps = cnip.forceProxyApps.ifEmpty {
                    cnip.forceProxyUids
                        .sortedBy { it.toLongOrNull() ?: Long.MAX_VALUE }
                        .mapNotNull(::resolveAppLabel)
                },
                ipv4File = cnip.ipv4File,
                ipv4Url = cnip.ipv4Url,
                ipv6File = cnip.ipv6File,
                ipv6Url = cnip.ipv6Url
            )
        )
    }

    suspend fun saveCnipSettings(settings: CnipSettings): Result<Unit> = withContext(Dispatchers.IO) {
        val profileResult = BoxRuntimeRepository.updateProfile { it.copy(bypassCn = settings.bypassCnip) }
        if (profileResult.data == null) {
            return@withContext Result(error = profileResult.error ?: appText(R.string.cnip_settings_save_failed))
        }

        val forceProxyUids = settings.forceProxyApps
            .map { it.trim() }
            .mapNotNull(::resolveAppUid)
            .toSet()
        val forceProxyApps = settings.forceProxyApps
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()

        BoxDatabaseStore.saveCnipRecord(
            BoxDatabaseStore.CnipRecord(
                bypassCnip = settings.bypassCnip,
                mode = settings.mode.value,
                bypassIpv4 = settings.bypassIpv4,
                bypassIpv6 = settings.bypassIpv6,
                ipv4File = settings.ipv4File,
                ipv4Url = settings.ipv4Url,
                ipv6File = settings.ipv6File,
                ipv6Url = settings.ipv6Url,
                forceProxyUids = forceProxyUids,
                forceProxyApps = forceProxyApps
            )
        )
        Result(data = Unit)
    }

    private fun resolveAppUid(value: String): String? {
        val normalized = value.trim()
        if (normalized.isEmpty()) return null
        if (normalized.all(Char::isDigit)) return normalized

        val separator = normalized.indexOf(':')
        if (separator <= 0 || separator >= normalized.lastIndex) return null
        val userId = normalized.substring(0, separator).toIntOrNull() ?: return null
        val packageName = normalized.substring(separator + 1).trim()
        if (packageName.isEmpty()) return null

        val appUid = runCatching {
            AppApplication.appContext.packageManager.getApplicationInfo(packageName, 0).uid
        }.getOrNull() ?: return null
        val appId = appUid % 100_000
        return (userId * 100_000 + appId).toString()
    }

    private fun resolveAppLabel(uid: String): String? {
        val uidValue = uid.toIntOrNull() ?: return null
        val packages = runCatching {
            AppApplication.appContext.packageManager.getPackagesForUid(uidValue)
        }.getOrNull().orEmpty()
        val packageName = packages.firstOrNull()?.takeIf { it.isNotBlank() } ?: return null
        val userId = if (uidValue <= 0) 0 else uidValue / 100_000
        return "$userId:$packageName"
    }
}
