package com.box.app.ui.screen.settings.miuix
import com.box.app.ui.screen.settings.*

import android.os.Build
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.add
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.BlendModeColorFilter
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.box.app.R
import com.box.app.data.AppSettings
import com.box.app.data.ThemeColorSpecSetting
import com.box.app.data.ThemeMode
import com.box.app.data.ThemePaletteStyleSetting
import com.box.app.data.effectiveForPaletteStyle
import com.box.app.data.supportedThemeColorSpecs
import com.box.app.ui.component.miuix.ScaleDialog
import com.box.app.ui.theme.LocalEnableBlur
import com.box.app.ui.theme.UiMode
import com.box.app.ui.theme.toMiuixColorSpec
import com.box.app.ui.theme.toMiuixPaletteStyle
import com.box.app.ui.util.miuixTopBarProgressiveBlur
import com.box.app.ui.util.miuixBlurSource
import com.box.app.ui.util.rememberMiuixBlurBackdrop
import top.yukonga.miuix.kmp.basic.BasicComponent
import com.box.app.ui.component.miuix.MiuixCard as Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.DropdownArrowEndAction
import top.yukonga.miuix.kmp.basic.DropdownColors
import top.yukonga.miuix.kmp.basic.DropdownDefaults
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.ListPopupColumn
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.PopupPositionProvider
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.SliderDefaults
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TopAppBar
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Back
import top.yukonga.miuix.kmp.icon.basic.Check
import top.yukonga.miuix.kmp.overlay.OverlayListPopup
import top.yukonga.miuix.kmp.preference.OverlayDropdownPreference
import top.yukonga.miuix.kmp.preference.SliderPreference
import top.yukonga.miuix.kmp.preference.SwitchPreference
import top.yukonga.miuix.kmp.theme.ColorSchemeMode
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.ThemeController
import top.yukonga.miuix.kmp.utils.overScrollVertical
import top.yukonga.miuix.kmp.utils.scrollEndHaptic

