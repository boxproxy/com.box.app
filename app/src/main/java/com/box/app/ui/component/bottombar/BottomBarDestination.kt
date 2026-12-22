package com.box.app.ui.component.bottombar

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material.icons.rounded.Public
import androidx.compose.ui.graphics.vector.ImageVector
import com.box.app.R
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.GridView
import top.yukonga.miuix.kmp.icon.extended.Home
import top.yukonga.miuix.kmp.icon.extended.Link
import top.yukonga.miuix.kmp.icon.extended.Settings

enum class BottomBarDestination(
    @get:StringRes val labelRes: Int,
    val materialSelectedIcon: ImageVector,
    val materialUnselectedIcon: ImageVector,
    val miuixIcon: ImageVector
) {
    Home(
        labelRes = R.string.nav_home,
        materialSelectedIcon = Icons.Filled.Home,
        materialUnselectedIcon = Icons.Outlined.Home,
        miuixIcon = MiuixIcons.Home
    ),
    ProxySelector(
        labelRes = R.string.nav_panel,
        materialSelectedIcon = Icons.Rounded.Public,
        materialUnselectedIcon = Icons.Rounded.Public,
        miuixIcon = MiuixIcons.Link
    ),
    Tools(
        labelRes = R.string.nav_tools,
        materialSelectedIcon = Icons.Filled.Widgets,
        materialUnselectedIcon = Icons.Outlined.Widgets,
        miuixIcon = MiuixIcons.GridView
    ),
    Settings(
        labelRes = R.string.nav_settings,
        materialSelectedIcon = Icons.Filled.Settings,
        materialUnselectedIcon = Icons.Outlined.Settings,
        miuixIcon = MiuixIcons.Settings
    )
}

fun visibleBottomBarDestinations(showProxySelector: Boolean): List<BottomBarDestination> {
    return if (showProxySelector) {
        BottomBarDestination.entries.toList()
    } else {
        BottomBarDestination.entries.filterNot { it == BottomBarDestination.ProxySelector }
    }
}

fun List<BottomBarDestination>.pageOf(destination: BottomBarDestination): Int {
    return indexOf(destination).takeIf { it >= 0 } ?: 0
}

fun List<BottomBarDestination>.destinationAt(page: Int): BottomBarDestination {
    return getOrNull(page) ?: BottomBarDestination.Home
}
