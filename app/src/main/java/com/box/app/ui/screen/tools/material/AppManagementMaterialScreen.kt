package com.box.app.ui.screen.tools.material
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
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeFlexibleTopAppBar
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.key
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.text.input.TextFieldState
import com.box.app.ui.component.material.MaterialExpressiveDropdownMenu as DropdownMenu
import com.box.app.R
import com.box.app.data.backend.AppManagementRepository
import com.box.app.ui.component.AppIconImage
import com.box.app.ui.component.material.MaterialExpressiveActionDropdownMenuItem
import com.box.app.ui.component.material.MaterialExpressiveCheckedDropdownMenuItem
import com.box.app.ui.component.material.MaterialExpressiveDropdownMenuGroup
import com.box.app.ui.component.material.MaterialExpressiveSelectableDropdownMenuItem
import com.box.app.ui.component.material.MaterialMonetActionIconButton
import com.box.app.ui.component.material.MaterialSegmentedGroup
import com.box.app.ui.component.material.MaterialSegmentedItem
import com.box.app.ui.component.material.MaterialSegmentedSlot
import com.box.app.ui.component.material.materialMonetActionIconColor
import com.box.app.ui.component.material.materialMonetCardContainerColor
import com.box.app.ui.component.material.materialMonetPageContainerColor
import com.box.app.ui.component.material.materialMonetTopAppBarBlur
import com.box.app.ui.component.material.materialMonetBlurSource
import com.box.app.ui.component.material.materialMonetTopAppBarContainerColor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private enum class AppManagementFilterSubmenu {
    AppType,
    Sort,
    User
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun AppManagementMaterialScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(rememberTopAppBarState())
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val prefs = remember { context.getSharedPreferences(PREFS_NAME, android.content.Context.MODE_PRIVATE) }
    var isSearching by rememberSaveable { mutableStateOf(false) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var showOverflowMenu by rememberSaveable { mutableStateOf(false) }
    var showSortFilterMenu by rememberSaveable { mutableStateOf(false) }
    var filterSubmenu by rememberSaveable { mutableStateOf<AppManagementFilterSubmenu?>(null) }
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
    var isSaving by rememberSaveable { mutableStateOf(false) }
    var isGidSaving by rememberSaveable { mutableStateOf(false) }
    var gidRows by remember { mutableStateOf(buildEditableTextRows()) }
    var lastSavedProxyMode by remember { mutableStateOf<String?>(null) }
    val appState = rememberAppManagementState(context)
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
    var filtersLoaded by rememberSaveable { mutableStateOf(false) }
    val saveFailedMessage = stringResource(R.string.common_save_failed)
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
    val showRefreshIndicator = appState.isRefreshing || (appState.isLoading && appState.apps.isEmpty())

    BackHandler(enabled = isSearching) {
        closeSearch()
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

    LaunchedEffect(appState.apps) {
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
        val loadedProxyMode = when (AppManagementRepository.readProxyMode().data) {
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
                        title = { Text(stringResource(R.string.tools_app_management_title)) },
                        actions = {
                            MaterialMonetActionIconButton(
                                onClick = {
                                    if (isSearching) closeSearch() else isSearching = true
                                },
                                active = isSearching
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Search,
                                    contentDescription = stringResource(R.string.app_management_search)
                                )
                            }
                            IconButton(onClick = { showSortFilterMenu = true }) {
                                Icon(
                                    imageVector = Icons.Rounded.Tune,
                                    contentDescription = stringResource(R.string.app_management_sort_filter_title),
                                    tint = materialMonetActionIconColor()
                                )
                                DropdownMenu(
                                    expanded = showSortFilterMenu,
                                    onDismissRequest = {
                                        showSortFilterMenu = false
                                        filterSubmenu = null
                                    }
                                ) {
                                    val closeMenu = {
                                        showSortFilterMenu = false
                                        filterSubmenu = null
                                    }
                                    val sortCriterion = appliedSortOrder.criterion()
                                    val sortDescending = appliedSortOrder.descending()
                                    if (filterSubmenu == null) {
                                            MaterialExpressiveDropdownMenuGroup(index = 0, count = 3) {
                                                MaterialExpressiveActionDropdownMenuItem(
                                                    itemIndex = 0,
                                                    itemCount = 1,
                                                    text = { Text(stringResource(R.string.app_management_filter_app_type_title)) },
                                                    trailingIcon = {
                                                        Icon(
                                                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                                            contentDescription = null,
                                                            tint = MaterialTheme.colorScheme.outline
                                                        )
                                                    },
                                                    onClick = { filterSubmenu = AppManagementFilterSubmenu.AppType }
                                                )
                                            }
                                            MaterialExpressiveDropdownMenuGroup(index = 1, count = 3) {
                                                MaterialExpressiveActionDropdownMenuItem(
                                                    itemIndex = 0,
                                                    itemCount = 2,
                                                    text = { Text(stringResource(R.string.app_management_sort_mode_title)) },
                                                    trailingIcon = {
                                                        Icon(
                                                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                                            contentDescription = null,
                                                            tint = MaterialTheme.colorScheme.outline
                                                        )
                                                    },
                                                    onClick = { filterSubmenu = AppManagementFilterSubmenu.Sort }
                                                )
                                                MaterialExpressiveCheckedDropdownMenuItem(
                                                    checked = sortDescending,
                                                    itemIndex = 1,
                                                    itemCount = 2,
                                                    text = { Text(stringResource(R.string.app_management_sort_descending)) },
                                                    onClick = {
                                                        appliedSortOrder = appManagementSortOrder(
                                                            criterion = sortCriterion,
                                                            descending = !sortDescending
                                                        )
                                                        closeMenu()
                                                    }
                                                )
                                            }
                                            MaterialExpressiveDropdownMenuGroup(index = 2, count = 3) {
                                                MaterialExpressiveActionDropdownMenuItem(
                                                    itemIndex = 0,
                                                    itemCount = 1,
                                                    text = { Text(stringResource(R.string.app_management_filter_user_title)) },
                                                    trailingIcon = {
                                                        Icon(
                                                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                                            contentDescription = null,
                                                            tint = MaterialTheme.colorScheme.outline
                                                        )
                                                    },
                                                    onClick = { filterSubmenu = AppManagementFilterSubmenu.User }
                                                )
                                            }
                                        } else {
                                            MaterialExpressiveDropdownMenuGroup(index = 0, count = 2) {
                                                MaterialExpressiveActionDropdownMenuItem(
                                                    itemIndex = 0,
                                                    itemCount = 1,
                                                    text = { Text(stringResource(R.string.back)) },
                                                    onClick = { filterSubmenu = null }
                                                )
                                            }
                                            MaterialExpressiveDropdownMenuGroup(index = 1, count = 2) {
                                                when (filterSubmenu) {
                                                    AppManagementFilterSubmenu.AppType -> {
                                                        AppManagementAppType.entries.forEachIndexed { index, option ->
                                                            MaterialExpressiveSelectableDropdownMenuItem(
                                                                selected = appliedAppType == option,
                                                                itemIndex = index,
                                                                itemCount = AppManagementAppType.entries.size,
                                                                text = { Text(option.label()) },
                                                                onClick = {
                                                                    appliedAppType = option
                                                                    showSortFilterMenu = false
                                                                    filterSubmenu = null
                                                                }
                                                            )
                                                        }
                                                    }
                                                    AppManagementFilterSubmenu.Sort -> {
                                                        AppManagementSortCriterion.entries.forEachIndexed { index, criterion ->
                                                            MaterialExpressiveSelectableDropdownMenuItem(
                                                                selected = sortCriterion == criterion,
                                                                itemIndex = index,
                                                                itemCount = AppManagementSortCriterion.entries.size,
                                                                text = { Text(criterion.label()) },
                                                                onClick = {
                                                                    appliedSortOrder = appManagementSortOrder(
                                                                        criterion = criterion,
                                                                        descending = sortDescending
                                                                    )
                                                                    showSortFilterMenu = false
                                                                    filterSubmenu = null
                                                                }
                                                            )
                                                        }
                                                    }
                                                    AppManagementFilterSubmenu.User -> {
                                                        AppManagementUserFilter.entries.forEachIndexed { index, option ->
                                                            MaterialExpressiveSelectableDropdownMenuItem(
                                                                selected = appliedUserFilter == option,
                                                                itemIndex = index,
                                                                itemCount = AppManagementUserFilter.entries.size,
                                                                text = { Text(option.label()) },
                                                                onClick = {
                                                                    appliedUserFilter = option
                                                                    showSortFilterMenu = false
                                                                    filterSubmenu = null
                                                                }
                                                            )
                                                        }
                                                    }
                                                    null -> Unit
                                                }
                                            }
                                        }
                                }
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
                                    contentDescription = stringResource(R.string.save)
                                )
                            }
                            IconButton(onClick = { showOverflowMenu = true }) {
                                Icon(
                                    imageVector = Icons.Filled.MoreVert,
                                    contentDescription = stringResource(R.string.app_management_more)
                                )
                                DropdownMenu(
                                    expanded = showOverflowMenu,
                                    onDismissRequest = { showOverflowMenu = false }
                                ) {
                                    MaterialExpressiveDropdownMenuGroup {
                                        MaterialExpressiveActionDropdownMenuItem(
                                            itemIndex = 0,
                                            itemCount = 4,
                                            text = { Text(stringResource(R.string.app_management_gid_rules)) },
                                            onClick = {
                                                showOverflowMenu = false
                                                showGidDialog = true
                                            }
                                        )
                                        MaterialExpressiveActionDropdownMenuItem(
                                            itemIndex = 1,
                                            itemCount = 4,
                                            text = { Text(stringResource(R.string.app_management_smart_select)) },
                                            enabled = selectionEnabled,
                                            onClick = {
                                                if (!selectionEnabled) {
                                                    showOverflowMenu = false
                                                    return@MaterialExpressiveActionDropdownMenuItem
                                                }
                                                showOverflowMenu = false
                                                showSmartSelectConfirm = true
                                            }
                                        )
                                        MaterialExpressiveActionDropdownMenuItem(
                                            itemIndex = 2,
                                            itemCount = 4,
                                            text = { Text(stringResource(R.string.app_management_select_all)) },
                                            enabled = selectionEnabled,
                                            onClick = {
                                                if (!selectionEnabled) {
                                                    showOverflowMenu = false
                                                    return@MaterialExpressiveActionDropdownMenuItem
                                                }
                                                if (filteredKeys.isNotEmpty()) {
                                                    selectedApps = selectedApps + filteredKeys
                                                }
                                                showOverflowMenu = false
                                            }
                                        )
                                        MaterialExpressiveActionDropdownMenuItem(
                                            itemIndex = 3,
                                            itemCount = 4,
                                            text = { Text(stringResource(R.string.app_management_invert_selection)) },
                                            enabled = selectionEnabled,
                                            onClick = {
                                                if (!selectionEnabled) {
                                                    showOverflowMenu = false
                                                    return@MaterialExpressiveActionDropdownMenuItem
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
                            }
                        },
                        colors = com.box.app.ui.component.material.materialMonetTopAppBarColors(),
                        windowInsets = WindowInsets.safeDrawing.only(
                            WindowInsetsSides.Top + WindowInsetsSides.Horizontal
                        ),
                        scrollBehavior = scrollBehavior
                    )

                    AnimatedVisibility(
                        visible = isSearching,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut()
                    ) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            modifier = Modifier
                                .fillMaxWidth()
                                .windowInsetsPadding(
                                    WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)
                                )
                                .padding(start = 16.dp, end = 16.dp, bottom = 8.dp),
                            singleLine = true,
                            shape = RoundedCornerShape(28.dp),
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.Search,
                                    contentDescription = null
                                )
                            },
                            trailingIcon = {
                                if (searchQuery.isNotEmpty()) {
                                    IconButton(onClick = { searchQuery = "" }) {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = null
                                        )
                                    }
                                }
                            }
                        )
                    }

                    PrimaryTabRow(
                        selectedTabIndex = selectedTabIndex,
                        containerColor = Color.Transparent,
                        modifier = Modifier
                            .fillMaxWidth()
                            .windowInsetsPadding(
                                WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)
                            )
                    ) {
                        tabs.forEachIndexed { index, titleRes ->
                            Tab(
                                selected = selectedTabIndex == index,
                                onClick = { selectedTabIndex = index },
                                text = {
                                    Text(
                                        text = stringResource(titleRes),
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                }
                            )
                        }
                    }
                }
            }
        },
        contentWindowInsets = WindowInsets.safeDrawing.only(
            WindowInsetsSides.Top + WindowInsetsSides.Horizontal
        )
    ) { paddingValues ->
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .materialMonetBlurSource()
                .nestedScroll(scrollBehavior.nestedScrollConnection),
            color = materialMonetPageContainerColor()
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                PullToRefreshBox(
                    modifier = Modifier.fillMaxSize(),
                isRefreshing = showRefreshIndicator,
                onRefresh = { appState.refresh() },
                state = pullToRefreshState,
                indicator = {
                    PullToRefreshDefaults.LoadingIndicator(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = paddingValues.calculateTopPadding()),
                        isRefreshing = showRefreshIndicator,
                        state = pullToRefreshState
                    )
                }
            ) {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            top = paddingValues.calculateTopPadding() + 12.dp,
                            end = 16.dp,
                            bottom = paddingValues.calculateBottomPadding() + 12.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        when {
                            appState.errorMessage != null && filteredGroups.isEmpty() -> {
                                item {
                                    Card(
                                        modifier = Modifier.fillMaxWidth(),
                                        colors = CardDefaults.cardColors(
                                            containerColor = materialMonetCardContainerColor()
                                        ),
                                        shape = MaterialTheme.shapes.large
                                    ) {
                                        Text(
                                            text = appState.errorMessage.orEmpty(),
                                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 18.dp),
                                            color = MaterialTheme.colorScheme.error
                                        )
                                    }
                                }
                            }
                            filteredGroups.isEmpty() && !appState.isLoading -> {
                                item {
                                    Card(
                                        modifier = Modifier.fillMaxWidth(),
                                        colors = CardDefaults.cardColors(
                                            containerColor = materialMonetCardContainerColor()
                                        ),
                                        shape = MaterialTheme.shapes.large
                                    ) {
                                        Text(
                                            text = stringResource(R.string.app_management_empty),
                                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 18.dp),
                                            color = MaterialTheme.colorScheme.outline
                                        )
                                    }
                                }
                            }
                            else -> {
                                itemsIndexed(
                                    displayGroups,
                                    key = { _, group -> group.uidKey }
                                ) { index, group ->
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
                                    MaterialSegmentedSlot(
                                        index = index,
                                        count = displayGroups.size
                                    ) {
                                        AppManagementMaterialGroupItem(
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
                }

            }
        }

        if (showSmartSelectConfirm) {
            AlertDialog(
                onDismissRequest = { showSmartSelectConfirm = false },
                title = { Text(stringResource(R.string.app_management_smart_select_title)) },
                text = { Text(stringResource(smartSelectBodyRes)) },
                confirmButton = {
                    TextButton(
                        onClick = {
                            smartSelectApplyMode = SmartSelectApplyMode.Replace
                            showSmartSelectConfirm = false
                            smartSelecting = true
                        }
                    ) {
                        Text(stringResource(R.string.app_management_smart_select_replace))
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = {
                            smartSelectApplyMode = SmartSelectApplyMode.Merge
                            showSmartSelectConfirm = false
                            smartSelecting = true
                        }
                    ) {
                        Text(stringResource(R.string.app_management_smart_select_merge))
                    }
                }
            )
        }

        if (smartSelecting) {
            AlertDialog(
                onDismissRequest = { },
                title = { Text(stringResource(R.string.app_management_smart_selecting_title)) },
                text = { CircularProgressIndicator(strokeWidth = 2.dp) },
                confirmButton = {}
            )
        }

        if (showGidDialog) {
            AppManagementMaterialGidDialog(
                rows = gidRows,
                onRowsChange = { gidRows = it },
                isSaving = isGidSaving,
                onDismiss = { showGidDialog = false },
                onSave = {
                    if (isGidSaving) return@AppManagementMaterialGidDialog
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

private const val PREFS_NAME = "tools_app_management"
private const val KEY_SORT_ORDER = "app_management_sort_order"
private const val KEY_APP_TYPE = "app_management_app_type"
private const val KEY_USER_FILTER = "app_management_user_filter"
private const val KEY_PROXY_MODE_TAB = "app_management_proxy_mode_tab"
private const val KEY_SELECTED_CACHE = "app_management_selected_cache"

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun AppManagementMaterialGroupItem(
    group: AppManagementUidGroup,
    isSelected: Boolean,
    expanded: Boolean,
    enabled: Boolean,
    onToggle: () -> Unit,
    onToggleExpand: () -> Unit
) {
    val app = group.primary
    Column(modifier = Modifier.fillMaxWidth()) {
        MaterialSegmentedItem(
            onClick = onToggle,
            onLongClick = if (group.apps.size > 1) onToggleExpand else null,
            enabled = enabled,
            colors = ListItemDefaults.segmentedColors().copy(
                containerColor = if (isSelected) {
                    MaterialTheme.colorScheme.primaryContainer
                } else {
                    materialMonetCardContainerColor()
                },
                disabledContainerColor = materialMonetCardContainerColor(),
                supportingContentColor = MaterialTheme.colorScheme.onSurfaceVariant
            ),
            leadingContent = {
                AppIconImage(
                    packageName = app.packageName,
                    label = app.label,
                    modifier = Modifier
                        .size(40.dp)
                        .alpha(if (enabled) 1f else 0.45f),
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
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AppManagementMaterialUidBadge(uid = group.uidKey, enabled = enabled)
                    Checkbox(
                        checked = isSelected,
                        enabled = enabled,
                        onCheckedChange = if (enabled) {
                            { onToggle() }
                        } else {
                            null
                        }
                    )
                }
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
                        AppManagementMaterialChildItem(
                            app = child,
                            isSelected = isSelected,
                            enabled = enabled,
                            onToggle = onToggle
                        )
                    }
                }
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun AppManagementMaterialChildItem(
    app: AppManagementRepository.AppEntry,
    isSelected: Boolean,
    enabled: Boolean,
    onToggle: () -> Unit
) {
    MaterialSegmentedItem(
        modifier = Modifier.fillMaxWidth(),
        onClick = onToggle,
        enabled = enabled,
        colors = ListItemDefaults.segmentedColors().copy(
            containerColor = if (isSelected) {
                MaterialTheme.colorScheme.primaryContainer
            } else {
                materialMonetCardContainerColor()
            },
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
                text = "${app.userId}:${app.packageName}",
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
private fun AppManagementMaterialUidBadge(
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
private fun AppManagementMaterialGidDialog(
    rows: List<EditableTextRow>,
    onRowsChange: (List<EditableTextRow>) -> Unit,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSave: () -> Unit
) {
    val safeRows = if (rows.isEmpty()) listOf(createEmptyEditableTextRow()) else rows
    val currentRows by rememberUpdatedState(safeRows)

    AlertDialog(
        onDismissRequest = {
            if (!isSaving) {
                onDismiss()
            }
        },
        title = { Text(stringResource(R.string.app_management_gid_rules)) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 360.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = stringResource(R.string.app_management_gid_summary),
                    color = MaterialTheme.colorScheme.outline,
                    style = MaterialTheme.typography.bodySmall
                )
                safeRows.forEach { row ->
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

                        OutlinedTextField(
                            state = textState,
                            enabled = !isSaving,
                            modifier = Modifier.fillMaxWidth(),
                            lineLimits = TextFieldLineLimits.SingleLine,
                            label = { Text(stringResource(R.string.app_management_gid_hint)) },
                            trailingIcon = {
                                IconButton(
                                    onClick = {
                                        if (!isSaving) {
                                            onRowsChange(currentRows.removeEditableTextRowOrClear(row.id))
                                        }
                                    },
                                    enabled = !isSaving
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
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(enabled = !isSaving) {
                            onRowsChange(currentRows + createEmptyEditableTextRow())
                        }
                        .padding(horizontal = 4.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = { onRowsChange(currentRows + createEmptyEditableTextRow()) },
                        enabled = !isSaving
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = null
                        )
                    }
                    Text(
                        text = stringResource(R.string.app_management_gid_add_item),
                        color = if (isSaving) {
                            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                        } else {
                            MaterialTheme.colorScheme.primary
                        }
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onSave,
                enabled = !isSaving
            ) {
                Text(stringResource(R.string.save))
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !isSaving
            ) {
                Text(stringResource(R.string.action_cancel))
            }
        }
    )
}