@Composable
fun ThemeSettingsMiuixScreen(
    settings: AppSettings,
    actions: ThemeLabActions,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scrollBehavior = MiuixScrollBehavior()
    val enableBlur = LocalEnableBlur.current
    val blurBackdrop = rememberMiuixBlurBackdrop(
        enabled = enableBlur,
        backgroundColor = MiuixTheme.colorScheme.surface
    )
    val blurActive = blurBackdrop != null
    var showScaleEditor by rememberSaveable { mutableStateOf(false) }
    var scaleDialogHoldDown by rememberSaveable { mutableStateOf(false) }
    var sliderValue by remember(settings.pageScale) { mutableFloatStateOf(settings.pageScale) }
    val cardColors = CardDefaults.defaultColors(
        color = MiuixTheme.colorScheme.surfaceContainer,
        contentColor = MiuixTheme.colorScheme.onSurfaceContainer
    )
    val colorSpecOptions = settings.themePaletteStyle.supportedThemeColorSpecs()
    val effectiveColorSpec = settings.themeColorSpec.effectiveForPaletteStyle(settings.themePaletteStyle)

    LaunchedEffect(showScaleEditor) {
        if (!showScaleEditor) {
            scaleDialogHoldDown = false
        }
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .background(MiuixTheme.colorScheme.surface),
        topBar = {
            Box(
                modifier = Modifier.miuixTopBarProgressiveBlur(
                    backdrop = blurBackdrop
                )
            ) {
                TopAppBar(
                    color = if (blurActive) Color.Transparent else MiuixTheme.colorScheme.surface,
                    title = stringResource(R.string.theme_settings_page_title),
                    navigationIcon = {
                        IconButton(
                            onClick = onBack
                        ) {
                            Icon(
                                imageVector = MiuixIcons.Back,
                                contentDescription = stringResource(R.string.back),
                                tint = MiuixTheme.colorScheme.onSurface
                            )
                        }
                    },
                    scrollBehavior = scrollBehavior
                )
            }
        },
        contentWindowInsets = WindowInsets.systemBars.add(WindowInsets.displayCutout)
            .only(WindowInsetsSides.Horizontal)
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .miuixBlurSource(blurBackdrop)
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxHeight()
                    .scrollEndHaptic()
                    .overScrollVertical()
                    .nestedScroll(scrollBehavior.nestedScrollConnection)
                    .padding(horizontal = 12.dp),
                contentPadding = innerPadding,
                verticalArrangement = Arrangement.spacedBy(12.dp),
                overscrollEffect = null
            ) {
                item {
                    Column(
                        modifier = Modifier.padding(vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = cardColors
                    ) {
                        Column {
                            OverlayDropdownPreference(
                                title = stringResource(R.string.ui_mode_title),
                                items = UiMode.entries.map { it.label() },
                                selectedIndex = UiMode.entries.indexOf(settings.uiMode).coerceAtLeast(0),
                                onSelectedIndexChange = { index ->
                                    actions.onUiModeChange(UiMode.entries[index])
                                }
                            )
                            OverlayDropdownPreference(
                                title = stringResource(R.string.theme_mode_title),
                                items = ThemeMode.entries.map { it.label() },
                                selectedIndex = ThemeMode.entries.indexOf(settings.themeMode).coerceAtLeast(0),
                                onSelectedIndexChange = { index ->
                                    actions.onThemeModeChange(ThemeMode.entries[index])
                                }
                            )
                        }
                    }

                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = cardColors
                    ) {
                        SwitchPreference(
                            title = stringResource(R.string.pure_black_title),
                            checked = settings.pureBlackDarkTheme,
                            onCheckedChange = actions.onPureBlackDarkThemeChange
                        )
                    }

                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = cardColors
                    ) {
                        Column {
                            SwitchPreference(
                                title = stringResource(R.string.miuix_monet_title),
                                checked = settings.miuixMonetEnabled,
                                onCheckedChange = actions.onMiuixMonetEnabledChange
                            )
                            AnimatedVisibility(visible = settings.miuixMonetEnabled) {
                                MiuixThemePaletteStylePreference(
                                    settings = settings,
                                    selectedStyle = settings.themePaletteStyle,
                                    onStyleSelected = actions.onThemePaletteStyleChange
                                )
                            }
                            AnimatedVisibility(visible = settings.miuixMonetEnabled) {
                                OverlayDropdownPreference(
                                    title = stringResource(R.string.theme_color_spec_title),
                                    items = colorSpecOptions.map { it.label() },
                                    selectedIndex = colorSpecOptions.indexOf(effectiveColorSpec).coerceAtLeast(0),
                                    onSelectedIndexChange = { index ->
                                        actions.onThemeColorSpecChange(colorSpecOptions[index])
                                    }
                                )
                            }
                            AnimatedVisibility(visible = settings.miuixMonetEnabled) {
                                MiuixThemeAccentPreference(
                                    settings = settings,
                                    selectedOption = settings.miuixAccentOption(),
                                    onAccentSelected = { option ->
                                        if (option.colorValue == null) {
                                            actions.onAccentUseDefaultChange(true)
                                        } else {
                                            actions.onAccentColorChange(option.colorValue)
                                        }
                                    }
                                )
                            }
                        }
                    }

                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = cardColors
                    ) {
                        Column {
                            SwitchPreference(
                                title = stringResource(R.string.blur_title),
                                checked = settings.enableBlur,
                                onCheckedChange = actions.onEnableBlurChange
                            )
                            SwitchPreference(
                                title = stringResource(R.string.floating_bar_title),
                                checked = settings.enableFloatingBottomBar,
                                onCheckedChange = actions.onEnableFloatingBottomBarChange
                            )
                            AnimatedVisibility(visible = settings.enableFloatingBottomBar) {
                                SwitchPreference(
                                    title = stringResource(R.string.floating_bar_blur_title),
                                    checked = settings.enableFloatingBottomBarBlur,
                                    onCheckedChange = actions.onEnableFloatingBottomBarBlurChange
                                )
                            }
                        }
                    }

                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = cardColors
                        ) {
                            Column {
                                SwitchPreference(
                                    title = stringResource(R.string.predictive_back_animation_title),
                                    checked = settings.enablePredictiveBackAnimation,
                                    onCheckedChange = actions.onEnablePredictiveBackAnimationChange
                                )
                                AnimatedVisibility(visible = settings.enablePredictiveBackAnimation) {
                                    SwitchPreference(
                                        title = stringResource(R.string.predictive_back_follow_edge_title),
                                        checked = settings.predictiveBackAnimationFollowEdge,
                                        onCheckedChange = actions.onPredictiveBackAnimationFollowEdgeChange
                                    )
                                }
                            }
                        }
                    }
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = cardColors
                    ) {
                        SliderPreference(
                            value = sliderValue,
                            onValueChange = { sliderValue = it },
                            title = stringResource(R.string.page_scale_title),
                            valueText = "${(sliderValue * 100).toInt()}%",
                            onClick = {
                                showScaleEditor = true
                                scaleDialogHoldDown = true
                            },
                            holdDownState = scaleDialogHoldDown,
                            onValueChangeFinished = {
                                actions.onPageScaleChange(sliderValue)
                            },
                            valueRange = 0.8f..1.2f,
                            showKeyPoints = true,
                            keyPoints = listOf(0.8f, 0.9f, 1f, 1.1f, 1.2f),
                            magnetThreshold = 0.01f,
                            hapticEffect = SliderDefaults.SliderHapticEffect.Step
                        )
                    }

                    ScaleDialog(
                        show = showScaleEditor,
                        onDismissRequest = { showScaleEditor = false },
                        scaleState = { settings.pageScale },
                        onScaleChange = { actions.onPageScaleChange(it) }
                    )
                    }
                }
            }
        }
    }
}

