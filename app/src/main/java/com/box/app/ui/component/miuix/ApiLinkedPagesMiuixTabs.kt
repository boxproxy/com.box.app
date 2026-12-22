package com.box.app.ui.component.miuix
import com.box.app.ui.component.*

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt
import top.yukonga.miuix.kmp.basic.Surface as MiuixSurface
import top.yukonga.miuix.kmp.basic.TabRowDefaults
import top.yukonga.miuix.kmp.squircle.squircleBackground
import top.yukonga.miuix.kmp.squircle.squircleBorder
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun ApiLinkedPagesMiuixTabs(
    currentPage: ApiLinkedPage?,
    showProxySelector: Boolean,
    onOpenProxySelector: () -> Unit,
    onOpenNetSpeed: () -> Unit,
    onOpenSubscription: () -> Unit,
    onOpenRules: () -> Unit,
    onOpenRuleProviders: () -> Unit = onOpenRules,
    showRuleProviders: Boolean = false,
    horizontalPadding: Dp = 16.dp,
    showItemBorders: Boolean = true,
    modifier: Modifier = Modifier
) {
    val pages = apiLinkedPages(showProxySelector, showRuleProviders)
    if (pages.isEmpty()) return
    val selectedTabIndex = pages.indexOf(currentPage).takeIf { it >= 0 } ?: 0
    val labels = pages.map { stringResource(it.labelRes) }
    PanelMiuixTabRow(
        modifier = modifier
            .fillMaxWidth(),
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
        showItemBorders = showItemBorders,
        height = BoxMiuixTabRowDefaults.Height
    )
}

