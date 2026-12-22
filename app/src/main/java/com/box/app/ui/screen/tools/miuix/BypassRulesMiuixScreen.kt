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
import com.box.app.ui.theme.LocalEnableBlur
import com.box.app.ui.util.miuixTopBarProgressiveBlur
import com.box.app.ui.util.miuixBlurSource
import com.box.app.ui.util.rememberMiuixBlurBackdrop
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.basic.TopAppBar
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.AddCircle
import top.yukonga.miuix.kmp.icon.extended.Back
import top.yukonga.miuix.kmp.icon.extended.Delete
import top.yukonga.miuix.kmp.icon.extended.Refresh
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.overScrollVertical
import top.yukonga.miuix.kmp.utils.scrollEndHaptic
import top.yukonga.miuix.kmp.window.WindowBottomSheet
import com.box.app.ui.component.miuix.MiuixCard as Card

@Composable
fun BypassRulesMiuixScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scrollBehavior = MiuixScrollBehavior()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val enableBlur = LocalEnableBlur.current
    val blurBackdrop = rememberMiuixBlurBackdrop(
        enabled = enableBlur,
        backgroundColor = MiuixTheme.colorScheme.surface
    )
    val blurActive = blurBackdrop != null
    val cardColors = CardDefaults.defaultColors(
        color = MiuixTheme.colorScheme.surfaceContainer,
        contentColor = MiuixTheme.colorScheme.onSurfaceContainer
    )
    var ipv4Rows by remember { mutableStateOf(buildEditableTextRows("")) }
    var ipv6Rows by remember { mutableStateOf(buildEditableTextRows("")) }
    var blockedInterfaceRows by remember { mutableStateOf(buildEditableTextRows("")) }
    var settingsLoaded by rememberSaveable { mutableStateOf(false) }
    var isSaving by rememberSaveable { mutableStateOf(false) }
    var showInterfacePicker by remember { mutableStateOf(false) }
    var interfacePickerTargetIndex by remember { mutableStateOf(-1) }
    var interfacePickerCandidates by remember { mutableStateOf(emptyList<BypassRulesInterfaceCandidate>()) }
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
            .background(MiuixTheme.colorScheme.surface),
        topBar = {
            Box(
                modifier = Modifier.miuixTopBarProgressiveBlur(
                    backdrop = blurBackdrop
                )
            ) {
                TopAppBar(
                    color = if (blurActive) Color.Transparent else MiuixTheme.colorScheme.surface,
                    title = stringResource(R.string.tools_bypass_rules_title),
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
                                contentDescription = stringResource(R.string.save),
                                tint = MiuixTheme.colorScheme.onSurface
                            )
                        }
                    },
                    scrollBehavior = scrollBehavior
                )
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
                            BypassRulesMiuixEditableListCard(
                                title = stringResource(R.string.bypass_rules_ipv4_title),
                                hint = stringResource(R.string.bypass_rules_cidr_hint),
                                rows = ipv4Rows,
                                onRowsChange = { ipv4Rows = it }
                            )
                        }
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = cardColors
                        ) {
                            BypassRulesMiuixEditableListCard(
                                title = stringResource(R.string.bypass_rules_ipv6_title),
                                hint = stringResource(R.string.bypass_rules_cidr_hint),
                                rows = ipv6Rows,
                                onRowsChange = { ipv6Rows = it }
                            )
                        }
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = cardColors
                        ) {
                            BypassRulesMiuixInterfaceListCard(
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
                interfacePickerTargetIndex = -1
            }
        ) {
            val selectedValues = blockedInterfaceRows.selectedValuesExcludingIndex(
                interfacePickerTargetIndex
            )
            val candidates = interfacePickerCandidates.filter { it.name !in selectedValues }
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 360.dp),
                verticalArrangement = Arrangement.spacedBy(0.dp)
            ) {
                if (candidates.isEmpty()) {
                    item {
                        Text(
                            text = interfacePickerEmptyText,
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp),
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary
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
                                .padding(horizontal = 18.dp, vertical = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.WifiTethering,
                                contentDescription = null,
                                tint = if (enabled) {
                                    MiuixTheme.colorScheme.onSurface
                                } else {
                                    MiuixTheme.colorScheme.disabledOnSecondaryVariant
                                }
                            )
                            Text(
                                text = candidate.name,
                                color = if (enabled) {
                                    MiuixTheme.colorScheme.onSurface
                                } else {
                                    MiuixTheme.colorScheme.disabledOnSecondaryVariant
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BypassRulesMiuixEditableListCard(
    title: String,
    hint: String,
    rows: List<EditableTextRow>,
    onRowsChange: (List<EditableTextRow>) -> Unit
) {
    val safeRows = if (rows.isEmpty()) listOf(createEmptyEditableTextRow()) else rows
    val currentRows by rememberUpdatedState(safeRows)
    Column {
        Text(
            text = title,
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp),
            color = MiuixTheme.colorScheme.onSurface
        )
        safeRows.forEach { row ->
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
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 18.dp, end = 18.dp, bottom = 12.dp),
                    label = hint,
                    useLabelAsPlaceholder = false,
                    lineLimits = TextFieldLineLimits.SingleLine,
                    scrollState = scrollState,
                    trailingIcon = {
                        IconButton(
                            onClick = {
                                onRowsChange(currentRows.removeEditableTextRowOrClear(row.id))
                            }
                        ) {
                            Icon(
                                imageVector = MiuixIcons.Delete,
                                contentDescription = null,
                                tint = MiuixTheme.colorScheme.onSurface
                            )
                        }
                    }
                )
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable {
                    onRowsChange(currentRows + createEmptyEditableTextRow())
                }
                .padding(horizontal = 18.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = { onRowsChange(currentRows + createEmptyEditableTextRow()) }) {
                Icon(
                    imageVector = MiuixIcons.AddCircle,
                    contentDescription = null,
                    tint = MiuixTheme.colorScheme.primary
                )
            }
            Text(
                text = stringResource(R.string.wifi_match_add_item),
                color = MiuixTheme.colorScheme.primary
            )
        }
    }
}

@Composable
private fun BypassRulesMiuixInterfaceListCard(
    title: String,
    hint: String,
    rows: List<EditableTextRow>,
    onRowsChange: (List<EditableTextRow>) -> Unit,
    onPickInterface: (Int) -> Unit
) {
    val safeRows = if (rows.isEmpty()) listOf(createEmptyEditableTextRow()) else rows
    val currentRows by rememberUpdatedState(safeRows)
    Column {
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
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 18.dp, end = 18.dp, bottom = 12.dp),
                    label = hint,
                    useLabelAsPlaceholder = false,
                    lineLimits = TextFieldLineLimits.SingleLine,
                    scrollState = scrollState,
                    leadingIcon = {
                        IconButton(
                            onClick = { onPickInterface(index) }
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.WifiTethering,
                                contentDescription = stringResource(R.string.bypass_rules_pick_interface),
                                tint = MiuixTheme.colorScheme.onSurface
                            )
                        }
                    },
                    trailingIcon = {
                        IconButton(
                            onClick = {
                                onRowsChange(currentRows.removeEditableTextRowOrClear(row.id))
                            }
                        ) {
                            Icon(
                                imageVector = MiuixIcons.Delete,
                                contentDescription = null,
                                tint = MiuixTheme.colorScheme.onSurface
                            )
                        }
                    }
                )
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable {
                    onRowsChange(currentRows + createEmptyEditableTextRow())
                }
                .padding(horizontal = 18.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = { onRowsChange(currentRows + createEmptyEditableTextRow()) }) {
                Icon(
                    imageVector = MiuixIcons.AddCircle,
                    contentDescription = null,
                    tint = MiuixTheme.colorScheme.primary
                )
            }
            Text(
                text = stringResource(R.string.wifi_match_add_item),
                color = MiuixTheme.colorScheme.primary
            )
        }
    }
}