private fun AppSettings.miuixAccentOption(): ThemeAccentOption {
    return if (accentUseDefault) {
        ThemeAccentOption.Default
    } else {
        ThemeAccentOption.fromColor(accentColor)
    }
}

@Composable
private fun MiuixThemeAccentPreference(
    settings: AppSettings,
    selectedOption: ThemeAccentOption,
    onAccentSelected: (ThemeAccentOption) -> Unit
) {
    val options = ThemeAccentOption.entries
    val selectedIndex = options.indexOf(selectedOption).coerceAtLeast(0)
    val selectedLabel = selectedOption.label()
    val hapticFeedback = LocalHapticFeedback.current
    val dropdownColors = DropdownDefaults.dropdownColors()
    var expanded by rememberSaveable { mutableStateOf(false) }
    var holdDown by rememberSaveable { mutableStateOf(false) }
    val actionColor = MiuixTheme.colorScheme.onSurfaceVariantActions

    BasicComponent(
        title = stringResource(R.string.accent_title),
        endActions = {
            MiuixThemeAccentPreview(
                settings = settings,
                option = selectedOption,
                modifier = Modifier
                    .align(Alignment.CenterVertically)
                    .padding(end = 8.dp)
            )
            Text(
                text = selectedLabel,
                modifier = Modifier
                    .padding(end = 8.dp)
                    .align(Alignment.CenterVertically)
                    .weight(1f, fill = false),
                fontSize = MiuixTheme.textStyles.body2.fontSize,
                color = actionColor,
                textAlign = TextAlign.End
            )
            DropdownArrowEndAction(actionColor = actionColor)
            MiuixThemeAccentPopup(
                settings = settings,
                options = options,
                selectedIndex = selectedIndex,
                expanded = expanded,
                dropdownColors = dropdownColors,
                onDismiss = { expanded = false },
                onDismissFinished = { holdDown = false },
                onAccentSelected = { option ->
                    hapticFeedback.performHapticFeedback(HapticFeedbackType.Confirm)
                    onAccentSelected(option)
                    expanded = false
                }
            )
        },
        onClick = {
            expanded = !expanded
            if (expanded) {
                holdDown = true
                hapticFeedback.performHapticFeedback(HapticFeedbackType.ContextClick)
            }
        },
        holdDownState = holdDown
    )
}

