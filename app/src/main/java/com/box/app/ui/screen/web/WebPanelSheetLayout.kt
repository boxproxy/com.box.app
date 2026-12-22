package com.box.app.ui.screen.web

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Composable
internal fun rememberWebPanelSheetListMaxHeight(): Dp {
    val configuration = LocalConfiguration.current
    return remember(configuration.screenWidthDp, configuration.screenHeightDp) {
        val screenHeight = configuration.screenHeightDp.dp
        val isLandscape = configuration.screenWidthDp > configuration.screenHeightDp
        val reservedHeight = if (isLandscape) 132.dp else 184.dp
        (screenHeight - reservedHeight).coerceIn(220.dp, 560.dp)
    }
}
