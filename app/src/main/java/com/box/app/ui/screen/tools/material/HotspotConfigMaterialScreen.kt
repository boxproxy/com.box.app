package com.box.app.ui.screen.tools.material
import com.box.app.data.backend.BypassRulesInterfaceCandidate
import com.box.app.data.backend.loadBypassRulesInterfaceCandidates
import com.box.app.ui.screen.tools.*

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.rounded.WifiTethering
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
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
import com.box.app.data.backend.HotspotConfigRepository
import com.box.app.ui.component.material.MaterialSegmentedGroup
import com.box.app.ui.component.material.MaterialSegmentedItem
import com.box.app.ui.component.material.MaterialSegmentedSurface
import com.box.app.ui.component.material.MaterialSegmentedSwitchItem
import com.box.app.ui.component.material.materialMonetPageContainerColor
import com.box.app.ui.component.material.materialMonetTopAppBarBlur
import com.box.app.ui.component.material.materialMonetBlurSource
import com.box.app.ui.component.material.materialMonetTopAppBarContainerColor
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun HotspotConfigMaterialScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(rememberTopAppBarState())
    val context = LocalContext.current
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
    val clientPickerSheetState = rememberBottomSheetState(initialValue = SheetValue.Hidden)
    val interfacePickerSheetState = rememberBottomSheetState(initialValue = SheetValue.Hidden)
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
                        title = { Text(stringResource(R.string.tools_hotspot_config_title)) },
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
                                        title = stringResource(R.string.hotspot_config_enable_mac_filter),
                                        checked = macFilteringEnabled,
                                        onCheckedChange = { macFilteringEnabled = it }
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
                HotspotMaterialEditableListCard(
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
            item {
                HotspotMaterialListModeSelector(
                    selectedIndex = selectedListModeIndex,
                    enabled = macFilteringEnabled,
                    options = listOf(
                        stringResource(R.string.app_management_tab_blacklist),
                        stringResource(R.string.app_management_tab_whitelist)
                    ),
                    onSelectedIndexChange = { selectedListModeIndex = it }
                )
            }
            item {
                HotspotMaterialEditableListCard(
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

        if (showInterfacePicker) {
            ModalBottomSheet(
                onDismissRequest = {
                    showInterfacePicker = false
                    interfacePickerTargetIndex = 0
                },
                sheetState = interfacePickerSheetState,
                containerColor = materialMonetPageContainerColor()
            ) {
                val candidates = interfacePickerCandidates.filter {
                    it.name !in selectedInterfaceValues
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 24.dp, end = 12.dp, top = 4.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.bypass_rules_interface_picker_title),
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    IconButton(onClick = {
                        scope.launch {
                            interfacePickerCandidates = loadBypassRulesInterfaceCandidates()
                        }
                    }) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = stringResource(R.string.bypass_rules_interface_picker_title)
                        )
                    }
                }
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 360.dp)
                ) {
                    if (candidates.isEmpty()) {
                        item {
                            Text(
                                text = stringResource(R.string.bypass_rules_interface_picker_empty),
                                modifier = Modifier.padding(horizontal = 24.dp, vertical = 16.dp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        itemsIndexed(candidates) { _, candidate ->
                            val enabled = candidate.name !in selectedInterfaceValues
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable(enabled = enabled) {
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
                                    .padding(horizontal = 24.dp, vertical = 16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.WifiTethering,
                                    contentDescription = null,
                                    tint = if (enabled) {
                                        MaterialTheme.colorScheme.onSurface
                                    } else {
                                        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                                    }
                                )
                                Text(
                                    text = candidate.name,
                                    color = if (enabled) {
                                        MaterialTheme.colorScheme.onSurface
                                    } else {
                                        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }

        if (showClientPicker) {
            ModalBottomSheet(
                onDismissRequest = { showClientPicker = false },
                sheetState = clientPickerSheetState,
                containerColor = materialMonetPageContainerColor()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 24.dp, end = 12.dp, top = 4.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.hotspot_config_clients_title),
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    IconButton(onClick = { requestHotspotClients() }) {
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
                        clientPickerLoading -> {
                            item {
                                Text(
                                    text = pickerLoadingText,
                                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 16.dp),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        !clientPickerErrorText.isNullOrBlank() -> {
                            item {
                                Text(
                                    text = clientPickerErrorText.orEmpty(),
                                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 16.dp),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        hotspotClients.isEmpty() -> {
                            item {
                                Text(
                                    text = pickerEmptyText,
                                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 16.dp),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        else -> itemsIndexed(hotspotClients) { index, client ->
                            val clientEnabled = client.macAddress !in selectedMacValues
                            HotspotMaterialClientItem(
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
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HotspotMaterialListModeSelector(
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
private fun HotspotMaterialEditableListCard(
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
                            HotspotMaterialInputField(
                                state = textState,
                                enabled = enabled,
                                label = hint,
                                leadingContent = onPickLeadingIcon?.let { picker ->
                                    {
                                        IconButton(
                                            onClick = { picker(index) },
                                            enabled = enabled
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.WifiTethering,
                                                contentDescription = leadingIconContentDescription
                                            )
                                        }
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
private fun HotspotMaterialInputField(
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
private fun HotspotMaterialClientItem(
    primaryText: String,
    secondaryText: String,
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
            imageVector = Icons.Rounded.WifiTethering,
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

@Composable
private fun HotspotMaterialSwitchItem(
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
