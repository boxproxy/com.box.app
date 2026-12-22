package com.box.app.ui.screen.tools.miuix
import com.box.app.ui.screen.tools.*

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.add
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.setValue
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Save
import com.box.app.R
import com.box.app.data.backend.AppManagementRepository
import com.box.app.ui.component.BoxListPopupDefaults
import com.box.app.ui.component.AppIconImage
import com.box.app.ui.component.miuix.MiuixTransparentTabRow
import com.box.app.ui.theme.LocalEnableBlur
import com.box.app.ui.util.miuixTopBarProgressiveBlur
import com.box.app.ui.util.miuixBlurSource
import com.box.app.ui.util.rememberMiuixBlurBackdrop
import com.box.app.ui.component.miuix.MiuixCard as Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.Checkbox
import top.yukonga.miuix.kmp.basic.DropdownEntry
import top.yukonga.miuix.kmp.basic.DropdownImpl
import top.yukonga.miuix.kmp.basic.DropdownItem
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.InfiniteProgressIndicator
import top.yukonga.miuix.kmp.basic.InputField
import top.yukonga.miuix.kmp.basic.ListPopupColumn
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.PopupPositionProvider
import top.yukonga.miuix.kmp.basic.PullToRefresh
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.TopAppBar
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.rememberPullToRefreshState
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Back
import top.yukonga.miuix.kmp.icon.extended.AddCircle
import top.yukonga.miuix.kmp.icon.extended.Delete
import top.yukonga.miuix.kmp.icon.extended.Search
import top.yukonga.miuix.kmp.icon.extended.Sort
import top.yukonga.miuix.kmp.icon.extended.MoreCircle
import top.yukonga.miuix.kmp.overlay.OverlayCascadingListPopup
import top.yukonga.miuix.kmp.overlay.OverlayDialog
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.PressFeedbackType
import top.yukonga.miuix.kmp.utils.overScrollVertical
import top.yukonga.miuix.kmp.utils.scrollEndHaptic
import top.yukonga.miuix.kmp.window.WindowListPopup

