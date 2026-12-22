package com.box.app.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import com.box.app.data.AppSettings
import com.box.app.data.ThemeMode

@Composable
fun BoxAppTheme(
    settings: AppSettings,
    content: @Composable () -> Unit
) {
    val darkTheme = when (settings.themeMode) {
        ThemeMode.System -> androidx.compose.foundation.isSystemInDarkTheme()
        ThemeMode.Light -> false
        ThemeMode.Dark -> true
    }

    CompositionLocalProvider(
        LocalUiMode provides settings.uiMode,
        LocalIsDarkTheme provides darkTheme,
        LocalEnableBlur provides settings.enableBlur,
        LocalEnableFloatingBottomBar provides settings.enableFloatingBottomBar,
        LocalEnableFloatingBottomBarBlur provides settings.enableFloatingBottomBarBlur,
        LocalPureBlackDarkTheme provides (darkTheme && settings.pureBlackDarkTheme),
        LocalMiuixAccentColorEnabled provides settings.miuixMonetEnabled
    ) {
        MaterialBoxAppTheme(settings = settings) {
            MiuixBoxAppTheme(settings = settings, content = content)
        }
    }
}
