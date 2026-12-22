package com.box.app.ui.screen.tools.material
import com.box.app.ui.screen.tools.*

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.Notes
import androidx.compose.material.icons.automirrored.rounded.AltRoute
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.Web
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.WifiTethering
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LargeFlexibleTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.box.app.BuildVariantConfig
import com.box.app.R
import com.box.app.data.backend.CoreUpdateRepository
import com.box.app.data.backend.ProxySettingsRepository
import com.box.app.data.backend.WebUiUpdateRepository
import com.box.app.ui.component.material.MaterialSegmentedGroup
import com.box.app.ui.component.material.MaterialSegmentedItem
import com.box.app.ui.component.material.MaterialSegmentedSwitchItem
import com.box.app.ui.component.material.MaterialSegmentedSurface
import com.box.app.ui.component.material.materialMonetPageContainerColor
import com.box.app.ui.component.material.materialMonetTopAppBarBlur
import com.box.app.ui.component.material.materialMonetBlurSource
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ToolsMaterialScreen(
    onOpenSubscriptionManagement: () -> Unit,
    onOpenCnipSettings: () -> Unit,
    onOpenModuleFiles: () -> Unit,
    onOpenShellScripts: () -> Unit,
    onOpenLogViewer: () -> Unit,
    onOpenAppManagement: () -> Unit,
    onOpenWifiMatch: () -> Unit,
    onOpenHotspotConfig: () -> Unit,
    onOpenBypassRules: () -> Unit,
    bottomPadding: Dp = 0.dp,
    sideRailActive: Boolean = false
) {
    val context = LocalContext.current
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(rememberTopAppBarState())
    val coreOptions = remember {
        listOf(
            R.string.proxy_core_mihomo,
            R.string.proxy_core_mihomo_smart,
            R.string.proxy_core_sing_box,
            R.string.proxy_core_sing_box_ref1nd,
            R.string.proxy_core_xray,
            R.string.proxy_core_v2fly,
            R.string.proxy_core_hysteria
        )
    }
    val coreIds = remember {
        listOf(
            "mihomo",
            "mihomo_smart",
            "sing-box",
            "sing-box_ref1nd",
            "xray",
            "v2fly",
            "hysteria"
        )
    }
    var selectedCoreIndex by rememberSaveable {
        mutableIntStateOf(CoreUpdatePreferences.selectedCoreIndex(context, coreIds))
    }
    var mihomoStableEnabled by rememberSaveable { mutableStateOf(true) }
    var singBoxStableEnabled by rememberSaveable { mutableStateOf(true) }
    var showCoreDialog by rememberSaveable { mutableStateOf(false) }
    var showWebUiDialog by rememberSaveable { mutableStateOf(false) }
    var webUiUpdating by rememberSaveable { mutableStateOf(false) }
    var coreUpdating by rememberSaveable { mutableStateOf(false) }
    var coreDialogRefreshKey by rememberSaveable { mutableIntStateOf(0) }
    var coreLocalStates by remember { mutableStateOf<Map<String, CoreUpdateRepository.LocalCoreState>>(emptyMap()) }
    val cachedWebUiRequest = remember { WebUiUpdateRepository.loadCachedRequest() }
    var webUiTargetPath by rememberSaveable { mutableStateOf(cachedWebUiRequest.targetPath) }
    var webUiDownloadUrl by rememberSaveable { mutableStateOf(cachedWebUiRequest.downloadUrl) }
    val scope = rememberCoroutineScope()
    val updateWorkingText = stringResource(R.string.webui_update_working)
    val updateSuccessText = stringResource(R.string.webui_update_success)
    val updateFailedText = stringResource(R.string.common_update_failed_check_tool_log)
    val coreUpdateWorkingText = stringResource(R.string.core_update_working)
    val coreUpdateSuccessText = stringResource(R.string.core_update_success)
    val stableUpdateFailedText = stringResource(R.string.common_update_failed_check_tool_log)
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

    LaunchedEffect(Unit) {
        ProxySettingsRepository.loadCoreUpdateSettings().data?.let { data ->
            mihomoStableEnabled = data.mihomoStableEnabled
            singBoxStableEnabled = data.singBoxStableEnabled
        }
    }

    LaunchedEffect(coreDialogRefreshKey) {
        if (coreDialogRefreshKey > 0) {
            coreLocalStates = CoreUpdateRepository.loadLocalCoreStates(coreIds)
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
                title = { Text(stringResource(R.string.page_tools_title)) },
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
                    .verticalScroll(rememberScrollState())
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
                        ToolsMaterialItem(
                            icon = Icons.Rounded.Description,
                            title = stringResource(R.string.tools_module_files_title),
                            summary = stringResource(R.string.tools_module_files_subtitle),
                            onClick = onOpenModuleFiles
                        )
                    },
                    {
                        ToolsMaterialItem(
                            icon = Icons.Rounded.Terminal,
                            title = stringResource(R.string.tools_shell_scripts_title),
                            summary = stringResource(R.string.tools_shell_scripts_subtitle),
                            onClick = onOpenShellScripts
                        )
                    }
                )
            )

            MaterialSegmentedGroup(
                modifier = Modifier.fillMaxWidth(),
                content = listOf(
                    {
                        ToolsMaterialItem(
                            icon = Icons.AutoMirrored.Outlined.Notes,
                            title = stringResource(R.string.tools_log_viewer_title),
                            summary = stringResource(R.string.tools_log_viewer_subtitle),
                            onClick = onOpenLogViewer
                        )
                    }
                )
            )

            MaterialSegmentedGroup(
                modifier = Modifier.fillMaxWidth(),
                content = listOf(
                    {
                        ToolsMaterialItem(
                            icon = Icons.Rounded.Apps,
                            title = stringResource(R.string.tools_app_management_title),
                            summary = stringResource(R.string.tools_app_management_subtitle),
                            onClick = onOpenAppManagement
                        )
                    }
                )
            )

            MaterialSegmentedGroup(
                modifier = Modifier.fillMaxWidth(),
                content = buildList<@Composable () -> Unit> {
                    add {
                        ToolsMaterialItem(
                            icon = Icons.Rounded.Wifi,
                            title = stringResource(R.string.tools_wifi_match_title),
                            summary = stringResource(R.string.tools_wifi_match_subtitle),
                            onClick = onOpenWifiMatch
                        )
                    }
                    if (BuildVariantConfig.supportsHotspotConfig) {
                        add {
                            ToolsMaterialItem(
                                icon = Icons.Rounded.WifiTethering,
                                title = stringResource(R.string.tools_hotspot_config_title),
                                summary = stringResource(R.string.tools_hotspot_config_subtitle),
                                onClick = onOpenHotspotConfig
                            )
                        }
                    }
                    add {
                        ToolsMaterialItem(
                            icon = Icons.AutoMirrored.Rounded.AltRoute,
                            title = stringResource(R.string.tools_bypass_rules_title),
                            summary = stringResource(R.string.tools_bypass_rules_subtitle),
                            onClick = onOpenBypassRules
                        )
                    }
                }
            )

            MaterialSegmentedGroup(
                modifier = Modifier.fillMaxWidth(),
                content = buildList<@Composable () -> Unit> {
                    add {
                        ToolsMaterialItem(
                            icon = Icons.Rounded.Link,
                            title = stringResource(R.string.tools_subscription_management_title),
                            summary = stringResource(R.string.tools_subscription_management_subtitle),
                            onClick = onOpenSubscriptionManagement
                        )
                    }
                    if (BuildVariantConfig.supportsCnip) {
                        add {
                            ToolsMaterialItem(
                                icon = Icons.Rounded.Public,
                                title = stringResource(R.string.tools_cnip_settings_title),
                                summary = stringResource(R.string.tools_cnip_settings_subtitle),
                                onClick = onOpenCnipSettings
                            )
                        }
                    }
                }
            )

            MaterialSegmentedGroup(
                modifier = Modifier.fillMaxWidth(),
                content = listOf(
                    {
                        ToolsMaterialItem(
                            icon = Icons.Rounded.Web,
                            title = stringResource(R.string.tools_update_webui_title),
                            summary = stringResource(R.string.tools_update_webui_subtitle),
                            onClick = {
                                showWebUiDialog = true
                            },
                            trailing = {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = stringResource(R.string.tools_update_action),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.outline
                                    )
                                }
                            }
                        )
                    },
                    {
                        ToolsMaterialItem(
                            icon = Icons.Rounded.Download,
                            title = stringResource(R.string.tools_update_core_title),
                            summary = stringResource(R.string.tools_update_core_subtitle),
                            onClick = {
                                coreDialogRefreshKey += 1
                                showCoreDialog = true
                            },
                            trailing = {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = stringResource(coreOptions[selectedCoreIndex]),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.outline
                                    )
                                }
                            }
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

    if (showCoreDialog) {
        MaterialCoreUpdateDialog(
            options = coreOptions.map { stringResource(it) },
            descriptions = coreLocalDescriptions(coreIds, coreLocalStates),
            selectedIndex = selectedCoreIndex,
            mihomoStableEnabled = mihomoStableEnabled,
            singBoxStableEnabled = singBoxStableEnabled,
            onDismissRequest = { showCoreDialog = false },
            onConfirm = { index, pendingMihomoStable, pendingSingBoxStable ->
                selectedCoreIndex = index
                CoreUpdatePreferences.setSelectedCoreId(
                    context = context,
                    coreId = coreIds.getOrElse(index) { "mihomo" }
                )
                showCoreDialog = false
                if (coreUpdating) return@MaterialCoreUpdateDialog
                coreUpdating = true
                val coreName = coreIds.getOrNull(index) ?: "mihomo"
                scope.launch {
                    Toast.makeText(context, coreUpdateWorkingText, Toast.LENGTH_SHORT).show()
                    val mihomoStableWriteResult = ProxySettingsRepository.updateMihomoStableEnabled(pendingMihomoStable)
                    if (mihomoStableWriteResult.data == null) {
                        Toast.makeText(context, stableUpdateFailedText, Toast.LENGTH_SHORT).show()
                        coreUpdating = false
                        return@launch
                    }
                    val singBoxStableWriteResult = ProxySettingsRepository.updateSingBoxStableEnabled(pendingSingBoxStable)
                    if (singBoxStableWriteResult.data == null) {
                        Toast.makeText(context, stableUpdateFailedText, Toast.LENGTH_SHORT).show()
                        coreUpdating = false
                        return@launch
                    }
                    val result = CoreUpdateRepository.updateCore(coreName)
                    coreLocalStates = CoreUpdateRepository.loadLocalCoreStates(coreIds)
                    val message = if (result.isSuccess) {
                        result.output.ifBlank { coreUpdateSuccessText }
                    } else {
                        result.output.ifBlank { stableUpdateFailedText }
                    }
                    Toast.makeText(context, message, Toast.LENGTH_LONG).show()
                    coreUpdating = false
                }
            }
        )
    }

    if (showWebUiDialog) {
        MaterialWebUiUpdateDialog(
            targetPath = webUiTargetPath,
            downloadUrl = webUiDownloadUrl,
            onTargetPathChange = { webUiTargetPath = it },
            onDownloadUrlChange = { webUiDownloadUrl = it },
            onDismissRequest = { showWebUiDialog = false },
            onConfirm = {
                if (webUiUpdating) return@MaterialWebUiUpdateDialog
                val request = WebUiUpdateRepository.UpdateRequest(
                    targetPath = webUiTargetPath,
                    downloadUrl = webUiDownloadUrl
                )
                WebUiUpdateRepository.saveCachedRequest(request)
                showWebUiDialog = false
                webUiUpdating = true
                scope.launch {
                    Toast.makeText(context, updateWorkingText, Toast.LENGTH_SHORT).show()
                    val result = WebUiUpdateRepository.updateWebUi(request)
                    val fallback = if (result.isSuccess) updateSuccessText else updateFailedText
                    Toast.makeText(
                        context,
                        result.output.ifBlank { fallback },
                        Toast.LENGTH_LONG
                    ).show()
                    webUiUpdating = false
                }
            }
        )
    }
}

