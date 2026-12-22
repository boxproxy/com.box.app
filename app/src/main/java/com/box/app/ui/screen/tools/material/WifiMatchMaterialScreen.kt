package com.box.app.ui.screen.tools.material
import com.box.app.ui.screen.tools.*

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.clickable
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeFlexibleTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SheetValue
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.box.app.R
import com.box.app.data.backend.WifiMatchRepository
import com.box.app.ui.component.material.MaterialSegmentedGroup
import com.box.app.ui.component.material.MaterialSegmentedItem
import com.box.app.ui.component.material.MaterialSegmentedSurface
import com.box.app.ui.component.material.MaterialSegmentedSwitchItem
import com.box.app.ui.component.material.materialMonetPageContainerColor
import com.box.app.ui.component.material.materialMonetTopAppBarBlur
import com.box.app.ui.component.material.materialMonetBlurSource
import com.box.app.ui.component.material.materialMonetTopAppBarContainerColor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.box.app.BuildVariantConfig

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun WifiMatchMaterialScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(rememberTopAppBarState())
    val context = LocalContext.current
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
    val nearbyWifiSheetState = rememberBottomSheetState(initialValue = SheetValue.Hidden)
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
            .background(materialMonetPageContainerColor()),
        containerColor = materialMonetPageContainerColor(),
        topBar = {
            Surface(
                modifier = Modifier.materialMonetTopAppBarBlur(),
                color = materialMonetTopAppBarContainerColor()
            ) {
                Column {
                    LargeFlexibleTopAppBar(
                        navigationIcon = {
                            IconButton(onClick = onBack) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = stringResource(R.string.back)
                                )
                            }
                        },
                        title = { Text(stringResource(R.string.tools_wifi_match_title)) },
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
                                    contentDescription = stringResource(R.string.save)
                                )
                            }
                        },
                        colors = com.box.app.ui.component.material.materialMonetTopAppBarColors(),
                        windowInsets = WindowInsets.safeDrawing.only(
                            WindowInsetsSides.Top + WindowInsetsSides.Horizontal
                        ),
                        scrollBehavior = scrollBehavior
                    )

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .windowInsetsPadding(
                                WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)
                            )
                            .padding(start = 16.dp, end = 16.dp, bottom = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        MaterialSegmentedGroup(
                            modifier = Modifier.fillMaxWidth(),
                            content = listOf(
                                {
                                    MaterialSegmentedSwitchItem(
                                        title = stringResource(R.string.wifi_match_enable_network_control),
                                        checked = networkControlEnabled,
                                        onCheckedChange = { networkControlEnabled = it }
                                    )
                                }
                            )
                        )
                    }
                }
            }
        },
        contentWindowInsets = WindowInsets.safeDrawing.only(
            WindowInsetsSides.Top + WindowInsetsSides.Horizontal
        )
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .materialMonetBlurSource()
                .nestedScroll(scrollBehavior.nestedScrollConnection)
                .imePadding()
                .padding(horizontal = 16.dp),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(
                top = paddingValues.calculateTopPadding() + 12.dp,
                bottom = paddingValues.calculateBottomPadding() + 12.dp
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                MaterialSegmentedGroup(
                    modifier = Modifier.fillMaxWidth(),
                    content = listOf(
                        {
                            WifiMatchMaterialSwitchItem(
                                title = stringResource(R.string.tools_network_control_use_on_wifi_disconnect_title),
                                checked = useOnWifiDisconnect,
                                enabled = networkControlEnabled,
                                onCheckedChange = { useOnWifiDisconnect = it }
                            )
                        },
                        {
                            WifiMatchMaterialSwitchItem(
                                title = stringResource(R.string.tools_network_control_use_on_wifi_title),
                                checked = useOnWifiConnect,
                                enabled = networkControlEnabled,
                                onCheckedChange = { useOnWifiConnect = it }
                            )
                        },
                        {
                            WifiMatchMaterialSwitchItem(
                                title = if (supportsBssidMatching) {
                                    stringResource(R.string.tools_network_control_enable_ssid_matching_title)
                                } else {
                                    stringResource(R.string.tools_network_control_enable_ssid_matching_clash_title)
                                },
                                checked = enableSsidMatching,
                                enabled = networkControlEnabled,
                                onCheckedChange = { enableSsidMatching = it }
                            )
                        },
                        {
                            WifiMatchMaterialSwitchItem(
                                title = stringResource(R.string.tools_network_control_enable_log_title),
                                checked = enableNetworkControlLog,
                                enabled = networkControlEnabled,
                                onCheckedChange = { enableNetworkControlLog = it }
                            )
                        }
                    )
                )
            }
            item {
                WifiMatchMaterialListModeSelector(
                    selectedIndex = selectedListModeIndex,
                    enabled = wifiMatchingEnabled,
                    options = listOf(
                        stringResource(R.string.app_management_tab_blacklist),
                        stringResource(R.string.app_management_tab_whitelist)
                    ),
                    onSelectedIndexChange = { selectedListModeIndex = it }
                )
            }
            item {
                WifiMatchMaterialEditableListCard(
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
                item {
                    WifiMatchMaterialEditableListCard(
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

        if (showSsidPicker) {
            ModalBottomSheet(
                onDismissRequest = { showSsidPicker = false },
                sheetState = nearbyWifiSheetState,
                containerColor = materialMonetPageContainerColor()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 24.dp, end = 12.dp, top = 4.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.wifi_match_nearby_wifi_title),
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    IconButton(onClick = { requestWifiCandidates() }) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = stringResource(R.string.wifi_match_refresh)
                        )
                    }
                }
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 360.dp)
                ) {
                    when {
                        wifiPickerLoading -> {
                            item {
                                Text(
                                    text = wifiPickerLoadingText,
                                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 16.dp),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        !wifiPickerErrorText.isNullOrBlank() -> {
                            item {
                                Text(
                                    text = wifiPickerErrorText.orEmpty(),
                                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 16.dp),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        wifiPickerCandidates.isEmpty() -> {
                            item {
                                Text(
                                    text = wifiPickerEmptyText,
                                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 16.dp),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        else -> itemsIndexed(wifiPickerCandidates) { index, candidate ->
                            val targetValue = if (ssidPickerUsesBssid) candidate.bssid else candidate.ssid
                            val candidateEnabled = targetValue !in selectedWifiValues
                            WifiMatchMaterialCandidateItem(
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WifiMatchMaterialListModeSelector(
    selectedIndex: Int,
    enabled: Boolean,
    options: List<String>,
    onSelectedIndexChange: (Int) -> Unit
) {
    SingleChoiceSegmentedButtonRow(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp)
    ) {
        options.forEachIndexed { index, title ->
            SegmentedButton(
                selected = selectedIndex == index,
                enabled = enabled,
                onClick = { onSelectedIndexChange(index) },
                shape = SegmentedButtonDefaults.itemShape(index = index, count = options.size)
            ) {
                Text(
                    text = title,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun WifiMatchMaterialEditableListCard(
    title: String,
    hint: String,
    rows: List<EditableTextRow>,
    enabled: Boolean,
    onRowsChange: (List<EditableTextRow>) -> Unit,
    onPickNearbyWifi: (Int) -> Unit
) {
    val safeRows = if (rows.isEmpty()) listOf(createEmptyEditableTextRow()) else rows
    val currentRows by rememberUpdatedState(safeRows)
    val sectionContent = buildList<@Composable () -> Unit> {
        safeRows.forEachIndexed { index, row ->
            add {
                key(row.id) {
                    val textState = rememberTextFieldState(initialText = row.value)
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

                    MaterialSegmentedSurface(modifier = Modifier.fillMaxWidth()) {
                        Box(modifier = Modifier.padding(horizontal = 20.dp, vertical = 18.dp)) {
                            WifiMatchMaterialInputField(
                                state = textState,
                                enabled = enabled,
                                label = hint,
                                leadingContent = {
                                    IconButton(
                                        onClick = { onPickNearbyWifi(index) },
                                        enabled = enabled
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Wifi,
                                            contentDescription = stringResource(R.string.wifi_match_nearby_wifi_title)
                                        )
                                    }
                                },
                                trailingContent = {
                                    IconButton(
                                        onClick = {
                                            onRowsChange(currentRows.removeEditableTextRowOrClear(row.id))
                                        },
                                        enabled = enabled
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.DeleteOutline,
                                            contentDescription = null
                                        )
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
        add {
            MaterialSegmentedSurface(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(enabled = enabled) {
                            onRowsChange(currentRows + createEmptyEditableTextRow())
                        }
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = { onRowsChange(currentRows + createEmptyEditableTextRow()) },
                        enabled = enabled
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = null,
                            tint = if (enabled) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                            }
                        )
                    }
                    Text(
                        text = stringResource(R.string.wifi_match_add_item),
                        color = if (enabled) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                        }
                    )
                }
            }
        }
    }

    MaterialSegmentedGroup(
        modifier = Modifier.fillMaxWidth(),
        title = title,
        content = sectionContent
    )
}

@Composable
private fun WifiMatchMaterialInputField(
    state: androidx.compose.foundation.text.input.TextFieldState,
    enabled: Boolean,
    label: String,
    leadingContent: @Composable (() -> Unit)? = null,
    trailingContent: @Composable (() -> Unit)? = null
) {
    val scrollState = rememberScrollState()
    OutlinedTextField(
        state = state,
        enabled = enabled,
        modifier = Modifier.fillMaxWidth(),
        lineLimits = TextFieldLineLimits.SingleLine,
        scrollState = scrollState,
        shape = MaterialTheme.shapes.medium,
        label = { Text(label) },
        leadingIcon = leadingContent,
        trailingIcon = trailingContent,
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = Color.Transparent,
            unfocusedContainerColor = Color.Transparent,
            disabledContainerColor = Color.Transparent
        )
    )
}

@Composable
private fun WifiMatchMaterialCandidateItem(
    primaryText: String,
    secondaryText: String?,
    signalLevel: Int?,
    enabled: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 24.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Icon(
            imageVector = wifiSignalIconForLevel(signalLevel),
            contentDescription = null,
            tint = if (enabled) {
                MaterialTheme.colorScheme.onSurface
            } else {
                MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
            }
        )
        Column(
            modifier = Modifier.weight(1f)
        ) {
            Text(
                text = primaryText,
                style = MaterialTheme.typography.titleMedium,
                color = if (enabled) {
                    MaterialTheme.colorScheme.onSurface
                } else {
                    MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                }
            )
            if (!secondaryText.isNullOrBlank()) {
                Text(
                    text = secondaryText,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (enabled) {
                        MaterialTheme.colorScheme.outline
                    } else {
                        MaterialTheme.colorScheme.outline.copy(alpha = 0.38f)
                    }
                )
            }
        }
    }
}

@Composable
private fun WifiMatchMaterialSwitchItem(
    title: String,
    checked: Boolean,
    enabled: Boolean = true,
    onCheckedChange: (Boolean) -> Unit
) {
    MaterialSegmentedSwitchItem(
        title = title,
        checked = checked,
        enabled = enabled,
        onCheckedChange = onCheckedChange
    )
}