@Composable
internal fun PanelMiuixTabRow(
    tabs: List<String>,
    selectedTabIndex: Int,
    onTabSelected: (Int) -> Unit,
    horizontalPadding: Dp = 16.dp,
    showItemBorders: Boolean = true,
    height: Dp = BoxMiuixTabRowDefaults.Height,
    modifier: Modifier = Modifier
) {
    val listState = rememberLazyListState()
    val density = LocalDensity.current
    val tabSpacing = 9.dp
    val horizontalItemPadding = 12.dp
    val minTabWidth = 56.dp
    val textStyle = TextStyle(
        fontSize = MiuixTheme.textStyles.body1.fontSize,
        fontWeight = FontWeight.Bold
    )
    val textMeasurer = rememberTextMeasurer()
    val fallbackTabWidths = tabs.map { label ->
        with(density) {
            (textMeasurer.measure(
                text = AnnotatedString(label),
                style = textStyle
            ).size.width.toDp() + horizontalItemPadding * 2).coerceAtLeast(minTabWidth)
        }
    }
    val measuredTabWidthPx = remember(tabs) {
        mutableStateListOf<Int>().apply {
            repeat(tabs.size) { add(0) }
        }
    }
    val cornerRadius = TabRowDefaults.TabRowCornerRadius
    val shape = RoundedCornerShape(cornerRadius)

    BoxWithConstraints(modifier = modifier.height(height).clipToBounds()) {
        val availableWidth = maxWidth
        val totalSpacing = tabSpacing * (tabs.size - 1).coerceAtLeast(0)
        val rowWidth = (availableWidth - horizontalPadding * 2).coerceAtLeast(0.dp)
        val naturalContentWidth = fallbackTabWidths.fold(0.dp) { total, width -> total + width } + totalSpacing
        val shouldFillWidth = tabs.isNotEmpty() && naturalContentWidth <= rowWidth
        val filledTabWidths = if (shouldFillWidth) {
            val extraWidthPerTab = (rowWidth - naturalContentWidth) / tabs.size
            fallbackTabWidths.map { it + extraWidthPerTab }
        } else {
            fallbackTabWidths
        }
        val layoutTabWidths = if (shouldFillWidth) {
            filledTabWidths
        } else {
            fallbackTabWidths.mapIndexed { index, fallbackWidth ->
                measuredTabWidthPx.getOrNull(index)
                    ?.takeIf { it > 0 }
                    ?.let { with(density) { it.toDp() } }
                    ?: fallbackWidth
            }
        }
        val tabWidthsPx = layoutTabWidths.map { with(density) { it.toPx() } }
        val spacingPx = with(density) { tabSpacing.toPx() }
        val targetAbsoluteOffset = horizontalPadding + layoutTabWidths
            .take(selectedTabIndex)
            .fold(0.dp) { total, width -> total + width + tabSpacing }
        val targetWidth = layoutTabWidths.getOrElse(selectedTabIndex) { 0.dp }
        val scrollOffsetPx by remember(tabWidthsPx, spacingPx) {
            derivedStateOf {
                val firstIndex = listState.firstVisibleItemIndex
                tabWidthsPx
                    .take(firstIndex)
                    .fold(0f) { total, width -> total + width + spacingPx } +
                    listState.firstVisibleItemScrollOffset
            }
        }
        val scrollOffset = with(density) { scrollOffsetPx.toDp() }
        val animatedAbsoluteOffset by animateDpAsState(
            targetValue = targetAbsoluteOffset,
            animationSpec = tween(durationMillis = 200, easing = LinearEasing),
            label = "apiPanelMiuixTabOffset"
        )
        val animatedWidth by animateDpAsState(
            targetValue = targetWidth,
            animationSpec = tween(durationMillis = 200, easing = LinearEasing),
            label = "apiPanelMiuixTabWidth"
        )
        val selectedBackgroundColor = MiuixTheme.colorScheme.surfaceContainer
        val selectedContentColor = MiuixTheme.colorScheme.onBackground
        val contentColor = MiuixTheme.colorScheme.onSurfaceVariantSummary
        val outlineColor = MiuixTheme.colorScheme.outline
        LaunchedEffect(selectedTabIndex, targetWidth, availableWidth) {
            val centerOffset = (availableWidth - targetWidth) / 2
            val scrollOffset = with(density) {
                -centerOffset.toPx().roundToInt()
            }
            listState.animateScrollToItem(selectedTabIndex, scrollOffset)
        }
        Box(modifier = Modifier.matchParentSize()) {
            if (targetWidth > 0.dp) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .offset(x = animatedAbsoluteOffset - scrollOffset)
                        .width(animatedWidth)
                        .height(height)
                        .squircleBackground(
                            color = selectedBackgroundColor,
                            cornerRadius = cornerRadius
                        )
                )
            }
            LazyRow(
                state = listState,
                modifier = Modifier.matchParentSize(),
                contentPadding = PaddingValues(horizontal = horizontalPadding),
                horizontalArrangement = Arrangement.spacedBy(tabSpacing),
                verticalAlignment = Alignment.CenterVertically,
                overscrollEffect = null
            ) {
                itemsIndexed(tabs) { index, label ->
                    val selected = index == selectedTabIndex
                    MiuixSurface(
                        onClick = { onTabSelected(index) },
                        enabled = !selected,
                        modifier = Modifier
                            .height(height)
                            .then(
                                if (shouldFillWidth) {
                                    Modifier.width(filledTabWidths[index])
                                } else {
                                    Modifier.widthIn(min = minTabWidth)
                                }
                            )
                            .squircleBorder(
                                width = {
                                    if (showItemBorders && !selected) 1.dp else 0.dp
                                },
                                color = { outlineColor },
                                cornerRadius = cornerRadius
                            )
                            .onSizeChanged { size ->
                                if (measuredTabWidthPx.getOrNull(index) != size.width) {
                                    measuredTabWidthPx[index] = size.width
                                }
                            }
                            .semantics { role = Role.Tab },
                        shape = shape,
                        color = Color.Transparent,
                        contentColor = if (selected) {
                            selectedContentColor
                        } else {
                            contentColor
                        },
                        indication = null
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .padding(horizontal = horizontalItemPadding),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = label,
                                    color = if (selected) selectedContentColor else contentColor,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                    fontSize = MiuixTheme.textStyles.body1.fontSize,
                                    maxLines = 1,
                                    overflow = TextOverflow.Visible,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
