package com.box.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import android.os.Build
import com.box.app.data.AppSettings
import com.box.app.data.ThemeColorSpecSetting
import com.box.app.data.ThemeMode
import com.box.app.data.ThemePaletteStyleSetting
import com.materialkolor.PaletteStyle
import com.materialkolor.dynamiccolor.ColorSpec
import com.materialkolor.rememberDynamicColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme

@Composable
fun MaterialBoxAppTheme(
    settings: AppSettings,
    content: @Composable () -> Unit
) {
    val colorScheme = rememberMaterialBoxColorScheme(settings = settings)

    MaterialTheme(
        colorScheme = colorScheme,
        content = content
    )
}

@Composable
internal fun rememberMaterialBoxColorScheme(
    settings: AppSettings,
    paletteStyle: ThemePaletteStyleSetting = settings.themePaletteStyle,
    colorSpec: ThemeColorSpecSetting = settings.themeColorSpec,
    useSystemMonet: Boolean = settings.accentUseDefault,
    accentColor: Int = settings.accentColor
): ColorScheme {
    val context = LocalContext.current
    val darkTheme = when (settings.themeMode) {
        ThemeMode.System -> androidx.compose.foundation.isSystemInDarkTheme()
        ThemeMode.Light -> false
        ThemeMode.Dark -> true
    }

    val colorScheme = if (useSystemMonet && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val baseScheme = if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        if (
            paletteStyle == ThemePaletteStyleSetting.TonalSpot &&
            colorSpec == ThemeColorSpecSetting.Spec2021
        ) {
            rememberDynamicColorScheme(
                seedColor = Color.Unspecified,
                isDark = darkTheme,
                isAmoled = settings.pureBlackDarkTheme,
                primary = baseScheme.primary,
                secondary = baseScheme.secondary,
                tertiary = baseScheme.tertiary,
                neutral = baseScheme.surface,
                neutralVariant = baseScheme.surfaceVariant,
                error = baseScheme.error,
                style = paletteStyle.toMaterialPaletteStyle(),
                specVersion = colorSpec.toMaterialColorSpec()
            )
        } else {
            rememberDynamicColorScheme(
                seedColor = baseScheme.primary,
                isDark = darkTheme,
                isAmoled = settings.pureBlackDarkTheme,
                style = paletteStyle.toMaterialPaletteStyle(),
                specVersion = colorSpec.toMaterialColorSpec()
            )
        }
    } else {
        rememberDynamicColorScheme(
            seedColor = Color(accentColor),
            isDark = darkTheme,
            isAmoled = settings.pureBlackDarkTheme,
            style = paletteStyle.toMaterialPaletteStyle(),
            specVersion = colorSpec.toMaterialColorSpec()
        )
    }
    return if (darkTheme && settings.pureBlackDarkTheme) {
        colorScheme.withPureBlackBackground()
    } else {
        colorScheme
    }
}

private fun ColorScheme.withPureBlackBackground(): ColorScheme {
    return copy(
        background = Color.Black,
        surface = Color.Black,
        surfaceDim = Color.Black,
        surfaceContainerLowest = Color.Black,
        surfaceContainerLow = Color.Black,
        surfaceContainer = Color.Black,
        surfaceContainerHigh = Color.Black,
        surfaceContainerHighest = Color.Black
    )
}

internal fun ThemePaletteStyleSetting.toMaterialPaletteStyle(): PaletteStyle {
    return when (this) {
        ThemePaletteStyleSetting.TonalSpot -> PaletteStyle.TonalSpot
        ThemePaletteStyleSetting.Neutral -> PaletteStyle.Neutral
        ThemePaletteStyleSetting.Vibrant -> PaletteStyle.Vibrant
        ThemePaletteStyleSetting.Expressive -> PaletteStyle.Expressive
        ThemePaletteStyleSetting.Rainbow -> PaletteStyle.Rainbow
        ThemePaletteStyleSetting.FruitSalad -> PaletteStyle.FruitSalad
        ThemePaletteStyleSetting.Monochrome -> PaletteStyle.Monochrome
        ThemePaletteStyleSetting.Fidelity -> PaletteStyle.Fidelity
        ThemePaletteStyleSetting.Content -> PaletteStyle.Content
    }
}

internal fun ThemeColorSpecSetting.toMaterialColorSpec(): ColorSpec.SpecVersion {
    return when (this) {
        ThemeColorSpecSetting.Spec2021 -> ColorSpec.SpecVersion.SPEC_2021
        ThemeColorSpecSetting.Spec2025 -> ColorSpec.SpecVersion.SPEC_2025
    }
}
