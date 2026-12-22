package com.box.app.ui.component.bottombar

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.twotone.MenuOpen
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.WideNavigationRail
import androidx.compose.material3.WideNavigationRailColors
import androidx.compose.material3.WideNavigationRailDefaults
import androidx.compose.material3.WideNavigationRailItem
import androidx.compose.material3.WideNavigationRailValue
import androidx.compose.material3.rememberWideNavigationRailState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.box.app.R
import com.box.app.ui.theme.LocalPureBlackDarkTheme
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun NavigationRailMaterial(
    destinations: List<BottomBarDestination> = BottomBarDestination.entries.toList(),
    modifier: Modifier = Modifier
) {
    val mainPagerState = LocalMainPagerState.current
    val expandedWidth = rememberNavigationRailExpandedWidth(destinations = destinations)
    val railState = rememberWideNavigationRailState(
        initialValue = WideNavigationRailValue.Collapsed
    )
    val scope = rememberCoroutineScope()
    val pureBlackDarkTheme = LocalPureBlackDarkTheme.current
    val railContainerColor = if (pureBlackDarkTheme) {
        MaterialTheme.colorScheme.surface
    } else {
        MaterialTheme.colorScheme.surfaceContainer
    }
    val expanded = railState.targetValue == WideNavigationRailValue.Expanded
    val expandContentDescription = stringResource(R.string.navigation_rail_expand)
    val collapseContentDescription = stringResource(R.string.navigation_rail_collapse)

    WideNavigationRail(
        modifier = modifier.widthIn(max = expandedWidth),
        state = railState,
        colors = WideNavigationRailColors(
            containerColor = railContainerColor,
            contentColor = MaterialTheme.colorScheme.onSurface,
            modalContainerColor = WideNavigationRailDefaults.colors().modalContainerColor,
            modalScrimColor = WideNavigationRailDefaults.colors().modalScrimColor,
            modalContentColor = WideNavigationRailDefaults.colors().modalContentColor
        ),
        windowInsets = WindowInsets.systemBars.union(WindowInsets.displayCutout).only(
            WindowInsetsSides.Start + WindowInsetsSides.Vertical
        ),
        arrangement = Arrangement.Top,
        header = {
            IconButton(
                modifier = Modifier.padding(start = 24.dp),
                onClick = {
                    scope.launch {
                        if (railState.targetValue == WideNavigationRailValue.Expanded) {
                            railState.collapse()
                        } else {
                            railState.expand()
                        }
                    }
                }
            ) {
                Icon(
                    imageVector = if (expanded) {
                        Icons.AutoMirrored.TwoTone.MenuOpen
                    } else {
                        Icons.Filled.Menu
                    },
                    contentDescription = if (expanded) {
                        collapseContentDescription
                    } else {
                        expandContentDescription
                    }
                )
            }
        }
    ) {
        destinations.forEachIndexed { index, destination ->
            val selected = mainPagerState.selectedPage == index
            WideNavigationRailItem(
                railExpanded = expanded,
                selected = selected,
                onClick = {
                    if (!selected) {
                        mainPagerState.animateToPage(index)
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
