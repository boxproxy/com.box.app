package com.box.app.ui.component

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay

private const val PULL_REFRESH_FALLBACK_TIMEOUT_MS = 8_000L

@Stable
internal class PullRefreshBinding internal constructor(
    val isRefreshing: Boolean,
    private val onRefreshAction: () -> Unit
) {
    fun refresh() {
        onRefreshAction()
    }
}

@Composable
internal fun rememberPullRefreshBinding(
    externalRefreshing: Boolean,
    onRefresh: () -> Unit,
    enabled: Boolean = true,
    fallbackTimeoutMillis: Long = PULL_REFRESH_FALLBACK_TIMEOUT_MS
): PullRefreshBinding {
    var manualRefreshing by remember { mutableStateOf(false) }
    val latestOnRefresh by rememberUpdatedState(onRefresh)

    LaunchedEffect(externalRefreshing) {
        if (!externalRefreshing && manualRefreshing) {
            manualRefreshing = false
        }
    }

    LaunchedEffect(manualRefreshing, fallbackTimeoutMillis) {
        if (manualRefreshing) {
            delay(fallbackTimeoutMillis)
            manualRefreshing = false
        }
    }

    return remember(enabled, externalRefreshing, manualRefreshing) {
        PullRefreshBinding(
            isRefreshing = externalRefreshing || manualRefreshing,
            onRefreshAction = {
                if (enabled && !manualRefreshing && !externalRefreshing) {
                    manualRefreshing = true
                    latestOnRefresh()
                }
            }
        )
    }
}
