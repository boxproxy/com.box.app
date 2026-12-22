package com.box.app.ui.screen.settings.material
import com.box.app.ui.screen.settings.*

import android.os.Build
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeFlexibleTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.box.app.R
import com.box.app.data.AppSettings
import com.box.app.data.ThemeColorSpecSetting
import com.box.app.data.ThemeMode
import com.box.app.data.ThemePaletteStyleSetting
import com.box.app.ui.component.material.MaterialExpressiveDropdownMenuGroup
import com.box.app.ui.component.material.MaterialExpressiveSelectableDropdownMenuItem
import com.box.app.ui.component.material.MaterialSegmentedDropdownItem
import com.box.app.ui.component.material.MaterialSegmentedGroup
import com.box.app.ui.component.material.MaterialSegmentedItem
import com.box.app.ui.component.material.MaterialSegmentedSurface
import com.box.app.ui.component.material.MaterialSegmentedSwitchItem
import com.box.app.ui.component.material.materialMonetPageContainerColor
import com.box.app.ui.component.material.materialMonetTopAppBarBlur
import com.box.app.ui.component.material.materialMonetBlurSource
import com.box.app.ui.theme.rememberMaterialBoxColorScheme
import com.box.app.ui.theme.UiMode

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ThemeSettingsMaterialScreen(
    settings: AppSettings,
    actions: ThemeLabActions,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(rememberTopAppBarState())

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .background(materialMonetPageContainerColor()),
        containerColor = materialMonetPageContainerColor(),
        topBar = {
            LargeFlexibleTopAppBar(
                modifier = Modifier.materialMonetTopAppBarBlur(),
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.back)
                        )
                    }
                },
                title = { Text(stringResource(R.string.theme_settings_page_title)) },
                colors = com.box.app.ui.component.material.materialMonetTopAppBarColors(),
                windowInsets = WindowInsets.safeDrawing.only(
                    WindowInsetsSides.Top + WindowInsetsSides.Horizontal
                ),
                scrollBehavior = scrollBehavior
            )
        },
        contentWindowInsets = WindowInsets.safeDrawing.only(
            WindowInsetsSides.Top + WindowInsetsSides.Horizontal
        )
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .materialMonetBlurSource()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .nestedScroll(scrollBehavior.nestedScrollConnection)
                    .verticalScroll(rememberScrollState())
                    .padding(
                        PaddingValues(
                            start = 16.dp,
                            top = paddingValues.calculateTopPadding() + 8.dp,
                            end = 16.dp,
                            bottom = paddingValues.calculateBottomPadding() + 8.dp
                        )
                    ),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
            MaterialSegmentedGroup(
                modifier = Modifier.fillMaxWidth(),
                content = listOf(
                    {
                        MaterialThemeDropdownItem(
                            title = stringResource(R.string.ui_mode_title),
                            selectedText = settings.uiMode.label(),
                            items = UiMode.entries,
                            itemText = { it.label() },
                            onItemSelected = actions.onUiModeChange
                        )
                    },
                    {
                        MaterialThemeDropdownItem(
                            title = stringResource(R.string.theme_mode_title),
                            selectedText = settings.themeMode.label(),
                            items = ThemeMode.entries,
                            itemText = { it.label() },
                            onItemSelected = actions.onThemeModeChange
                        )
                    }
                )
            )

            MaterialSegmentedGroup(
                modifier = Modifier.fillMaxWidth(),
                content = listOf(
                    {
                        MaterialSegmentedSwitchItem(
                            title = stringResource(R.string.pure_black_title),
                            checked = settings.pureBlackDarkTheme,
                            onCheckedChange = actions.onPureBlackDarkThemeChange
                        )
                    }
                )
            )

            MaterialSegmentedGroup(
                modifier = Modifier.fillMaxWidth(),
                content = listOf(
                    {
                        MaterialThemeDropdownItem(
                            title = stringResource(R.string.theme_color_style_title),
                            selectedText = settings.themePaletteStyle.label(),
                            items = ThemePaletteStyleSetting.entries,
                            itemText = { it.label() },
                            selectedLeadingContent = {
                                ThemePaletteStylePreview(
                                    settings = settings,
                                    style = settings.themePaletteStyle
                                )
                            },
                            itemLeadingContent = { style ->
                                ThemePaletteStylePreview(
                                    settings = settings,
                                    style = style
                                )
                            },
                            onItemSelected = actions.onThemePaletteStyleChange
                        )
                    },
                    {
                        MaterialThemeDropdownItem(
                            title = stringResource(R.string.theme_color_spec_title),
                            selectedText = settings.themeColorSpec.label(),
                            items = ThemeColorSpecSetting.entries,
                            itemText = { it.label() },
                            onItemSelected = actions.onThemeColorSpecChange
                        )
                    },
                    {
                        MaterialThemeDropdownItem(
                            title = stringResource(R.string.accent_title),
                            selectedText = accentColorLabel(settings.accentUseDefault, settings.accentColor),
                            items = ThemeAccentOption.entries,
                            itemText = { it.label() },
                            selectedLeadingContent = {
                                ThemeAccentPreview(
                                    settings = settings,
                                    option = selectedAccentOption(settings.accentUseDefault, settings.accentColor)
                                )
                            },
                            itemLeadingContent = { option ->
                                ThemeAccentPreview(
                                    settings = settings,
                                    option = option
                                )
                            },
                            onItemSelected = { option ->
                                if (option.colorValue == null) {
                                    actions.onAccentUseDefaultChange(true)
                                    return@MaterialThemeDropdownItem
                                }
                                val color = option.colorValue
                                actions.onAccentColorChange(color)
                            }
                        )
                    }
                )
            )

            MaterialSegmentedGroup(
                modifier = Modifier
                    .fillMaxWidth()
                    .animateContentSize(),
                content = buildList {
                    add {
                        MaterialSegmentedSwitchItem(
                            title = stringResource(R.string.blur_title),
                            checked = settings.enableBlur,
                            onCheckedChange = actions.onEnableBlurChange
                        )
                    }
                    add {
                        MaterialSegmentedSwitchItem(
                            title = stringResource(R.string.floating_bar_title),
                            checked = settings.enableFloatingBottomBar,
                            onCheckedChange = actions.onEnableFloatingBottomBarChange
                        )
                    }
                    if (settings.enableFloatingBottomBar) {
                        add {
                            MaterialSegmentedSwitchItem(
                                title = stringResource(R.string.floating_bar_blur_title),
                                checked = settings.enableFloatingBottomBarBlur,
                                onCheckedChange = actions.onEnableFloatingBottomBarBlurChange
                            )
                        }
                    }
                }
            )

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                MaterialSegmentedGroup(
                    modifier = Modifier.fillMaxWidth(),
                    content = buildList {
                        add {
                            MaterialSegmentedSwitchItem(
                                title = stringResource(R.string.predictive_back_animation_title),
                                checked = settings.enablePredictiveBackAnimation,
                                onCheckedChange = actions.onEnablePredictiveBackAnimationChange
                            )
                        }
                        if (settings.enablePredictiveBackAnimation) {
                            add {
                                MaterialSegmentedSwitchItem(
                                    title = stringResource(R.string.predictive_back_follow_edge_title),
                                    checked = settings.predictiveBackAnimationFollowEdge,
                                    onCheckedChange = actions.onPredictiveBackAnimationFollowEdgeChange
                                )
                            }
                        }
                    }
                )
            }
            MaterialTonalCard {
                var sliderValue by remember(settings.pageScale) {
                    mutableFloatStateOf(settings.pageScale)
                }

                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.page_scale_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "${(sliderValue * 100).toInt()}%",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Slider(
                        value = sliderValue,
                        onValueChange = {
                            sliderValue = snapPageScaleValue(
                                value = it,
                                keyPoints = PAGE_SCALE_KEY_POINTS,
                                threshold = PAGE_SCALE_MAGNET_THRESHOLD
                            )
                        },
                        onValueChangeFinished = {
                            actions.onPageScaleChange(sliderValue)
                        },
                        valueRange = 0.8f..1.2f,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
            }
        }
    }
}

