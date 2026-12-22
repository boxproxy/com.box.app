package com.box.app.ui.screen.tools.material
import com.box.app.ui.screen.tools.*

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeFlexibleTopAppBar
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.box.app.R
import com.box.app.data.backend.AppManagementRepository
import com.box.app.data.backend.CnipSettingsRepository
import com.box.app.data.backend.CnipUpdateRepository
import com.box.app.ui.component.AppIconImage
import com.box.app.ui.component.material.MaterialExpressiveDropdownMenuGroup
import com.box.app.ui.component.material.MaterialExpressiveSelectableDropdownMenuItem
import com.box.app.ui.component.material.MaterialSegmentedDropdownItem
import com.box.app.ui.component.material.MaterialSegmentedGroup
import com.box.app.ui.component.material.MaterialSegmentedItem
import com.box.app.ui.component.material.MaterialSegmentedSlot
import com.box.app.ui.component.material.MaterialSegmentedSurface
import com.box.app.ui.component.material.MaterialSegmentedSwitchItem
import com.box.app.ui.component.material.materialMonetCardContainerColor
import com.box.app.ui.component.material.materialMonetPageContainerColor
import com.box.app.ui.component.material.materialMonetTopAppBarBlur
import com.box.app.ui.component.material.materialMonetBlurSource
import com.box.app.ui.component.material.materialMonetTopAppBarContainerColor
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun CnipSettingsMaterialScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(rememberTopAppBarState())
    val context = LocalContext.current
    var bypassCnipEnabled by rememberSaveable { mutableStateOf(false) }
    var cnipMode by rememberSaveable { mutableStateOf(CnipSettingsRepository.CnipMode.Ipset) }
    var showCnipModeMenu by remember { mutableStateOf(false) }
    var bypassIpv4Enabled by rememberSaveable { mutableStateOf(false) }
    var bypassIpv6Enabled by rememberSaveable { mutableStateOf(false) }
    val ipv4FileState = rememberTextFieldState()
    val ipv4UrlState = rememberTextFieldState()
    val ipv6FileState = rememberTextFieldState()
    val ipv6UrlState = rememberTextFieldState()
    var forceProxyRows by remember { mutableStateOf(buildEditableTextRows("")) }
    var showAppPicker by rememberSaveable { mutableStateOf(false) }
    var appPickerTargetIndex by rememberSaveable { mutableStateOf(0) }
    var appPickerLoading by remember { mutableStateOf(false) }
    var appPickerErrorText by remember { mutableStateOf<String?>(null) }
    var appPickerApps by remember { mutableStateOf(emptyList<AppManagementRepository.AppEntry>()) }
    var appPickerSearchVisible by rememberSaveable { mutableStateOf(false) }
    var appPickerSearchQuery by rememberSaveable { mutableStateOf("") }
    var appPickerExpandedUidGroups by rememberSaveable { mutableStateOf(setOf<String>()) }
    var settingsLoaded by rememberSaveable { mutableStateOf(false) }
    var isUpdating by rememberSaveable { mutableStateOf(false) }
    var isSaving by rememberSaveable { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val saveSuccessText = stringResource(R.string.common_save_success)
    val saveFailedText = stringResource(R.string.cnip_settings_save_failed)
    val updateWorkingText = stringResource(R.string.cnip_settings_update_working)
    val updateSuccessText = stringResource(R.string.cnip_settings_update_success)
    val updateFailedText = stringResource(R.string.cnip_settings_update_failed)
    val appPickerLoadingText = stringResource(R.string.cnip_settings_picker_loading)
    val appPickerEmptyText = stringResource(R.string.cnip_settings_picker_empty)
    val appPickerErrorFallback = stringResource(R.string.cnip_settings_picker_error)
    val cnipModeOptions = listOf(
        CnipSettingsRepository.CnipMode.Ipset to stringResource(R.string.cnip_settings_mode_ipset),
        CnipSettingsRepository.CnipMode.Ebpf to stringResource(R.string.cnip_settings_mode_ebpf)
    )
    val appPickerSheetState = rememberBottomSheetState(initialValue = SheetValue.Hidden)
    val selectedAppValues = remember(forceProxyRows, appPickerTargetIndex) {
        forceProxyRows.selectedValuesExcludingIndex(appPickerTargetIndex)
    }
    val selectedAppUidKeys = remember(selectedAppValues, appPickerApps) {
        selectedAppUidsFromStoredValues(selectedAppValues, appPickerApps)
    }
    val filteredAppPickerGroups = remember(appPickerApps, appPickerSearchQuery) {
        val query = appPickerSearchQuery.trim()
        val filteredApps = if (query.isEmpty()) {
            appPickerApps
        } else {
            appPickerApps.filter { app ->
                app.label.contains(query, ignoreCase = true) ||
                    app.packageName.contains(query, ignoreCase = true) ||
                    "${app.userId}:${app.packageName}".contains(query, ignoreCase = true) ||
                    app.uid.toString().contains(query, ignoreCase = true) ||
                    app.sharedUserId.orEmpty().contains(query, ignoreCase = true)
            }
        }
        buildAppManagementUidGroups(filteredApps)
    }

    fun requestApps(forceRefresh: Boolean = false) {
        scope.launch {
            appPickerLoading = true
            appPickerErrorText = null
            appPickerApps = emptyList()
            val result = AppManagementRepository.loadInstalledApps(context, forceRefresh = forceRefresh)
            appPickerApps = result.data.orEmpty()
            if (appPickerApps.isEmpty()) {
                appPickerErrorText = result.error ?: appPickerEmptyText
            }
            if (result.error != null && appPickerApps.isEmpty()) {
                appPickerErrorText = result.error.ifBlank { appPickerErrorFallback }
            }
            appPickerLoading = false
        }
    }

    fun buildCurrentSettings(): CnipSettingsRepository.CnipSettings {
        return CnipSettingsRepository.CnipSettings(
            bypassCnip = bypassCnipEnabled,
            mode = cnipMode,
            bypassIpv4 = bypassIpv4Enabled,
            bypassIpv6 = bypassIpv6Enabled,
            forceProxyApps = forceProxyRows.map { it.value.trim() }.filter { it.isNotEmpty() },
            ipv4File = ipv4FileState.text.toString(),
            ipv4Url = ipv4UrlState.text.toString(),
            ipv6File = ipv6FileState.text.toString(),
            ipv6Url = ipv6UrlState.text.toString()
        )
    }

    LaunchedEffect(settingsLoaded) {
        if (settingsLoaded) return@LaunchedEffect
        val result = CnipSettingsRepository.loadCnipSettings()
        val data = result.data ?: run {
            if (!result.error.isNullOrBlank()) {
                Toast.makeText(context, result.error, Toast.LENGTH_SHORT).show()
            }
            settingsLoaded = true
            return@LaunchedEffect
        }
        bypassCnipEnabled = data.bypassCnip
        cnipMode = data.mode
        bypassIpv4Enabled = data.bypassIpv4
        bypassIpv6Enabled = data.bypassIpv6
        ipv4FileState.setTextAndPlaceCursorAtEnd(data.ipv4File)
        ipv4UrlState.setTextAndPlaceCursorAtEnd(data.ipv4Url)
        ipv6FileState.setTextAndPlaceCursorAtEnd(data.ipv6File)
        ipv6UrlState.setTextAndPlaceCursorAtEnd(data.ipv6Url)
        forceProxyRows = if (data.forceProxyApps.isEmpty()) {
            buildEditableTextRows("")
        } else {
            buildEditableTextRows(*data.forceProxyApps.toTypedArray())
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
                        title = { Text(stringResource(R.string.tools_cnip_settings_title)) },
                        actions = {
                            IconButton(
                                onClick = {
                                    if (isSaving) return@IconButton
                                    if (!settingsLoaded) {
                                        Toast.makeText(context, saveFailedText, Toast.LENGTH_SHORT).show()
                                        return@IconButton
                                    }
                                    val settings = buildCurrentSettings()
                                    isSaving = true
                                    scope.launch {
                                        val result = CnipSettingsRepository.saveCnipSettings(settings)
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
                                    }
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Save,
                                    contentDescription = stringResource(R.string.save)
                                )
                            }
                            IconButton(
                                onClick = {
                                    if (isUpdating) return@IconButton
                                    isUpdating = true
                                    scope.launch {
                                        Toast.makeText(context, updateWorkingText, Toast.LENGTH_SHORT).show()
                                        val result = CnipUpdateRepository.updateCnip()
                                        val message = if (result.output.isNotBlank()) {
                                            result.output
                                        } else if (result.isSuccess) {
                                            updateSuccessText
                                        } else {
                                            updateFailedText
                                        }
                                        Toast.makeText(context, message, Toast.LENGTH_LONG).show()
                                        isUpdating = false
                                    }
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Download,
                                    contentDescription = stringResource(R.string.tools_update_action)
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
                            .padding(start = 16.dp, end = 16.dp, bottom = 12.dp)
                    ) {
                        MaterialSegmentedGroup(
                            modifier = Modifier.fillMaxWidth(),
                            content = listOf(
                                {
                                    MaterialSegmentedSwitchItem(
                                        title = stringResource(R.string.tools_cnip_bypass_title),
                                        checked = bypassCnipEnabled,
                                        onCheckedChange = { bypassCnipEnabled = it }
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
            contentPadding = PaddingValues(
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
                            MaterialSegmentedDropdownItem(
                                title = stringResource(R.string.cnip_settings_mode_title),
                                selectedText = cnipModeOptions.firstOrNull { it.first == cnipMode }?.second
                                    ?: stringResource(R.string.cnip_settings_mode_ipset),
                                expanded = showCnipModeMenu,
                                enabled = bypassCnipEnabled,
                                onExpandedChange = { showCnipModeMenu = it }
                            ) {
                                MaterialExpressiveDropdownMenuGroup {
                                    cnipModeOptions.forEachIndexed { index, (mode, label) ->
                                        MaterialExpressiveSelectableDropdownMenuItem(
                                            selected = cnipMode == mode,
                                            itemIndex = index,
                                            itemCount = cnipModeOptions.size,
                                            text = { Text(label) },
                                            onClick = {
                                                cnipMode = mode
                                                showCnipModeMenu = false
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    )
                )
            }
            item {
                CnipSettingsMaterialConfigCard(
                    sectionTitle = stringResource(R.string.tools_cnip_bypass_ipv4_title),
                    checked = bypassIpv4Enabled,
                    fileState = ipv4FileState,
                    urlState = ipv4UrlState,
                    enabled = bypassCnipEnabled,
                    onCheckedChange = { bypassIpv4Enabled = it }
                )
            }
            item {
                CnipSettingsMaterialConfigCard(
                    sectionTitle = stringResource(R.string.tools_cnip_bypass_ipv6_title),
                    checked = bypassIpv6Enabled,
                    fileState = ipv6FileState,
                    urlState = ipv6UrlState,
                    enabled = bypassCnipEnabled,
                    onCheckedChange = { bypassIpv6Enabled = it }
                )
            }
            item {
                CnipSettingsMaterialEditableListCard(
                    title = stringResource(R.string.cnip_settings_force_proxy_apps_title),
                    hint = stringResource(R.string.cnip_settings_force_proxy_apps_hint),
                    rows = forceProxyRows,
                    enabled = bypassCnipEnabled,
                    onRowsChange = { forceProxyRows = it },
                    onPickApp = { index ->
                        appPickerTargetIndex = index
                        showAppPicker = true
                        requestApps()
                    }
                )
            }
        }

        if (showAppPicker) {
            ModalBottomSheet(
                onDismissRequest = {
                    showAppPicker = false
                    appPickerSearchVisible = false
                    appPickerSearchQuery = ""
                    appPickerExpandedUidGroups = emptySet()
                },
                sheetState = appPickerSheetState,
                containerColor = materialMonetPageContainerColor()
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 24.dp, end = 12.dp, top = 4.dp, bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.cnip_settings_picker_title),
                            modifier = Modifier.weight(1f),
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        IconButton(
                            onClick = {
                                if (appPickerSearchVisible) {
                                    appPickerSearchQuery = ""
                                }
                                appPickerSearchVisible = !appPickerSearchVisible
                                if (!appPickerSearchVisible) {
                                    appPickerSearchQuery = ""
                                }
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = stringResource(R.string.app_management_search),
                                tint = if (appPickerSearchVisible) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                }
                            )
                        }
                        IconButton(onClick = { requestApps(forceRefresh = true) }) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = stringResource(R.string.wifi_match_refresh)
                            )
                        }
                    }
                    AnimatedVisibility(
                        visible = appPickerSearchVisible,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut()
                    ) {
                        OutlinedTextField(
                            value = appPickerSearchQuery,
                            onValueChange = { appPickerSearchQuery = it },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 24.dp, end = 24.dp, bottom = 12.dp),
                            singleLine = true,
                            shape = RoundedCornerShape(28.dp),
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.Search,
                                    contentDescription = null
                                )
                            },
                            placeholder = {
                                Text(stringResource(R.string.app_management_search_hint))
                            }
                        )
                    }
                }
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 420.dp),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    when {
                        appPickerLoading -> {
                            item {
                                Text(
                                    text = appPickerLoadingText,
                                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 16.dp),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        !appPickerErrorText.isNullOrBlank() -> {
                            item {
                                Text(
                                    text = appPickerErrorText.orEmpty(),
                                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 16.dp),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        filteredAppPickerGroups.isEmpty() -> {
                            item {
                                Text(
                                    text = appPickerEmptyText,
                                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 16.dp),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        else -> itemsIndexed(
                            filteredAppPickerGroups,
                            key = { _, group -> group.uidKey }
                        ) { index, group ->
                            val groupEnabled = group.uidKey !in selectedAppUidKeys
                            val expanded = group.uidKey in appPickerExpandedUidGroups
                            val onPickApp: (AppManagementRepository.AppEntry) -> Unit = { pickedApp ->
                                val appKey = appEntryKey(pickedApp)
                                if (appKey !in selectedAppValues) {
                                    val next = forceProxyRows.toMutableList()
                                    if (appPickerTargetIndex in next.indices) {
                                        next[appPickerTargetIndex] = next[appPickerTargetIndex].copy(
                                            value = appKey
                                        )
                                        forceProxyRows = next
                                    }
                                }
                                showAppPicker = false
                                appPickerSearchVisible = false
                                appPickerSearchQuery = ""
                                appPickerExpandedUidGroups = emptySet()
                            }
                            val onToggleExpand = {
                                if (group.apps.size > 1) {
                                    appPickerExpandedUidGroups = if (expanded) {
                                        appPickerExpandedUidGroups - group.uidKey
                                    } else {
                                        appPickerExpandedUidGroups + group.uidKey
                                    }
                                }
                            }
                            MaterialSegmentedSlot(
                                index = index,
                                count = filteredAppPickerGroups.size
                            ) {
                                CnipSettingsMaterialAppGroupItem(
                                    group = group,
                                    enabled = groupEnabled,
                                    expanded = expanded,
                                    onPickApp = onPickApp,
                                    onToggleExpand = onToggleExpand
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
private fun CnipSettingsMaterialConfigCard(
    sectionTitle: String,
    checked: Boolean,
    fileState: TextFieldState,
    urlState: TextFieldState,
    enabled: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val contentEnabled = enabled && checked

    MaterialSegmentedGroup(
        modifier = Modifier.fillMaxWidth(),
        title = sectionTitle,
        content = listOf(
            {
                MaterialSegmentedSwitchItem(
                    title = stringResource(R.string.common_enable),
                    checked = checked,
                    enabled = enabled,
                    onCheckedChange = onCheckedChange
                )
            },
            {
                MaterialSegmentedSurface(modifier = Modifier.fillMaxWidth()) {
                    Box(modifier = Modifier.padding(horizontal = 20.dp, vertical = 18.dp)) {
                        CnipSettingsMaterialInputField(
                            label = stringResource(R.string.tools_cnip_file_hint),
                            state = fileState,
                            enabled = contentEnabled
                        )
                    }
                }
            },
            {
                MaterialSegmentedSurface(modifier = Modifier.fillMaxWidth()) {
                    Box(modifier = Modifier.padding(horizontal = 20.dp, vertical = 18.dp)) {
                        CnipSettingsMaterialInputField(
                            label = stringResource(R.string.tools_subscription_url_hint),
                            state = urlState,
                            enabled = contentEnabled
                        )
                    }
                }
            }
        )
    )
}

@Composable
private fun CnipSettingsMaterialEditableListCard(
    title: String,
    hint: String,
    rows: List<EditableTextRow>,
    enabled: Boolean,
    onRowsChange: (List<EditableTextRow>) -> Unit,
    onPickApp: (Int) -> Unit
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
                        Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 18.dp)) {
                            CnipSettingsMaterialInputField(
                                label = hint,
                                state = textState,
                                enabled = enabled,
                                leadingContent = {
                                    IconButton(
                                        onClick = { onPickApp(index) },
                                        enabled = enabled
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Widgets,
                                            contentDescription = stringResource(R.string.cnip_settings_picker_title)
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

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun CnipSettingsMaterialAppGroupItem(
    group: AppManagementUidGroup,
    enabled: Boolean,
    expanded: Boolean,
    onPickApp: (AppManagementRepository.AppEntry) -> Unit,
    onToggleExpand: () -> Unit
) {
    val app = group.primary
    Column(modifier = Modifier.fillMaxWidth()) {
        MaterialSegmentedItem(
            modifier = Modifier.fillMaxWidth(),
            onClick = { onPickApp(group.primary) },
            onLongClick = if (group.apps.size > 1) onToggleExpand else null,
            enabled = enabled,
            colors = ListItemDefaults.segmentedColors().copy(
                containerColor = materialMonetCardContainerColor(),
                disabledContainerColor = materialMonetCardContainerColor(),
                supportingContentColor = MaterialTheme.colorScheme.onSurfaceVariant
            ),
            leadingContent = {
                AppIconImage(
                    packageName = app.packageName,
                    label = app.label,
                    modifier = Modifier
                        .size(40.dp)
                        .alpha(if (enabled) 1f else 0.38f),
                    size = 40.dp
                )
            },
            headlineContent = {
                Text(
                    text = group.title,
                    modifier = Modifier
                        .fillMaxWidth()
                        .basicMarquee(),
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Clip
                )
            },
            supportingContent = {
                Text(
                    text = appManagementGroupPackageSummary(group),
                    modifier = Modifier
                        .fillMaxWidth()
                        .basicMarquee(),
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Clip
                )
            },
            trailingContent = {
                CnipSettingsMaterialUidBadge(uid = group.uidKey, enabled = enabled)
            }
        )
        AnimatedVisibility(
            visible = expanded && group.apps.size > 1,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            MaterialSegmentedGroup(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp),
                content = group.apps.map { child ->
                    {
                        CnipSettingsMaterialAppChildItem(
                            app = child,
                            enabled = enabled,
                            onPickApp = onPickApp
                        )
                    }
                }
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun CnipSettingsMaterialAppChildItem(
    app: AppManagementRepository.AppEntry,
    enabled: Boolean,
    onPickApp: (AppManagementRepository.AppEntry) -> Unit
) {
    MaterialSegmentedItem(
        modifier = Modifier.fillMaxWidth(),
        onClick = { onPickApp(app) },
        enabled = enabled,
        colors = ListItemDefaults.segmentedColors().copy(
            containerColor = materialMonetCardContainerColor(),
            disabledContainerColor = materialMonetCardContainerColor(),
            supportingContentColor = MaterialTheme.colorScheme.onSurfaceVariant
        ),
        leadingContent = {
            AppIconImage(
                packageName = app.packageName,
                label = app.label,
                modifier = Modifier
                    .size(32.dp)
                    .alpha(if (enabled) 0.84f else 0.38f),
                size = 32.dp
            )
        },
        headlineContent = {
            Text(
                text = app.label,
                modifier = Modifier
                    .fillMaxWidth()
                    .basicMarquee(),
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Clip
            )
        },
        supportingContent = {
            Text(
                text = appEntryKey(app),
                modifier = Modifier
                    .fillMaxWidth()
                    .basicMarquee(),
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Clip
            )
        }
    )
}

@Composable
private fun CnipSettingsMaterialUidBadge(
    uid: String,
    enabled: Boolean
) {
    Text(
        text = "#$uid",
        color = if (enabled) {
            MaterialTheme.colorScheme.primary.copy(alpha = 0.78f)
        } else {
            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
        },
        style = MaterialTheme.typography.labelSmall,
        maxLines = 1,
        overflow = TextOverflow.Clip
    )
}

@Composable
private fun CnipSettingsMaterialInputField(
    label: String,
    state: TextFieldState,
    enabled: Boolean,
    leadingContent: @Composable (() -> Unit)? = null,
    trailingContent: @Composable (() -> Unit)? = null
) {
    val scrollState = rememberScrollState()

    OutlinedTextField(
        state = state,
        enabled = enabled,
        modifier = Modifier.fillMaxWidth(),
        label = { Text(label) },
        lineLimits = TextFieldLineLimits.SingleLine,
        scrollState = scrollState,
        leadingIcon = leadingContent,
        trailingIcon = trailingContent,
        shape = MaterialTheme.shapes.medium,
        colors = cnipMaterialTextFieldColors()
    )
}

@Composable
private fun cnipMaterialTextFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedContainerColor = Color.Transparent,
    unfocusedContainerColor = Color.Transparent,
    disabledContainerColor = Color.Transparent
)