@Composable
private fun MiuixThemeAccentPopup(
    settings: AppSettings,
    options: List<ThemeAccentOption>,
    selectedIndex: Int,
    expanded: Boolean,
    dropdownColors: DropdownColors,
    onDismiss: () -> Unit,
    onDismissFinished: () -> Unit,
    onAccentSelected: (ThemeAccentOption) -> Unit
) {
    OverlayListPopup(
        show = expanded,
        alignment = PopupPositionProvider.Align.End,
        onDismissRequest = onDismiss,
        onDismissFinished = onDismissFinished
    ) {
        ListPopupColumn {
            options.forEachIndexed { index, option ->
                key(option) {
                    MiuixThemeAccentDropdownItem(
                        settings = settings,
                        option = option,
                        optionSize = options.size,
                        isSelected = selectedIndex == index,
                        index = index,
                        dropdownColors = dropdownColors,
                        onClick = { onAccentSelected(option) }
                    )
                }
            }
        }
    }
}

@Composable
private fun MiuixThemeAccentDropdownItem(
    settings: AppSettings,
    option: ThemeAccentOption,
    optionSize: Int,
    isSelected: Boolean,
    index: Int,
    dropdownColors: DropdownColors,
    onClick: () -> Unit
) {
    val additionalTopPadding = if (index == 0) 20.dp else 12.dp
    val additionalBottomPadding = if (index == optionSize - 1) 20.dp else 12.dp
    val textColor = if (isSelected) {
        dropdownColors.selectedContentColor
    } else {
        dropdownColors.contentColor
    }
    val backgroundColor = if (isSelected) {
        dropdownColors.selectedContainerColor
    } else {
        dropdownColors.containerColor
    }
    val checkColor = if (isSelected) {
        dropdownColors.selectedContentColor
    } else {
        Color.Transparent
    }
    val checkColorFilter = remember(checkColor) {
        BlendModeColorFilter(checkColor, BlendMode.SrcIn)
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .drawBehind { drawRect(backgroundColor) }
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp)
            .padding(
                top = additionalTopPadding,
                bottom = additionalBottomPadding
            )
    ) {
        Text(
            modifier = Modifier.widthIn(max = 200.dp),
            text = option.label(),
            fontSize = MiuixTheme.textStyles.body1.fontSize,
            fontWeight = FontWeight.Medium,
            color = textColor
        )
        Row(
            modifier = Modifier.padding(start = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            MiuixThemeAccentPreview(
                settings = settings,
                option = option
            )
            Image(
                modifier = Modifier.size(20.dp),
                imageVector = MiuixIcons.Basic.Check,
                colorFilter = checkColorFilter,
                contentDescription = null
            )
        }
    }
}

