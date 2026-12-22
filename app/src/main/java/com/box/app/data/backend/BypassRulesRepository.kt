package com.box.app.data.backend

import com.box.app.R
import com.box.app.data.appText
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object BypassRulesRepository {
    data class Result<T>(
        val data: T? = null,
        val error: String? = null
    )

    data class BypassRulesSettings(
        val ipv4Cidrs: List<String>,
        val ipv6Cidrs: List<String>,
        val blockedInterfaces: List<String>
    )

    suspend fun loadSettings(): Result<BypassRulesSettings> = withContext(Dispatchers.IO) {
        val record = BoxDatabaseStore.loadBypassRulesRecord()
        Result(
            data = BypassRulesSettings(
                ipv4Cidrs = record.ipv4Cidrs,
                ipv6Cidrs = record.ipv6Cidrs,
                blockedInterfaces = record.blockedInterfaces
            )
        )
    }

    suspend fun saveSettings(settings: BypassRulesSettings): Result<Unit> = withContext(Dispatchers.IO) {
        BoxDatabaseStore.saveBypassRulesRecord(
            BoxDatabaseStore.BypassRulesRecord(
                ipv4Cidrs = normalizeCidrs(settings.ipv4Cidrs),
                ipv6Cidrs = normalizeCidrs(settings.ipv6Cidrs),
                blockedInterfaces = normalizeInterfaces(settings.blockedInterfaces)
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

        val result = RootShellExecutor.execute(
            BoxRuntimeRepository.command("mode renew"),
            timeoutMs = 15_000L
        )
        if (!result.isSuccess) {
            return@withContext Result(
                error = result.stderr.ifBlank { result.stdout }.ifBlank {
                    appText(R.string.bypass_rules_apply_failed)
                }
            )
        }

        Result(data = Unit)
    }

    private fun normalizeCidrs(values: List<String>): List<String> {
        return values.asSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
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
}
