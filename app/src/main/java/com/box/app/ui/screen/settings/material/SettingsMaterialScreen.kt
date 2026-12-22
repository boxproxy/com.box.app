package com.box.app.ui.screen.settings.material
import com.box.app.ui.screen.settings.*

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.clickable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.Web
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.LargeFlexibleTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.box.app.BuildVariantConfig
import com.box.app.R
import com.box.app.data.AppLanguage
import com.box.app.data.HomePanelEntryMode
import com.box.app.ui.component.material.MaterialExpressiveDropdownMenuGroup
import com.box.app.ui.component.material.MaterialExpressiveSelectableDropdownMenuItem
import com.box.app.ui.component.material.MaterialSegmentedDropdownItem
import com.box.app.ui.component.material.MaterialSegmentedGroup
import com.box.app.ui.component.material.MaterialSegmentedItem
import com.box.app.ui.component.material.materialMonetPageContainerColor
import com.box.app.ui.component.material.materialMonetTopAppBarBlur
import com.box.app.ui.component.material.materialMonetBlurSource
import com.box.app.ui.component.material.MaterialSegmentedSwitchItem

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SettingsMaterialScreen(
    appLanguage: AppLanguage,
    homePanelEntryMode: HomePanelEntryMode,
    autoStartEnabled: Boolean,
    acceleratedDownloadEnabled: Boolean,
    acceleratedDownloadPrefix: String,
    notificationsEnabled: Boolean,
    openPanelOnLaunch: Boolean,
    showProxySelectorBottomBarItem: Boolean,
    onAppLanguageChange: (AppLanguage) -> Unit,
    onHomePanelEntryModeChange: (HomePanelEntryMode) -> Unit,
    onAutoStartChange: (Boolean) -> Unit,
    onAcceleratedDownloadChange: (Boolean) -> Unit,
    onAcceleratedDownloadPrefixChange: (String) -> Unit,
    onNotificationsEnabledChange: (Boolean) -> Unit,
    onOpenPanelOnLaunchChange: (Boolean) -> Unit,
    onShowProxySelectorBottomBarItemChange: (Boolean) -> Unit,
    onOpenThemeSettings: () -> Unit,
    onOpenNotificationSettings: () -> Unit,
    onBackupSettings: () -> Unit,
    onRestoreSettings: () -> Unit,
    onOpenProxyConfig: () -> Unit,
    onOpenOtherProxyConfig: () -> Unit,
    onOpenAbout: () -> Unit,
    bottomPadding: Dp = 0.dp,
    sideRailActive: Boolean = false
) {
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(rememberTopAppBarState())
    val scrollState = rememberSaveable(saver = ScrollState.Saver) {
        ScrollState(initial = 0)
    }
    var showLanguageMenu by remember { mutableStateOf(false) }
    var showHomePanelEntryMenu by remember { mutableStateOf(false) }
    var showBackupRestoreDialog by rememberSaveable { mutableStateOf(false) }
    val acceleratedDownloadPrefixState = rememberTextFieldState(initialText = acceleratedDownloadPrefix)
    val currentAcceleratedDownloadPrefix by rememberUpdatedState(acceleratedDownloadPrefix)
    val topBarInsetsSides = if (sideRailActive) {
        WindowInsetsSides.Top + WindowInsetsSides.End
    } else {
        WindowInsetsSides.Top + WindowInsetsSides.Horizontal
    }
    val contentInsetsSides = if (sideRailActive) {
        WindowInsetsSides.Top + WindowInsetsSides.End
    } else {
        WindowInsetsSides.Top + WindowInsetsSides.Horizontal
    }
    val layoutDirection = LocalLayoutDirection.current
    LaunchedEffect(acceleratedDownloadPrefix) {
        if (acceleratedDownloadPrefixState.text.toString() != acceleratedDownloadPrefix) {
            acceleratedDownloadPrefixState.setTextAndPlaceCursorAtEnd(acceleratedDownloadPrefix)
        }
    }
    LaunchedEffect(acceleratedDownloadPrefixState) {
        snapshotFlow { acceleratedDownloadPrefixState.text.toString() }.collect { value ->
            if (value != currentAcceleratedDownloadPrefix) {
                onAcceleratedDownloadPrefixChange(value)
            }
        }
    }

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .background(materialMonetPageContainerColor()),
        containerColor = materialMonetPageContainerColor(),
        topBar = {
            LargeFlexibleTopAppBar(
                modifier = Modifier.materialMonetTopAppBarBlur(),
                title = { Text(stringResource(R.string.page_settings_title)) },
                colors = com.box.app.ui.component.material.materialMonetTopAppBarColors(),
                windowInsets = WindowInsets.safeDrawing.only(topBarInsetsSides),
                scrollBehavior = scrollBehavior
            )
        },
        contentWindowInsets = WindowInsets.safeDrawing.only(contentInsetsSides)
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
                    .verticalScroll(scrollState)
                    .padding(
                        PaddingValues(
                            start = paddingValues.calculateStartPadding(layoutDirection) + 16.dp,
                            top = paddingValues.calculateTopPadding() + 8.dp,
                            end = paddingValues.calculateEndPadding(layoutDirection) + 16.dp,
                            bottom = paddingValues.calculateBottomPadding() + 8.dp
                        )
                    ),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
            MaterialSegmentedGroup(
                modifier = Modifier.fillMaxWidth(),
                content = listOf(
                    {
                        MaterialSettingsItem(
                            icon = Icons.Rounded.Tune,
                            title = stringResource(R.string.proxy_config_title),
                            summary = stringResource(R.string.proxy_config_subtitle),
                            onClick = onOpenProxyConfig
                        )
                    },
                    {
                        MaterialSettingsItem(
                            icon = Icons.Rounded.Dns,
                            title = stringResource(R.string.other_proxy_config_title),
                            summary = stringResource(R.string.other_proxy_config_subtitle),
                            onClick = onOpenOtherProxyConfig
                        )
                    }
                )
            )

            MaterialSegmentedGroup(
                modifier = Modifier.fillMaxWidth(),
                content = listOf(
                    {
                        MaterialSegmentedDropdownItem(
                            icon = Icons.Rounded.Translate,
                            title = stringResource(R.string.language_title),
                            summary = stringResource(R.string.language_subtitle),
                            selectedText = appLanguage.label(),
                            expanded = showLanguageMenu,
                            onExpandedChange = { showLanguageMenu = it }
                        ) {
                            MaterialExpressiveDropdownMenuGroup {
                                AppLanguage.entries.forEachIndexed { index, language ->
                                    MaterialExpressiveSelectableDropdownMenuItem(
                                        selected = appLanguage == language,
                                        itemIndex = index,
                                        itemCount = AppLanguage.entries.size,
                                        text = { Text(language.label()) },
                                        onClick = {
                                            onAppLanguageChange(language)
                                            showLanguageMenu = false
                                        }
                                    )
                                }
                            }
                        }
                    },
                    {
                        MaterialSettingsItem(
                            icon = Icons.Rounded.Palette,
                            title = stringResource(R.string.theme_settings_entry_title),
                            summary = stringResource(R.string.theme_settings_entry_subtitle),
                            onClick = onOpenThemeSettings
                        )
                    },
                        {
                            MaterialSettingsItem(
                                icon = Icons.Rounded.Backup,
                                title = stringResource(R.string.settings_backup_restore_title),
                                summary = stringResource(R.string.settings_backup_restore_subtitle),
                                onClick = { showBackupRestoreDialog = true }
                            )
                        }
                    )
                )

            if (BuildVariantConfig.supportsBootAutoStartSetting ||
                BuildVariantConfig.supportsAcceleratedDownloadSetting
            ) {
                MaterialSegmentedGroup(
                    modifier = Modifier
                        .fillMaxWidth()
                        .animateContentSize(),
                    content = buildList<@Composable () -> Unit> {
                        if (BuildVariantConfig.supportsBootAutoStartSetting) {
                            add {
                                MaterialSegmentedSwitchItem(
                                    icon = Icons.Rounded.PowerSettingsNew,
                                    title = stringResource(R.string.service_auto_start_title),
                                    summary = stringResource(R.string.service_auto_start_subtitle),
                                    checked = autoStartEnabled,
                                    onCheckedChange = onAutoStartChange
                                )
                            }
                        }
                        if (BuildVariantConfig.supportsAcceleratedDownloadSetting) {
                            add {
                                MaterialSegmentedSwitchItem(
                                    icon = Icons.Rounded.Download,
                                    title = stringResource(R.string.service_accelerated_download_title),
                                    summary = stringResource(R.string.service_accelerated_download_subtitle),
                                    checked = acceleratedDownloadEnabled,
                                    onCheckedChange = onAcceleratedDownloadChange
                                )
                            }
                            if (acceleratedDownloadEnabled) {
                                add {
                                    MaterialSegmentedInputItem(
                                        state = acceleratedDownloadPrefixState,
                                        label = stringResource(R.string.service_accelerated_download_prefix_title),
                                        placeholder = stringResource(R.string.service_accelerated_download_prefix_hint)
                                    )
                                }
                            }
                        }
                    }
                )
            }

            MaterialSegmentedGroup(
                modifier = Modifier
                    .fillMaxWidth()
                    .animateContentSize(),
                content = buildList<@Composable () -> Unit> {
                    add {
                        MaterialSegmentedSwitchItem(
                            icon = Icons.Rounded.Notifications,
                            title = stringResource(R.string.settings_notifications_title),
                            summary = stringResource(R.string.settings_notifications_subtitle),
                            checked = notificationsEnabled,
                            onCheckedChange = onNotificationsEnabledChange
                        )
                    }
                    if (notificationsEnabled) {
                        add {
                            MaterialSettingsItem(
                                icon = Icons.Rounded.BarChart,
                                title = stringResource(R.string.notification_settings_entry_title),
                                summary = stringResource(R.string.notification_settings_entry_subtitle),
                                onClick = onOpenNotificationSettings
                            )
                        }
                    }
                    add {
                        MaterialSegmentedSwitchItem(
                            icon = Icons.Rounded.Public,
                            title = stringResource(R.string.settings_show_proxy_selector_tab_title),
                            summary = stringResource(R.string.settings_show_proxy_selector_tab_subtitle),
                            checked = showProxySelectorBottomBarItem,
                            onCheckedChange = onShowProxySelectorBottomBarItemChange
                        )
                    }
                    add {
                        MaterialSegmentedSwitchItem(
                            icon = Icons.Rounded.Web,
                            title = stringResource(R.string.settings_open_panel_on_launch_title),
                            summary = stringResource(R.string.settings_open_panel_on_launch_subtitle),
                            checked = openPanelOnLaunch,
                            onCheckedChange = onOpenPanelOnLaunchChange
                        )
                    }
                    if (openPanelOnLaunch) {
                        add {
                            MaterialSegmentedDropdownItem(
                                icon = Icons.Rounded.GridView,
                                title = stringResource(R.string.settings_launch_panel_entry_title),
                                summary = stringResource(R.string.settings_launch_panel_entry_subtitle),
                                selectedText = homePanelEntryMode.label(),
                                expanded = showHomePanelEntryMenu,
                                onExpandedChange = { showHomePanelEntryMenu = it }
                            ) {
                                MaterialExpressiveDropdownMenuGroup {
                                    HomePanelEntryMode.entries.forEachIndexed { index, mode ->
                                        MaterialExpressiveSelectableDropdownMenuItem(
                                            selected = homePanelEntryMode == mode,
                                            itemIndex = index,
                                            itemCount = HomePanelEntryMode.entries.size,
                                            text = { Text(mode.label()) },
                                            onClick = {
                                                onHomePanelEntryModeChange(mode)
                                                showHomePanelEntryMenu = false
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            )

            MaterialSegmentedGroup(
                modifier = Modifier.fillMaxWidth(),
                content = listOf(
                    {
                        MaterialSettingsItem(
                            icon = Icons.Rounded.Info,
                            title = stringResource(R.string.about_title),
                            onClick = onOpenAbout
                        )
                    }
                )
            )
            if (bottomPadding > 0.dp) {
                Spacer(modifier = Modifier.height(bottomPadding))
            }
            }
        }
    }

    SettingsMaterialBackupRestoreDialog(
        visible = showBackupRestoreDialog,
        onDismiss = { showBackupRestoreDialog = false },
        onBackup = {
            showBackupRestoreDialog = false
            onBackupSettings()
        },
        onRestore = {
            showBackupRestoreDialog = false
            onRestoreSettings()
        }
    )
}

@Composable
private fun MaterialSegmentedInputItem(
    state: androidx.compose.foundation.text.input.TextFieldState,
    label: String,
    placeholder: String
) {
    val scrollState = rememberScrollState()

    MaterialSegmentedItem(
        onClick = {},
        headlineContent = {
            OutlinedTextField(
                state = state,
                modifier = Modifier.fillMaxWidth(),
                label = { Text(label) },
                placeholder = { Text(placeholder) },
                lineLimits = TextFieldLineLimits.SingleLine,
                scrollState = scrollState,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = Color.Transparent,
                    unfocusedContainerColor = Color.Transparent,
                    disabledContainerColor = Color.Transparent
                )
            )
        }
    )
}

@Composable
private fun MaterialSettingsItem(
    icon: ImageVector,
    title: String,
    summary: String? = null,
    onClick: () -> Unit,
    trailing: @Composable (() -> Unit)? = {
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.outline
        )
    }
) {
    MaterialSegmentedItem(
        onClick = onClick,
        leadingContent = {
            Icon(
                imageVector = icon,
                contentDescription = null
            )
        },
        headlineContent = { Text(text = title) },
        supportingContent = summary?.let { { Text(text = it) } },
        trailingContent = trailing
    )
}

@Composable
private fun AppLanguage.label(): String = when (this) {
    AppLanguage.System -> stringResource(R.string.language_system)
    AppLanguage.SimplifiedChinese -> stringResource(R.string.language_zh_cn)
    AppLanguage.English -> stringResource(R.string.language_en)
}

@Composable
private fun HomePanelEntryMode.label(): String = when (this) {
    HomePanelEntryMode.ProxySelector -> stringResource(R.string.settings_home_panel_entry_proxy_selector)
    HomePanelEntryMode.WebUi -> stringResource(R.string.settings_home_panel_entry_webui)
}

@Composable
private fun SettingsMaterialBackupRestoreDialog(
    visible: Boolean,
    onDismiss: () -> Unit,
    onBackup: () -> Unit,
    onRestore: () -> Unit
) {
    if (!visible) return

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.settings_backup_restore_title)) },
        text = { Text(stringResource(R.string.settings_backup_restore_dialog_summary)) },
        confirmButton = {
            TextButton(onClick = onBackup) {
                Text(stringResource(R.string.settings_backup_action))
            }
        },
        dismissButton = {
            TextButton(onClick = onRestore) {
                Text(stringResource(R.string.settings_restore_action))
            }
        }
    )
}
