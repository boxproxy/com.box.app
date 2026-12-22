package com.box.app.ui.screen.tools.material
import com.box.app.ui.screen.tools.*

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeFlexibleTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.box.app.R
import com.box.app.data.ProxySelectorPreferences
import com.box.app.data.backend.ClashApiClient
import com.box.app.data.backend.HomeServiceRepository
import com.box.app.data.backend.ProxySelectorRepository
import com.box.app.data.backend.RuleRepository
import com.box.app.ui.component.material.materialMonetPageContainerColor
import com.box.app.ui.component.material.materialMonetTopAppBarBlur
import com.box.app.ui.component.material.materialMonetBlurSource
import com.box.app.ui.component.material.materialMonetTopAppBarContainerColor
import com.box.app.ui.component.ApiLinkedPage
import com.box.app.ui.component.material.ApiLinkedPagesMaterialTabs
import com.box.app.ui.component.ProxyInlineIcon
import com.box.app.ui.component.rememberPullRefreshBinding
import com.box.app.ui.component.material.MaterialEmptyStateCard
import com.box.app.ui.component.material.MaterialMonetActionIconButton
import com.box.app.ui.component.material.MaterialSegmentedGroup
import com.box.app.ui.component.material.materialMonetCardContainerColor
import com.box.app.ui.component.material.MaterialSegmentedItem
import com.box.app.ui.component.material.MaterialSegmentedSlot
import com.box.app.ui.component.material.MaterialSegmentedSurface
import com.box.app.ui.screen.home.apiPanelUnavailableHint
import com.box.app.ui.screen.home.apiPanelUnavailableTitle
import com.box.app.ui.screen.home.rememberPolicyIconUris
import com.box.app.ui.screen.home.material.MaterialLatencyBadge
import com.box.app.ui.screen.home.material.MaterialNodeTile
import com.box.app.ui.screen.home.withProxyChainLatencyMeasurements
import com.box.app.ui.screen.home.withGroupProxyLatencies
import com.box.app.ui.screen.home.withSelectedProxy
import com.box.app.ui.modifier.noRippleClickable
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.icon.extended.Close
import top.yukonga.miuix.kmp.icon.extended.Download
import top.yukonga.miuix.kmp.icon.extended.Search

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun RulesMaterialScreen(
    onBack: () -> Unit,
    showProxySelectorEntry: Boolean,
    showBackButton: Boolean = true,
    embeddedInApiPanel: Boolean = false,
    embeddedContainerColor: Color? = null,
    state: RulesUiState = rememberRulesUiState(),
    contentMode: RulesContentMode = RulesContentMode.FollowState,
    bottomPadding: Dp = 0.dp,
    embeddedTopPadding: Dp = 0.dp,
    embeddedRefreshTopPadding: Dp = 0.dp,
    embeddedHorizontalPadding: Dp = 16.dp,
    embeddedScrollModifier: Modifier = Modifier,
    onPanelActions: ((@Composable RowScope.() -> Unit) -> Unit)? = null,
    onPanelTopExtra: ((@Composable () -> Unit) -> Unit)? = null,
    onOpenProxySelector: () -> Unit,
    onOpenNetSpeed: () -> Unit,
    onOpenSubscription: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val pullToRefreshState = rememberPullToRefreshState()
    val serviceState by HomeServiceRepository.state.collectAsState()
    val serviceRunning = serviceState.info.isRunning
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(rememberTopAppBarState())
    val tabs = rulesTabTitles()
    val effectiveTabIndex = when (contentMode) {
        RulesContentMode.FollowState -> state.selectedTabIndex
        RulesContentMode.Rules -> RULES_TAB_RULES
        RulesContentMode.Providers -> RULES_TAB_PROVIDERS
    }
    val showInternalTabs = contentMode == RulesContentMode.FollowState
    val filteredRules = rememberFilteredRules(state.loadResult.rules, state.searchQuery)
    val filteredProviders = rememberFilteredProviders(state.loadResult.providers, state.searchQuery)
    val updateDoneText = stringResource(R.string.rules_update_done)
    val updateFailedText = stringResource(R.string.rules_update_failed)
    val stoppedServiceMessage = stringResource(R.string.home_api_config_error_service_stopped)
    RulesLookupEffect(state)
    var silentRefreshInFlight by remember { mutableStateOf(false) }

    fun selectTab(index: Int) {
        state.selectedTabIndex = index
    }

    fun refreshRules(
        force: Boolean = false,
        silent: Boolean = false,
        onLoaded: ((RuleRepository.LoadResult) -> Unit)? = null
    ) {
        if (!serviceRunning) {
            state.clearForStoppedService(stoppedServiceMessage)
            onLoaded?.invoke(state.loadResult)
            return
        }
        if (!force && state.initialLoadStarted && !state.loadInFlight) {
            onLoaded?.invoke(state.loadResult)
            return
        }
        state.initialLoadStarted = true
        if (!force) {
            RuleRepository.cachedLoad()?.let { cached ->
                state.loadResult = cached
                state.loading = false
                onLoaded?.invoke(cached)
                return
            }
            if (state.loadInFlight) return
        }
        state.loading = state.loadResult.rules.isEmpty() && state.loadResult.providers.isEmpty()
        state.loadInFlight = true
        if (silent) silentRefreshInFlight = true
        scope.launch {
            try {
                val nextResult = RuleRepository.load()
                state.loadResult = nextResult
                onLoaded?.invoke(nextResult)
            } finally {
                state.loadInFlight = false
                state.loading = false
                if (silent) silentRefreshInFlight = false
            }
        }
    }

    fun updateProvider(provider: RuleRepository.RuleProviderItem) {
        if (!provider.updatable || provider.name in state.updatingProviderNames) return
        state.updatingProviderNames = state.updatingProviderNames + provider.name
        scope.launch {
            val result = RuleRepository.updateProvider(provider.name)
            if (!result.isSuccess) {
                Toast.makeText(context, updateFailedText, Toast.LENGTH_SHORT).show()
                state.updatingProviderNames = state.updatingProviderNames - provider.name
                return@launch
            }
            delay(RULE_PROVIDER_REFRESH_VERIFY_DELAY_MS)
            refreshRules(force = true) { nextResult ->
                val updated = nextResult.providers.firstOrNull { it.name == provider.name }
                Toast.makeText(
                    context,
                    if (updated.isUpdatedFrom(provider)) updateDoneText else updateFailedText,
                    Toast.LENGTH_SHORT
                ).show()
                state.updatingProviderNames = state.updatingProviderNames - provider.name
            }
        }
    }

    fun updateAllProviders() {
        if (state.updatingAll) return
        val targets = state.loadResult.providers.filter { it.updatable }
        if (targets.isEmpty()) return
        val targetNames = targets.map { it.name }.toSet()
        state.updatingAll = true
        state.updateProgress = 0 to targets.size
        state.updatingProviderNames = state.updatingProviderNames + targetNames
        scope.launch {
            var allSuccess = false
            try {
                allSuccess = runCatching {
                    RuleRepository.updateProvidersConcurrently(targets) { done, total ->
                        state.updateProgress = done to total
                    }
                }.getOrDefault(false)
            } finally {
                state.updateProgress = targets.size to targets.size
                state.updatingAll = false
                state.updatingProviderNames = state.updatingProviderNames - targetNames
            }
            Toast.makeText(
                context,
                if (allSuccess) updateDoneText else updateFailedText,
                Toast.LENGTH_SHORT
            ).show()
            refreshRules(force = true)
        }
    }

    fun refreshProxyGroups(
        force: Boolean = false,
        onLoaded: ((ProxySelectorRepository.LoadResult) -> Unit)? = null
    ) {
        if (!serviceRunning) {
            state.proxyGroupsLoading = false
            state.proxyGroupsLoadInFlight = false
            state.proxyGroups = emptyList()
            state.proxyGroupsError = stoppedServiceMessage
            onLoaded?.invoke(
                ProxySelectorRepository.LoadResult(
                    status = ClashApiClient.ApiStatus(
                        loading = false,
                        available = false,
                        error = stoppedServiceMessage
                    ),
                    error = stoppedServiceMessage
                )
            )
            return
        }
        if (!force) {
            ProxySelectorRepository.cachedLoad()?.let { cached ->
                state.proxyGroups = cached.groups
                state.proxyGroupsError = cached.error
                state.proxyGroupsLoading = false
                onLoaded?.invoke(cached)
                return
            }
            if (state.proxyGroupsLoadInFlight) return
        }
        state.proxyGroupsLoading = state.proxyGroups.isEmpty()
        state.proxyGroupsError = null
        state.proxyGroupsLoadInFlight = true
        scope.launch {
            try {
                val result = ProxySelectorRepository.load(includeSessionLatencyOverrides = false)
                state.proxyGroups = result.groups
                state.proxyGroupsError = result.error
                onLoaded?.invoke(result)
            } finally {
                state.proxyGroupsLoadInFlight = false
                state.proxyGroupsLoading = false
            }
        }
    }

    fun openRuleProxy(rule: RuleRepository.RuleItem) {
        val group = state.proxyGroups.findProxyGroup(rule.proxy)
        if (group != null) {
            state.selectedRuleProxy = rule
            state.selectingGroupName = null
            return
        }
        refreshProxyGroups(force = true) { result ->
            if (result.groups.findProxyGroup(rule.proxy) != null) {
                state.selectedRuleProxy = rule
                state.selectingGroupName = null
            } else {
                Toast.makeText(
                    context,
                    result.error ?: context.getString(R.string.rules_proxy_group_not_found),
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    fun updateRuleProxyGroupSelection(groupName: String, proxyName: String) {
        state.proxyGroups = state.proxyGroups.withSelectedProxy(groupName, proxyName)
        state.selectedRuleProxy = state.selectedRuleProxy?.copy()
        if (state.selectingGroupName == groupName) {
            state.selectingGroupName = groupName
        }
    }

    fun applyProxyLatencyRefresh(result: ProxySelectorRepository.LatencyResult): Boolean {
        val refreshed = result.refreshedLoad ?: return false
        if (!refreshed.error.isNullOrBlank() || refreshed.groups.isEmpty()) return false
        state.proxyGroups = refreshed.groups
        state.proxyGroupsError = refreshed.error
        return true
    }

    fun testRuleProxyGroup(group: ProxySelectorRepository.ProxyGroup) {
        if (state.testingGroupName != null) return
        scope.launch {
            state.testingGroupName = group.name
            val currentProxyGroupMap = state.proxyGroups.associateBy { it.name }
            val groupTestUrl = currentProxyGroupMap[group.name]?.testUrl
            state.proxyGroups = state.proxyGroups.withGroupProxyLatencies(group.name, emptyMap())
            val result = ProxySelectorRepository.testGroupLatency(
                group = group.name,
                testUrl = ProxySelectorPreferences.loadLatencyTestUrl(context)
            ) { partialLatencies, measurementUrl ->
                if (partialLatencies.isNotEmpty()) {
                    state.proxyGroups = state.proxyGroups.withProxyChainLatencyMeasurements(
                        latencyByName = partialLatencies,
                        testUrl = measurementUrl,
                        proxyGroupMap = currentProxyGroupMap
                    )
                }
            }
            state.testingGroupName = null
            if (!applyProxyLatencyRefresh(result)) {
                if (result.groupLatenciesByUrl.isNotEmpty()) {
                    result.groupLatenciesByUrl.forEach { (measurementUrl, latencies) ->
                        state.proxyGroups = state.proxyGroups.withProxyChainLatencyMeasurements(
                            latencyByName = latencies,
                            testUrl = measurementUrl,
                            proxyGroupMap = currentProxyGroupMap
                        )
                    }
                } else if (result.groupLatencies.isNotEmpty()) {
                    state.proxyGroups = state.proxyGroups.withProxyChainLatencyMeasurements(
                        latencyByName = result.groupLatencies,
                        testUrl = groupTestUrl,
                        proxyGroupMap = currentProxyGroupMap
                    )
                }
            }
            if (!result.isSuccess &&
                result.groupLatencies.isEmpty() &&
                result.groupLatenciesByUrl.isEmpty()
            ) {
                Toast.makeText(
                    context,
                    context.getString(R.string.proxy_selector_action_failed),
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    fun testRuleProxyNode(
        group: ProxySelectorRepository.ProxyGroup,
        proxy: ProxySelectorRepository.ProxyNode
    ) {
        if (state.testingGroupName != null) return
        val proxyKey = "${group.name}\n${proxy.apiName}"
        if (proxyKey in state.testingProxyKeys) return
        scope.launch {
            val currentProxyGroupMap = state.proxyGroups.associateBy { it.name }
            state.testingProxyKeys = state.testingProxyKeys + proxyKey
            val result = ProxySelectorRepository.testProxyLatency(proxy.apiName, group.testUrl)
            state.testingProxyKeys = state.testingProxyKeys - proxyKey
            result.latencyMs?.let { latency ->
                val latencies = buildMap {
                    put(proxy.apiName, latency)
                    put(proxy.name, latency)
                    result.resolvedProxyName
                        ?.takeIf { it.isNotBlank() }
                        ?.let { put(it, latency) }
                }
                state.proxyGroups = state.proxyGroups.withProxyChainLatencyMeasurements(
                    latencyByName = latencies,
                    testUrl = group.testUrl,
                    proxyGroupMap = currentProxyGroupMap
                )
            }
            applyProxyLatencyRefresh(result)
            if (!result.isSuccess && result.latencyMs == null) {
                Toast.makeText(
                    context,
                    context.getString(R.string.proxy_selector_action_failed),
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    fun selectRuleProxyNode(
        group: ProxySelectorRepository.ProxyGroup,
        proxy: ProxySelectorRepository.ProxyNode
    ) {
        if (state.selectingProxyKey != null || state.testingGroupName != null) return
        scope.launch {
            state.selectingProxyKey = "${group.name}\n${proxy.apiName}"
            val result = ProxySelectorRepository.selectProxy(group.name, proxy.apiName)
            state.selectingProxyKey = null
            if (result.isSuccess) {
                updateRuleProxyGroupSelection(group.name, proxy.apiName)
                refreshProxyGroups(force = true)
                if (ProxySelectorPreferences.loadDisconnectOnSelect(context)) {
                    val disconnectResult = ProxySelectorRepository.disconnectConnectionsForGroup(group.name)
                    if (!disconnectResult.isSuccess && !disconnectResult.error.isNullOrBlank()) {
                        Toast.makeText(context, disconnectResult.error, Toast.LENGTH_SHORT).show()
                    }
                }
            } else {
                Toast.makeText(
                    context,
                    result.error ?: context.getString(R.string.proxy_selector_action_failed),
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    BackHandler(enabled = state.isSearching) {
        state.isSearching = false
        state.searchQuery = ""
    }
    LaunchedEffect(serviceState.loading, serviceRunning) {
        if (serviceState.loading) return@LaunchedEffect
        if (serviceRunning) {
            RuleRepository.invalidateLoadCache()
            RuleRepository.invalidateProviderCache()
            ProxySelectorRepository.invalidateLoadCache()
            refreshRules(force = true, silent = embeddedInApiPanel)
            refreshProxyGroups(force = true)
        } else {
            val stoppedMessage = context.getString(R.string.home_api_config_error_service_stopped)
            RuleRepository.invalidateLoadCache()
            RuleRepository.invalidateProviderCache()
            ProxySelectorRepository.invalidateLoadCache()
            state.clearForStoppedService(stoppedMessage)
        }
    }

    val actionsContent: @Composable RowScope.() -> Unit = {
        MaterialMonetActionIconButton(
            onClick = {
                state.isSearching = !state.isSearching
                if (!state.isSearching) state.searchQuery = ""
            },
            active = state.isSearching
        ) {
            Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = stringResource(R.string.rules_search)
            )
        }
        if (effectiveTabIndex == RULES_TAB_PROVIDERS) {
            MaterialMonetActionIconButton(
                onClick = ::updateAllProviders,
                enabled = !state.updatingAll
            ) {
                if (state.updatingAll) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.Download,
                        contentDescription = stringResource(R.string.rules_update_all)
                    )
                }
            }
        }
    }
    val topExtraContent: @Composable () -> Unit = {
        AnimatedVisibility(
            visible = state.isSearching,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            OutlinedTextField(
                value = state.searchQuery,
                onValueChange = { state.searchQuery = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                    .padding(
                        start = if (embeddedInApiPanel) embeddedHorizontalPadding else 16.dp,
                        end = if (embeddedInApiPanel) embeddedHorizontalPadding else 16.dp,
                        bottom = 8.dp
                    ),
                singleLine = true,
                shape = RoundedCornerShape(28.dp),
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                },
                trailingIcon = {
                    if (state.searchQuery.isNotEmpty()) {
                        IconButton(onClick = { state.searchQuery = "" }) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                },
                placeholder = { Text(stringResource(R.string.rules_search_hint)) }
            )
        }
        if (showInternalTabs) {
            PrimaryTabRow(
                selectedTabIndex = state.selectedTabIndex,
                containerColor = Color.Transparent,
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
            ) {
                tabs.forEachIndexed { index, title ->
                    Tab(
                        selected = state.selectedTabIndex == index,
                        onClick = { selectTab(index) },
                        text = {
                            Text(
                                text = title,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    )
                }
            }
        }
    }
    if (embeddedInApiPanel) {
        DisposableEffect(Unit) {
            onPanelActions?.invoke(actionsContent)
            onPanelTopExtra?.invoke(topExtraContent)
            onDispose { }
        }
    }

    val scaffoldContainerColor = embeddedContainerColor ?: materialMonetPageContainerColor()
    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .background(scaffoldContainerColor),
        containerColor = scaffoldContainerColor,
        topBar = {
            if (!embeddedInApiPanel) Surface(
                modifier = Modifier.materialMonetTopAppBarBlur(),
                color = materialMonetTopAppBarContainerColor()
            ) {
                Column {
                    LargeFlexibleTopAppBar(
                        navigationIcon = {
                            if (showBackButton) {
                                IconButton(onClick = onBack) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                        contentDescription = stringResource(R.string.back)
                                    )
                                }
                            }
                        },
                        title = { Text(stringResource(R.string.rules_page_title)) },
                        actions = {
                            MaterialMonetActionIconButton(
                                onClick = {
                                    state.isSearching = !state.isSearching
                                    if (!state.isSearching) state.searchQuery = ""
                                },
                                active = state.isSearching
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Search,
                                    contentDescription = stringResource(R.string.rules_search)
                                )
                            }
                            if (effectiveTabIndex == RULES_TAB_PROVIDERS) {
                                MaterialMonetActionIconButton(
                                    onClick = ::updateAllProviders,
                                    enabled = !state.updatingAll
                                ) {
                                    if (state.updatingAll) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(20.dp),
                                            strokeWidth = 2.dp
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Rounded.Download,
                                            contentDescription = stringResource(R.string.rules_update_all)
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
                        visible = state.isSearching,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut()
                    ) {
                        OutlinedTextField(
                            value = state.searchQuery,
                            onValueChange = { state.searchQuery = it },
                            modifier = Modifier
                                .fillMaxWidth()
                                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                                .padding(start = 16.dp, end = 16.dp, bottom = 8.dp),
                            singleLine = true,
                            shape = RoundedCornerShape(28.dp),
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.Search,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            },
                            trailingIcon = {
                                if (state.searchQuery.isNotEmpty()) {
                                    IconButton(onClick = { state.searchQuery = "" }) {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            },
                            placeholder = { Text(stringResource(R.string.rules_search_hint)) }
                        )
                    }

                    ApiLinkedPagesMaterialTabs(
                        currentPage = ApiLinkedPage.Rules,
                        showProxySelector = showProxySelectorEntry,
                        onOpenProxySelector = onOpenProxySelector,
                        onOpenNetSpeed = onOpenNetSpeed,
                        onOpenSubscription = onOpenSubscription,
                        onOpenRules = {},
                        modifier = Modifier
                            .fillMaxWidth()
                            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                            .padding(bottom = 8.dp)
                    )

                    if (showInternalTabs) {
                        PrimaryTabRow(
                            selectedTabIndex = state.selectedTabIndex,
                            containerColor = Color.Transparent,
                            modifier = Modifier
                                .fillMaxWidth()
                                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                        ) {
                            tabs.forEachIndexed { index, title ->
                                Tab(
                                    selected = state.selectedTabIndex == index,
                                    onClick = { selectTab(index) },
                                    text = {
                                        Text(
                                            text = title,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                )
                            }
                        }
                    }
                }
            }
        },
        contentWindowInsets = if (embeddedInApiPanel) {
            WindowInsets(0, 0, 0, 0)
        } else {
            WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .materialMonetBlurSource()
        ) {
            val showRefreshIndicator = state.lookupInFlight || state.loadInFlight || (
                state.loading && state.loadResult.rules.isEmpty() && state.loadResult.providers.isEmpty()
            )
            val pullRefresh = rememberPullRefreshBinding(
                externalRefreshing = showRefreshIndicator && !silentRefreshInFlight,
                onRefresh = { refreshRules(force = true) }
            )
            PullToRefreshBox(
                modifier = Modifier.fillMaxSize(),
                isRefreshing = pullRefresh.isRefreshing,
                onRefresh = { pullRefresh.refresh() },
                state = pullToRefreshState,
                indicator = {
                    PullToRefreshDefaults.LoadingIndicator(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(
                                top = paddingValues.calculateTopPadding() +
                                    if (embeddedInApiPanel) embeddedRefreshTopPadding else 12.dp
                            ),
                        isRefreshing = pullRefresh.isRefreshing,
                        state = pullToRefreshState
                    )
                }
            ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                .then(
                    if (embeddedInApiPanel) {
                        embeddedScrollModifier
                    } else {
                        Modifier.nestedScroll(scrollBehavior.nestedScrollConnection)
                    }
                )
                .imePadding()
                .padding(
                    horizontal = if (embeddedInApiPanel) embeddedHorizontalPadding else 16.dp
                ),
            contentPadding = PaddingValues(
                top = paddingValues.calculateTopPadding() +
                    if (embeddedInApiPanel) embeddedTopPadding else 12.dp,
                bottom = paddingValues.calculateBottomPadding() + 12.dp + bottomPadding
            ),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            if (state.loading && state.loadResult.rules.isEmpty() && state.loadResult.providers.isEmpty()) {
                return@LazyColumn
            }

            state.loadResult.error?.let {
                if (state.loadResult.rules.isEmpty() && state.loadResult.providers.isEmpty()) {
                    item { RulesMaterialApiUnavailableCard() }
                    return@LazyColumn
                }
            }

            if (state.lookupQueryIgnored) {
                item { RulesMaterialInfoCard(stringResource(R.string.rules_lookup_input_hint)) }
            }
            state.lookupResult?.let { lookup ->
                val lookupRows = lookup.toLookupRows()
                if (lookupRows.isNotEmpty()) {
                    itemsIndexed(lookupRows, key = { index, row -> "lookup:${row.key}:$index" }) { index, row ->
                        MaterialSegmentedSlot(index = index, count = lookupRows.size) {
                            RulesMaterialLookupRow(
                                row = row,
                                onOpenRule = { openRuleProxy(row.rule) }
                            )
                        }
                    }
                } else {
                    item {
                        RulesMaterialLookupNoMatch(rule = lookup.fallbackRule)
                    }
                }
            }
            if (state.lookupQueryIgnored || state.lookupResult != null) {
                item(key = "lookup:bottom-gap") {
                    Box(modifier = Modifier.fillMaxWidth().heightIn(min = 10.dp))
                }
            }

            when (effectiveTabIndex) {
                RULES_TAB_RULES -> {
                    if (filteredRules.isEmpty()) {
                        item { RulesMaterialInfoCard(stringResource(R.string.rules_empty)) }
                    } else {
                        itemsIndexed(filteredRules, key = { _, rule -> rule.index }) { index, rule ->
                            MaterialSegmentedSlot(
                                index = index,
                                count = filteredRules.size
                            ) {
                                RulesMaterialRuleCard(
                                    rule = rule,
                                    canOpenProxy = state.proxyGroups.canOpenRuleProxy(rule.proxy),
                                    onOpenProxy = { openRuleProxy(rule) }
                                )
                            }
                        }
                    }
                }
                RULES_TAB_PROVIDERS -> {
                    state.updateProgress?.takeIf { state.updatingAll }?.let { (done, total) ->
                        item {
                            RulesMaterialInfoCard(stringResource(R.string.rules_update_progress, done, total))
                        }
                    }
                    if (filteredProviders.isEmpty()) {
                        item { RulesMaterialInfoCard(stringResource(R.string.rules_providers_empty)) }
                    } else {
                        itemsIndexed(filteredProviders, key = { _, provider -> provider.name }) { index, provider ->
                            MaterialSegmentedSlot(
                                index = index,
                                count = filteredProviders.size
                            ) {
                                RulesMaterialProviderCard(
                                    provider = provider,
                                    updating = provider.name in state.updatingProviderNames,
                                    onUpdate = { updateProvider(provider) }
                                )
                            }
                        }
                    }
                }
            }
            }
        }
        }
    }

    RulesMaterialProxyChainDialog(
        rule = state.selectedRuleProxy,
        proxyGroups = state.proxyGroups,
        proxyGroupsLoading = state.proxyGroupsLoading,
        proxyGroupsError = state.proxyGroupsError,
        onOpenProxyGroup = { state.selectingGroupName = it.name },
        onDismissRequest = {
            state.selectedRuleProxy = null
            state.selectingGroupName = null
        }
    )
    RulesMaterialProxyGroupSelectDialog(
        group = state.selectingGroupName?.let { name -> state.proxyGroups.findProxyGroup(name) },
        proxyGroups = state.proxyGroups,
        selectingProxyKey = state.selectingProxyKey,
        testingGroupName = state.testingGroupName,
        testingProxyKeys = state.testingProxyKeys,
        onTestGroup = ::testRuleProxyGroup,
        onTestProxy = ::testRuleProxyNode,
        onSelectProxy = ::selectRuleProxyNode,
        onDismissRequest = { state.selectingGroupName = null }
    )
}

@Composable
private fun RulesMaterialInfoCard(text: String) {
    MaterialEmptyStateCard(title = text)
}

@Composable
private fun RulesMaterialApiUnavailableCard() {
    MaterialEmptyStateCard(
        title = apiPanelUnavailableTitle(),
        subtitle = apiPanelUnavailableHint()
    )
}

@Composable
private fun RulesMaterialLookupRow(
    row: RuleLookupRow,
    onOpenRule: () -> Unit
) {
    val title = row.providerName?.let {
        stringResource(R.string.rules_lookup_provider_hit, it)
    } ?: stringResource(R.string.rules_lookup_direct_hit)
    MaterialSegmentedItem(
        onClick = onOpenRule,
        headlineContent = {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        },
        supportingContent = {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = stringResource(
                        R.string.rules_lookup_used_by_rule,
                        buildRuleLookupText(row.rule)
                    ),
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = stringResource(
                        R.string.rules_lookup_matched_rule,
                        row.matchedLine.mode,
                        row.matchedLine.value
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.outline,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        },
        trailingContent = {
            Text(
                text = row.rule.proxy.ifBlank { "--" },
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    )
}

@Composable
private fun RulesMaterialLookupNoMatch(
    rule: RuleRepository.RuleItem?
) {
    MaterialEmptyStateCard(
        title = if (rule == null) {
            stringResource(R.string.rules_lookup_no_match)
        } else {
            stringResource(R.string.rules_lookup_no_match_final_policy)
        },
        subtitle = rule?.let(::buildRuleFullText)
    )
}

@Composable
private fun RulesMaterialSectionTitle(text: String) {
    Text(
        text = text,
        modifier = Modifier.padding(start = 4.dp, top = 4.dp),
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.primary,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
    )
}

@Composable
private fun RulesMaterialRuleCard(
    rule: RuleRepository.RuleItem,
    canOpenProxy: Boolean,
    onOpenProxy: () -> Unit
) {
    val display = remember(rule) { buildRuleDisplay(rule) }
    MaterialSegmentedItem(
        onClick = {
            if (canOpenProxy) onOpenProxy()
        },
        enabled = canOpenProxy,
        headlineContent = {
            Text(
                text = display.title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        },
        supportingContent = {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = display.summary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                buildRuleMeta(rule)?.let {
                    Text(
                        text = it,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.outline,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        },
        trailingContent = {
            Text(
                text = rule.proxy.ifBlank { "--" },
                style = MaterialTheme.typography.labelLarge,
                color = if (rule.disabled) {
                    MaterialTheme.colorScheme.outline
                } else {
                    MaterialTheme.colorScheme.primary
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    )
}

@Composable
private fun RulesMaterialProviderCard(
    provider: RuleRepository.RuleProviderItem,
    updating: Boolean,
    onUpdate: () -> Unit
) {
    val meta = buildProviderMeta(provider)
    val updatedAt = buildProviderUpdatedAt(provider)
    MaterialSegmentedSurface(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = provider.name,
                        modifier = Modifier.weight(1f, fill = false),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    provider.ruleCount?.let {
                        Text(
                            text = stringResource(R.string.rules_provider_count, it),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1
                        )
                    }
                }
                Text(
                    text = meta,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                updatedAt?.let {
                    Text(
                        text = it,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.outline,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (provider.updatable) {
                IconButton(
                    onClick = onUpdate,
                    enabled = !updating,
                    modifier = Modifier.size(40.dp)
                ) {
                    if (updating) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Download,
                            contentDescription = stringResource(R.string.tools_update_action),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RulesMaterialProxyChainDialog(
    rule: RuleRepository.RuleItem?,
    proxyGroups: List<ProxySelectorRepository.ProxyGroup>,
    proxyGroupsLoading: Boolean,
    proxyGroupsError: String?,
    onOpenProxyGroup: (ProxySelectorRepository.ProxyGroup) -> Unit,
    onDismissRequest: () -> Unit
) {
    if (rule == null) return
    val scrollState = rememberScrollState()
    val policyIconUris = rememberPolicyIconUris()
    val chain = remember(rule.proxy, proxyGroups) {
        proxyGroups.ruleProxyChain(rule.proxy)
    }
    val hasSelectableGroup = remember(chain, proxyGroups) {
        chain.mapNotNull { proxyGroups.findProxyGroup(it) }
            .any { it.selectable && it.proxies.isNotEmpty() }
    }
    val chainSegments = remember(chain, proxyGroups, policyIconUris) {
        proxyGroups.ruleProxyChainSegments(chain, policyIconUris)
    }
    AlertDialog(
        onDismissRequest = onDismissRequest,
        title = {
            Text(
                text = rule.proxy.ifBlank { "--" },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp)
                    .verticalScroll(scrollState),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                MaterialSegmentedGroup(
                    modifier = Modifier.fillMaxWidth(),
                    content = listOf(
                        {
                            RulesMaterialProxySection {
                                RulesMaterialProxyRuleSummary(rule = rule)
                            }
                        }
                    )
                )
                proxyGroupsError?.takeIf { it.isNotBlank() }?.let { error ->
                    RulesMaterialProxyStatusGroup {
                        Text(
                            text = error,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
                when {
                    proxyGroupsLoading -> RulesMaterialProxyStatusGroup {
                        RulesMaterialProxyChainLoading()
                    }
                    chainSegments.isNotEmpty() -> {
                        RulesMaterialProxyChainTimeline(
                            segments = chainSegments,
                            onOpenProxyGroup = onOpenProxyGroup
                        )
                        if (!hasSelectableGroup) {
                            RulesMaterialProxyStatusGroup {
                                Text(
                                    text = stringResource(R.string.rules_proxy_no_selectable_group),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                    else -> RulesMaterialProxyStatusGroup {
                        Text(
                            text = stringResource(R.string.rules_proxy_no_selectable_group),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismissRequest) {
                Text(text = stringResource(android.R.string.ok))
            }
        }
    )
}

@Composable
private fun RulesMaterialProxyRuleSummary(rule: RuleRepository.RuleItem) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Text(
            text = buildRuleDisplay(rule).title,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            fontWeight = FontWeight.Medium,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = listOf(rule.type, rule.payload)
                .filter { it.isNotBlank() }
                .joinToString(RULES_INLINE_SEPARATOR),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun RulesMaterialProxySection(
    content: @Composable ColumnScope.() -> Unit
) {
    MaterialSegmentedSurface(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            content()
        }
    }
}

@Composable
private fun RulesMaterialProxyChainLoading() {
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        CircularProgressIndicator(
            modifier = Modifier.size(14.dp),
            strokeWidth = 1.6.dp
        )
        Text(
            text = stringResource(R.string.net_speed_connection_chain_loading),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun RulesMaterialProxyStatusGroup(content: @Composable () -> Unit) {
    MaterialSegmentedGroup(
        modifier = Modifier.fillMaxWidth(),
        content = listOf {
            MaterialSegmentedItem(
                onClick = {},
                enabled = false,
                headlineContent = content
            )
        }
    )
}

@Composable
private fun RulesMaterialProxyChainTimeline(
    segments: List<RuleProxyChainSegment>,
    onOpenProxyGroup: (ProxySelectorRepository.ProxyGroup) -> Unit
) {
    MaterialSegmentedGroup(
        modifier = Modifier.fillMaxWidth(),
        content = segments.mapIndexed { index, segment ->
            {
                RulesMaterialProxyChainGroupItem(
                    segment = segment,
                    isLast = index == segments.lastIndex,
                    onOpenProxyGroup = onOpenProxyGroup
                )
            }
        }
    )
}

@Composable
private fun RulesMaterialProxyChainGroupItem(
    segment: RuleProxyChainSegment,
    isLast: Boolean,
    onOpenProxyGroup: (ProxySelectorRepository.ProxyGroup) -> Unit
) {
    val group = segment.group
    val selectableGroup = segment.selectableGroup
    MaterialSegmentedItem(
        modifier = Modifier.fillMaxWidth(),
        onClick = { selectableGroup?.let(onOpenProxyGroup) },
        enabled = selectableGroup != null,
        headlineContent = {
            Text(
                text = segment.name,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        },
        supportingContent = if (isLast) {
            null
        } else {
            {
                Text(
                    text = if (group != null) group.ruleProxySummary() else segment.name,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        },
        leadingContent = {
            ProxyInlineIcon(icon = segment.icon, size = 20.dp, cornerRadius = 5.dp)
        },
        trailingContent = {
            MaterialLatencyBadge(latencyMs = segment.latencyMs, enabled = false)
        }
    )
}

@Composable
private fun RulesMaterialProxyChainRow(
    index: Int,
    isFirst: Boolean,
    isLast: Boolean,
    segment: RuleProxyChainSegment,
    onOpenProxyGroup: (ProxySelectorRepository.ProxyGroup) -> Unit
) {
    val group = segment.group
    val clickableModifier = if (segment.selectableGroup != null) {
        Modifier.noRippleClickable { onOpenProxyGroup(segment.selectableGroup) }
    } else {
        Modifier
    }
    val active = segment.selectableGroup != null && !isLast
    val lineColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.62f)
    val finalCardColor = materialMonetCardContainerColor()
    val indicatorContainerColor = when {
        active -> MaterialTheme.colorScheme.tertiaryContainer
        isLast -> finalCardColor
        else -> MaterialTheme.colorScheme.surfaceContainerHighest
    }
    val indicatorBorder = when {
        active -> BorderStroke(1.dp, MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.32f))
        isLast -> BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.68f))
        else -> null
    }
    val indicatorContentColor = if (active) {
        MaterialTheme.colorScheme.onTertiaryContainer
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }
    val itemContainerColor = when {
        active -> MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.72f)
        isLast -> finalCardColor
        else -> materialMonetCardContainerColor()
    }
    val itemBorder = when {
        active -> BorderStroke(1.dp, MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.20f))
        isLast -> BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.46f))
        else -> null
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(clickableModifier),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Column(
            modifier = Modifier
                .padding(vertical = 2.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(width = 2.dp, height = 12.dp)
                    .background(if (isFirst) Color.Transparent else lineColor)
            )
            Surface(
                modifier = Modifier.size(24.dp),
                shape = RoundedCornerShape(999.dp),
                color = indicatorContainerColor,
                border = indicatorBorder,
                contentColor = indicatorContentColor
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = index.toString(),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
            Box(
                modifier = Modifier
                    .size(width = 2.dp, height = 12.dp)
                    .background(if (isLast) Color.Transparent else lineColor)
            )
        }
        Surface(
            modifier = Modifier.weight(1f),
            shape = RoundedCornerShape(14.dp),
            color = itemContainerColor,
            border = itemBorder
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ProxyInlineIcon(icon = segment.icon, size = 15.dp, cornerRadius = 3.dp)
                        Text(
                            text = segment.name,
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (active) MaterialTheme.colorScheme.onTertiaryContainer else MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (!isLast) {
                        Text(
                            text = if (group != null) group.ruleProxySummary() else segment.name,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (active) {
                                MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.76f)
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                MaterialLatencyBadge(
                    latencyMs = segment.latencyMs,
                    enabled = false
                )
            }
        }
    }
}

@Composable
private fun RulesMaterialProxyGroupSelectDialog(
    group: ProxySelectorRepository.ProxyGroup?,
    proxyGroups: List<ProxySelectorRepository.ProxyGroup>,
    selectingProxyKey: String?,
    testingGroupName: String?,
    testingProxyKeys: Set<String>,
    onTestGroup: (ProxySelectorRepository.ProxyGroup) -> Unit,
    onTestProxy: (ProxySelectorRepository.ProxyGroup, ProxySelectorRepository.ProxyNode) -> Unit,
    onSelectProxy: (ProxySelectorRepository.ProxyGroup, ProxySelectorRepository.ProxyNode) -> Unit,
    onDismissRequest: () -> Unit
) {
    if (group == null) return
    val groupMap = remember(proxyGroups) { proxyGroups.associateBy { it.name } }
    val testing = testingGroupName == group.name
    val measuredCount = remember(group.proxies, groupMap) {
        group.proxies.count { it.ruleProxyEffectiveLatency(groupMap, group.testUrl) != null }
    }
    val selectedLatency = remember(group.proxies, group.now, groupMap, group.testUrl) {
        group.proxies.firstOrNull { it.name == group.now }
            ?.ruleProxyEffectiveLatency(groupMap, group.testUrl)
    }
    AlertDialog(
        onDismissRequest = onDismissRequest,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = group.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = buildString {
                            append(group.ruleProxySummary())
                            append(RULES_INLINE_SEPARATOR)
                            append(
                                stringResource(
                                    R.string.proxy_selector_measured_count,
                                    measuredCount,
                                    group.proxies.size
                                )
                            )
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                MaterialLatencyBadge(
                    latencyMs = selectedLatency,
                    busy = testing,
                    enabled = group.proxies.isNotEmpty() && !testing,
                    onClick = { onTestGroup(group) }
                )
            }
        },
        text = {
            if (group.proxies.isEmpty()) {
                Text(
                    text = stringResource(R.string.net_speed_connection_select_proxy_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 360.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(group.proxies, key = { it.apiName }) { proxy ->
                        val selected = group.now == proxy.apiName
                        val proxyKey = "${group.name}\n${proxy.apiName}"
                        MaterialNodeTile(
                            node = proxy,
                            selected = selected,
                            selectable = true,
                            nestedGroup = null,
                            busy = selectingProxyKey == proxyKey || testing || proxyKey in testingProxyKeys,
                            latencyMs = proxy.ruleProxyEffectiveLatency(groupMap, group.testUrl),
                            ipv6Available = proxy.ipv6Available,
                            onSelectNode = { onSelectProxy(group, proxy) },
                            onTestNode = { onTestProxy(group, proxy) },
                            onOpenGroup = {},
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismissRequest) {
                Text(text = stringResource(android.R.string.cancel))
            }
        }
    )
}
