package com.box.app.ui.screen.tools.miuix
import com.box.app.ui.screen.tools.*

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.add
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.box.app.R
import com.box.app.data.backend.WifiMatchRepository
import com.box.app.ui.component.miuix.MiuixPreferenceStartIcon
import com.box.app.ui.component.miuix.MiuixTransparentTabRow
import com.box.app.ui.theme.LocalEnableBlur
import com.box.app.ui.util.miuixTopBarProgressiveBlur
import com.box.app.ui.util.miuixBlurSource
import com.box.app.ui.util.rememberMiuixBlurBackdrop
import top.yukonga.miuix.kmp.basic.BasicComponent
import com.box.app.ui.component.miuix.MiuixCard as Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.Switch
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.basic.TopAppBar
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.AddCircle
import top.yukonga.miuix.kmp.icon.extended.Back
import top.yukonga.miuix.kmp.icon.extended.Delete
import top.yukonga.miuix.kmp.icon.extended.Ok
import top.yukonga.miuix.kmp.icon.extended.Refresh
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.overScrollVertical
import top.yukonga.miuix.kmp.utils.scrollEndHaptic
import top.yukonga.miuix.kmp.window.WindowBottomSheet
import kotlinx.coroutines.launch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.box.app.BuildVariantConfig

@Composable
fun WifiMatchMiuixScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scrollBehavior = MiuixScrollBehavior()
    val context = LocalContext.current
    val enableBlur = LocalEnableBlur.current
    val blurBackdrop = rememberMiuixBlurBackdrop(
        enabled = enableBlur,
        backgroundColor = MiuixTheme.colorScheme.surface
    )
    val blurActive = blurBackdrop != null
    var networkControlEnabled by rememberSaveable { mutableStateOf(false) }
    var useOnWifiDisconnect by rememberSaveable { mutableStateOf(false) }
    var useOnWifiConnect by rememberSaveable { mutableStateOf(false) }
    var enableSsidMatching by rememberSaveable { mutableStateOf(false) }
    var enableNetworkControlLog by rememberSaveable { mutableStateOf(false) }
    var selectedListModeIndex by rememberSaveable { mutableStateOf(0) }
    var ssidRows by remember { mutableStateOf(buildEditableTextRows("")) }
    var bssidRows by remember { mutableStateOf(buildEditableTextRows("")) }
    var settingsLoaded by rememberSaveable { mutableStateOf(false) }
    var isSaving by rememberSaveable { mutableStateOf(false) }
    var showSsidPicker by rememberSaveable { mutableStateOf(false) }
    var ssidPickerTargetIndex by rememberSaveable { mutableStateOf(0) }
    var ssidPickerUsesBssid by rememberSaveable { mutableStateOf(false) }
    val wifiMatchingEnabled = networkControlEnabled && enableSsidMatching
    var wifiPickerCandidates by remember { mutableStateOf(emptyList<WifiMatchCandidate>()) }
    var wifiPickerLoading by remember { mutableStateOf(false) }
    var wifiPickerErrorText by remember { mutableStateOf<String?>(null) }
    var wifiPermissionRequestedOnce by rememberSaveable { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val wifiPickerLoadingText = stringResource(R.string.wifi_match_picker_loading)
    val wifiPickerEmptyText = stringResource(R.string.wifi_match_picker_empty)
    val wifiPickerErrorTextFallback = stringResource(R.string.wifi_match_picker_error)
    val wifiPickerPermissionRequired = stringResource(R.string.wifi_match_picker_permission_required)
    val wifiPickerLocationRequired = stringResource(R.string.wifi_match_picker_location_required)
    val saveSuccessText = stringResource(R.string.common_save_success)
    val saveFailedText = stringResource(R.string.common_save_failed)
    val supportsBssidMatching = BuildVariantConfig.supportsBssidWifiMatching
    val currentSettings = WifiMatchRepository.WifiMatchSettings(
        networkControlEnabled = networkControlEnabled,
        useOnWifiDisconnect = useOnWifiDisconnect,
        useOnWifiConnect = useOnWifiConnect,
        enableSsidMatching = enableSsidMatching,
        enableNetworkControlLog = enableNetworkControlLog,
        listMode = if (selectedListModeIndex == 1) {
            WifiMatchRepository.WifiListMode.Whitelist
        } else {
            WifiMatchRepository.WifiListMode.Blacklist
        },
        ssids = ssidRows.nonBlankValues(),
        bssids = if (supportsBssidMatching) {
            bssidRows.nonBlankValues()
        } else {
            emptyList()
        }
    )
    val cardColors = CardDefaults.defaultColors(
        color = MiuixTheme.colorScheme.surfaceContainer,
        contentColor = MiuixTheme.colorScheme.onSurfaceContainer
    )
    val selectedWifiValues = remember(
        ssidRows,
        bssidRows,
        ssidPickerTargetIndex,
        ssidPickerUsesBssid
    ) {
        if (ssidPickerUsesBssid) {
            bssidRows.selectedValuesExcludingIndex(ssidPickerTargetIndex)
        } else {
            ssidRows.selectedValuesExcludingIndex(ssidPickerTargetIndex)
        }
    }

    val wifiPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        val granted = requiredWifiPermissions().all { permission -> result[permission] == true }
        if (!granted) {
            wifiPickerErrorText = wifiPickerPermissionRequired
            return@rememberLauncherForActivityResult
        }
        scope.launch { refreshWifiCandidates(context, onError = { wifiPickerErrorText = it }, onLoading = { wifiPickerLoading = it }, onResult = { wifiPickerCandidates = it }, emptyText = wifiPickerEmptyText, errorFallback = wifiPickerErrorTextFallback) }
    }

    fun requestWifiCandidates() {
        if (!hasWifiPermissions(context)) {
            wifiPickerErrorText = wifiPickerPermissionRequired
            wifiPickerLoading = false
            if (!wifiPermissionRequestedOnce) {
                wifiPermissionRequestedOnce = true
                wifiPermissionLauncher.launch(requiredWifiPermissions())
            }
            return
        }
        if (!isLocationEnabled(context)) {
            wifiPickerErrorText = wifiPickerLocationRequired
            wifiPickerCandidates = emptyList()
            wifiPickerLoading = false
            return
        }
        scope.launch {
            refreshWifiCandidates(
                context,
                onError = { wifiPickerErrorText = it },
                onLoading = { wifiPickerLoading = it },
                onResult = { wifiPickerCandidates = it },
                emptyText = wifiPickerEmptyText,
                errorFallback = wifiPickerErrorTextFallback
            )
        }
    }

    LaunchedEffect(settingsLoaded) {
        if (settingsLoaded) return@LaunchedEffect
        val result = WifiMatchRepository.loadWifiMatchSettings()
        val data = result.data ?: run {
            if (!result.error.isNullOrBlank()) {
                Toast.makeText(context, result.error, Toast.LENGTH_SHORT).show()
            }
            settingsLoaded = true
            return@LaunchedEffect
        }
        networkControlEnabled = data.networkControlEnabled
        useOnWifiDisconnect = data.useOnWifiDisconnect
        useOnWifiConnect = data.useOnWifiConnect
        enableSsidMatching = data.enableSsidMatching
        enableNetworkControlLog = data.enableNetworkControlLog
        selectedListModeIndex = if (data.listMode == WifiMatchRepository.WifiListMode.Whitelist) 1 else 0
        ssidRows = if (data.ssids.isEmpty()) {
            buildEditableTextRows("")
        } else {
            buildEditableTextRows(*data.ssids.toTypedArray())
        }
        bssidRows = if (data.bssids.isEmpty()) {
            buildEditableTextRows("")
        } else {
            buildEditableTextRows(*data.bssids.toTypedArray())
        }
        settingsLoaded = true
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
                Column {
                    TopAppBar(
                        color = if (blurActive) Color.Transparent else MiuixTheme.colorScheme.surface,
                        title = stringResource(R.string.tools_wifi_match_title),
                        navigationIcon = {
                            IconButton(onClick = onBack) {
                                Icon(
                                    imageVector = MiuixIcons.Back,
                                    contentDescription = stringResource(R.string.back),
                                    tint = MiuixTheme.colorScheme.onSurface
                                )
                            }
                        },
                        actions = {
                            IconButton(
                                onClick = {
                                    if (isSaving) return@IconButton
                                    if (!settingsLoaded) {
                                        Toast.makeText(context, saveFailedText, Toast.LENGTH_SHORT).show()
                                        return@IconButton
                                    }
                                    val settings = currentSettings
                                    isSaving = true
                                    scope.launch {
                                        val result = WifiMatchRepository.saveWifiMatchSettings(settings)
                                        val error = result.error
                                        Toast.makeText(
                                            context,
                                            if (error.isNullOrBlank()) {
                                                saveSuccessText
                                            } else {
                                                error.ifBlank { saveFailedText }
                                            },
                                            Toast.LENGTH_SHORT
                                        ).show()
                                        isSaving = false
                                        if (error.isNullOrBlank()) {
                                            scope.launch {
                                                val applyResult = WifiMatchRepository.applyRuntime()
                                                val applyError = applyResult.error
                                                if (!applyError.isNullOrBlank()) {
                                                    Toast.makeText(context, applyError, Toast.LENGTH_SHORT).show()
                                                }
                                            }
                                        }
                                    }
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Save,
                                    contentDescription = stringResource(R.string.save),
                                    tint = MiuixTheme.colorScheme.onSurface
                                )
                            }
                        },
                        scrollBehavior = scrollBehavior
                    )

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .windowInsetsPadding(
                                WindowInsets.systemBars.add(WindowInsets.displayCutout)
                                    .only(WindowInsetsSides.Horizontal)
                            )
                            .padding(start = 12.dp, end = 12.dp, bottom = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = cardColors
                        ) {
                            WifiMatchMiuixSwitchRow(
                                title = stringResource(R.string.wifi_match_enable_network_control),
                                checked = networkControlEnabled,
                                onCheckedChange = { networkControlEnabled = it }
                            )
                        }
                    }
                }
            }
        },
        popupHost = { },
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
                    .imePadding()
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
                            WifiMatchMiuixSwitchRow(
                                title = stringResource(R.string.tools_network_control_use_on_wifi_disconnect_title),
                                checked = useOnWifiDisconnect,
                                enabled = networkControlEnabled,
                                onCheckedChange = { useOnWifiDisconnect = it }
                            )
                            WifiMatchMiuixSwitchRow(
                                title = stringResource(R.string.tools_network_control_use_on_wifi_title),
                                checked = useOnWifiConnect,
                                enabled = networkControlEnabled,
                                onCheckedChange = { useOnWifiConnect = it }
                            )
                            WifiMatchMiuixSwitchRow(
                                title = if (supportsBssidMatching) {
                                    stringResource(R.string.tools_network_control_enable_ssid_matching_title)
                                } else {
                                    stringResource(R.string.tools_network_control_enable_ssid_matching_clash_title)
                                },
                                checked = enableSsidMatching,
                                enabled = networkControlEnabled,
                                onCheckedChange = { enableSsidMatching = it }
                            )
                            WifiMatchMiuixSwitchRow(
                                title = stringResource(R.string.tools_network_control_enable_log_title),
                                checked = enableNetworkControlLog,
                                enabled = networkControlEnabled,
                                onCheckedChange = { enableNetworkControlLog = it }
                            )
                        }
                        MiuixTransparentTabRow(
                            modifier = Modifier
                                .fillMaxWidth()
                                .alpha(if (wifiMatchingEnabled) 1f else 0.5f),
                            tabs = listOf(
                                stringResource(R.string.app_management_tab_blacklist),
                                stringResource(R.string.app_management_tab_whitelist)
                            ),
                            selectedTabIndex = selectedListModeIndex,
                            onTabSelected = {
                                if (wifiMatchingEnabled) {
                                    selectedListModeIndex = it
                                }
                            }
                        )
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = cardColors
                        ) {
                            WifiMatchMiuixEditableListCard(
                                title = stringResource(R.string.tools_network_control_ssid_list_title),
                                hint = stringResource(R.string.wifi_match_ssid_hint),
                                rows = ssidRows,
                                enabled = wifiMatchingEnabled,
                                onRowsChange = { ssidRows = it },
                                onPickNearbyWifi = { index ->
                                    ssidPickerTargetIndex = index
                                    ssidPickerUsesBssid = false
                                    showSsidPicker = true
                                    requestWifiCandidates()
                                }
                            )
                        }
                        if (supportsBssidMatching) {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = cardColors
                            ) {
                                WifiMatchMiuixEditableListCard(
                                    title = stringResource(R.string.tools_network_control_bssid_list_title),
                                    hint = stringResource(R.string.wifi_match_bssid_hint),
                                    rows = bssidRows,
                                    enabled = wifiMatchingEnabled,
                                    onRowsChange = { bssidRows = it },
                                    onPickNearbyWifi = { index ->
                                        ssidPickerTargetIndex = index
                                        ssidPickerUsesBssid = true
                                        showSsidPicker = true
                                        requestWifiCandidates()
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }

        WindowBottomSheet(
            show = showSsidPicker,
            title = stringResource(R.string.wifi_match_nearby_wifi_title),
            endAction = {
                IconButton(
                    onClick = {
                        requestWifiCandidates()
                    }
                ) {
                    Icon(
                        imageVector = MiuixIcons.Refresh,
                        contentDescription = stringResource(R.string.wifi_match_refresh),
                        tint = MiuixTheme.colorScheme.onSurface
                    )
                }
            },
            onDismissRequest = { showSsidPicker = false }
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 360.dp),
                verticalArrangement = Arrangement.spacedBy(0.dp)
            ) {
                when {
                    wifiPickerLoading -> {
                        item {
                            Text(
                                text = wifiPickerLoadingText,
                                modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp),
                                color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                            )
                        }
                    }
                    !wifiPickerErrorText.isNullOrBlank() -> {
                        item {
                            Text(
                                text = wifiPickerErrorText.orEmpty(),
                                modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp),
                                color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                            )
                        }
                    }
                    wifiPickerCandidates.isEmpty() -> {
                        item {
                            Text(
                                text = wifiPickerEmptyText,
                                modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp),
                                color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                            )
                        }
                    }
                    else -> itemsIndexed(wifiPickerCandidates) { index, candidate ->
                        val targetValue = if (ssidPickerUsesBssid) candidate.bssid else candidate.ssid
                        val candidateEnabled = targetValue !in selectedWifiValues
                        WifiMatchMiuixCandidateItem(
                            primaryText = if (ssidPickerUsesBssid) candidate.bssid else candidate.ssid,
                            secondaryText = when {
                                ssidPickerUsesBssid -> candidate.ssid
                                supportsBssidMatching -> candidate.bssid
                                else -> null
                            },
                            signalLevel = candidate.signalLevel,
                            enabled = candidateEnabled,
                            onClick = {
                                val next = if (ssidPickerUsesBssid) {
                                    bssidRows.toMutableList()
                                } else {
                                    ssidRows.toMutableList()
                                }
                                if (ssidPickerTargetIndex in next.indices) {
                                    next[ssidPickerTargetIndex] = next[ssidPickerTargetIndex].copy(
                                        value = if (ssidPickerUsesBssid) {
                                            candidate.bssid
                                        } else {
                                            candidate.ssid
                                        }
                                    )
                                    if (ssidPickerUsesBssid) {
                                        bssidRows = next
                                    } else {
                                        ssidRows = next
                                    }
                                }
                                showSsidPicker = false
                            }
                        )
                    }
                }
            }
        }
    }
}