@Composable
private fun MaterialTonalCard(
    content: @Composable ColumnScope.() -> Unit
) {
    MaterialSegmentedSurface {
        Column(content = content)
    }
}

private val PAGE_SCALE_KEY_POINTS = listOf(0.8f, 0.9f, 1f, 1.1f, 1.2f)
private const val PAGE_SCALE_MAGNET_THRESHOLD = 0.004f

private fun snapPageScaleValue(
    value: Float,
    keyPoints: List<Float>,
    threshold: Float
): Float {
    val nearest = keyPoints.minByOrNull { kotlin.math.abs(value - it) } ?: return value
    return if (kotlin.math.abs(value - nearest) <= threshold) nearest else value
}

@Composable
private fun <T> MaterialThemeDropdownItem(
    title: String,
    selectedText: String,
    items: List<T>,
    itemText: @Composable (T) -> String,
    onItemSelected: (T) -> Unit,
    icon: ImageVector? = null,
    summary: String? = null,
    selectedLeadingContent: (@Composable () -> Unit)? = null,
    itemLeadingContent: @Composable (T) -> Unit = {}
) {
    var expanded by remember { mutableStateOf(false) }

    MaterialSegmentedDropdownItem(
        title = title,
        selectedText = selectedText,
        expanded = expanded,
        onExpandedChange = { expanded = it },
        summary = summary,
        icon = icon,
        selectedLeadingContent = selectedLeadingContent
    ) {
        MaterialExpressiveDropdownMenuGroup {
            items.forEachIndexed { index, item ->
                MaterialExpressiveSelectableDropdownMenuItem(
                    selected = itemText(item) == selectedText,
                    itemIndex = index,
                    itemCount = items.size,
                    text = {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            itemLeadingContent(item)
                            Text(text = itemText(item))
                        }
                    },
                    onClick = {
                        expanded = false
                        onItemSelected(item)
                    }
                )
            }
        }
    }
}

