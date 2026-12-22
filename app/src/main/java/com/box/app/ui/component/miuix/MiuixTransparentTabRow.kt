package com.box.app.ui.component.miuix

import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import top.yukonga.miuix.kmp.basic.TabRow
import top.yukonga.miuix.kmp.basic.TabRowDefaults

object BoxMiuixTabRowDefaults {
    val Height: Dp = 38.dp
}

@Composable
fun MiuixTransparentTabRow(
    tabs: List<String>,
    selectedTabIndex: Int,
    onTabSelected: (Int) -> Unit,
    modifier: Modifier = Modifier,
    minWidth: Dp = TabRowDefaults.TabRowMinWidth,
    maxWidth: Dp = TabRowDefaults.TabRowMaxWidth,
    height: Dp = BoxMiuixTabRowDefaults.Height,
    cornerRadius: Dp = TabRowDefaults.TabRowCornerRadius,
    itemSpacing: Dp = 9.dp,
    contentAlignment: Alignment = Alignment.Center
) {
    if (tabs.isEmpty()) return

    TabRow(
        tabs = tabs,
        selectedTabIndex = selectedTabIndex.coerceIn(0, tabs.lastIndex),
        onTabSelected = onTabSelected,
        modifier = modifier,
        minWidth = minWidth,
        maxWidth = maxWidth,
        height = height,
        cornerRadius = cornerRadius,
        itemSpacing = itemSpacing,
        contentAlignment = contentAlignment,
        colors = TabRowDefaults.tabRowColors(
            backgroundColor = Color.Transparent
        )
    )
}
