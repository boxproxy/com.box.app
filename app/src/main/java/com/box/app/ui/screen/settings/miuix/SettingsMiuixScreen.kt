package com.box.app.ui.screen.settings.miuix
import com.box.app.ui.screen.settings.*

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.add
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.box.app.BuildVariantConfig
import com.box.app.R
import com.box.app.data.AppLanguage
import com.box.app.data.HomePanelEntryMode
import com.box.app.ui.component.miuix.MiuixPreferenceStartIcon
import com.box.app.ui.theme.LocalEnableBlur
import com.box.app.ui.util.miuixTopBarProgressiveBlur
import com.box.app.ui.util.miuixBlurSource
import com.box.app.ui.util.rememberMiuixBlurBackdrop
import com.box.app.ui.component.miuix.MiuixCard as Card
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.RadioButton
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.TopAppBar
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Backup
import top.yukonga.miuix.kmp.icon.extended.ChevronForward
import top.yukonga.miuix.kmp.icon.extended.Download
import top.yukonga.miuix.kmp.icon.extended.Info
import top.yukonga.miuix.kmp.icon.extended.Link
import top.yukonga.miuix.kmp.icon.extended.Sidebar
import top.yukonga.miuix.kmp.icon.extended.Theme
import top.yukonga.miuix.kmp.icon.extended.Translate
import top.yukonga.miuix.kmp.icon.extended.Tune
import top.yukonga.miuix.kmp.overlay.OverlayDialog
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.preference.OverlayDropdownPreference
import top.yukonga.miuix.kmp.preference.SwitchPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.overScrollVertical
import top.yukonga.miuix.kmp.utils.scrollEndHaptic