@Composable
private fun ThemePaletteStylePreview(
    settings: AppSettings,
    style: ThemePaletteStyleSetting,
    modifier: Modifier = Modifier,
    useSystemMonet: Boolean = settings.accentUseDefault,
    accentColor: Int = settings.accentColor
) {
    val colorScheme = rememberMaterialBoxColorScheme(
        settings = settings,
        paletteStyle = style,
        colorSpec = settings.themeColorSpec,
        useSystemMonet = useSystemMonet,
        accentColor = accentColor
    )
    val previewColors = remember(colorScheme) {
        listOf(
            colorScheme.primary,
            colorScheme.secondary,
            colorScheme.tertiary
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
private fun ThemeAccentPreview(
    settings: AppSettings,
    option: ThemeAccentOption,
    modifier: Modifier = Modifier
) {
    ThemePaletteStylePreview(
        settings = settings,
        style = settings.themePaletteStyle,
        modifier = modifier,
        useSystemMonet = option.colorValue == null,
        accentColor = option.colorValue ?: AppSettings.DEFAULT_ACCENT_COLOR
    )
}


@Composable
private fun accentColorLabel(useDefault: Boolean, selectedColor: Int): String {
    return if (useDefault) {
        stringResource(R.string.accent_default)
    } else {
        ThemeAccentOption.fromColor(selectedColor).label()
    }
}

private fun selectedAccentOption(useDefault: Boolean, selectedColor: Int): ThemeAccentOption {
    return if (useDefault) {
        ThemeAccentOption.Default
    } else {
        ThemeAccentOption.fromColor(selectedColor)
    }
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
