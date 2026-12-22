package com.box.app.ui.screen.settings
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.box.app.R

import com.box.app.data.ThemeMode
import com.box.app.data.ThemeColorSpecSetting
import com.box.app.data.ThemePaletteStyleSetting
import com.box.app.ui.theme.UiMode

data class ThemeLabActions(
    val onUiModeChange: (UiMode) -> Unit,
    val onThemeModeChange: (ThemeMode) -> Unit,
    val onPureBlackDarkThemeChange: (Boolean) -> Unit,
    val onMiuixMonetEnabledChange: (Boolean) -> Unit,
    val onAccentColorChange: (Int) -> Unit,
    val onAccentUseDefaultChange: (Boolean) -> Unit,
    val onThemePaletteStyleChange: (ThemePaletteStyleSetting) -> Unit,
    val onThemeColorSpecChange: (ThemeColorSpecSetting) -> Unit,
    val onEnableBlurChange: (Boolean) -> Unit,
    val onEnableFloatingBottomBarChange: (Boolean) -> Unit,
    val onEnableFloatingBottomBarBlurChange: (Boolean) -> Unit,
    val onEnablePredictiveBackAnimationChange: (Boolean) -> Unit,
    val onPredictiveBackAnimationFollowEdgeChange: (Boolean) -> Unit,
    val onPageScaleChange: (Float) -> Unit,
)

val ThemeAccentPresets = listOf(
    0xFFF44336.toInt(),
    0xFFE91E63.toInt(),
    0xFF9C27B0.toInt(),
    0xFF673AB7.toInt(),
    0xFF3F51B5.toInt(),
    0xFF2196F3.toInt(),
    0xFF03A9F4.toInt(),
    0xFF00BCD4.toInt(),
    0xFF009688.toInt(),
    0xFF4FAF50.toInt(),
    0xFF8BC34A.toInt(),
    0xFFCDDC39.toInt(),
    0xFFFFEB3B.toInt(),
    0xFFFFC107.toInt(),
    0xFFFF9800.toInt(),
    0xFFFF5722.toInt(),
    0xFF795548.toInt(),
    0xFF9E9E9E.toInt(),
    0xFF607D8F.toInt(),
    0xFFFF9CA8.toInt(),
)

enum class ThemeAccentOption(
    val colorValue: Int?
) {
    Default(null),
    Red(0xFFF44336.toInt()),
    Pink(0xFFE91E63.toInt()),
    Purple(0xFF9C27B0.toInt()),
    DeepPurple(0xFF673AB7.toInt()),
    Indigo(0xFF3F51B5.toInt()),
    Blue(0xFF2196F3.toInt()),
    LightBlue(0xFF03A9F4.toInt()),
    Cyan(0xFF00BCD4.toInt()),
    Teal(0xFF009688.toInt()),
    Green(0xFF4FAF50.toInt()),
    LightGreen(0xFF8BC34A.toInt()),
    Lime(0xFFCDDC39.toInt()),
    Yellow(0xFFFFEB3B.toInt()),
    Amber(0xFFFFC107.toInt()),
    Orange(0xFFFF9800.toInt()),
    DeepOrange(0xFFFF5722.toInt()),
    Brown(0xFF795548.toInt()),
    Grey(0xFF9E9E9E.toInt()),
    BlueGrey(0xFF607D8F.toInt()),
    Rose(0xFFFF9CA8.toInt());

    companion object {
        fun fromColor(color: Int): ThemeAccentOption {
            return entries.firstOrNull { it.colorValue == color } ?: Green
        }
    }
}

@Composable
internal fun ThemeAccentOption.label(): String {
    return when (this) {
        ThemeAccentOption.Default -> stringResource(R.string.accent_default)
        ThemeAccentOption.Red -> stringResource(R.string.theme_accent_red)
        ThemeAccentOption.Pink -> stringResource(R.string.theme_accent_pink)
        ThemeAccentOption.Purple -> stringResource(R.string.theme_accent_purple)
        ThemeAccentOption.DeepPurple -> stringResource(R.string.theme_accent_deep_purple)
        ThemeAccentOption.Indigo -> stringResource(R.string.theme_accent_indigo)
        ThemeAccentOption.Blue -> stringResource(R.string.theme_accent_blue)
        ThemeAccentOption.LightBlue -> stringResource(R.string.theme_accent_light_blue)
        ThemeAccentOption.Cyan -> stringResource(R.string.theme_accent_cyan)
        ThemeAccentOption.Teal -> stringResource(R.string.theme_accent_teal)
        ThemeAccentOption.Green -> stringResource(R.string.theme_accent_green)
        ThemeAccentOption.LightGreen -> stringResource(R.string.theme_accent_light_green)
        ThemeAccentOption.Lime -> stringResource(R.string.theme_accent_lime)
        ThemeAccentOption.Yellow -> stringResource(R.string.theme_accent_yellow)
        ThemeAccentOption.Amber -> stringResource(R.string.theme_accent_amber)
        ThemeAccentOption.Orange -> stringResource(R.string.theme_accent_orange)
        ThemeAccentOption.DeepOrange -> stringResource(R.string.theme_accent_deep_orange)
        ThemeAccentOption.Brown -> stringResource(R.string.theme_accent_brown)
        ThemeAccentOption.Grey -> stringResource(R.string.theme_accent_grey)
        ThemeAccentOption.BlueGrey -> stringResource(R.string.theme_accent_blue_grey)
        ThemeAccentOption.Rose -> stringResource(R.string.theme_accent_rose)
    }
}
