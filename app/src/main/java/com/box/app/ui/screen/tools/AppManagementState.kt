package com.box.app.ui.screen.tools

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import android.content.Context
import com.box.app.data.backend.AppManagementRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

@Stable
class AppManagementState internal constructor(
    private val scope: CoroutineScope,
    private val context: Context,
    private val repository: AppManagementRepository = AppManagementRepository
) {
    var apps by mutableStateOf<List<AppManagementRepository.AppEntry>>(emptyList())
        private set

    var isLoading by mutableStateOf(true)
        private set

    var isRefreshing by mutableStateOf(false)
        private set

    var errorMessage by mutableStateOf<String?>(null)
        private set

    private var lastLoadedAt: Long = 0L
    private var isFetching: Boolean = false

    fun ensureLoaded() {
        load(force = false, showLoading = apps.isEmpty(), markRefreshing = false)
    }

    fun refresh() {
        load(force = true, showLoading = apps.isEmpty(), markRefreshing = apps.isNotEmpty())
    }

    private fun load(force: Boolean, showLoading: Boolean, markRefreshing: Boolean) {
        if (isFetching) return
        val now = System.currentTimeMillis()
        if (!force && apps.isNotEmpty() && now - lastLoadedAt < CACHE_TTL_MS) return

        scope.launch {
            isFetching = true
            if (showLoading) {
                isLoading = true
            }
            if (markRefreshing) {
                isRefreshing = true
            }
            errorMessage = null

            try {
                val result = repository.loadInstalledApps(context, forceRefresh = force)
                if (result.data != null) {
                    apps = result.data
                    errorMessage = null
                    lastLoadedAt = System.currentTimeMillis()
                } else {
                    errorMessage = result.error
                }
            } finally {
                isLoading = false
                isRefreshing = false
                isFetching = false
            }
        }
    }
}

@Composable
fun rememberAppManagementState(context: Context): AppManagementState {
    val scope = rememberCoroutineScope()
    val state = remember(scope, context) { AppManagementState(scope, context) }
    LaunchedEffect(state) {
        state.ensureLoaded()
    }
    return state
}

private const val CACHE_TTL_MS: Long = 2 * 60 * 1000L
