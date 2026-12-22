package com.box.app.ui.component.bottombar

import android.os.Build
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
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
import top.yukonga.miuix.kmp.blur.Backdrop

@Composable
fun BottomBarMaterial(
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
    val isLightTheme = MaterialTheme.colorScheme.surface.luminance() > 0.5f
    val bottomBarContainerColor = if (pureBlackDarkTheme) {
        MaterialTheme.colorScheme.surface
    } else {
        MaterialTheme.colorScheme.surfaceContainer
    }
    val floatingBorderColor = if (isLightTheme) {
        Color.Black.copy(alpha = 0.06f)
    } else {
        Color.White.copy(alpha = 0.10f)
    }
    val floatingContainerColor = bottomBarContainerColor
    val blurColors = rememberMiuixBlurColors(bottomBarContainerColor, alpha = 0.8f)
    val floatingPlainBlurColors = rememberMiuixBlurColors(bottomBarContainerColor, alpha = 0.55f)
    val blurActive = enableBlur && blurBackdrop != null

    if (!canUseFloatingBottomBar) {
        if (showPseudoFloatingBottomBar) {
            val shape = RoundedCornerShape(28.dp)
            Surface(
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
                    ),
                shape = shape,
                color = if (blurActive) {
                    Color.Transparent
                } else if (enableFloatingBottomBarBlur) {
                    bottomBarContainerColor.copy(alpha = 0.92f)
                } else {
                    bottomBarContainerColor
                },
                border = if (!enableFloatingBottomBarBlur) {
                    BorderStroke(1.dp, floatingBorderColor)
                } else {
                    null
                },
                shadowElevation = 8.dp
            ) {
                BottomBarMaterialNavigation(
                    destinations = destinations,
                    mainPagerState = mainPagerState,
                    windowInsets = WindowInsets(0, 0, 0, 0),
                    containerColor = Color.Transparent
                )
            }
        } else {
            BottomBarMaterialNavigation(
                destinations = destinations,
                mainPagerState = mainPagerState,
                modifier = modifier.miuixBottomBarBlur(
                    backdrop = if (enableBlur) blurBackdrop else null,
                    colors = blurColors
                ),
                windowInsets = WindowInsets.systemBars.union(WindowInsets.displayCutout).only(
                    WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom
                ),
                containerColor = if (blurActive) Color.Transparent else bottomBarContainerColor
            )
        }
        return
    }

        FloatingBottomBar(
        modifier = modifier
            .noRippleClickable {}
            .padding(
                bottom = 12.dp + WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
            ),
        selectedIndex = { mainPagerState.selectedPage },
        onSelected = { index -> mainPagerState.animateToPage(index) },
        backdrop = requireNotNull(backdrop),
        tabsCount = destinations.size,
        accentColor = MaterialTheme.colorScheme.primary,
            containerColor = if (enableFloatingBottomBarBlur) {
                floatingContainerColor.copy(alpha = 0.32f)
            } else {
                floatingContainerColor
            },
        contentColor = MaterialTheme.colorScheme.onSurface,
        isInLightTheme = isLightTheme,
        isBlurEnabled = enableFloatingBottomBarBlur,
        plainBlurBackdrop = if (!enableFloatingBottomBarBlur && enableBlur) {
            blurBackdrop
        } else {
            null
        },
        plainBlurColors = if (!enableFloatingBottomBarBlur && enableBlur) floatingPlainBlurColors else null
    ) {
        destinations.forEachIndexed { index, destination ->
            val selected = mainPagerState.selectedPage == index
            FloatingBottomBarItem(
                onClick = { mainPagerState.animateToPage(index) },
                modifier = Modifier.defaultMinSize(minWidth = 76.dp)
            ) {
                val contentColor = LocalContentColor.current
                Icon(
                    imageVector = if (selected) {
                        destination.materialSelectedIcon
                    } else {
                        destination.materialUnselectedIcon
                    },
                    contentDescription = stringResource(destination.labelRes),
                    tint = contentColor
                )
                Text(
                    text = stringResource(destination.labelRes),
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

@Composable
private fun BottomBarMaterialNavigation(
    destinations: List<BottomBarDestination>,
    mainPagerState: MainPagerState,
    modifier: Modifier = Modifier,
    windowInsets: WindowInsets,
    containerColor: Color
) {
    NavigationBar(
        modifier = modifier,
        containerColor = containerColor,
        tonalElevation = 0.dp,
        windowInsets = windowInsets
    ) {
        destinations.forEach { destination ->
            val page = destinations.indexOf(destination)
            val selected = mainPagerState.selectedPage == page
            NavigationBarItem(
                selected = selected,
                onClick = {
                    if (!selected) {
                        mainPagerState.animateToPage(page)
                    }
                },
                icon = {
                    Icon(
                        imageVector = if (selected) {
                            destination.materialSelectedIcon
                        } else {
                            destination.materialUnselectedIcon
                        },
                        contentDescription = stringResource(destination.labelRes)
                    )
                },
                label = {
                    Text(
                        text = stringResource(destination.labelRes),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            )
        }
    }
}
