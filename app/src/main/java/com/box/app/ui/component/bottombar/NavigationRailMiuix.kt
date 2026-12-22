package com.box.app.ui.component.bottombar

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import top.yukonga.miuix.kmp.basic.NavigationRail
import top.yukonga.miuix.kmp.basic.NavigationRailItem
import top.yukonga.miuix.kmp.basic.NavigationRailValue
import top.yukonga.miuix.kmp.basic.rememberNavigationRailState
import com.box.app.R

@Composable
fun NavigationRailMiuix(
    destinations: List<BottomBarDestination> = BottomBarDestination.entries.toList(),
    modifier: Modifier = Modifier
) {
    val mainPagerState = LocalMainPagerState.current
    val expandedWidth = rememberNavigationRailExpandedWidth(
        destinations = destinations,
        contentPadding = 112.dp,
        maxWidth = rememberNavigationRailAvailableExpandedWidth()
    )
    val railState = rememberNavigationRailState(
        initialValue = NavigationRailValue.Collapsed
    )

    NavigationRail(
        modifier = modifier,
        state = railState,
        expandedWidth = expandedWidth,
        expandContentDescription = stringResource(R.string.navigation_rail_expand),
        collapseContentDescription = stringResource(R.string.navigation_rail_collapse)
    ) {
        Spacer(modifier = Modifier.weight(1f))
        destinations.forEachIndexed { index, destination ->
            val selected = mainPagerState.selectedPage == index
            NavigationRailItem(
                icon = destination.miuixIcon,
                label = stringResource(destination.labelRes),
                selected = selected,
                onClick = {
                    if (!selected) {
                        mainPagerState.animateToPage(index)
                    }
                },
                modifier = Modifier.padding(vertical = 4.dp)
            )
        }
        Spacer(modifier = Modifier.weight(1f))
    }
}