@Composable
private fun ToolsMaterialItem(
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
private fun MaterialCoreUpdateDialog(
    options: List<String>,
    descriptions: List<String>,
    selectedIndex: Int,
    mihomoStableEnabled: Boolean,
    singBoxStableEnabled: Boolean,
    onDismissRequest: () -> Unit,
    onConfirm: (Int, Boolean, Boolean) -> Unit
) {
    var pendingIndex by remember(selectedIndex) { mutableIntStateOf(selectedIndex) }
    var pendingMihomoStableEnabled by remember(selectedIndex, mihomoStableEnabled) {
        mutableStateOf(mihomoStableEnabled)
    }
    var pendingSingBoxStableEnabled by remember(selectedIndex, singBoxStableEnabled) {
        mutableStateOf(singBoxStableEnabled)
    }
    val scrollState = rememberScrollState()

    AlertDialog(
        onDismissRequest = onDismissRequest,
        title = { Text(text = stringResource(R.string.tools_update_core_dialog_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                MaterialSegmentedGroup(
                    modifier = Modifier.fillMaxWidth(),
                    content = listOf(
                        {
                            MaterialSegmentedSwitchItem(
                                title = stringResource(R.string.tools_update_core_mihomo_stable_title),
                                checked = pendingMihomoStableEnabled,
                                onCheckedChange = { pendingMihomoStableEnabled = it }
                            )
                        },
                        {
                            MaterialSegmentedSwitchItem(
                                title = stringResource(R.string.tools_update_core_singbox_stable_title),
                                checked = pendingSingBoxStableEnabled,
                                onCheckedChange = { pendingSingBoxStableEnabled = it }
                            )
                        }
                    )
                )
                Text(
                    text = stringResource(R.string.tools_update_core_core_selection_title),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 320.dp)
                        .verticalScroll(scrollState),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    MaterialSegmentedGroup(
                        modifier = Modifier.fillMaxWidth(),
                        content = buildList {
                            options.forEachIndexed { index, label ->
                                add {
                                    MaterialSegmentedItem(
                                        onClick = { pendingIndex = index },
                                        headlineContent = { Text(text = label) },
                                        supportingContent = {
                                            Text(text = descriptions.getOrElse(index) { "" })
                                        },
                                        trailingContent = {
                                            RadioButton(
                                                selected = pendingIndex == index,
                                                onClick = { pendingIndex = index }
                                            )
                                        }
                                    )
                                }
                            }
                        }
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(pendingIndex, pendingMihomoStableEnabled, pendingSingBoxStableEnabled) }) {
                Text(text = stringResource(android.R.string.ok))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismissRequest) {
                Text(text = stringResource(android.R.string.cancel))
            }
        }
    )
}

@Composable
private fun MaterialWebUiUpdateDialog(
    targetPath: String,
    downloadUrl: String,
    onTargetPathChange: (String) -> Unit,
    onDownloadUrlChange: (String) -> Unit,
    onDismissRequest: () -> Unit,
    onConfirm: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismissRequest,
        title = { Text(text = stringResource(R.string.tools_update_webui_dialog_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = targetPath,
                    onValueChange = onTargetPathChange,
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(stringResource(R.string.tools_update_webui_path_label)) },
                    placeholder = { Text(stringResource(R.string.tools_update_webui_path_hint)) },
                    singleLine = true
                )
                OutlinedTextField(
                    value = downloadUrl,
                    onValueChange = onDownloadUrlChange,
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(stringResource(R.string.tools_update_webui_url_label)) },
                    placeholder = { Text(stringResource(R.string.tools_update_webui_url_hint)) },
                    singleLine = true
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(text = stringResource(R.string.tools_update_action))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismissRequest) {
                Text(text = stringResource(android.R.string.cancel))
            }
        }
    )
}
