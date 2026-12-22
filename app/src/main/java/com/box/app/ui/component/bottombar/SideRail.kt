package com.box.app.ui.component.bottombar

import androidx.compose.runtime.Composable
import com.box.app.ui.theme.LocalUiMode
import com.box.app.ui.theme.UiMode

@Composable
fun SideRail(
    destinations: List<BottomBarDestination> = BottomBarDestination.entries.toList()
) {
    when (LocalUiMode.current) {
        UiMode.Material -> NavigationRailMaterial(destinations = destinations)
        UiMode.Miuix -> NavigationRailMiuix(destinations = destinations)
    }
}
