package com.box.app.ui.screen.tools.miuix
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.add
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Widgets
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
import androidx.compose.ui.unit.sp
import com.box.app.R
import com.box.app.data.backend.AppManagementRepository
import com.box.app.data.backend.CnipSettingsRepository
import com.box.app.data.backend.CnipUpdateRepository
import com.box.app.ui.component.AppIconImage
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
import top.yukonga.miuix.kmp.icon.basic.SearchCleanup
import top.yukonga.miuix.kmp.icon.extended.AddCircle
import top.yukonga.miuix.kmp.icon.extended.Back
import top.yukonga.miuix.kmp.icon.extended.Delete
import top.yukonga.miuix.kmp.icon.extended.Download
import top.yukonga.miuix.kmp.icon.extended.Refresh
import top.yukonga.miuix.kmp.icon.extended.Search
import top.yukonga.miuix.kmp.preference.OverlayDropdownPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.PressFeedbackType
import top.yukonga.miuix.kmp.utils.overScrollVertical
import top.yukonga.miuix.kmp.utils.scrollEndHaptic
import top.yukonga.miuix.kmp.window.WindowBottomSheet
import kotlinx.coroutines.launch

private val CnipSettingsMiuixCardCornerRadius = 18.dp

@Composable
fun CnipSettingsMiuixScreen(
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
    var bypassCnipEnabled by rememberSaveable { mutableStateOf(false) }
    var cnipMode by rememberSaveable { mutableStateOf(CnipSettingsRepository.CnipMode.Ipset) }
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
    val cardColors = CardDefaults.defaultColors(
        color = MiuixTheme.colorScheme.surfaceContainer,
        contentColor = MiuixTheme.colorScheme.onSurfaceContainer
    )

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
                        title = stringResource(R.string.tools_cnip_settings_title),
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
                                    contentDescription = stringResource(R.string.save),
                                    tint = MiuixTheme.colorScheme.onSurface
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
                                    imageVector = MiuixIcons.Download,
                                    contentDescription = stringResource(R.string.tools_update_action),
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
                            .padding(start = 12.dp, end = 12.dp, bottom = 12.dp)
                    ) {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = cardColors
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 18.dp, vertical = 16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = stringResource(R.string.tools_cnip_bypass_title),
                                    modifier = Modifier.weight(1f),
                                    color = MiuixTheme.colorScheme.onSurface
                                )
                                Switch(
                                    checked = bypassCnipEnabled,
                                    onCheckedChange = { bypassCnipEnabled = it }
                                )
                            }
                        }
                    }
                }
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
                            OverlayDropdownPreference(
                                title = stringResource(R.string.cnip_settings_mode_title),
                                items = cnipModeOptions.map { it.second },
                                selectedIndex = cnipModeOptions.indexOfFirst { it.first == cnipMode }
                                    .takeIf { it >= 0 } ?: 0,
                                enabled = bypassCnipEnabled,
                                onSelectedIndexChange = { index ->
                                    cnipMode = cnipModeOptions.getOrNull(index)?.first
                                        ?: CnipSettingsRepository.CnipMode.Ipset
                                }
                            )
                        }
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = cardColors
                        ) {
                            CnipSettingsMiuixConfigCard(
                                title = stringResource(R.string.tools_cnip_bypass_ipv4_title),
                                checked = bypassIpv4Enabled,
                                fileState = ipv4FileState,
                                urlState = ipv4UrlState,
                                enabled = bypassCnipEnabled,
                                onCheckedChange = { bypassIpv4Enabled = it }
                            )
                        }
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = cardColors
                        ) {
                            CnipSettingsMiuixConfigCard(
                                title = stringResource(R.string.tools_cnip_bypass_ipv6_title),
                                checked = bypassIpv6Enabled,
                                fileState = ipv6FileState,
                                urlState = ipv6UrlState,
                                enabled = bypassCnipEnabled,
                                onCheckedChange = { bypassIpv6Enabled = it }
                            )
                        }
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = cardColors
                        ) {
                            CnipSettingsMiuixEditableListCard(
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
                }
            }
        }

        WindowBottomSheet(
            show = showAppPicker,
            title = stringResource(R.string.cnip_settings_picker_title),
            startAction = {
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
                        imageVector = MiuixIcons.Search,
                        contentDescription = stringResource(R.string.app_management_search),
                        tint = if (appPickerSearchVisible) {
                            MiuixTheme.colorScheme.primary
                        } else {
                            MiuixTheme.colorScheme.onSurface
                        }
                    )
                }
            },
            endAction = {
                IconButton(onClick = { requestApps(forceRefresh = true) }) {
                    Icon(
                        imageVector = MiuixIcons.Refresh,
                        contentDescription = stringResource(R.string.wifi_match_refresh),
                        tint = MiuixTheme.colorScheme.onSurface
                    )
                }
            },
            onDismissRequest = {
                showAppPicker = false
                appPickerSearchVisible = false
                appPickerSearchQuery = ""
                appPickerExpandedUidGroups = emptySet()
            }
        ) {
            Column(
                modifier = Modifier.fillMaxWidth()
            ) {
                AnimatedVisibility(
                    visible = appPickerSearchVisible,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    TextField(
                        value = appPickerSearchQuery,
                        onValueChange = { appPickerSearchQuery = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 18.dp, end = 18.dp, bottom = 12.dp),
                        label = stringResource(R.string.app_management_search_hint),
                        useLabelAsPlaceholder = true,
                        singleLine = true,
                        trailingIcon = {
                            if (appPickerSearchQuery.isNotEmpty()) {
                                Box(
                                    modifier = Modifier.padding(start = 6.dp, end = 8.dp),
                                    contentAlignment = Alignment.CenterStart
                                ) {
                                    Icon(
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .clickable { appPickerSearchQuery = "" },
                                        imageVector = MiuixIcons.Basic.SearchCleanup,
                                        contentDescription = null,
                                        tint = MiuixTheme.colorScheme.onSurfaceContainerHighest
                                    )
                                }
                            }
                        }
                    )
                }

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 420.dp),
                    contentPadding = PaddingValues(start = 12.dp, end = 12.dp, bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    when {
                        appPickerLoading -> {
                            item {
                                Text(
                                    text = appPickerLoadingText,
                                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp),
                                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                                )
                            }
                        }
                        !appPickerErrorText.isNullOrBlank() -> {
                            item {
                                Text(
                                    text = appPickerErrorText.orEmpty(),
                                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp),
                                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                                )
                            }
                        }
                        filteredAppPickerGroups.isEmpty() -> {
                            item {
                                Text(
                                    text = appPickerEmptyText,
                                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp),
                                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                                )
                            }
                        }
                        else -> itemsIndexed(
                            filteredAppPickerGroups,
                            key = { _, group -> group.uidKey }
                        ) { _, group ->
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
                            CnipSettingsMiuixAppGroupItem(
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

@Composable
private fun CnipSettingsMiuixConfigCard(
    title: String,
    checked: Boolean,
    fileState: TextFieldState,
    urlState: TextFieldState,
    enabled: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val fileScrollState = rememberScrollState()
    val urlScrollState = rememberScrollState()
    val contentEnabled = enabled && checked

    Column(
        modifier = Modifier.alpha(if (enabled) 1f else 0.5f)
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
        TextField(
            state = fileState,
            enabled = contentEnabled,
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 18.dp, end = 18.dp, bottom = 12.dp),
            label = stringResource(R.string.tools_cnip_file_hint),
            useLabelAsPlaceholder = false,
            lineLimits = TextFieldLineLimits.SingleLine,
            scrollState = fileScrollState
        )
        TextField(
            state = urlState,
            enabled = contentEnabled,
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 18.dp, end = 18.dp, bottom = 16.dp),
            label = stringResource(R.string.tools_subscription_url_hint),
            useLabelAsPlaceholder = false,
            lineLimits = TextFieldLineLimits.SingleLine,
            scrollState = urlScrollState
        )
    }
}

