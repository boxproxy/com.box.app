package com.box.app.ui.theme

import android.os.Build
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.colorResource
import com.box.app.data.AppSettings
import com.box.app.data.ThemeColorSpecSetting
import com.box.app.data.ThemeMode
import com.box.app.data.ThemePaletteStyleSetting
import com.box.app.data.effectiveForPaletteStyle
import top.yukonga.miuix.kmp.squircle.LocalSquircleEnabled
import top.yukonga.miuix.kmp.theme.ColorSchemeMode
import top.yukonga.miuix.kmp.theme.Colors
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.ThemeColorSpec
import top.yukonga.miuix.kmp.theme.ThemeController
import top.yukonga.miuix.kmp.theme.ThemePaletteStyle

@Composable
fun MiuixBoxAppTheme(
    settings: AppSettings,
    content: @Composable () -> Unit
) {
    val darkTheme = when (settings.themeMode) {
        ThemeMode.System -> androidx.compose.foundation.isSystemInDarkTheme()
        ThemeMode.Light -> false
        ThemeMode.Dark -> true
    }
    val useMonetAccent = settings.miuixMonetEnabled
    val monetKeyColor = when {
        !useMonetAccent -> null
        !settings.accentUseDefault -> Color(settings.accentColor)
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> colorResource(id = android.R.color.system_accent1_500)
        else -> Color(settings.accentColor)
    }
    val paletteStyle = if (useMonetAccent) {
        settings.themePaletteStyle
    } else {
        ThemePaletteStyleSetting.TonalSpot
    }
    val colorSpec = if (useMonetAccent) {
        settings.themeColorSpec.effectiveForPaletteStyle(settings.themePaletteStyle)
    } else {
        ThemeColorSpecSetting.Spec2021
    }

    val colorSchemeMode = if (useMonetAccent) {
        when (settings.themeMode) {
            ThemeMode.System -> ColorSchemeMode.MonetSystem
            ThemeMode.Light -> ColorSchemeMode.MonetLight
            ThemeMode.Dark -> ColorSchemeMode.MonetDark
        }
    } else {
        when (settings.themeMode) {
            ThemeMode.System -> ColorSchemeMode.System
            ThemeMode.Light -> ColorSchemeMode.Light
            ThemeMode.Dark -> ColorSchemeMode.Dark
        }
    }

    val controller = ThemeController(
        colorSchemeMode = colorSchemeMode,
        keyColor = monetKeyColor,
        isDark = darkTheme,
        paletteStyle = paletteStyle.toMiuixPaletteStyle(),
        colorSpec = colorSpec.toMiuixColorSpec()
    )

    val themeColors = controller.currentColors().let { baseColors ->
        if (useMonetAccent) baseColors.withMiuixMonetSurfaceTones(darkTheme) else baseColors
    }.let { baseColors ->
        if (darkTheme && settings.pureBlackDarkTheme) baseColors.asPureBlack() else baseColors
    }

    MiuixTheme(colors = themeColors) {
        CompositionLocalProvider(
            LocalSquircleEnabled provides true,
            content = content
        )
    }
}

internal fun ThemePaletteStyleSetting.toMiuixPaletteStyle(): ThemePaletteStyle {
    return when (this) {
        ThemePaletteStyleSetting.TonalSpot -> ThemePaletteStyle.TonalSpot
        ThemePaletteStyleSetting.Neutral -> ThemePaletteStyle.Neutral
        ThemePaletteStyleSetting.Vibrant -> ThemePaletteStyle.Vibrant
        ThemePaletteStyleSetting.Expressive -> ThemePaletteStyle.Expressive
        ThemePaletteStyleSetting.Rainbow -> ThemePaletteStyle.Rainbow
        ThemePaletteStyleSetting.FruitSalad -> ThemePaletteStyle.FruitSalad
        ThemePaletteStyleSetting.Monochrome -> ThemePaletteStyle.Monochrome
        ThemePaletteStyleSetting.Fidelity -> ThemePaletteStyle.Fidelity
        ThemePaletteStyleSetting.Content -> ThemePaletteStyle.Content
    }
}

internal fun ThemeColorSpecSetting.toMiuixColorSpec(): ThemeColorSpec {
    return when (this) {
        ThemeColorSpecSetting.Spec2021 -> ThemeColorSpec.Spec2021
        ThemeColorSpecSetting.Spec2025 -> ThemeColorSpec.Spec2025
    }
}

private fun Colors.withMiuixMonetSurfaceTones(darkTheme: Boolean): Colors {
    val pageColor = surfaceContainer
    val cardColor = if (darkTheme) surfaceContainerHighest else surface
    return copy(
        background = pageColor,
        surface = pageColor,
        surfaceContainer = cardColor,
        onSurfaceContainer = onSurface
    )
}

private fun Colors.asPureBlack(): Colors {
    return copy(
        background = Color.Black,
        surface = Color.Black,
        surfaceVariant = Color(0xFF050505),
        surfaceContainer = Color(0xFF0C0C0C),
        surfaceContainerHigh = Color(0xFF111111),
        surfaceContainerHighest = Color(0xFF171717),
        outline = Color.White.copy(alpha = 0.08f),
        dividerLine = Color.White.copy(alpha = 0.08f),
        windowDimming = Color.Black.copy(alpha = 0.72f),
        sliderBackground = Color.White.copy(alpha = 0.12f)
    )
}
