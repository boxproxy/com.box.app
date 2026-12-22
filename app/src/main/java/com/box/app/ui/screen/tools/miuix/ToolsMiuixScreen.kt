package com.box.app.ui.screen.tools.miuix
import com.box.app.ui.screen.tools.*

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.AltRoute
import androidx.compose.material.icons.rounded.Web
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.WifiTethering
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.box.app.BuildVariantConfig
import com.box.app.R
import com.box.app.data.backend.CoreUpdateRepository
import com.box.app.data.backend.ProxySettingsRepository
import com.box.app.data.backend.WebUiUpdateRepository
import com.box.app.ui.component.miuix.CoreUpdateDialog
import com.box.app.ui.component.miuix.MiuixPreferenceStartIcon
import com.box.app.ui.theme.LocalEnableBlur
import com.box.app.ui.util.miuixTopBarProgressiveBlur
import com.box.app.ui.util.miuixBlurSource
import com.box.app.ui.util.rememberMiuixBlurBackdrop
import top.yukonga.miuix.kmp.basic.BasicComponent
import com.box.app.ui.component.miuix.MiuixCard as Card
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.basic.TopAppBar
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Download
import top.yukonga.miuix.kmp.icon.extended.Folder
import top.yukonga.miuix.kmp.icon.extended.GridView
import top.yukonga.miuix.kmp.icon.extended.Link
import top.yukonga.miuix.kmp.icon.extended.Location
import top.yukonga.miuix.kmp.icon.extended.Create
import top.yukonga.miuix.kmp.icon.extended.Notes
import top.yukonga.miuix.kmp.icon.extended.All
import top.yukonga.miuix.kmp.icon.extended.All
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.PressFeedbackType
import top.yukonga.miuix.kmp.utils.overScrollVertical
import top.yukonga.miuix.kmp.utils.scrollEndHaptic
import top.yukonga.miuix.kmp.window.WindowDialog
import kotlinx.coroutines.launch

