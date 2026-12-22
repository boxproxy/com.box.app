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
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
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
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SheetValue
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
import androidx.compose.ui.unit.dp
import com.box.app.R
import com.box.app.data.backend.BypassRulesRepository
import com.box.app.ui.component.material.MaterialSegmentedGroup
import com.box.app.ui.component.material.MaterialSegmentedSurface
import com.box.app.ui.component.material.materialMonetBlurSource
import com.box.app.ui.component.material.materialMonetPageContainerColor
import com.box.app.ui.component.material.materialMonetTopAppBarBlur
import com.box.app.ui.component.material.materialMonetTopAppBarContainerColor
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun BypassRulesMaterialScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(rememberTopAppBarState())
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var ipv4Rows by remember { mutableStateOf(buildEditableTextRows("")) }
    var ipv6Rows by remember { mutableStateOf(buildEditableTextRows("")) }
    var blockedInterfaceRows by remember { mutableStateOf(buildEditableTextRows("")) }
    var settingsLoaded by rememberSaveable { mutableStateOf(false) }
    var isSaving by rememberSaveable { mutableStateOf(false) }
    var showInterfacePicker by remember { mutableStateOf(false) }
    var interfacePickerTargetIndex by remember { mutableStateOf(-1) }
    var interfacePickerCandidates by remember { mutableStateOf(emptyList<BypassRulesInterfaceCandidate>()) }
    val interfaceSheetState = rememberBottomSheetState(initialValue = SheetValue.Hidden)
    val saveSuccessText = stringResource(R.string.common_save_success)
    val saveFailedText = stringResource(R.string.bypass_rules_save_failed)
    val interfacePickerEmptyText = stringResource(R.string.bypass_rules_interface_picker_empty)

    LaunchedEffect(settingsLoaded) {
        if (settingsLoaded) return@LaunchedEffect
        val result = BypassRulesRepository.loadSettings()
        val data = result.data
        if (data == null) {
            if (!result.error.isNullOrBlank()) {
                Toast.makeText(context, result.error, Toast.LENGTH_SHORT).show()
            }
            settingsLoaded = true
            return@LaunchedEffect
        }
        ipv4Rows = if (data.ipv4Cidrs.isEmpty()) {
            buildEditableTextRows("")
        } else {
            buildEditableTextRows(*data.ipv4Cidrs.toTypedArray())
        }
        ipv6Rows = if (data.ipv6Cidrs.isEmpty()) {
            buildEditableTextRows("")
        } else {
            buildEditableTextRows(*data.ipv6Cidrs.toTypedArray())
        }
        blockedInterfaceRows = if (data.blockedInterfaces.isEmpty()) {
            buildEditableTextRows("")
        } else {
            buildEditableTextRows(*data.blockedInterfaces.toTypedArray())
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
                LargeFlexibleTopAppBar(
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = stringResource(R.string.back)
                            )
                        }
                    },
                    title = { Text(stringResource(R.string.tools_bypass_rules_title)) },
                    actions = {
                        IconButton(
                            onClick = {
                                if (isSaving) return@IconButton
                                if (!settingsLoaded) {
                                    Toast.makeText(context, saveFailedText, Toast.LENGTH_SHORT).show()
                                    return@IconButton
                                }
                                isSaving = true
                                val settings = BypassRulesRepository.BypassRulesSettings(
                                    ipv4Cidrs = ipv4Rows.nonBlankValues(),
                                    ipv6Cidrs = ipv6Rows.nonBlankValues(),
                                    blockedInterfaces = blockedInterfaceRows.nonBlankValues()
                                )
                                scope.launch {
                                    val result = BypassRulesRepository.saveSettings(settings)
                                    val error = result.error
                                    Toast.makeText(
                                        context,
                                        if (error.isNullOrBlank()) saveSuccessText else error.ifBlank { saveFailedText },
                                        Toast.LENGTH_SHORT
                                    ).show()
                                    isSaving = false
                                    if (error.isNullOrBlank()) {
                                        scope.launch {
                                            val applyResult = BypassRulesRepository.applyRuntimeIfRunning()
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
            contentPadding = PaddingValues(
                top = paddingValues.calculateTopPadding() + 12.dp,
                bottom = paddingValues.calculateBottomPadding() + 12.dp
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                BypassRulesMaterialEditableListCard(
                    title = stringResource(R.string.bypass_rules_ipv4_title),
                    hint = stringResource(R.string.bypass_rules_cidr_hint),
                    rows = ipv4Rows,
                    onRowsChange = { ipv4Rows = it }
                )
            }
            item {
                BypassRulesMaterialEditableListCard(
                    title = stringResource(R.string.bypass_rules_ipv6_title),
                    hint = stringResource(R.string.bypass_rules_cidr_hint),
                    rows = ipv6Rows,
                    onRowsChange = { ipv6Rows = it }
                )
            }
            item {
                BypassRulesMaterialInterfaceListCard(
                    title = stringResource(R.string.bypass_rules_blocked_interfaces_title),
                    hint = stringResource(R.string.bypass_rules_interface_hint),
                    rows = blockedInterfaceRows,
                    onRowsChange = { blockedInterfaceRows = it },
                    onPickInterface = { index ->
                        scope.launch {
                            interfacePickerTargetIndex = index
                            interfacePickerCandidates = loadBypassRulesInterfaceCandidates()
                            showInterfacePicker = true
                        }
                    }
                )
            }
        }

        if (showInterfacePicker) {
            ModalBottomSheet(
                onDismissRequest = {
                    showInterfacePicker = false
                    interfacePickerTargetIndex = -1
                },
                sheetState = interfaceSheetState,
                containerColor = materialMonetPageContainerColor()
            ) {
                val selectedValues = blockedInterfaceRows.selectedValuesExcludingIndex(
                    interfacePickerTargetIndex
                )
                val candidates = interfacePickerCandidates.filter {
                    it.name !in selectedValues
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
                    IconButton(
                        onClick = {
                            scope.launch {
                                interfacePickerCandidates = loadBypassRulesInterfaceCandidates()
                            }
                        }
                    ) {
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
                                text = interfacePickerEmptyText,
                                modifier = Modifier.padding(horizontal = 24.dp, vertical = 16.dp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        itemsIndexed(candidates) { index, candidate ->
                            val enabled = candidate.name !in selectedValues
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable(enabled = enabled) {
                                        val next = blockedInterfaceRows.toMutableList()
                                        if (interfacePickerTargetIndex in next.indices) {
                                            next[interfacePickerTargetIndex] = next[interfacePickerTargetIndex].copy(
                                                value = candidate.name
                                            )
                                            blockedInterfaceRows = next
                                        }
                                        showInterfacePicker = false
                                        interfacePickerTargetIndex = -1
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
    }
}

@Composable
private fun BypassRulesMaterialEditableListCard(
    title: String,
    hint: String,
    rows: List<EditableTextRow>,
    onRowsChange: (List<EditableTextRow>) -> Unit
) {
    val safeRows = if (rows.isEmpty()) listOf(createEmptyEditableTextRow()) else rows
    val currentRows by rememberUpdatedState(safeRows)
    val sectionContent = buildList<@Composable () -> Unit> {
        safeRows.forEach { row ->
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
                            BypassRulesMaterialInputField(
                                state = textState,
                                label = hint,
                                trailingContent = {
                                    IconButton(
                                        onClick = {
                                            onRowsChange(currentRows.removeEditableTextRowOrClear(row.id))
                                        }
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
                        .clickable {
                            onRowsChange(currentRows + createEmptyEditableTextRow())
                        }
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { onRowsChange(currentRows + createEmptyEditableTextRow()) }) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    Text(
                        text = stringResource(R.string.wifi_match_add_item),
                        color = MaterialTheme.colorScheme.primary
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
private fun BypassRulesMaterialInterfaceListCard(
    title: String,
    hint: String,
    rows: List<EditableTextRow>,
    onRowsChange: (List<EditableTextRow>) -> Unit,
    onPickInterface: (Int) -> Unit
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
                            BypassRulesMaterialInputField(
                                state = textState,
                                label = hint,
                                leadingContent = {
                                        IconButton(
                                            onClick = { onPickInterface(index) }
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.WifiTethering,
                                                contentDescription = stringResource(R.string.bypass_rules_pick_interface)
                                            )
                                        }
                                    },
                                trailingContent = {
                                    IconButton(
                                        onClick = {
                                            onRowsChange(currentRows.removeEditableTextRowOrClear(row.id))
                                        }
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
                        .clickable {
                            onRowsChange(currentRows + createEmptyEditableTextRow())
                        }
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { onRowsChange(currentRows + createEmptyEditableTextRow()) }) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    Text(
                        text = stringResource(R.string.wifi_match_add_item),
                        color = MaterialTheme.colorScheme.primary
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
private fun BypassRulesMaterialInputField(
    state: androidx.compose.foundation.text.input.TextFieldState,
    label: String,
    leadingContent: @Composable (() -> Unit)? = null,
    trailingContent: @Composable (() -> Unit)? = null
) {
    val scrollState = rememberScrollState()
    OutlinedTextField(
        state = state,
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
