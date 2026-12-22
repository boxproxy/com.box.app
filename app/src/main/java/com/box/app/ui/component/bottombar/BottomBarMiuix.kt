package com.box.app.ui.component.bottombar

import android.os.Build
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.draw.clip
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.box.app.ui.component.FloatingBottomBar
import com.box.app.ui.component.FloatingBottomBarItem
import com.box.app.ui.modifier.noRippleClickable
import com.box.app.ui.theme.LocalEnableBlur
import com.box.app.ui.theme.LocalEnableFloatingBottomBar
import com.box.app.ui.theme.LocalEnableFloatingBottomBarBlur
import com.box.app.ui.theme.LocalPureBlackDarkTheme
import com.box.app.ui.util.MiuixBlurBackdrop
import com.box.app.ui.util.miuixBottomBarBlur
import com.box.app.ui.util.rememberMiuixBlurColors
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.NavigationBar
import top.yukonga.miuix.kmp.basic.NavigationBarItem
import top.yukonga.miuix.kmp.basic.NavigationItem
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.theme.LocalContentColor
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun BottomBarMiuix(
    destinations: List<BottomBarDestination> = BottomBarDestination.entries.toList(),
    blurBackdrop: MiuixBlurBackdrop? = null,
    backdrop: Backdrop? = null,
    modifier: Modifier = Modifier,
) {
    val mainPagerState = LocalMainPagerState.current
    val enableBlur = LocalEnableBlur.current
    val enableFloatingBottomBar = LocalEnableFloatingBottomBar.current
    val enableFloatingBottomBarBlur = LocalEnableFloatingBottomBarBlur.current
    val pureBlackDarkTheme = LocalPureBlackDarkTheme.current
    val supportsFloatingBottomBarEffects = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
    val showPseudoFloatingBottomBar = enableFloatingBottomBar && !supportsFloatingBottomBarEffects
    val canUseFloatingBottomBar = enableFloatingBottomBar &&
        supportsFloatingBottomBarEffects &&
        backdrop != null
    val isLightTheme = MiuixTheme.colorScheme.surface.luminance() > 0.5f
    val bottomBarContainerColor = if (pureBlackDarkTheme) {
        MiuixTheme.colorScheme.surface
    } else {
        MiuixTheme.colorScheme.surfaceContainer
    }
    val floatingBorderColor = if (isLightTheme) {
        Color.Black.copy(alpha = 0.06f)
    } else {
        Color.White.copy(alpha = 0.10f)
    }
    val floatingContainerColor = bottomBarContainerColor
    val blurColors = rememberMiuixBlurColors(MiuixTheme.colorScheme.surface, alpha = 0.68f)
    val floatingPlainBlurColors = rememberMiuixBlurColors(MiuixTheme.colorScheme.surface, alpha = 0.55f)
    val items = destinations.map { destination ->
        NavigationItem(
            label = stringResource(destination.labelRes),
            icon = destination.miuixIcon
        )
    }

    if (!canUseFloatingBottomBar) {
        if (showPseudoFloatingBottomBar) {
            val shape = RoundedCornerShape(28.dp)
            NavigationBar(
                modifier = modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(
                        bottom = 12.dp + WindowInsets.navigationBars.asPaddingValues()
                            .calculateBottomPadding()
                    )
                    .miuixBottomBarBlur(
                        backdrop = if (enableBlur) blurBackdrop else null,
                        colors = blurColors,
                        shape = shape
                    )
                    .then(
                        if (!enableFloatingBottomBarBlur) {
                            Modifier.border(1.dp, floatingBorderColor, shape)
                        } else {
                            Modifier
                        }
                    )
                    .clip(shape),
                color = if (enableBlur && blurBackdrop != null) {
                    Color.Transparent
                } else if (enableFloatingBottomBarBlur) {
                    bottomBarContainerColor.copy(alpha = 0.92f)
                } else {
                    bottomBarContainerColor
                }
            ) {
                items.forEachIndexed { index, item ->
                    NavigationBarItem(
                        icon = item.icon,
                        label = item.label,
                        selected = mainPagerState.selectedPage == index,
                        onClick = { mainPagerState.animateToPage(index) }
                    )
                }
            }
        } else {
            NavigationBar(
                modifier = Modifier.miuixBottomBarBlur(
                    backdrop = if (enableBlur) blurBackdrop else null,
                    colors = blurColors
                ),
                color = if (enableBlur && blurBackdrop != null) {
                    Color.Transparent
                } else {
                    MiuixTheme.colorScheme.surface
                }
            ) {
                items.forEachIndexed { index, item ->
                    NavigationBarItem(
                        icon = item.icon,
                        label = item.label,
                        selected = mainPagerState.selectedPage == index,
                        onClick = { mainPagerState.animateToPage(index) }
                    )
                }
            }
        }
    } else {
        FloatingBottomBar(
            modifier = modifier
                .noRippleClickable {}
                .padding(
                    bottom = 12.dp + WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
                ),
            selectedIndex = { mainPagerState.selectedPage },
            onSelected = { index -> mainPagerState.animateToPage(index) },
            backdrop = requireNotNull(backdrop),
            tabsCount = items.size,
            accentColor = MiuixTheme.colorScheme.primary,
            containerColor = if (enableFloatingBottomBarBlur) {
                floatingContainerColor.copy(alpha = 0.32f)
            } else {
                floatingContainerColor
            },
            contentColor = MiuixTheme.colorScheme.onSurface,
            isInLightTheme = isLightTheme,
            isBlurEnabled = enableFloatingBottomBarBlur,
            plainBlurBackdrop = if (!enableFloatingBottomBarBlur && enableBlur) {
                blurBackdrop
            } else {
                null
            },
            plainBlurColors = if (!enableFloatingBottomBarBlur && enableBlur) floatingPlainBlurColors else null
        ) {
            items.forEachIndexed { index, item ->
                FloatingBottomBarItem(
                    onClick = { mainPagerState.animateToPage(index) },
                    modifier = Modifier.defaultMinSize(minWidth = 76.dp)
                ) {
                    val contentColor = LocalContentColor.current
                    Icon(
                        imageVector = item.icon,
                        contentDescription = item.label,
                        tint = contentColor
                    )
                    Text(
                        text = item.label,
                        fontSize = 11.sp,
                        lineHeight = 14.sp,
                        color = contentColor,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Visible
                    )
                }
            }
        }
    }
}