@Composable
fun ToolsMiuixScreen(
    onOpenSubscriptionManagement: () -> Unit,
    onOpenCnipSettings: () -> Unit,
    onOpenModuleFiles: () -> Unit,
    onOpenShellScripts: () -> Unit,
    onOpenLogViewer: () -> Unit,
    onOpenAppManagement: () -> Unit,
    onOpenWifiMatch: () -> Unit,
    onOpenHotspotConfig: () -> Unit,
    onOpenBypassRules: () -> Unit,
    bottomPadding: Dp = 0.dp
) {
    val context = LocalContext.current
    val scrollBehavior = MiuixScrollBehavior()
    val enableBlur = LocalEnableBlur.current
    val blurBackdrop = rememberMiuixBlurBackdrop(
        enabled = enableBlur,
        backgroundColor = MiuixTheme.colorScheme.surface
    )
    val blurActive = blurBackdrop != null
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
            .background(MiuixTheme.colorScheme.surface),
        topBar = {
            Box(
                modifier = Modifier.miuixTopBarProgressiveBlur(
                    backdrop = blurBackdrop
                )
            ) {
                TopAppBar(
                    color = if (blurActive) Color.Transparent else MiuixTheme.colorScheme.surface,
                    title = stringResource(R.string.page_tools_title),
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
                            pressFeedbackType = PressFeedbackType.Tilt
                        ) {
                            ArrowPreference(
                                title = stringResource(R.string.tools_module_files_title),
                                summary = stringResource(R.string.tools_module_files_subtitle),
                                startAction = {
                                    MiuixPreferenceStartIcon(
                                        imageVector = MiuixIcons.Folder,
                                        contentDescription = null
                                    )
                                },
                                onClick = onOpenModuleFiles
                            )
                            ArrowPreference(
                                title = stringResource(R.string.tools_shell_scripts_title),
                                summary = stringResource(R.string.tools_shell_scripts_subtitle),
                                startAction = {
                                    MiuixPreferenceStartIcon(
                                        imageVector = MiuixIcons.Create,
                                        contentDescription = null
                                    )
                                },
                                onClick = onOpenShellScripts
                            )
                        }

                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            pressFeedbackType = PressFeedbackType.Tilt
                        ) {
                            ArrowPreference(
                                title = stringResource(R.string.tools_log_viewer_title),
                                summary = stringResource(R.string.tools_log_viewer_subtitle),
                                startAction = {
                                    MiuixPreferenceStartIcon(
                                        imageVector = MiuixIcons.Notes,
                                        contentDescription = null
                                    )
                                },
                                onClick = onOpenLogViewer
                            )
                        }

                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            pressFeedbackType = PressFeedbackType.Tilt
                        ) {
                            ArrowPreference(
                                title = stringResource(R.string.tools_app_management_title),
                                summary = stringResource(R.string.tools_app_management_subtitle),
                                startAction = {
                                    MiuixPreferenceStartIcon(
                                        imageVector = MiuixIcons.All,
                                        contentDescription = null
                                    )
                                },
                                onClick = onOpenAppManagement
                            )
                        }

                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            pressFeedbackType = PressFeedbackType.Tilt
                        ) {
                            ArrowPreference(
                                title = stringResource(R.string.tools_wifi_match_title),
                                summary = stringResource(R.string.tools_wifi_match_subtitle),
                                startAction = {
                                    MiuixPreferenceStartIcon(
                                        imageVector = Icons.Rounded.Wifi,
                                        contentDescription = null
                                    )
                                },
                                onClick = onOpenWifiMatch
                            )
                            if (BuildVariantConfig.supportsHotspotConfig) {
                                ArrowPreference(
                                    title = stringResource(R.string.tools_hotspot_config_title),
                                    summary = stringResource(R.string.tools_hotspot_config_subtitle),
                                    startAction = {
                                        MiuixPreferenceStartIcon(
                                            imageVector = Icons.Rounded.WifiTethering,
                                            contentDescription = null
                                        )
                                    },
                                    onClick = onOpenHotspotConfig
                                )
                            }
                            ArrowPreference(
                                title = stringResource(R.string.tools_bypass_rules_title),
                                summary = stringResource(R.string.tools_bypass_rules_subtitle),
                                startAction = {
                                    MiuixPreferenceStartIcon(
                                        imageVector = Icons.AutoMirrored.Rounded.AltRoute,
                                        contentDescription = null
                                    )
                                },
                                onClick = onOpenBypassRules
                            )
                        }

                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            pressFeedbackType = PressFeedbackType.Tilt
                        ) {
                            ArrowPreference(
                                title = stringResource(R.string.tools_subscription_management_title),
                                summary = stringResource(R.string.tools_subscription_management_subtitle),
                                startAction = {
                                    MiuixPreferenceStartIcon(
                                        imageVector = MiuixIcons.Link,
                                        contentDescription = null
                                    )
                                },
                                onClick = onOpenSubscriptionManagement
                            )
                            if (BuildVariantConfig.supportsCnip) {
                                ArrowPreference(
                                    title = stringResource(R.string.tools_cnip_settings_title),
                                    summary = stringResource(R.string.tools_cnip_settings_subtitle),
                                    startAction = {
                                        MiuixPreferenceStartIcon(
                                            imageVector = MiuixIcons.Location,
                                            contentDescription = null
                                        )
                                    },
                                    onClick = onOpenCnipSettings
                                )
                            }
                        }

                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            pressFeedbackType = PressFeedbackType.Tilt
                        ) {
                            ArrowPreference(
                                title = stringResource(R.string.tools_update_webui_title),
                                summary = stringResource(R.string.tools_update_webui_subtitle),
                                startAction = {
                                    MiuixPreferenceStartIcon(
                                        imageVector = Icons.Rounded.Web,
                                        contentDescription = null
                                    )
                                },
                                endActions = {
                                    Text(
                                        text = stringResource(R.string.tools_update_action),
                                        color = MiuixTheme.colorScheme.primary
                                    )
                                },
                                onClick = {
                                    showWebUiDialog = true
                                }
                            )
                            ArrowPreference(
                                title = stringResource(R.string.tools_update_core_title),
                                summary = stringResource(R.string.tools_update_core_subtitle),
                                startAction = {
                                    MiuixPreferenceStartIcon(
                                        imageVector = MiuixIcons.Download,
                                        contentDescription = null
                                    )
                                },
                                endActions = {
                                    Text(
                                        text = stringResource(coreOptions[selectedCoreIndex]),
                                        color = MiuixTheme.colorScheme.primary
                                    )
                                },
                                onClick = {
                                    coreDialogRefreshKey += 1
                                    showCoreDialog = true
                                }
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

    CoreUpdateDialog(
        show = showCoreDialog,
        title = stringResource(R.string.tools_update_core_dialog_title),
        summary = "",
        coreIds = coreIds,
        options = coreOptions.map { stringResource(it) },
        descriptions = coreLocalDescriptions(coreIds, coreLocalStates),
        selectedIndex = selectedCoreIndex,
        mihomoStableEnabled = mihomoStableEnabled,
        singBoxStableEnabled = singBoxStableEnabled,
        onDismissRequest = { showCoreDialog = false },
        onMihomoStableEnabledChange = { next ->
            mihomoStableEnabled = next
            scope.launch { ProxySettingsRepository.updateMihomoStableEnabled(next) }
        },
        onSingBoxStableEnabledChange = { next ->
            singBoxStableEnabled = next
            scope.launch { ProxySettingsRepository.updateSingBoxStableEnabled(next) }
        },
        onConfirm = { index, pendingMihomoStable, pendingSingBoxStable ->
            selectedCoreIndex = index
            CoreUpdatePreferences.setSelectedCoreId(
                context = context,
                coreId = coreIds.getOrElse(index) { "mihomo" }
            )
            showCoreDialog = false
            if (coreUpdating) return@CoreUpdateDialog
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

    WebUiUpdateMiuixDialog(
        show = showWebUiDialog,
        targetPath = webUiTargetPath,
        downloadUrl = webUiDownloadUrl,
        onDismissRequest = { showWebUiDialog = false },
        onConfirm = { targetPath, downloadUrl ->
            if (webUiUpdating) return@WebUiUpdateMiuixDialog
            webUiTargetPath = targetPath
            webUiDownloadUrl = downloadUrl
            val request = WebUiUpdateRepository.UpdateRequest(
                targetPath = targetPath,
                downloadUrl = downloadUrl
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

@Composable
private fun WebUiUpdateMiuixDialog(
    show: Boolean,
    targetPath: String,
    downloadUrl: String,
    onDismissRequest: () -> Unit,
    onConfirm: (String, String) -> Unit
) {
    val pathState = rememberTextFieldState()
    val urlState = rememberTextFieldState()
    val pathScrollState = rememberScrollState()
    val urlScrollState = rememberScrollState()

    LaunchedEffect(show, targetPath, downloadUrl) {
        if (show) {
            pathState.setTextAndPlaceCursorAtEnd(targetPath)
            urlState.setTextAndPlaceCursorAtEnd(downloadUrl)
        }
    }

    WindowDialog(
        show = show,
        title = stringResource(R.string.tools_update_webui_dialog_title),
        onDismissRequest = onDismissRequest
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            TextField(
                state = pathState,
                modifier = Modifier.fillMaxWidth(),
                label = stringResource(R.string.tools_update_webui_path_label),
                useLabelAsPlaceholder = false,
                lineLimits = TextFieldLineLimits.SingleLine,
                scrollState = pathScrollState
            )
            TextField(
                state = urlState,
                modifier = Modifier.fillMaxWidth(),
                label = stringResource(R.string.tools_update_webui_url_label),
                useLabelAsPlaceholder = false,
                lineLimits = TextFieldLineLimits.SingleLine,
                scrollState = urlScrollState
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                TextButton(
                    text = stringResource(android.R.string.cancel),
                    onClick = onDismissRequest,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(20.dp))
                TextButton(
                    text = stringResource(R.string.tools_update_action),
                    onClick = {
                        onConfirm(
                            pathState.text.toString(),
                            urlState.text.toString()
                        )
                    },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.textButtonColorsPrimary()
                )
            }
        }
    }
}
