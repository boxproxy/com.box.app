package com.box.app.ui.screen.tools.miuix
import com.box.app.data.backend.BypassRulesInterfaceCandidate
import com.box.app.data.backend.loadBypassRulesInterfaceCandidates
import com.box.app.ui.screen.tools.*

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.layout.Row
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
import androidx.compose.material.icons.rounded.WifiTethering
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.box.app.R
import com.box.app.data.backend.HotspotConfigRepository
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

@Composable
fun HotspotConfigMiuixScreen(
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
    var macFilteringEnabled by rememberSaveable { mutableStateOf(false) }
    var selectedListModeIndex by rememberSaveable { mutableStateOf(0) }
    var hotspotInterfaceRows by remember { mutableStateOf(buildEditableTextRows("")) }
    var macRows by remember { mutableStateOf(buildEditableTextRows("")) }
    var showClientPicker by rememberSaveable { mutableStateOf(false) }
    var clientPickerTargetIndex by rememberSaveable { mutableStateOf(0) }
    var hotspotClients by remember { mutableStateOf(emptyList<HotspotClientCandidate>()) }
    var clientPickerLoading by remember { mutableStateOf(false) }
    var clientPickerErrorText by remember { mutableStateOf<String?>(null) }
    var showInterfacePicker by remember { mutableStateOf(false) }
    var interfacePickerTargetIndex by remember { mutableStateOf(0) }
    var interfacePickerCandidates by remember { mutableStateOf(emptyList<BypassRulesInterfaceCandidate>()) }
    var settingsLoaded by rememberSaveable { mutableStateOf(false) }
    var isSaving by rememberSaveable { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val pickerLoadingText = stringResource(R.string.hotspot_config_picker_loading)
    val pickerEmptyText = stringResource(R.string.hotspot_config_picker_empty)
    val pickerErrorText = stringResource(R.string.hotspot_config_picker_error)
    val saveSuccessText = stringResource(R.string.common_save_success)
    val saveFailedText = stringResource(R.string.common_save_failed)
    val clientNameFormat = stringResource(R.string.hotspot_config_client_name)
    val cardColors = CardDefaults.defaultColors(
        color = MiuixTheme.colorScheme.surfaceContainer,
        contentColor = MiuixTheme.colorScheme.onSurfaceContainer
    )
    val currentSettings = HotspotConfigRepository.HotspotSettings(
        macFilterEnabled = macFilteringEnabled,
        macFilterMode = if (selectedListModeIndex == 1) {
            HotspotConfigRepository.MacFilterMode.Whitelist
        } else {
            HotspotConfigRepository.MacFilterMode.Blacklist
        },
        hotspotApInterfaces = hotspotInterfaceRows.nonBlankValues(),
        macs = macRows.nonBlankValues()
    )
    val selectedMacValues = remember(macRows, clientPickerTargetIndex) {
        macRows.selectedValuesExcludingIndex(clientPickerTargetIndex)
    }
    val selectedInterfaceValues = remember(hotspotInterfaceRows, interfacePickerTargetIndex) {
        hotspotInterfaceRows.selectedValuesExcludingIndex(interfacePickerTargetIndex)
    }

    fun requestHotspotClients() {
        scope.launch {
            clientPickerLoading = true
            clientPickerErrorText = null
            hotspotClients = emptyList()

            val result = HotspotConfigRepository.loadHotspotClients()
            val macs = result.data.orEmpty().distinctBy { it.lowercase() }
            hotspotClients = macs.mapIndexed { index, mac ->
                HotspotClientCandidate(
                    deviceName = String.format(clientNameFormat, index + 1),
                    macAddress = mac
                )
            }
            if (hotspotClients.isEmpty()) {
                clientPickerErrorText = result.error ?: pickerEmptyText
            }
            clientPickerLoading = false
        }
    }

    LaunchedEffect(settingsLoaded) {
        if (settingsLoaded) return@LaunchedEffect
        val result = HotspotConfigRepository.loadHotspotSettings()
        val data = result.data ?: run {
            if (!result.error.isNullOrBlank()) {
                Toast.makeText(context, result.error, Toast.LENGTH_SHORT).show()
            }
            settingsLoaded = true
            return@LaunchedEffect
        }
        macFilteringEnabled = data.macFilterEnabled
        selectedListModeIndex = if (data.macFilterMode == HotspotConfigRepository.MacFilterMode.Whitelist) 1 else 0
        hotspotInterfaceRows = if (data.hotspotApInterfaces.isEmpty()) {
            buildEditableTextRows("wlan2")
        } else {
            buildEditableTextRows(*data.hotspotApInterfaces.toTypedArray())
        }
        macRows = if (data.macs.isEmpty()) {
            buildEditableTextRows("")
        } else {
            buildEditableTextRows(*data.macs.toTypedArray())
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
                        title = stringResource(R.string.tools_hotspot_config_title),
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
                                        val result = HotspotConfigRepository.saveHotspotSettings(settings)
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
                                                val applyResult = HotspotConfigRepository.applyRuntimeIfRunning()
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
                            HotspotMiuixSwitchRow(
                                title = stringResource(R.string.hotspot_config_enable_mac_filter),
                                checked = macFilteringEnabled,
                                onCheckedChange = { macFilteringEnabled = it }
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
                            HotspotMiuixEditableListCard(
                                title = stringResource(R.string.hotspot_config_interface_list_title),
                                hint = stringResource(R.string.hotspot_config_interface_hint),
                                rows = hotspotInterfaceRows,
                                enabled = macFilteringEnabled,
                                onRowsChange = { hotspotInterfaceRows = it },
                                onPickLeadingIcon = { index ->
                                    scope.launch {
                                        interfacePickerTargetIndex = index
                                        interfacePickerCandidates = loadBypassRulesInterfaceCandidates()
                                        showInterfacePicker = true
                                    }
                                },
                                leadingIconContentDescription = stringResource(R.string.bypass_rules_interface_picker_title)
                            )
                        }
                        MiuixTransparentTabRow(
                            modifier = Modifier
                                .fillMaxWidth()
                                .alpha(if (macFilteringEnabled) 1f else 0.5f),
                            tabs = listOf(
                                stringResource(R.string.app_management_tab_blacklist),
                                stringResource(R.string.app_management_tab_whitelist)
                            ),
                            selectedTabIndex = selectedListModeIndex,
                            onTabSelected = {
                                if (macFilteringEnabled) {
                                    selectedListModeIndex = it
                                }
                            }
                        )
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = cardColors
                        ) {
                            HotspotMiuixEditableListCard(
                                title = stringResource(R.string.hotspot_config_mac_list_title),
                                hint = stringResource(R.string.hotspot_config_mac_hint),
                                rows = macRows,
                                enabled = macFilteringEnabled,
                                onRowsChange = { macRows = it },
                                onPickLeadingIcon = { index ->
                                    clientPickerTargetIndex = index
                                    showClientPicker = true
                                    requestHotspotClients()
                                },
                                leadingIconContentDescription = stringResource(R.string.hotspot_config_clients_title)
                            )
                        }
                    }
                }
            }
        }

        WindowBottomSheet(
            show = showInterfacePicker,
            title = stringResource(R.string.bypass_rules_interface_picker_title),
            endAction = {
                IconButton(
                    onClick = {
                        scope.launch {
                            interfacePickerCandidates = loadBypassRulesInterfaceCandidates()
                        }
                    }
                ) {
                    Icon(
                        imageVector = MiuixIcons.Refresh,
                        contentDescription = stringResource(R.string.bypass_rules_interface_picker_title),
                        tint = MiuixTheme.colorScheme.onSurface
                    )
                }
            },
            onDismissRequest = {
                showInterfacePicker = false
                interfacePickerTargetIndex = 0
            }
        ) {
            val candidates = interfacePickerCandidates.filter {
                it.name !in selectedInterfaceValues
            }
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 360.dp),
                verticalArrangement = Arrangement.spacedBy(0.dp)
            ) {
                if (candidates.isEmpty()) {
                    item {
                        Text(
                            text = stringResource(R.string.bypass_rules_interface_picker_empty),
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp),
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                        )
                    }
                } else {
                    itemsIndexed(candidates) { _, candidate ->
                        val enabled = candidate.name !in selectedInterfaceValues
                        HotspotMiuixInterfaceItem(
                            name = candidate.name,
                            enabled = enabled,
                            onClick = {
                                val next = hotspotInterfaceRows.toMutableList()
                                if (interfacePickerTargetIndex in next.indices) {
                                    next[interfacePickerTargetIndex] = next[interfacePickerTargetIndex].copy(
                                        value = candidate.name
                                    )
                                    hotspotInterfaceRows = next
                                }
                                showInterfacePicker = false
                                interfacePickerTargetIndex = 0
                            }
                        )
                    }
                }
            }
        }

        WindowBottomSheet(
            show = showClientPicker,
            title = stringResource(R.string.hotspot_config_clients_title),
            endAction = {
                IconButton(
                    onClick = { requestHotspotClients() }
                ) {
                    Icon(
                        imageVector = MiuixIcons.Refresh,
                        contentDescription = stringResource(R.string.wifi_match_refresh),
                        tint = MiuixTheme.colorScheme.onSurface
                    )
                }
            },
            onDismissRequest = { showClientPicker = false }
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 360.dp),
                verticalArrangement = Arrangement.spacedBy(0.dp)
            ) {
                when {
                    clientPickerLoading -> {
                        item {
                            Text(
                                text = pickerLoadingText,
                                modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp),
                                color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                            )
                        }
                    }
                    !clientPickerErrorText.isNullOrBlank() -> {
                        item {
                            Text(
                                text = clientPickerErrorText.orEmpty(),
                                modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp),
                                color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                            )
                        }
                    }
                    hotspotClients.isEmpty() -> {
                        item {
                            Text(
                                text = pickerEmptyText,
                                modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp),
                                color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                            )
                        }
                    }
                    else -> itemsIndexed(hotspotClients) { index, client ->
                        val clientEnabled = client.macAddress !in selectedMacValues
                        HotspotMiuixClientItem(
                            primaryText = client.deviceName,
                            secondaryText = client.macAddress,
                            enabled = clientEnabled,
                            onClick = {
                                val next = macRows.toMutableList()
                                if (clientPickerTargetIndex in next.indices) {
                                    next[clientPickerTargetIndex] = next[clientPickerTargetIndex].copy(
                                        value = client.macAddress
                                    )
                                    macRows = next
                                }
                                showClientPicker = false
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HotspotMiuixSwitchRow(
    title: String,
    checked: Boolean,
    enabled: Boolean = true,
    onCheckedChange: (Boolean) -> Unit
) {
    BasicComponent(
        title = title,
        enabled = enabled,
        onClick = { onCheckedChange(!checked) },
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
private fun HotspotMiuixEditableListCard(
    title: String,
    hint: String,
    rows: List<EditableTextRow>,
    enabled: Boolean,
    onRowsChange: (List<EditableTextRow>) -> Unit,
    onPickLeadingIcon: ((Int) -> Unit)? = null,
    leadingIconContentDescription: String? = null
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
                    leadingIcon = onPickLeadingIcon?.let { picker ->
                        {
                            IconButton(
                                onClick = {
                                    if (enabled) {
                                        picker(index)
                                    }
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.WifiTethering,
                                    contentDescription = leadingIconContentDescription,
                                    tint = if (enabled) {
                                        MiuixTheme.colorScheme.onSurface
                                    } else {
                                        MiuixTheme.colorScheme.disabledOnSecondaryVariant
                                    }
                                )
                            }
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
private fun HotspotMiuixInterfaceItem(
    name: String,
    enabled: Boolean,
    onClick: () -> Unit
) {
    BasicComponent(
        title = name,
        enabled = enabled,
        startAction = {
            MiuixPreferenceStartIcon(
                imageVector = Icons.Rounded.WifiTethering,
                contentDescription = null,
                tint = if (enabled) {
                    MiuixTheme.colorScheme.onSurface
                } else {
                    MiuixTheme.colorScheme.disabledOnSecondaryVariant
                }
            )
        },
        onClick = onClick
    )
}

@Composable
private fun HotspotMiuixClientItem(
    primaryText: String,
    secondaryText: String,
    enabled: Boolean,
    onClick: () -> Unit
) {
    BasicComponent(
        title = primaryText,
        summary = secondaryText,
        enabled = enabled,
        startAction = {
            MiuixPreferenceStartIcon(
                imageVector = Icons.Rounded.WifiTethering,
                contentDescription = null,
                tint = if (enabled) {
                    MiuixTheme.colorScheme.onSurface
                } else {
                    MiuixTheme.colorScheme.disabledOnSecondaryVariant
                }
            )
        },
        onClick = onClick
    )
}