@Composable
fun SettingsMiuixScreen(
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
    bottomPadding: Dp = 0.dp
) {
    val scrollBehavior = MiuixScrollBehavior()
    val enableBlur = LocalEnableBlur.current
    val blurBackdrop = rememberMiuixBlurBackdrop(
        enabled = enableBlur,
        backgroundColor = MiuixTheme.colorScheme.surface
    )
    val blurActive = blurBackdrop != null
    var showBackupRestoreDialog by rememberSaveable { mutableStateOf(false) }
    val acceleratedDownloadPrefixState = rememberTextFieldState(initialText = acceleratedDownloadPrefix)
    val currentAcceleratedDownloadPrefix by rememberUpdatedState(acceleratedDownloadPrefix)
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
            .background(MiuixTheme.colorScheme.surface),
        topBar = {
            Box(
                modifier = Modifier.miuixTopBarProgressiveBlur(
                    backdrop = blurBackdrop
                )
            ) {
                TopAppBar(
                    color = if (blurActive) Color.Transparent else MiuixTheme.colorScheme.surface,
                    title = stringResource(R.string.page_settings_title),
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
                overscrollEffect = null
            ) {
                item {
                    Card(
                        modifier = Modifier
                            .padding(top = 12.dp)
                            .padding(bottom = 12.dp)
                            .fillMaxWidth()
                    ) {
                        ArrowPreference(
                            title = stringResource(R.string.proxy_config_title),
                            summary = stringResource(R.string.proxy_config_subtitle),
                            startAction = {
                                MiuixPreferenceStartIcon(
                                    imageVector = MiuixIcons.Tune,
                                    contentDescription = null
                                )
                            },
                            onClick = onOpenProxyConfig
                        )
                        ArrowPreference(
                            title = stringResource(R.string.other_proxy_config_title),
                            summary = stringResource(R.string.other_proxy_config_subtitle),
                            startAction = {
                                MiuixPreferenceStartIcon(
                                    imageVector = Icons.Rounded.Dns,
                                    contentDescription = null
                                )
                            },
                            onClick = onOpenOtherProxyConfig
                        )
                    }

                    Card(
                        modifier = Modifier
                            .padding(bottom = 12.dp)
                            .fillMaxWidth()
                    ) {
                        OverlayDropdownPreference(
                            title = stringResource(R.string.language_title),
                            summary = stringResource(R.string.language_subtitle),
                            items = listOf(
                                stringResource(R.string.language_system),
                                stringResource(R.string.language_zh_cn),
                                stringResource(R.string.language_en)
                            ),
                            selectedIndex = appLanguage.toIndex(),
                            startAction = {
                                MiuixPreferenceStartIcon(
                                    imageVector = MiuixIcons.Translate,
                                    contentDescription = null
                                )
                            },
                            onSelectedIndexChange = { index ->
                                onAppLanguageChange(index.toAppLanguage())
                            }
                        )
                        ArrowPreference(
                            title = stringResource(R.string.theme_settings_entry_title),
                            summary = stringResource(R.string.theme_settings_entry_subtitle),
                            startAction = {
                                MiuixPreferenceStartIcon(
                                    imageVector = MiuixIcons.Theme,
                                    contentDescription = null
                                )
                            },
                            onClick = onOpenThemeSettings
                        )
                        ArrowPreference(
                            title = stringResource(R.string.settings_backup_restore_title),
                            summary = stringResource(R.string.settings_backup_restore_subtitle),
                            startAction = {
                                MiuixPreferenceStartIcon(
                                    imageVector = MiuixIcons.Backup,
                                    contentDescription = null
                                )
                            },
                            onClick = { showBackupRestoreDialog = true }
                        )
                    }

                    if (BuildVariantConfig.supportsBootAutoStartSetting ||
                        BuildVariantConfig.supportsAcceleratedDownloadSetting
                    ) {
                        Card(
                            modifier = Modifier
                                .padding(bottom = 12.dp)
                                .fillMaxWidth()
                        ) {
                            if (BuildVariantConfig.supportsBootAutoStartSetting) {
                                SwitchPreference(
                                    title = stringResource(R.string.service_auto_start_title),
                                    summary = stringResource(R.string.service_auto_start_subtitle),
                                    startAction = {
                                        MiuixPreferenceStartIcon(
                                            imageVector = Icons.Rounded.PowerSettingsNew,
                                            contentDescription = null
                                        )
                                    },
                                    checked = autoStartEnabled,
                                    onCheckedChange = onAutoStartChange
                                )
                            }
                            if (BuildVariantConfig.supportsAcceleratedDownloadSetting) {
                                SwitchPreference(
                                    title = stringResource(R.string.service_accelerated_download_title),
                                    summary = stringResource(R.string.service_accelerated_download_subtitle),
                                    startAction = {
                                        MiuixPreferenceStartIcon(
                                            imageVector = MiuixIcons.Download,
                                            contentDescription = null
                                        )
                                    },
                                    checked = acceleratedDownloadEnabled,
                                    onCheckedChange = onAcceleratedDownloadChange
                                )
                                AnimatedVisibility(visible = acceleratedDownloadEnabled) {
                                    SettingsMiuixInputField(
                                        state = acceleratedDownloadPrefixState,
                                        label = stringResource(R.string.service_accelerated_download_prefix_title),
                                        modifier = Modifier.padding(start = 18.dp, end = 18.dp, bottom = 12.dp)
                                    )
                                }
                            }
                        }
                    }

                    Card(
                        modifier = Modifier
                            .padding(bottom = 12.dp)
                            .fillMaxWidth()
                    ) {
                        SwitchPreference(
                            title = stringResource(R.string.settings_notifications_title),
                            summary = stringResource(R.string.settings_notifications_subtitle),
                            startAction = {
                                MiuixPreferenceStartIcon(
                                    imageVector = Icons.Rounded.Notifications,
                                    contentDescription = null
                                )
                            },
                            checked = notificationsEnabled,
                            onCheckedChange = onNotificationsEnabledChange
                        )
                        AnimatedVisibility(visible = notificationsEnabled) {
                            ArrowPreference(
                                title = stringResource(R.string.notification_settings_entry_title),
                                summary = stringResource(R.string.notification_settings_entry_subtitle),
                                startAction = {
                                    MiuixPreferenceStartIcon(
                                        imageVector = Icons.Rounded.BarChart,
                                        contentDescription = null
                                    )
                                },
                                onClick = onOpenNotificationSettings
                            )
                        }
                        SwitchPreference(
                            title = stringResource(R.string.settings_show_proxy_selector_tab_title),
                            summary = stringResource(R.string.settings_show_proxy_selector_tab_subtitle),
                            startAction = {
                                MiuixPreferenceStartIcon(
                                    imageVector = MiuixIcons.Link,
                                    contentDescription = null
                                )
                            },
                            checked = showProxySelectorBottomBarItem,
                            onCheckedChange = onShowProxySelectorBottomBarItemChange
                        )
                        SwitchPreference(
                            title = stringResource(R.string.settings_open_panel_on_launch_title),
                            summary = stringResource(R.string.settings_open_panel_on_launch_subtitle),
                            startAction = {
                                MiuixPreferenceStartIcon(
                                    imageVector = MiuixIcons.Sidebar,
                                    contentDescription = null
                                )
                            },
                            checked = openPanelOnLaunch,
                            onCheckedChange = onOpenPanelOnLaunchChange
                        )
                        AnimatedVisibility(visible = openPanelOnLaunch) {
                            OverlayDropdownPreference(
                                title = stringResource(R.string.settings_launch_panel_entry_title),
                                summary = stringResource(R.string.settings_launch_panel_entry_subtitle),
                                items = listOf(
                                    stringResource(R.string.settings_home_panel_entry_proxy_selector),
                                    stringResource(R.string.settings_home_panel_entry_webui)
                                ),
                                selectedIndex = homePanelEntryMode.toIndex(),
                                startAction = {
                                    MiuixPreferenceStartIcon(
                                        imageVector = Icons.Rounded.GridView,
                                        contentDescription = null
                                    )
                                },
                                onSelectedIndexChange = { index ->
                                    onHomePanelEntryModeChange(index.toHomePanelEntryMode())
                                }
                            )
                        }
                    }

                    Card(
                        modifier = Modifier
                            .padding(bottom = 12.dp)
                            .fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(onClick = onOpenAbout)
                                .padding(horizontal = 18.dp, vertical = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            Icon(
                                imageVector = MiuixIcons.Info,
                                contentDescription = null,
                                tint = MiuixTheme.colorScheme.onBackground,
                                modifier = Modifier.size(24.dp)
                            )
                            Text(
                                text = stringResource(R.string.about_title),
                                modifier = Modifier.weight(1f),
                                color = MiuixTheme.colorScheme.onSurface
                            )
                            Icon(
                                imageVector = MiuixIcons.ChevronForward,
                                contentDescription = null,
                                tint = MiuixTheme.colorScheme.onSurfaceVariantSummary
                            )
                        }
                    }
                    if (bottomPadding > 0.dp) {
                        Spacer(modifier = Modifier.height(bottomPadding))
                    }
                }
            }
        }
    }

    SettingsMiuixBackupRestoreDialog(
        show = showBackupRestoreDialog,
        onDismissRequest = { showBackupRestoreDialog = false },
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
private fun SettingsMiuixInputField(
    state: androidx.compose.foundation.text.input.TextFieldState,
    label: String,
    modifier: Modifier = Modifier
) {
    val scrollState = rememberScrollState()
    TextField(
        state = state,
        modifier = modifier.fillMaxWidth(),
        label = label,
        useLabelAsPlaceholder = false,
        lineLimits = TextFieldLineLimits.SingleLine,
        scrollState = scrollState
    )
}

private fun AppLanguage.toIndex(): Int = when (this) {
    AppLanguage.System -> 0
    AppLanguage.SimplifiedChinese -> 1
    AppLanguage.English -> 2
}

private fun Int.toAppLanguage(): AppLanguage = when (this) {
    1 -> AppLanguage.SimplifiedChinese
    2 -> AppLanguage.English
    else -> AppLanguage.System
}

private fun HomePanelEntryMode.toIndex(): Int = when (this) {
    HomePanelEntryMode.ProxySelector -> 0
    HomePanelEntryMode.WebUi -> 1
}

private fun Int.toHomePanelEntryMode(): HomePanelEntryMode = when (this) {
    1 -> HomePanelEntryMode.WebUi
    else -> HomePanelEntryMode.ProxySelector
}

@Composable
private fun SettingsMiuixBackupRestoreDialog(
    show: Boolean,
    onDismissRequest: () -> Unit,
    onBackup: () -> Unit,
    onRestore: () -> Unit
) {
    OverlayDialog(
        show = show,
        title = stringResource(R.string.settings_backup_restore_title),
        summary = stringResource(R.string.settings_backup_restore_dialog_summary),
        renderInRootScaffold = false,
        onDismissRequest = onDismissRequest,
        content = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                TextButton(
                    text = stringResource(R.string.settings_restore_action),
                    onClick = onRestore,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(20.dp))
                TextButton(
                    text = stringResource(R.string.settings_backup_action),
                    onClick = onBackup,
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.textButtonColorsPrimary()
                )
            }
        }
    )
}