@Composable
private fun CnipSettingsMiuixEditableListCard(
    title: String,
    hint: String,
    rows: List<EditableTextRow>,
    enabled: Boolean,
    onRowsChange: (List<EditableTextRow>) -> Unit,
    onPickApp: (Int) -> Unit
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
                                    onPickApp(index)
                                }
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Widgets,
                                contentDescription = stringResource(R.string.cnip_settings_picker_title),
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

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CnipSettingsMiuixAppGroupItem(
    group: AppManagementUidGroup,
    enabled: Boolean,
    expanded: Boolean,
    onPickApp: (AppManagementRepository.AppEntry) -> Unit,
    onToggleExpand: () -> Unit
) {
    val app = group.primary
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (enabled) 1f else 0.5f),
        cornerRadius = CnipSettingsMiuixCardCornerRadius,
        colors = CardDefaults.defaultColors(
            color = MiuixTheme.colorScheme.surfaceContainer,
            contentColor = MiuixTheme.colorScheme.onSurfaceContainer
        ),
        insideMargin = PaddingValues(0.dp),
        pressFeedbackType = if (enabled) PressFeedbackType.Sink else PressFeedbackType.None,
        showIndication = true,
        onClick = if (enabled) {
            { onPickApp(group.primary) }
        } else {
            null
        },
        onLongPress = if (group.apps.size > 1) onToggleExpand else null
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 14.dp, end = 16.dp, top = 10.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AppIconImage(
                    packageName = app.packageName,
                    label = app.label,
                    modifier = Modifier
                        .padding(end = 10.dp)
                        .size(40.dp),
                    size = 40.dp
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = group.title,
                        modifier = Modifier
                            .fillMaxWidth()
                            .basicMarquee(),
                        color = MiuixTheme.colorScheme.onSurface,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Clip
                    )
                    Text(
                        text = appManagementGroupPackageSummary(group),
                        modifier = Modifier
                            .fillMaxWidth()
                            .basicMarquee(),
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Clip
                    )
                }
                CnipSettingsMiuixUidBadge(
                    uid = group.uidKey,
                    enabled = enabled,
                    modifier = Modifier.padding(start = 16.dp)
                )
            }
            AnimatedVisibility(
                visible = expanded && group.apps.size > 1,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    group.apps.forEach { child ->
                        CnipSettingsMiuixAppChildItem(
                            app = child,
                            enabled = enabled,
                            onPickApp = onPickApp
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CnipSettingsMiuixAppChildItem(
    app: AppManagementRepository.AppEntry,
    enabled: Boolean,
    onPickApp: (AppManagementRepository.AppEntry) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = enabled) { onPickApp(app) }
            .padding(start = 20.dp, end = 16.dp, top = 8.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AppIconImage(
            packageName = app.packageName,
            label = app.label,
            modifier = Modifier
                .padding(end = 10.dp)
                .size(32.dp)
                .alpha(if (enabled) 0.86f else 0.38f),
            size = 32.dp
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = app.label,
                modifier = Modifier
                    .fillMaxWidth()
                    .basicMarquee(),
                color = if (enabled) {
                    MiuixTheme.colorScheme.onSurface
                } else {
                    MiuixTheme.colorScheme.disabledOnSecondaryVariant
                },
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Clip
            )
            Text(
                text = appEntryKey(app),
                modifier = Modifier
                    .fillMaxWidth()
                    .basicMarquee(),
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Clip
            )
        }
    }
}

@Composable
private fun CnipSettingsMiuixUidBadge(
    uid: String,
    enabled: Boolean,
    modifier: Modifier = Modifier
) {
    Text(
        text = "#$uid",
        modifier = modifier,
        color = if (enabled) {
            MiuixTheme.colorScheme.primary.copy(alpha = 0.78f)
        } else {
            MiuixTheme.colorScheme.disabledOnSecondaryVariant
        },
        fontSize = 11.sp,
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Clip
    )
}



