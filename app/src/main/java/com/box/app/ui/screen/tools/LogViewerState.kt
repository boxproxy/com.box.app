package com.box.app.ui.screen.tools

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.box.app.data.backend.LogViewerRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

@Stable
class LogViewerState internal constructor(
    private val context: Context,
    private val scope: CoroutineScope
) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    var logFiles by mutableStateOf<List<String>>(emptyList())
        private set
    var selectedLogFile by mutableStateOf<String?>(null)
        private set
    var autoRefreshEnabled by mutableStateOf(false)
        private set
    var sortOrder by mutableStateOf(LogSortOrder.Ascending)
        private set
    var minimumLevel by mutableStateOf(LogLevel.DEBUG)
        private set
    var cardViewEnabled by mutableStateOf(false)
        private set
    var isRefreshing by mutableStateOf(false)
        private set
    var isLoading by mutableStateOf(true)
        private set
    var isDeleting by mutableStateOf(false)
        private set
    var errorMessage by mutableStateOf<String?>(null)
        private set
    var visibleLogText by mutableStateOf("")
        private set

    private var prefsLoaded by mutableStateOf(false)

    fun loadInitial() {
        scope.launch {
            restorePrefs()
            refresh(all = true)
        }
    }

    fun refresh(all: Boolean = true) {
        scope.launch {
            if (all) {
                isLoading = true
            } else {
                isRefreshing = true
            }
            errorMessage = null

            try {
                val chosen = refreshLogFilesInternal()

                if (chosen != null) {
                    readCurrentLog(chosen)
                } else {
                    rawLogText = ""
                    visibleLogText = ""
                }

                persistSelectedFile()
            } finally {
                isLoading = false
                isRefreshing = false
            }
        }
    }

    fun selectLogFile(fileName: String) {
        if (fileName == selectedLogFile) return
        selectedLogFile = fileName
        persistSelectedFile()
        scope.launch { readCurrentLog(fileName) }
    }

    fun refreshLogFiles() {
        scope.launch {
            errorMessage = null
            val previousSelected = selectedLogFile
            val chosen = refreshLogFilesInternal()
            if (chosen == null) {
                rawLogText = ""
                visibleLogText = ""
            } else if (chosen != previousSelected || rawLogText.isBlank()) {
                readCurrentLog(chosen)
            }
            persistSelectedFile()
        }
    }

    fun deleteSelectedLogFile() {
        val fileName = selectedLogFile ?: return
        scope.launch {
            isDeleting = true
            try {
                val result = LogViewerRepository.deleteLogFile(fileName)
                if (result.error != null) {
                    errorMessage = result.error
                    return@launch
                }
                errorMessage = null
                rawLogText = ""
                val chosen = refreshLogFilesInternal()
                if (chosen != null) {
                    readCurrentLog(chosen)
                } else {
                    visibleLogText = ""
                }
                persistSelectedFile()
            } finally {
                isDeleting = false
            }
        }
    }

    fun setAutoRefresh(enabled: Boolean) {
        if (autoRefreshEnabled == enabled) return
        autoRefreshEnabled = enabled
        if (prefsLoaded) {
            prefs.edit().putBoolean(KEY_AUTO_REFRESH, enabled).apply()
        }
    }

    fun updateSortOrder(order: LogSortOrder) {
        if (sortOrder == order) return
        sortOrder = order
        if (prefsLoaded) {
            prefs.edit().putString(KEY_SORT_ORDER, order.name).apply()
        }
        rebuildVisibleText()
    }

    fun updateMinimumLevel(level: LogLevel) {
        if (minimumLevel == level) return
        minimumLevel = level
        if (prefsLoaded) {
            prefs.edit().putString(KEY_MIN_LEVEL, level.name).apply()
        }
        rebuildVisibleText()
    }

    fun updateCardViewEnabled(enabled: Boolean) {
        if (cardViewEnabled == enabled) return
        cardViewEnabled = enabled
        if (prefsLoaded) {
            prefs.edit().putBoolean(KEY_CARD_VIEW_ENABLED, enabled).apply()
        }
    }

    fun startAutoRefreshLoop(intervalMs: Long = 1500L) {
        scope.launch {
            while (isActive) {
                if (autoRefreshEnabled && !selectedLogFile.isNullOrBlank()) {
                    readCurrentLog(selectedLogFile!!)
                }
                delay(intervalMs)
            }
        }
    }

    private suspend fun readCurrentLog(fileName: String) {
        val result = LogViewerRepository.readLogTail(fileName)
        if (result.data != null) {
            rawLogText = result.data
            rebuildVisibleText()
            errorMessage = null
        } else if (!result.error.isNullOrBlank()) {
            errorMessage = result.error
        }
    }

    private var rawLogText: String = ""

    private suspend fun refreshLogFilesInternal(): String? {
        val filesResult = LogViewerRepository.listLogFiles()
        val files = filesResult.data.orEmpty()
        logFiles = files

        if (filesResult.error != null && files.isEmpty()) {
            errorMessage = filesResult.error
        }

        val chosen = when {
            !selectedLogFile.isNullOrBlank() && selectedLogFile in files -> selectedLogFile
            files.isNotEmpty() -> files.first()
            else -> null
        }
        selectedLogFile = chosen
        return chosen
    }

    private fun rebuildVisibleText() {
        visibleLogText = buildVisibleLogText(
            rawText = rawLogText,
            sortOrder = sortOrder,
            minimumLevel = minimumLevel
        )
    }

    private fun persistSelectedFile() {
        if (!prefsLoaded) return
        if (selectedLogFile.isNullOrBlank()) {
            prefs.edit().remove(KEY_LAST_FILE).apply()
        } else {
            prefs.edit().putString(KEY_LAST_FILE, selectedLogFile).apply()
        }
    }

    private fun restorePrefs() {
        autoRefreshEnabled = prefs.getBoolean(KEY_AUTO_REFRESH, false)
        val lastFile = prefs.getString(KEY_LAST_FILE, null)
        if (!lastFile.isNullOrBlank()) {
            selectedLogFile = lastFile
        }
        sortOrder = prefs.getString(KEY_SORT_ORDER, LogSortOrder.Ascending.name)
            ?.let { runCatching { LogSortOrder.valueOf(it) }.getOrNull() }
            ?: LogSortOrder.Ascending
        minimumLevel = prefs.getString(KEY_MIN_LEVEL, LogLevel.DEBUG.name)
            ?.let { runCatching { LogLevel.valueOf(it) }.getOrNull() }
            ?: LogLevel.DEBUG
        cardViewEnabled = prefs.getBoolean(KEY_CARD_VIEW_ENABLED, false)
        prefsLoaded = true
    }

    companion object {
        private const val PREFS_NAME = "tools_logs"
        private const val KEY_AUTO_REFRESH = "logs_auto_refresh"
        private const val KEY_LAST_FILE = "logs_last_file"
        private const val KEY_SORT_ORDER = "logs_sort_order"
        private const val KEY_MIN_LEVEL = "logs_min_level"
        private const val KEY_CARD_VIEW_ENABLED = "logs_card_view_enabled"
    }
}

@Composable
fun rememberLogViewerState(): LogViewerState {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val state = remember(context, scope) { LogViewerState(context, scope) }

    LaunchedEffect(state) {
        state.loadInitial()
    }

    LaunchedEffect(state) {
        state.startAutoRefreshLoop()
    }

    return state
}
