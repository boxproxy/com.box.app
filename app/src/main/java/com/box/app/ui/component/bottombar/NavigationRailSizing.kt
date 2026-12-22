package com.box.app.ui.component.bottombar

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private const val NavigationRailExpandedMaxWidthFraction = 0.45f

@Composable
internal fun rememberNavigationRailExpandedWidth(
    destinations: List<BottomBarDestination>,
    minWidth: Dp = 136.dp,
    maxWidth: Dp = 220.dp,
    contentPadding: Dp = 96.dp,
    textStyle: TextStyle = TextStyle(fontSize = 16.sp)
): Dp {
    val labels = destinations.map { stringResource(it.labelRes) }
    val textMeasurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val widestLabelPx = remember(labels, textStyle, textMeasurer) {
        labels.maxOfOrNull { label ->
            textMeasurer.measure(
                text = AnnotatedString(label),
                style = textStyle,
                maxLines = 1
            ).size.width
        } ?: 0
    }
    val widestLabelWidth = with(density) { widestLabelPx.toDp() }
    return (widestLabelWidth + contentPadding).coerceIn(minWidth, maxWidth)
}

@Composable
internal fun rememberNavigationRailAvailableExpandedWidth(
    minWidth: Dp = 136.dp,
    minContentWidth: Dp = 420.dp
): Dp {
    val windowInfo = LocalWindowInfo.current
    val density = LocalDensity.current
    return with(density) {
        val windowWidth = windowInfo.containerSize.width.toDp()
        minOf(
            windowWidth - minContentWidth,
            windowWidth * NavigationRailExpandedMaxWidthFraction
        ).coerceAtLeast(minWidth)
    }
}

@Composable
internal fun shouldExpandNavigationRail(
    expandedWidth: Dp,
    minContentWidth: Dp = 420.dp
): Boolean {
    val windowInfo = LocalWindowInfo.current
    val density = LocalDensity.current
    return with(density) {
        val windowWidth = windowInfo.containerSize.width.toDp()
        windowWidth - expandedWidth >= minContentWidth
    }
}