private suspend fun refreshWifiCandidates(
    context: android.content.Context,
    onLoading: (Boolean) -> Unit,
    onError: (String?) -> Unit,
    onResult: (List<WifiMatchCandidate>) -> Unit,
    emptyText: String,
    errorFallback: String
) {
    onLoading(true)
    onError(null)
    onResult(emptyList())

    val wifiManager =
        context.applicationContext.getSystemService(android.content.Context.WIFI_SERVICE) as? android.net.wifi.WifiManager
    @Suppress("DEPRECATION")
    runCatching { wifiManager?.startScan() }

    var hadError = false
    val result = withContext(Dispatchers.Default) {
        runCatching { loadWifiCandidates(context) }.getOrElse { error ->
            hadError = true
            onError(error.message ?: errorFallback)
            emptyList()
        }
    }
    onResult(result)
    if (result.isEmpty() && !hadError) {
        onError(emptyText)
    }
    onLoading(false)
}

@Composable
private fun WifiMatchMiuixSwitchRow(
    title: String,
    checked: Boolean,
    enabled: Boolean = true,
    onCheckedChange: (Boolean) -> Unit
) {
    BasicComponent(
        title = title,
        enabled = enabled,
        onClick = {
            if (!enabled) return@BasicComponent
            onCheckedChange(!checked)
        },
        endActions = {
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                enabled = enabled
            )
        }
    )
}

