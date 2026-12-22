package com.box.app.ui.component.material
import com.box.app.ui.component.*

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Composable
internal fun ApiLinkedPagesMaterialTabs(
    currentPage: ApiLinkedPage?,
    showProxySelector: Boolean,
    onOpenProxySelector: () -> Unit,
    onOpenNetSpeed: () -> Unit,
    onOpenSubscription: () -> Unit,
    onOpenRules: () -> Unit,
    onOpenRuleProviders: () -> Unit = onOpenRules,
    showRuleProviders: Boolean = false,
    horizontalPadding: Dp = 16.dp,
    modifier: Modifier = Modifier
) {
    val pages = apiLinkedPages(showProxySelector, showRuleProviders)
    if (pages.isEmpty()) return
    val selectedTabIndex = pages.indexOf(currentPage).takeIf { it >= 0 } ?: 0
    val labels = pages.map { stringResource(it.labelRes) }
    PanelMaterialTabRow(
        tabs = labels,
        selectedTabIndex = selectedTabIndex,
        onTabSelected = { index ->
            if (index != selectedTabIndex) {
                pages[index].openAction(
                    onOpenProxySelector = onOpenProxySelector,
                    onOpenNetSpeed = onOpenNetSpeed,
                    onOpenSubscription = onOpenSubscription,
                    onOpenRules = onOpenRules,
                    onOpenRuleProviders = onOpenRuleProviders
                ).invoke()
            }
        },
        horizontalPadding = horizontalPadding,
        modifier = modifier
    )
}

@Composable
internal fun PanelMaterialTabRow(
    tabs: List<String>,
    selectedTabIndex: Int,
    onTabSelected: (Int) -> Unit,
    horizontalPadding: Dp = 16.dp,
    modifier: Modifier = Modifier
) {
    if (tabs.isEmpty()) return
    val safeSelectedTabIndex = selectedTabIndex.coerceIn(0, tabs.lastIndex)
    val density = LocalDensity.current
    val textMeasurer = rememberTextMeasurer()
    val horizontalTextPadding = 16.dp
    val minTabWidth = 56.dp
    val fallbackTabWidths = tabs.map { label ->
        with(density) {
            (textMeasurer.measure(
                text = AnnotatedString(label),
                style = MaterialTheme.typography.titleSmall
            ).size.width.toDp() + horizontalTextPadding * 2).coerceAtLeast(minTabWidth)
        }
    }
    val measuredTextWidthPx = remember(tabs) {
        mutableStateListOf<Int>().apply {
            repeat(tabs.size) { add(0) }
        }
    }
    BoxWithConstraints(modifier = modifier.fillMaxWidth().clipToBounds()) {
        val rowWidth = (maxWidth - horizontalPadding * 2).coerceAtLeast(0.dp)
        val naturalTabWidths = fallbackTabWidths.mapIndexed { index, fallbackWidth ->
            measuredTextWidthPx.getOrNull(index)
                ?.takeIf { it > 0 }
                ?.let { with(density) { it.toDp() } + horizontalTextPadding * 2 }
                ?.coerceAtLeast(minTabWidth)
                ?: fallbackWidth
        }
        val contentWidth = naturalTabWidths.fold(0.dp) { total, width -> total + width }
        val extraWidthPerTab = if (tabs.isNotEmpty() && contentWidth <= rowWidth) {
            (rowWidth - contentWidth) / tabs.size
        } else {
            0.dp
        }
        val tabWidths = naturalTabWidths.map { it + extraWidthPerTab }
        PrimaryScrollableTabRow(
            selectedTabIndex = safeSelectedTabIndex,
            scrollState = rememberScrollState(),
            edgePadding = horizontalPadding,
            minTabWidth = 0.dp,
            containerColor = Color.Transparent,
            modifier = Modifier.fillMaxWidth()
        ) {
            tabs.forEachIndexed { index, label ->
                ApiLinkedPagesMaterialTab(
                    label = label,
                    selected = index == safeSelectedTabIndex,
                    modifier = Modifier.widthIn(min = tabWidths[index]),
                    onTextWidthChanged = { width ->
                        if (measuredTextWidthPx.getOrNull(index) != width) {
                            measuredTextWidthPx[index] = width
                        }
                    },
                    onClick = { onTabSelected(index) }
                )
            }
        }
    }
}

@Composable
private fun ApiLinkedPagesMaterialTab(
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onTextWidthChanged: (Int) -> Unit = {},
    onClick: () -> Unit
) {
    Tab(
        selected = selected,
        onClick = onClick,
        modifier = modifier,
        text = {
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall,
                modifier = Modifier.onSizeChanged { onTextWidthChanged(it.width) },
                maxLines = 1,
                overflow = TextOverflow.Visible,
                softWrap = false
            )
        }
    )
}