@Composable
private fun MiuixThemePaletteStylePreference(
    settings: AppSettings,
    selectedStyle: ThemePaletteStyleSetting,
    onStyleSelected: (ThemePaletteStyleSetting) -> Unit
) {
    val styles = ThemePaletteStyleSetting.entries
    val selectedIndex = styles.indexOf(selectedStyle).coerceAtLeast(0)
    val selectedLabel = selectedStyle.label()
    val hapticFeedback = LocalHapticFeedback.current
    val dropdownColors = DropdownDefaults.dropdownColors()
    var expanded by rememberSaveable { mutableStateOf(false) }
    var holdDown by rememberSaveable { mutableStateOf(false) }
    val actionColor = MiuixTheme.colorScheme.onSurfaceVariantActions

    BasicComponent(
        title = stringResource(R.string.theme_color_style_title),
        endActions = {
            MiuixThemePaletteStylePreview(
                settings = settings,
                style = selectedStyle,
                modifier = Modifier
                    .align(Alignment.CenterVertically)
                    .padding(end = 8.dp)
            )
            Text(
                text = selectedLabel,
                modifier = Modifier
                    .padding(end = 8.dp)
                    .align(Alignment.CenterVertically)
                    .weight(1f, fill = false),
                fontSize = MiuixTheme.textStyles.body2.fontSize,
                color = actionColor,
                textAlign = TextAlign.End
            )
            DropdownArrowEndAction(actionColor = actionColor)
            MiuixThemePaletteStylePopup(
                settings = settings,
                styles = styles,
                selectedIndex = selectedIndex,
                expanded = expanded,
                dropdownColors = dropdownColors,
                onDismiss = { expanded = false },
                onDismissFinished = { holdDown = false },
                onStyleSelected = { style ->
                    hapticFeedback.performHapticFeedback(HapticFeedbackType.Confirm)
                    onStyleSelected(style)
                    expanded = false
                }
            )
        },
        onClick = {
            expanded = !expanded
            if (expanded) {
                holdDown = true
                hapticFeedback.performHapticFeedback(HapticFeedbackType.ContextClick)
            }
        },
        holdDownState = holdDown
    )
}

@Composable
private fun MiuixThemePaletteStylePopup(
    settings: AppSettings,
    styles: List<ThemePaletteStyleSetting>,
    selectedIndex: Int,
    expanded: Boolean,
    dropdownColors: DropdownColors,
    onDismiss: () -> Unit,
    onDismissFinished: () -> Unit,
    onStyleSelected: (ThemePaletteStyleSetting) -> Unit
) {
    OverlayListPopup(
        show = expanded,
        alignment = PopupPositionProvider.Align.End,
        onDismissRequest = onDismiss,
        onDismissFinished = onDismissFinished
    ) {
        ListPopupColumn {
            styles.forEachIndexed { index, style ->
                key(style) {
                    MiuixThemePaletteStyleDropdownItem(
                        settings = settings,
                        style = style,
                        optionSize = styles.size,
                        isSelected = selectedIndex == index,
                        index = index,
                        dropdownColors = dropdownColors,
                        onClick = { onStyleSelected(style) }
                    )
                }
            }
        }
    }
}

@Composable
private fun MiuixThemePaletteStyleDropdownItem(
    settings: AppSettings,
    style: ThemePaletteStyleSetting,
    optionSize: Int,
    isSelected: Boolean,
    index: Int,
    dropdownColors: DropdownColors,
    onClick: () -> Unit
) {
    val additionalTopPadding = if (index == 0) 20.dp else 12.dp
    val additionalBottomPadding = if (index == optionSize - 1) 20.dp else 12.dp
    val textColor = if (isSelected) {
        dropdownColors.selectedContentColor
    } else {
        dropdownColors.contentColor
    }
    val backgroundColor = if (isSelected) {
        dropdownColors.selectedContainerColor
    } else {
        dropdownColors.containerColor
    }
    val checkColor = if (isSelected) {
        dropdownColors.selectedContentColor
    } else {
        Color.Transparent
    }
    val checkColorFilter = remember(checkColor) {
        BlendModeColorFilter(checkColor, BlendMode.SrcIn)
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .drawBehind { drawRect(backgroundColor) }
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp)
            .padding(
                top = additionalTopPadding,
                bottom = additionalBottomPadding
            )
    ) {
        Text(
            modifier = Modifier.widthIn(max = 200.dp),
            text = style.label(),
            fontSize = MiuixTheme.textStyles.body1.fontSize,
            fontWeight = FontWeight.Medium,
            color = textColor
        )
        Row(
            modifier = Modifier.padding(start = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            MiuixThemePaletteStylePreview(
                settings = settings,
                style = style
            )
            Image(
                modifier = Modifier.size(20.dp),
                imageVector = MiuixIcons.Basic.Check,
                colorFilter = checkColorFilter,
                contentDescription = null
            )
        }
    }
}

