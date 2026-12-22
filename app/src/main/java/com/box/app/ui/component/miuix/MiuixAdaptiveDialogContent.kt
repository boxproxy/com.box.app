package com.box.app.ui.component.miuix

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.ScrollState

@Composable
fun rememberMiuixDialogContentMaxHeight(
    portraitFraction: Float = 0.34f,
    landscapeFraction: Float = 0.22f,
    minHeight: Dp = 96.dp,
    maxHeight: Dp = 320.dp,
    reservedHeight: Dp = 220.dp
): Dp {
    val configuration = LocalConfiguration.current
    return remember(
        configuration.screenWidthDp,
        configuration.screenHeightDp,
        portraitFraction,
        landscapeFraction,
        minHeight,
        maxHeight,
        reservedHeight
    ) {
        val isLandscape = configuration.screenWidthDp > configuration.screenHeightDp
        val fraction = if (isLandscape) landscapeFraction else portraitFraction
        val proportionalHeight = configuration.screenHeightDp.dp * fraction
        val reservedSafeHeight = (configuration.screenHeightDp.dp - reservedHeight).coerceAtLeast(minHeight)
        minOf(proportionalHeight, reservedSafeHeight).coerceIn(minHeight, maxHeight)
    }
}

@Composable
fun MiuixDialogScrollableContent(
    modifier: Modifier = Modifier,
    maxHeight: Dp = rememberMiuixDialogContentMaxHeight(),
    verticalArrangement: Arrangement.Vertical = Arrangement.spacedBy(12.dp),
    scrollState: ScrollState? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val actualScrollState = scrollState ?: rememberScrollState()
    Column(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(max = maxHeight)
            .verticalScroll(actualScrollState),
        verticalArrangement = verticalArrangement,
        content = content
    )
}

@Composable
fun MiuixDialogLazyContent(
    modifier: Modifier = Modifier,
    maxHeight: Dp = rememberMiuixDialogContentMaxHeight(),
    verticalArrangement: Arrangement.Vertical = Arrangement.spacedBy(6.dp),
    content: LazyListScope.() -> Unit
) {
    LazyColumn(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(max = maxHeight),
        verticalArrangement = verticalArrangement,
        content = content
    )
}
