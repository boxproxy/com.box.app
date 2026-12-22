package com.box.app.ui.theme

import androidx.compose.runtime.staticCompositionLocalOf

enum class UiMode(val value: String) {
    Material("material"),
    Miuix("miuix");

    companion object {
        val DEFAULT = Miuix

        fun fromValue(value: String?): UiMode = when (value) {
            Material.value -> Material
            Miuix.value -> Miuix
            else -> DEFAULT
        }
    }
}

val LocalUiMode = staticCompositionLocalOf { UiMode.DEFAULT }
val LocalIsDarkTheme = staticCompositionLocalOf { false }
val LocalEnableBlur = staticCompositionLocalOf { false }
val LocalEnableFloatingBottomBar = staticCompositionLocalOf { false }
val LocalEnableFloatingBottomBarBlur = staticCompositionLocalOf { false }
val LocalPureBlackDarkTheme = staticCompositionLocalOf { false }
val LocalMiuixAccentColorEnabled = staticCompositionLocalOf { false }