@Composable
fun AppManagementMiuixScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scrollBehavior = MiuixScrollBehavior()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val prefs = remember { context.getSharedPreferences(PREFS_NAME, android.content.Context.MODE_PRIVATE) }
    val enableBlur = LocalEnableBlur.current
    val blurBackdrop = rememberMiuixBlurBackdrop(
        enabled = enableBlur,
        backgroundColor = MiuixTheme.colorScheme.surface
    )
    val blurActive = blurBackdrop != null
    var isSearching by rememberSaveable { mutableStateOf(false) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var showOverflowMenu by rememberSaveable { mutableStateOf(false) }
    var showSortFilterMenu by rememberSaveable { mutableStateOf(false) }
    var showGidDialog by rememberSaveable { mutableStateOf(false) }
    var selectedTabIndex by rememberSaveable { mutableStateOf(0) }
    var appliedSortOrder by rememberSaveable { mutableStateOf(AppManagementSortOrder.NameAscending) }
    var appliedAppType by rememberSaveable { mutableStateOf(AppManagementAppType.All) }
    var appliedUserFilter by rememberSaveable { mutableStateOf(AppManagementUserFilter.All) }
    var selectedApps by rememberSaveable { mutableStateOf(setOf<String>()) }
    var showSmartSelectConfirm by rememberSaveable { mutableStateOf(false) }
    var smartSelecting by rememberSaveable { mutableStateOf(false) }
    var smartSelectApplyMode by rememberSaveable { mutableStateOf(SmartSelectApplyMode.Replace) }
    var expandedUidGroups by rememberSaveable { mutableStateOf(setOf<String>()) }
    var selectionReloadToken by rememberSaveable { mutableStateOf(0) }
    var isSaving by rememberSaveable { mutableStateOf(false) }
    var isGidSaving by rememberSaveable { mutableStateOf(false) }
    var gidRows by remember { mutableStateOf(buildEditableTextRows()) }
    var lastSavedProxyMode by remember { mutableStateOf<String?>(null) }
    val appState = rememberAppManagementState(context)
    val refreshTexts = listOf(
        stringResource(R.string.refresh_pulling),
        stringResource(R.string.refresh_release),
        stringResource(R.string.refresh_refresh),
        stringResource(R.string.refresh_complete)
    )
    val filteredGroups = remember(
        appState.apps,
        searchQuery,
        appliedAppType,
        appliedUserFilter,
        appliedSortOrder
    ) {
        val base = applyAppManagementFilters(
            apps = appState.apps,
            searchQuery = searchQuery,
            appType = appliedAppType,
            userFilter = appliedUserFilter,
            sortOrder = appliedSortOrder
        )
        buildAppManagementUidGroups(base)
    }
    val tabs = remember {
        listOf(
            R.string.app_management_tab_blacklist,
            R.string.app_management_tab_whitelist,
            R.string.app_management_tab_core
        )
    }

    val closeSearch = {
        isSearching = false
        searchQuery = ""
    }
    val pullToRefreshState = rememberPullToRefreshState()
    val filteredKeys = remember(filteredGroups) {
        filteredGroups.map { it.uidKey }
    }
    val selectionEnabled = selectedTabIndex != 2
    val currentProxyMode = when (selectedTabIndex) {
        1 -> "whitelist"
        2 -> "core"
        else -> "blacklist"
    }
    val smartSelectBodyRes = when (selectedTabIndex) {
        1 -> R.string.app_management_smart_select_whitelist_body
        else -> R.string.app_management_smart_select_blacklist_body
    }
    val currentSelectedApps = selectedApps.toSet()
    val displayGroups = remember(filteredGroups, selectedApps) {
        appManagementSelectedFirstGroups(filteredGroups, selectedApps)
    }
    val saveFailedMessage = stringResource(R.string.common_save_failed)

    var filtersLoaded by rememberSaveable { mutableStateOf(false) }

    val lifecycleOwner = LocalLifecycleOwner.current

    BackHandler(enabled = isSearching) {
        closeSearch()
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                selectionReloadToken += 1
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(filtersLoaded) {
        if (filtersLoaded) return@LaunchedEffect
        val sortIndex = prefs.getInt(KEY_SORT_ORDER, AppManagementSortOrder.NameAscending.ordinal)
        val appTypeIndex = prefs.getInt(KEY_APP_TYPE, AppManagementAppType.All.ordinal)
        val userFilterIndex = prefs.getInt(KEY_USER_FILTER, AppManagementUserFilter.All.ordinal)

        appliedSortOrder = AppManagementSortOrder.entries.getOrNull(sortIndex)
            ?: AppManagementSortOrder.NameAscending
        appliedAppType = AppManagementAppType.entries.getOrNull(appTypeIndex)
            ?: AppManagementAppType.All
        appliedUserFilter = AppManagementUserFilter.entries.getOrNull(userFilterIndex)
            ?: AppManagementUserFilter.All
        filtersLoaded = true
    }

    LaunchedEffect(filtersLoaded) {
        if (!filtersLoaded) return@LaunchedEffect
        val proxyMode = AppManagementRepository.readProxyMode().data
        selectedTabIndex = when (proxyMode) {
            "whitelist", "white" -> 1
            "core" -> 2
            else -> prefs.getInt(KEY_PROXY_MODE_TAB, selectedTabIndex).coerceIn(0, 2)
        }
    }

    LaunchedEffect(appliedSortOrder, appliedAppType, appliedUserFilter, filtersLoaded) {
        if (!filtersLoaded) return@LaunchedEffect
        prefs.edit()
            .putInt(KEY_SORT_ORDER, appliedSortOrder.ordinal)
            .putInt(KEY_APP_TYPE, appliedAppType.ordinal)
            .putInt(KEY_USER_FILTER, appliedUserFilter.ordinal)
            .apply()
    }

    LaunchedEffect(selectedApps, filtersLoaded) {
        if (!filtersLoaded) return@LaunchedEffect
        prefs.edit().putStringSet(KEY_SELECTED_CACHE, selectedApps).apply()
    }

    LaunchedEffect(selectedTabIndex, filtersLoaded) {
        if (!filtersLoaded) return@LaunchedEffect
        prefs.edit().putInt(KEY_PROXY_MODE_TAB, selectedTabIndex).apply()
    }

    LaunchedEffect(showGidDialog) {
        if (!showGidDialog) return@LaunchedEffect
        val result = AppManagementRepository.readGidList()
        gidRows = buildEditableTextRows(*result.data.orEmpty().toTypedArray())
    }

    LaunchedEffect(appState.apps, selectionReloadToken) {
        if (appState.apps.isEmpty()) return@LaunchedEffect
        val selectedResult = AppManagementRepository.readSelectedUids()
        val savedSelected = selectedResult.data.orEmpty()
        val cachedSelected = prefs.getStringSet(KEY_SELECTED_CACHE, emptySet())?.toSet().orEmpty()
        val sourceSelected = if (savedSelected.isNotEmpty()) {
            savedSelected
        } else {
            cachedSelected
        }
        val loadedSelectedApps = selectedAppUidsFromStoredValues(sourceSelected, appState.apps)
        val proxyMode = AppManagementRepository.readProxyMode().data
        val loadedProxyMode = when (proxyMode) {
            "whitelist", "white" -> "whitelist"
            "core" -> "core"
            else -> "blacklist"
        }
        val loadedTabIndex = when (loadedProxyMode) {
            "whitelist" -> 1
            "core" -> 2
            else -> 0
        }

        selectedApps = loadedSelectedApps
        selectedTabIndex = loadedTabIndex
        lastSavedProxyMode = loadedProxyMode
    }

    LaunchedEffect(smartSelecting, filteredGroups, selectedTabIndex, smartSelectApplyMode) {
        if (!smartSelecting) return@LaunchedEffect
        val appCtx = context.applicationContext
        val computed = withContext(Dispatchers.Default) {
            computeAppManagementSmartSelection(
                context = appCtx,
                groups = filteredGroups,
                proxyMode = currentProxyMode
            )
        }

        delay(120)
        selectedApps = when (smartSelectApplyMode) {
            SmartSelectApplyMode.Replace -> computed
            SmartSelectApplyMode.Merge -> selectedApps + computed
        }
        smartSelecting = false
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
                        title = stringResource(R.string.tools_app_management_title),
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
                                    if (isSearching) closeSearch() else isSearching = true
                                }
                            ) {
                                Icon(
                                    imageVector = MiuixIcons.Search,
                                    contentDescription = stringResource(R.string.app_management_search),
                                    tint = if (isSearching) MiuixTheme.colorScheme.primary else MiuixTheme.colorScheme.onSurface
                                )
                            }
                            Box {
                                IconButton(
                                    onClick = { showSortFilterMenu = true },
                                    holdDownState = showSortFilterMenu
                                ) {
                                    Icon(
                                        imageVector = MiuixIcons.Sort,
                                        contentDescription = stringResource(R.string.app_management_sort_filter_title),
                                        tint = MiuixTheme.colorScheme.onSurface
                                    )
                                }
                                val sortCriterion = appliedSortOrder.criterion()
                                val sortDescending = appliedSortOrder.descending()
                                OverlayCascadingListPopup(
                                    show = showSortFilterMenu,
                                    entries = listOf(
                                        DropdownEntry(
                                            items = listOf(
                                                DropdownItem(
                                                    text = stringResource(R.string.app_management_filter_app_type_title),
                                                    children = AppManagementAppType.entries.map { option ->
                                                        DropdownItem(
                                                            text = option.label(),
                                                            selected = appliedAppType == option,
                                                            onClick = { appliedAppType = option }
                                                        )
                                                    }
                                                )
                                            )
                                        ),
                                        DropdownEntry(
                                            items = listOf(
                                                DropdownItem(
                                                    text = stringResource(R.string.app_management_sort_mode_title),
                                                    children = AppManagementSortCriterion.entries.map { criterion ->
                                                        DropdownItem(
                                                            text = criterion.label(),
                                                            selected = sortCriterion == criterion,
                                                            onClick = {
                                                                appliedSortOrder = appManagementSortOrder(
                                                                    criterion = criterion,
                                                                    descending = sortDescending
                                                                )
                                                            }
                                                        )
                                                    }
                                                ),
                                                DropdownItem(
                                                    text = stringResource(R.string.app_management_sort_descending),
                                                    selected = sortDescending,
                                                    onClick = {
                                                        appliedSortOrder = appManagementSortOrder(
                                                            criterion = sortCriterion,
                                                            descending = !sortDescending
                                                        )
                                                    }
                                                )
                                            )
                                        ),
                                        DropdownEntry(
                                            items = listOf(
                                                DropdownItem(
                                                    text = stringResource(R.string.app_management_filter_user_title),
                                                    children = AppManagementUserFilter.entries.map { option ->
                                                        DropdownItem(
                                                            text = option.label(),
                                                            selected = appliedUserFilter == option,
                                                            onClick = { appliedUserFilter = option }
                                                        )
                                                    }
                                                )
                                            )
                                        )
                                    ),
                                    popupPositionProvider = BoxListPopupDefaults.MenuPositionProvider,
                                    alignment = PopupPositionProvider.Align.TopEnd,
                                    onDismissRequest = { showSortFilterMenu = false }
                                )
                            }
                            IconButton(
                                onClick = {
                                    if (isSaving) return@IconButton
                                    if (lastSavedProxyMode == null) {
                                        Toast.makeText(context, saveFailedMessage, Toast.LENGTH_SHORT).show()
                                        return@IconButton
                                    }
                                    val proxyMode = currentProxyMode
                                    val selected = currentSelectedApps
                                    isSaving = true
                                    scope.launch {
                                        val result = AppManagementRepository.saveAppManagement(proxyMode, selected)
                                        if (result.error == null) {
                                            lastSavedProxyMode = proxyMode
                                        }
                                        Toast.makeText(
                                            context,
                                            result.error?.ifBlank { saveFailedMessage }
                                                ?: context.getString(R.string.common_save_success),
                                            Toast.LENGTH_SHORT
                                        ).show()
                                        isSaving = false
                                        if (result.error == null) {
                                            scope.launch {
                                                val applyResult = AppManagementRepository.applyRuntimeIfRunning()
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
                            Box {
                                WindowListPopup(
                                    show = showOverflowMenu,
                                    popupPositionProvider = BoxListPopupDefaults.MenuPositionProvider,
                                    alignment = PopupPositionProvider.Align.TopEnd,
                                    onDismissRequest = { showOverflowMenu = false }
                                ) {
                                    ListPopupColumn {
                                        DropdownImpl(
                                            text = stringResource(R.string.app_management_gid_rules),
                                            optionSize = 4,
                                            isSelected = false,
                                            index = 0,
                                            onSelectedIndexChange = {
                                                showOverflowMenu = false
                                                showGidDialog = true
                                            }
                                        )
                                        HorizontalDivider()
                                        DropdownImpl(
                                            text = stringResource(R.string.app_management_smart_select),
                                            optionSize = 4,
                                            isSelected = false,
                                            index = 1,
                                            onSelectedIndexChange = {
                                                if (!selectionEnabled) {
                                                    showOverflowMenu = false
                                                    return@DropdownImpl
                                                }
                                                showOverflowMenu = false
                                                showSmartSelectConfirm = true
                                            }
                                        )
                                        DropdownImpl(
                                            text = stringResource(R.string.app_management_select_all),
                                            optionSize = 4,
                                            isSelected = false,
                                            index = 2,
                                            onSelectedIndexChange = {
                                                if (!selectionEnabled) {
                                                    showOverflowMenu = false
                                                    return@DropdownImpl
                                                }
                                                if (filteredKeys.isNotEmpty()) {
                                                    selectedApps = selectedApps + filteredKeys
                                                }
                                                showOverflowMenu = false
                                            }
                                        )
                                        DropdownImpl(
                                            text = stringResource(R.string.app_management_invert_selection),
                                            optionSize = 4,
                                            isSelected = false,
                                            index = 3,
                                            onSelectedIndexChange = {
                                                if (!selectionEnabled) {
                                                    showOverflowMenu = false
                                                    return@DropdownImpl
                                                }
                                                if (filteredKeys.isNotEmpty()) {
                                                    val filteredSet = filteredKeys.toSet()
                                                    selectedApps = selectedApps
                                                        .minus(filteredSet)
                                                        .plus(filteredSet.minus(selectedApps))
                                                }
                                                showOverflowMenu = false
                                            }
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = { showOverflowMenu = true },
                                    holdDownState = showOverflowMenu
                                ) {
                                    Icon(
                                        imageVector = MiuixIcons.MoreCircle,
                                        contentDescription = stringResource(R.string.app_management_more),
                                        tint = MiuixTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        },
                        scrollBehavior = scrollBehavior
                    )

                    AnimatedVisibility(
                        visible = isSearching,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut()
                    ) {
                        InputField(
                            query = searchQuery,
                            onQueryChange = { searchQuery = it },
                            onSearch = {},
                            expanded = isSearching,
                            onExpandedChange = { expanded ->
                                if (!expanded) closeSearch()
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .windowInsetsPadding(
                                    WindowInsets.systemBars.add(WindowInsets.displayCutout)
                                        .only(WindowInsetsSides.Horizontal)
                                )
                                .padding(start = 12.dp, end = 12.dp, bottom = 8.dp),
                            label = stringResource(R.string.app_management_search_hint)
                        )
                    }

                    MiuixTransparentTabRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .windowInsetsPadding(
                                WindowInsets.systemBars.add(WindowInsets.displayCutout)
                                    .only(WindowInsetsSides.Horizontal)
                            )
                            .padding(start = 12.dp, end = 12.dp, bottom = 8.dp),
                        tabs = tabs.map { stringResource(it) },
                        selectedTabIndex = selectedTabIndex,
                        onTabSelected = { selectedTabIndex = it }
                    )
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
            PullToRefresh(
                modifier = Modifier.fillMaxSize(),
                isRefreshing = appState.isRefreshing,
                onRefresh = { appState.refresh() },
                pullToRefreshState = pullToRefreshState,
                refreshTexts = refreshTexts,
                contentPadding = PaddingValues(top = innerPadding.calculateTopPadding())
            ) {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .nestedScroll(scrollBehavior.nestedScrollConnection)
                        .scrollEndHaptic()
                        .overScrollVertical()
                        .windowInsetsPadding(
                            WindowInsets.systemBars.add(WindowInsets.displayCutout)
                                .only(WindowInsetsSides.Horizontal)
                        )
                        .miuixBlurSource(blurBackdrop),
                    contentPadding = PaddingValues(
                        start = 12.dp,
                        top = innerPadding.calculateTopPadding() + 12.dp,
                        end = 12.dp,
                        bottom = innerPadding.calculateBottomPadding() + 12.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    overscrollEffect = null
                ) {
                    when {
                        appState.errorMessage != null && filteredGroups.isEmpty() -> {
                            item {
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = CardDefaults.defaultColors(
                                        color = MiuixTheme.colorScheme.surfaceContainer,
                                        contentColor = MiuixTheme.colorScheme.onSurfaceContainer
                                    )
                                ) {
                                    Text(
                                        text = appState.errorMessage.orEmpty(),
                                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp),
                                        color = MiuixTheme.colorScheme.error
                                    )
                                }
                            }
                        }
                        filteredGroups.isEmpty() && !appState.isLoading -> {
                            item {
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = CardDefaults.defaultColors(
                                        color = MiuixTheme.colorScheme.surfaceContainer,
                                        contentColor = MiuixTheme.colorScheme.onSurfaceContainer
                                    )
                                ) {
                                    Text(
                                        text = stringResource(R.string.app_management_empty),
                                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp),
                                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                                    )
                                }
                            }
                        }
                        else -> {
                            items(displayGroups) { group ->
                                val groupKey = group.uidKey
                                val isSelected = groupKey in selectedApps
                                val expanded = groupKey in expandedUidGroups
                                val onToggle = {
                                    selectedApps = if (isSelected) {
                                        selectedApps - groupKey
                                    } else {
                                        selectedApps + groupKey
                                    }
                                }
                                val onToggleExpand = {
                                    if (group.apps.size > 1) {
                                        expandedUidGroups = if (expanded) {
                                            expandedUidGroups - groupKey
                                        } else {
                                            expandedUidGroups + groupKey
                                        }
                                    }
                                }
                                AppManagementMiuixGroupItem(
                                    group = group,
                                    isSelected = isSelected,
                                    expanded = expanded,
                                    enabled = selectionEnabled,
                                    onToggle = onToggle,
                                    onToggleExpand = onToggleExpand
                                )
                            }
                        }
                    }
                }
            }

            if (appState.isLoading && appState.apps.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = androidx.compose.ui.Alignment.Center
                ) {
                    InfiniteProgressIndicator(
                        color = MiuixTheme.colorScheme.primary,
                        size = 20.dp,
                        strokeWidth = 2.dp,
                        orbitingDotSize = 2.dp
                    )
                }
            }

            OverlayDialog(
                show = showSmartSelectConfirm,
                title = stringResource(R.string.app_management_smart_select_title),
                summary = stringResource(smartSelectBodyRes),
                renderInRootScaffold = false,
                onDismissRequest = { showSmartSelectConfirm = false },
                content = {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            TextButton(
                                text = stringResource(R.string.app_management_smart_select_replace),
                                onClick = {
                                    smartSelectApplyMode = SmartSelectApplyMode.Replace
                                    showSmartSelectConfirm = false
                                    smartSelecting = true
                                },
                                modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.textButtonColorsPrimary()
                            )
                            Spacer(Modifier.width(20.dp))
                            TextButton(
                                text = stringResource(R.string.app_management_smart_select_merge),
                                onClick = {
                                    smartSelectApplyMode = SmartSelectApplyMode.Merge
                                    showSmartSelectConfirm = false
                                    smartSelecting = true
                                },
                                modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.textButtonColorsPrimary()
                            )
                        }
                        Spacer(Modifier.height(12.dp))
                        TextButton(
                            text = stringResource(R.string.action_cancel),
                            onClick = { showSmartSelectConfirm = false },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            )

            OverlayDialog(
                show = smartSelecting,
                title = stringResource(R.string.app_management_smart_selecting_title),
                summary = "",
                renderInRootScaffold = false,
                onDismissRequest = { },
                content = {
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        InfiniteProgressIndicator(
                            color = MiuixTheme.colorScheme.primary,
                            size = 20.dp,
                            strokeWidth = 2.dp,
                            orbitingDotSize = 2.dp
                        )
                    }
                }
            )

            if (showGidDialog) {
                AppManagementMiuixGidDialog(
                    rows = gidRows,
                    onRowsChange = { gidRows = it },
                    isSaving = isGidSaving,
                    onDismiss = { showGidDialog = false },
                    onSave = {
                        if (isGidSaving) return@AppManagementMiuixGidDialog
                        val gids = gidRows
                            .nonBlankValues()
                            .filter { it.all(Char::isDigit) }
                        isGidSaving = true
                        scope.launch {
                            val result = AppManagementRepository.writeGidList(gids)
                            if (result.error == null) {
                                showGidDialog = false
                                Toast.makeText(
                                    context,
                                    context.getString(R.string.common_save_success),
                                    Toast.LENGTH_SHORT
                                ).show()
                                val applyResult = AppManagementRepository.applyRuntimeIfRunning()
                                val applyError = applyResult.error
                                if (!applyError.isNullOrBlank()) {
                                    Toast.makeText(context, applyError, Toast.LENGTH_SHORT).show()
                                }
                            } else {
                                Toast.makeText(
                                    context,
                                    result.error.ifBlank { saveFailedMessage },
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                            isGidSaving = false
                        }
                    }
                )
            }
        }
    }
}

private const val PREFS_NAME = "tools_app_management"
private const val KEY_SORT_ORDER = "app_management_sort_order"
private const val KEY_APP_TYPE = "app_management_app_type"
private const val KEY_USER_FILTER = "app_management_user_filter"
private const val KEY_PROXY_MODE_TAB = "app_management_proxy_mode_tab"
private const val KEY_SELECTED_CACHE = "app_management_selected_cache"
private val AppManagementMiuixCardCornerRadius = 18.dp

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AppManagementMiuixGroupItem(
    group: AppManagementUidGroup,
    isSelected: Boolean,
    expanded: Boolean,
    enabled: Boolean,
    onToggle: () -> Unit,
    onToggleExpand: () -> Unit
) {
    val app = group.primary
    Card(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = AppManagementMiuixCardCornerRadius,
        colors = CardDefaults.defaultColors(
            color = if (isSelected) {
                MiuixTheme.colorScheme.secondaryContainer
            } else {
                MiuixTheme.colorScheme.surfaceContainer
            },
            contentColor = MiuixTheme.colorScheme.onSurfaceContainer
        ),
        insideMargin = PaddingValues(0.dp),
        pressFeedbackType = if (enabled) PressFeedbackType.Sink else PressFeedbackType.None,
        showIndication = true,
        onClick = if (enabled) onToggle else null,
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
                        .size(40.dp)
                        .alpha(if (enabled) 1f else 0.45f),
                    size = 40.dp
                )
                Column(
                    modifier = Modifier
                        .weight(1f)
                ) {
                    Text(
                        text = group.title,
                        modifier = Modifier
                            .fillMaxWidth()
                            .basicMarquee(),
                        color = if (enabled) {
                            MiuixTheme.colorScheme.onSurface
                        } else {
                            MiuixTheme.colorScheme.onSurfaceVariantSummary
                        },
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
                Row(
                    modifier = Modifier.padding(start = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AppManagementMiuixUidBadge(uid = group.uidKey, enabled = enabled)
                    Checkbox(
                        state = ToggleableState(isSelected),
                        enabled = enabled,
                        onClick = if (enabled) {
                            { onToggle() }
                        } else {
                            null
                        }
                    )
                }
            }
            AnimatedVisibility(
                visible = expanded && group.apps.size > 1,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    group.apps.forEach { child ->
                        AppManagementMiuixChildItem(
                            app = child,
                            enabled = enabled
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AppManagementMiuixChildItem(
    app: AppManagementRepository.AppEntry,
    enabled: Boolean
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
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
                    MiuixTheme.colorScheme.onSurfaceVariantSummary
                },
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Clip
            )
            Text(
                text = "${app.userId}:${app.packageName}",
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
private fun AppManagementMiuixUidBadge(
    uid: String,
    enabled: Boolean
) {
    Text(
        text = "#$uid",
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
@Composable
private fun buildAppSummary(app: com.box.app.data.backend.AppManagementRepository.AppEntry): String {
    val parts = mutableListOf<String>()
    parts += if (app.isSystem) {
        stringResource(R.string.app_management_scope_system)
    } else {
        stringResource(R.string.app_management_scope_user)
    }
    parts += when (app.userId) {
        0 -> stringResource(R.string.app_management_scope_main_user)
        10 -> stringResource(R.string.app_management_scope_work)
        else -> stringResource(R.string.app_management_scope_user_id, app.userId)
    }
    if (!app.hasNetworkPermission) {
        parts += stringResource(R.string.app_management_scope_no_network)
    }
    return parts.joinToString(" · ")
}



@Composable
private fun AppManagementMiuixGidDialog(
    rows: List<EditableTextRow>,
    onRowsChange: (List<EditableTextRow>) -> Unit,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSave: () -> Unit
) {
    val safeRows = if (rows.isEmpty()) listOf(createEmptyEditableTextRow()) else rows
    val currentRows by rememberUpdatedState(safeRows)

    OverlayDialog(
        show = true,
        title = stringResource(R.string.app_management_gid_rules),
        summary = stringResource(R.string.app_management_gid_summary),
        renderInRootScaffold = false,
        onDismissRequest = {
            if (!isSaving) {
                onDismiss()
            }
        },
        content = {
            Column(
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 360.dp)
                        .verticalScroll(rememberScrollState())
                ) {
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
                                enabled = !isSaving,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 18.dp, end = 18.dp, bottom = 12.dp),
                                label = stringResource(R.string.app_management_gid_hint),
                                useLabelAsPlaceholder = false,
                                lineLimits = TextFieldLineLimits.SingleLine,
                                scrollState = scrollState,
                                trailingIcon = {
                                    IconButton(
                                        onClick = {
                                            if (!isSaving) {
                                                onRowsChange(currentRows.removeEditableTextRowOrClear(row.id))
                                            }
                                        }
                                    ) {
                                        Icon(
                                            imageVector = MiuixIcons.Delete,
                                            contentDescription = null,
                                            tint = if (isSaving) {
                                                MiuixTheme.colorScheme.disabledOnSecondaryVariant
                                            } else {
                                                MiuixTheme.colorScheme.onSurface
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
                            .clickable(enabled = !isSaving) {
                                onRowsChange(currentRows + createEmptyEditableTextRow())
                            }
                            .padding(horizontal = 18.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = {
                                if (!isSaving) {
                                    onRowsChange(currentRows + createEmptyEditableTextRow())
                                }
                            }
                        ) {
                            Icon(
                                imageVector = MiuixIcons.AddCircle,
                                contentDescription = null,
                                tint = if (isSaving) {
                                    MiuixTheme.colorScheme.disabledOnSecondaryVariant
                                } else {
                                    MiuixTheme.colorScheme.primary
                                }
                            )
                        }
                        Text(
                            text = stringResource(R.string.app_management_gid_add_item),
                            color = if (isSaving) {
                                MiuixTheme.colorScheme.disabledOnSecondaryVariant
                            } else {
                                MiuixTheme.colorScheme.primary
                            }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    TextButton(
                        text = stringResource(R.string.action_cancel),
                        onClick = {
                            if (!isSaving) {
                                onDismiss()
                            }
                        },
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(20.dp))
                    TextButton(
                        text = stringResource(R.string.save),
                        onClick = {
                            if (!isSaving) {
                                onSave()
                            }
                        },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.textButtonColorsPrimary()
                    )
                }
            }
        }
    )
}
