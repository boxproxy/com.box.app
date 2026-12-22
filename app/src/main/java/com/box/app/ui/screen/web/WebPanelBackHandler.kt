package com.box.app.ui.screen.web

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState

@Composable
internal fun WebPanelBackHandler(
    enablePredictiveBackAnimation: Boolean,
    isBackEnabled: Boolean,
    onBackRequested: () -> Unit
) {
    if (enablePredictiveBackAnimation) {
        val navEventState = rememberNavigationEventState(NavigationEventInfo.None)
        NavigationBackHandler(
            state = navEventState,
            isBackEnabled = isBackEnabled,
            onBackCompleted = onBackRequested
        )
    } else {
        BackHandler(
            enabled = isBackEnabled,
            onBack = onBackRequested
        )
    }
}