@Composable
private fun MiuixThemePaletteStylePreview(
    settings: AppSettings,
    style: ThemePaletteStyleSetting,
    modifier: Modifier = Modifier,
    accentOption: ThemeAccentOption = settings.miuixAccentOption()
) {
    val darkTheme = when (settings.themeMode) {
        ThemeMode.System -> isSystemInDarkTheme()
        ThemeMode.Light -> false
        ThemeMode.Dark -> true
    }
    val accentSeedColor = accentOption.colorValue
    val keyColor = when {
        accentSeedColor != null -> Color(accentSeedColor)
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> colorResource(id = android.R.color.system_accent1_500)
        else -> Color(settings.accentColor)
    }
    val colorSpec = settings.themeColorSpec.effectiveForPaletteStyle(style)
    val controller = remember(style, colorSpec, darkTheme, keyColor) {
        ThemeController(
            colorSchemeMode = if (darkTheme) {
                ColorSchemeMode.MonetDark
            } else {
                ColorSchemeMode.MonetLight
            },
            keyColor = keyColor,
            isDark = darkTheme,
            paletteStyle = style.toMiuixPaletteStyle(),
            colorSpec = colorSpec.toMiuixColorSpec()
        )
    }
    val colorScheme = controller.currentColors()
    val previewColors = remember(colorScheme) {
        listOf(
            colorScheme.primary,
            colorScheme.secondary,
            colorScheme.tertiaryContainer
        )
    }

    Row(
        modifier = modifier.width(42.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        previewColors.forEach { color ->
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(color)
            )
        }
    }
}

@Composable
private fun MiuixThemeAccentPreview(
    settings: AppSettings,
    option: ThemeAccentOption,
    modifier: Modifier = Modifier
) {
    MiuixThemePaletteStylePreview(
        settings = settings,
        style = settings.themePaletteStyle,
        modifier = modifier,
        accentOption = option
    )
}

@Composable
private fun UiMode.label(): String {
    return when (this) {
        UiMode.Material -> stringResource(R.string.ui_mode_material)
        UiMode.Miuix -> stringResource(R.string.ui_mode_miuix)
    }
}

@Composable
private fun ThemeMode.label(): String {
    return when (this) {
        ThemeMode.System -> stringResource(R.string.theme_mode_system)
        ThemeMode.Light -> stringResource(R.string.theme_mode_light)
        ThemeMode.Dark -> stringResource(R.string.theme_mode_dark)
    }
}

@Composable
private fun ThemePaletteStyleSetting.label(): String {
    return when (this) {
        ThemePaletteStyleSetting.TonalSpot -> stringResource(R.string.theme_color_style_tonal_spot)
        ThemePaletteStyleSetting.Neutral -> stringResource(R.string.theme_color_style_neutral)
        ThemePaletteStyleSetting.Vibrant -> stringResource(R.string.theme_color_style_vibrant)
        ThemePaletteStyleSetting.Expressive -> stringResource(R.string.theme_color_style_expressive)
        ThemePaletteStyleSetting.Rainbow -> stringResource(R.string.theme_color_style_rainbow)
        ThemePaletteStyleSetting.FruitSalad -> stringResource(R.string.theme_color_style_fruit_salad)
        ThemePaletteStyleSetting.Monochrome -> stringResource(R.string.theme_color_style_monochrome)
        ThemePaletteStyleSetting.Fidelity -> stringResource(R.string.theme_color_style_fidelity)
        ThemePaletteStyleSetting.Content -> stringResource(R.string.theme_color_style_content)
    }
}

@Composable
private fun ThemeColorSpecSetting.label(): String {
    return when (this) {
        ThemeColorSpecSetting.Spec2021 -> stringResource(R.string.theme_color_spec_2021)
        ThemeColorSpecSetting.Spec2025 -> stringResource(R.string.theme_color_spec_2025)
    }
}
