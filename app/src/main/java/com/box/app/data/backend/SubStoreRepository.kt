package com.box.app.data.backend

import com.box.app.R
import com.box.app.data.appText
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

object SubStoreRepository {
    private const val MODULE_DIR = "/data/adb/modules/sub_store"
    private const val CONFIG_PATH = "/data/adb/sub_store/scripts/sub_store.config"

    data class Result(
        val data: String? = null,
        val error: String? = null
    )

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val _installedState = MutableStateFlow(true)
    val installedState: StateFlow<Boolean> = _installedState.asStateFlow()

    @Volatile
    private var started = false

    fun start() {
        if (started) return
        started = true
        scope.launch {
            refreshInstalledState()
        }
    }

    suspend fun refreshInstalledState() {
        _installedState.value = isModuleInstalled()
    }

    suspend fun isModuleInstalled(): Boolean = withContext(Dispatchers.IO) {
        val result = RootShellExecutor.execute("[ -d $MODULE_DIR ] && echo installed || echo not_installed")
        result.isSuccess && result.stdout.trim() == "installed"
    }

    suspend fun loadLocalPanelUrl(): Result = withContext(Dispatchers.IO) {
        if (!isModuleInstalled()) {
            return@withContext Result(error = appText(R.string.substore_not_installed))
        }

        val frontendPort = loadConfigValue("sub_store_frontend_port") ?: return@withContext Result(
            error = appText(R.string.substore_frontend_port_missing)
        )
        val backendPort = loadConfigValue("sub_store_backend_port")

        val base = "http://127.0.0.1:$frontendPort"
        val url = if (backendPort.isNullOrBlank()) {
            base
        } else {
            val api = java.net.URLEncoder.encode("http://127.0.0.1:$backendPort", "UTF-8")
            "$base?api=$api"
        }
        Result(data = url)
    }

    private suspend fun loadConfigValue(key: String): String? {
        val result = RootShellExecutor.execute(
            "grep '^${key}=' $CONFIG_PATH 2>/dev/null | sed 's/.*\"\\(.*\\)\"/\\1/'"
        )
        return result.stdout.trim().takeIf { it.isNotBlank() }
    }
}