@Composable
private fun WifiMatchMiuixEditableListCard(
    title: String,
    hint: String,
    rows: List<EditableTextRow>,
    enabled: Boolean,
    onRowsChange: (List<EditableTextRow>) -> Unit,
    onPickNearbyWifi: (Int) -> Unit
) {
    val safeRows = if (rows.isEmpty()) listOf(createEmptyEditableTextRow()) else rows
    val currentRows by rememberUpdatedState(safeRows)
    Column(
        modifier = Modifier.alpha(if (enabled) 1f else 0.5f)
    ) {
        Text(
            text = title,
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp),
            color = MiuixTheme.colorScheme.onSurface
        )
        safeRows.forEachIndexed { index, row ->
            key(row.id) {
                val textState = rememberTextFieldState(initialText = row.value)
                val scrollState = rememberScrollState()
                val currentValue by rememberUpdatedState(row.value)

                LaunchedEffect(currentValue) {
                    if (textState.text.toString() != currentValue) {
                        textState.setTextAndPlaceCursorAtEnd(currentValue)
                    }
                }

                LaunchedEffect(textState, row.id) {
                    snapshotFlow { textState.text.toString() }.collect { updated ->
                        if (updated != currentValue) {
                            onRowsChange(currentRows.updateEditableTextRow(row.id, updated))
                        }
                    }
                }

                TextField(
                    state = textState,
                    enabled = enabled,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 18.dp, end = 18.dp, bottom = 12.dp),
                    label = hint,
                    useLabelAsPlaceholder = false,
                    lineLimits = TextFieldLineLimits.SingleLine,
                    scrollState = scrollState,
                    leadingIcon = {
                        IconButton(
                            onClick = {
                                if (enabled) {
                                    onPickNearbyWifi(index)
                                }
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Wifi,
                                contentDescription = stringResource(R.string.wifi_match_nearby_wifi_title),
                                tint = if (enabled) {
                                    MiuixTheme.colorScheme.onSurface
                                } else {
                                    MiuixTheme.colorScheme.disabledOnSecondaryVariant
                                }
                            )
                        }
                    },
                    trailingIcon = {
                        IconButton(
                            onClick = {
                                if (!enabled) return@IconButton
                                onRowsChange(currentRows.removeEditableTextRowOrClear(row.id))
                            }
                        ) {
                            Icon(
                                imageVector = MiuixIcons.Delete,
                                contentDescription = null,
                                tint = if (enabled) {
                                    MiuixTheme.colorScheme.onSurface
                                } else {
                                    MiuixTheme.colorScheme.disabledOnSecondaryVariant
                                }
                            )
                        }
                    }
                )
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(enabled = enabled) {
                    onRowsChange(currentRows + createEmptyEditableTextRow())
                }
                .padding(horizontal = 18.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = { onRowsChange(currentRows + createEmptyEditableTextRow()) },
                enabled = enabled
            ) {
                Icon(
                    imageVector = MiuixIcons.AddCircle,
                    contentDescription = null,
                    tint = if (enabled) {
                        MiuixTheme.colorScheme.primary
                    } else {
                        MiuixTheme.colorScheme.disabledOnSecondaryVariant
                    }
                )
            }
            Text(
                text = stringResource(R.string.wifi_match_add_item),
                color = if (enabled) {
                    MiuixTheme.colorScheme.primary
                } else {
                    MiuixTheme.colorScheme.disabledOnSecondaryVariant
                }
            )
        }
    }
}

@Composable
private fun WifiMatchMiuixCandidateItem(
    primaryText: String,
    secondaryText: String?,
    signalLevel: Int?,
    enabled: Boolean,
    onClick: () -> Unit
) {
    BasicComponent(
        title = primaryText,
        summary = secondaryText,
        startAction = {
            MiuixPreferenceStartIcon(
                imageVector = wifiSignalIconForLevel(signalLevel),
                contentDescription = null,
                tint = if (enabled) {
                    MiuixTheme.colorScheme.onSurface
                } else {
                    MiuixTheme.colorScheme.disabledOnSecondaryVariant
                }
            )
        },
        enabled = enabled,
        onClick = onClick
    )
}

