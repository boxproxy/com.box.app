package com.box.app.ui.app

import androidx.compose.runtime.Composable
import com.box.app.ui.theme.UiMode

internal const val ProxySelectorSheetAnimationDurationMillis = 320
internal const val ProxySelectorSheetBlurRadius = 30
internal const val ProxySelectorSheetContainerAlpha = 0.86f

@Composable
fun ProxySelectorNotificationSheetContent(
    uiMode: UiMode,
    onOpenApp: () -> Unit,
    onDismissRequest: () -> Unit
) {
    when (uiMode) {
        UiMode.Material -> ProxySelectorNotificationMaterialSheet(
            onOpenApp = onOpenApp,
            onDismissRequest = onDismissRequest
        )
        UiMode.Miuix -> ProxySelectorNotificationMiuixSheet(
            onOpenApp = onOpenApp,
            onDismissRequest = onDismissRequest
        )
    }
}
