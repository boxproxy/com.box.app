package com.box.app.ui.screen.tools.miuix
import com.box.app.ui.screen.tools.*

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.add
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Search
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
import androidx.compose.ui.unit.sp
import com.box.app.R
import com.box.app.data.ProxySelectorPreferences
import com.box.app.data.backend.ClashApiClient
import com.box.app.data.backend.HomeServiceRepository
import com.box.app.data.backend.ProxySelectorRepository
import com.box.app.data.backend.RuleRepository
import com.box.app.ui.component.ApiLinkedPage
import com.box.app.ui.component.miuix.ApiLinkedPagesMiuixTabs
import com.box.app.ui.component.ProxyInlineIcon
import com.box.app.ui.component.rememberPullRefreshBinding
import com.box.app.ui.component.miuix.MiuixEmptyStateCard
import com.box.app.ui.component.miuix.MiuixTransparentTabRow
import com.box.app.ui.component.miuix.MiuixDialogLazyContent
import com.box.app.ui.component.miuix.MiuixDialogScrollableContent
import com.box.app.ui.screen.home.apiPanelUnavailableHint
import com.box.app.ui.screen.home.apiPanelUnavailableTitle
import com.box.app.ui.screen.home.rememberPolicyIconUris
import com.box.app.ui.screen.home.miuix.MiuixLatencyBadge
import com.box.app.ui.screen.home.miuix.MiuixNodeTile
import com.box.app.ui.screen.home.withProxyChainLatencyMeasurements
import com.box.app.ui.screen.home.withGroupProxyLatencies
import com.box.app.ui.screen.home.withSelectedProxy
import com.box.app.ui.modifier.noRippleClickable
import com.box.app.ui.theme.LocalEnableBlur
import com.box.app.ui.util.miuixTopBarProgressiveBlur
import com.box.app.ui.util.miuixBlurSource
import com.box.app.ui.util.rememberMiuixBlurBackdrop
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.ButtonDefaults as MiuixButtonDefaults
import com.box.app.ui.component.miuix.MiuixCard
import com.box.app.ui.component.miuix.MiuixPopupDefaults
import com.box.app.ui.component.miuix.miuixCardBackground
import top.yukonga.miuix.kmp.basic.CardDefaults as MiuixCardDefaults
import top.yukonga.miuix.kmp.basic.Icon as MiuixIcon
import top.yukonga.miuix.kmp.basic.IconButton as MiuixIconButton
import top.yukonga.miuix.kmp.basic.InfiniteProgressIndicator
import top.yukonga.miuix.kmp.basic.InputField
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.PullToRefresh
import top.yukonga.miuix.kmp.basic.Scaffold as MiuixScaffold
import top.yukonga.miuix.kmp.basic.Text as MiuixText
import top.yukonga.miuix.kmp.basic.TextButton as MiuixTextButton
import top.yukonga.miuix.kmp.basic.TopAppBar as MiuixTopAppBar
import top.yukonga.miuix.kmp.basic.rememberPullToRefreshState as rememberMiuixPullToRefreshState
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Back
import top.yukonga.miuix.kmp.icon.extended.Download
import top.yukonga.miuix.kmp.icon.extended.Search
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.overScrollVertical
import top.yukonga.miuix.kmp.utils.scrollEndHaptic
import top.yukonga.miuix.kmp.window.WindowDialog

@Composable
internal fun RulesMiuixScreen(
    onBack: () -> Unit,
    showProxySelectorEntry: Boolean,
    showBackButton: Boolean = true,
    embeddedInApiPanel: Boolean = false,
    embeddedContainerColor: Color? = null,
    state: RulesUiState = rememberRulesUiState(),
    contentMode: RulesContentMode = RulesContentMode.FollowState,
    embeddedTopPadding: Dp = 0.dp,
    embeddedRefreshTopPadding: Dp = 0.dp,
    embeddedHorizontalPadding: Dp = 12.dp,
    embeddedScrollModifier: Modifier = Modifier,
    bottomPadding: Dp = 0.dp,
    onPanelNavigation: ((@Composable () -> Unit) -> Unit)? = null,
    onPanelActions: ((@Composable RowScope.() -> Unit) -> Unit)? = null,
    onPanelTopExtra: ((@Composable () -> Unit) -> Unit)? = null,
    onOpenProxySelector: () -> Unit,
    onOpenNetSpeed: () -> Unit,
    onOpenSubscription: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val pullToRefreshState = rememberMiuixPullToRefreshState()
    val refreshTexts = listOf(
        stringResource(R.string.refresh_pulling),
        stringResource(R.string.refresh_release),
        stringResource(R.string.refresh_refresh),
        stringResource(R.string.refresh_complete)
    )
    val serviceState by HomeServiceRepository.state.collectAsState()
    val serviceRunning = serviceState.info.isRunning
    val scrollBehavior = MiuixScrollBehavior()
    val enableBlur = LocalEnableBlur.current
    val blurBackdrop = rememberMiuixBlurBackdrop(
        enabled = enableBlur,
        backgroundColor = MiuixTheme.colorScheme.surface
    )
    val blurActive = blurBackdrop != null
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
    val cardColors = MiuixCardDefaults.defaultColors(
        color = MiuixTheme.colorScheme.surfaceContainer,
        contentColor = MiuixTheme.colorScheme.onSurfaceContainer
    )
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

    val searchAction: @Composable () -> Unit = {
        MiuixIconButton(
            onClick = {
                state.isSearching = !state.isSearching
                if (!state.isSearching) state.searchQuery = ""
            }
        ) {
            MiuixIcon(
                imageVector = MiuixIcons.Search,
                contentDescription = stringResource(R.string.rules_search),
                tint = if (state.isSearching) {
                    MiuixTheme.colorScheme.primary
                } else {
                    MiuixTheme.colorScheme.onSurface
                }
            )
        }
    }
    val navigationContent: @Composable () -> Unit = {
        searchAction()
    }
    val actionsContent: @Composable RowScope.() -> Unit = {
        if (!embeddedInApiPanel) {
            searchAction()
        }
        if (effectiveTabIndex == RULES_TAB_PROVIDERS) {
            MiuixIconButton(
                onClick = ::updateAllProviders,
                enabled = !state.updatingAll
            ) {
                if (state.updatingAll) {
                    InfiniteProgressIndicator(
                        color = MiuixTheme.colorScheme.primary,
                        size = 18.dp,
                        strokeWidth = 1.7.dp,
                        orbitingDotSize = 1.7.dp
                    )
                } else {
                    MiuixIcon(
                        imageVector = MiuixIcons.Download,
                        contentDescription = stringResource(R.string.rules_update_all),
                        tint = MiuixTheme.colorScheme.onSurface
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
            InputField(
                query = state.searchQuery,
                onQueryChange = { state.searchQuery = it },
                onSearch = {},
                expanded = state.isSearching,
                onExpandedChange = { expanded ->
                    if (!expanded) {
                        state.isSearching = false
                        state.searchQuery = ""
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(
                        WindowInsets.systemBars.add(WindowInsets.displayCutout)
                            .only(WindowInsetsSides.Horizontal)
                    )
                    .padding(
                        start = if (embeddedInApiPanel) embeddedHorizontalPadding else 12.dp,
                        end = if (embeddedInApiPanel) embeddedHorizontalPadding else 12.dp,
                        bottom = 8.dp
                    ),
                label = stringResource(R.string.rules_search_hint)
            )
        }
        if (showInternalTabs) {
            MiuixTransparentTabRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(
                        WindowInsets.systemBars.add(WindowInsets.displayCutout)
                            .only(WindowInsetsSides.Horizontal)
                    )
                    .padding(start = 12.dp, end = 12.dp, bottom = 8.dp),
                tabs = tabs,
                selectedTabIndex = state.selectedTabIndex,
                onTabSelected = { selectTab(it) }
            )
        }
    }
    if (embeddedInApiPanel) {
        DisposableEffect(Unit) {
            onPanelNavigation?.invoke(navigationContent)
            onPanelActions?.invoke(actionsContent)
            onPanelTopExtra?.invoke(topExtraContent)
            onDispose { }
        }
    }

    val scaffoldContainerColor = embeddedContainerColor ?: MiuixTheme.colorScheme.surface
    MiuixScaffold(
        modifier = modifier
            .fillMaxSize()
            .background(scaffoldContainerColor),
        containerColor = scaffoldContainerColor,
        topBar = {
            if (!embeddedInApiPanel) Box(
                modifier = Modifier.miuixTopBarProgressiveBlur(
                    backdrop = blurBackdrop
                )
            ) {
                Column {
                    MiuixTopAppBar(
                        color = if (blurActive) Color.Transparent else MiuixTheme.colorScheme.surface,
                        title = stringResource(R.string.rules_page_title),
                        navigationIcon = {
                            if (showBackButton) {
                                MiuixIconButton(onClick = onBack) {
                                    MiuixIcon(
                                        imageVector = MiuixIcons.Back,
                                        contentDescription = stringResource(R.string.back),
                                        tint = MiuixTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        },
                        actions = {
                            MiuixIconButton(
                                onClick = {
                                    state.isSearching = !state.isSearching
                                    if (!state.isSearching) state.searchQuery = ""
                                }
                            ) {
                                MiuixIcon(
                                    imageVector = MiuixIcons.Search,
                                    contentDescription = stringResource(R.string.rules_search),
                                    tint = if (state.isSearching) {
                                        MiuixTheme.colorScheme.primary
                                    } else {
                                        MiuixTheme.colorScheme.onSurface
                                    }
                                )
                            }
                            if (effectiveTabIndex == RULES_TAB_PROVIDERS) {
                                MiuixIconButton(
                                    onClick = ::updateAllProviders,
                                    enabled = !state.updatingAll
                                ) {
                                    if (state.updatingAll) {
                                        InfiniteProgressIndicator(
                                            color = MiuixTheme.colorScheme.primary,
                                            size = 18.dp,
                                            strokeWidth = 1.7.dp,
                                            orbitingDotSize = 1.7.dp
                                        )
                                    } else {
                                        MiuixIcon(
                                            imageVector = MiuixIcons.Download,
                                            contentDescription = stringResource(R.string.rules_update_all),
                                            tint = MiuixTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        },
                        scrollBehavior = scrollBehavior
                    )

                    AnimatedVisibility(
                        visible = state.isSearching,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut()
                    ) {
                        InputField(
                            query = state.searchQuery,
                            onQueryChange = { state.searchQuery = it },
                            onSearch = {},
                            expanded = state.isSearching,
                            onExpandedChange = { expanded ->
                                if (!expanded) {
                                    state.isSearching = false
                                    state.searchQuery = ""
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .windowInsetsPadding(
                                    WindowInsets.systemBars.add(WindowInsets.displayCutout)
                                        .only(WindowInsetsSides.Horizontal)
                                )
                                .padding(start = 12.dp, end = 12.dp, bottom = 8.dp),
                            label = stringResource(R.string.rules_search_hint)
                        )
                    }

                    ApiLinkedPagesMiuixTabs(
                        currentPage = ApiLinkedPage.Rules,
                        showProxySelector = showProxySelectorEntry,
                        onOpenProxySelector = onOpenProxySelector,
                        onOpenNetSpeed = onOpenNetSpeed,
                        onOpenSubscription = onOpenSubscription,
                        onOpenRules = {},
                        modifier = Modifier
                            .fillMaxWidth()
                            .windowInsetsPadding(
                                WindowInsets.systemBars.add(WindowInsets.displayCutout)
                                    .only(WindowInsetsSides.Horizontal)
                            )
                            .padding(bottom = 8.dp)
                    )

                    if (showInternalTabs) {
                        MiuixTransparentTabRow(
                            modifier = Modifier
                                .fillMaxWidth()
                                .windowInsetsPadding(
                                    WindowInsets.systemBars.add(WindowInsets.displayCutout)
                                        .only(WindowInsetsSides.Horizontal)
                                )
                                .padding(start = 12.dp, end = 12.dp, bottom = 8.dp),
                            tabs = tabs,
                            selectedTabIndex = state.selectedTabIndex,
                            onTabSelected = { selectTab(it) }
                        )
                    }
                }
            }
        },
        contentWindowInsets = if (embeddedInApiPanel) {
            WindowInsets(0, 0, 0, 0)
        } else {
            WindowInsets.systemBars.add(WindowInsets.displayCutout)
                .only(WindowInsetsSides.Horizontal)
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .miuixBlurSource(blurBackdrop)
        ) {
            val showRefreshIndicator = state.lookupInFlight || state.loadInFlight || (
                state.loading && state.loadResult.rules.isEmpty() && state.loadResult.providers.isEmpty()
            )
            val pullRefresh = rememberPullRefreshBinding(
                externalRefreshing = showRefreshIndicator && !silentRefreshInFlight,
                onRefresh = { refreshRules(force = true) }
            )
            PullToRefresh(
                modifier = Modifier.fillMaxSize(),
                isRefreshing = pullRefresh.isRefreshing,
                onRefresh = { pullRefresh.refresh() },
                pullToRefreshState = pullToRefreshState,
                refreshTexts = refreshTexts,
                contentPadding = PaddingValues(
                    top = if (embeddedInApiPanel) {
                        embeddedRefreshTopPadding
                    } else {
                        paddingValues.calculateTopPadding()
                    }
                )
            ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxHeight()
                    .scrollEndHaptic()
                    .overScrollVertical()
                    .then(
                        if (embeddedInApiPanel) {
                            embeddedScrollModifier
                        } else {
                            Modifier.nestedScroll(scrollBehavior.nestedScrollConnection)
                        }
                    )
                    .imePadding()
                    .padding(
                        horizontal = if (embeddedInApiPanel) embeddedHorizontalPadding else 12.dp
                    ),
                contentPadding = if (embeddedInApiPanel) {
                    PaddingValues(
                        top = embeddedTopPadding + 12.dp,
                        bottom = paddingValues.calculateBottomPadding() + bottomPadding + 12.dp
                    )
                } else {
                    paddingValues
                },
                verticalArrangement = Arrangement.spacedBy(12.dp),
                overscrollEffect = null
            ) {
                if (state.loading && state.loadResult.rules.isEmpty() && state.loadResult.providers.isEmpty()) {
                    return@LazyColumn
                }

                state.loadResult.error?.let {
                    if (state.loadResult.rules.isEmpty() && state.loadResult.providers.isEmpty()) {
                        item { RulesMiuixApiUnavailableCard(cardColors) }
                        return@LazyColumn
                    }
                }

                if (state.lookupQueryIgnored) {
                    item { RulesMiuixInfoCard(stringResource(R.string.rules_lookup_input_hint), cardColors) }
                }
                state.lookupResult?.let { lookup ->
                    val lookupRows = lookup.toLookupRows()
                    if (lookupRows.isNotEmpty()) {
                        items(lookupRows, key = { it.key }) { row ->
                            RulesMiuixLookupRow(
                                row = row,
                                cardColors = cardColors,
                                onOpenRule = { openRuleProxy(row.rule) }
                            )
                        }
                    } else {
                        item {
                            RulesMiuixLookupNoMatch(
                                rule = lookup.fallbackRule,
                                cardColors = cardColors
                            )
                        }
                    }
                }

                when (effectiveTabIndex) {
                    RULES_TAB_RULES -> {
                        if (filteredRules.isEmpty()) {
                            item { RulesMiuixInfoCard(stringResource(R.string.rules_empty), cardColors) }
                        } else {
                            items(filteredRules, key = { it.index }) { rule ->
                                RulesMiuixRuleCard(
                                    rule = rule,
                                    cardColors = cardColors,
                                    canOpenProxy = state.proxyGroups.canOpenRuleProxy(rule.proxy),
                                    onOpenProxy = { openRuleProxy(rule) }
                                )
                            }
                        }
                    }
                    RULES_TAB_PROVIDERS -> {
                        state.updateProgress?.takeIf { state.updatingAll }?.let { (done, total) ->
                            item {
                                RulesMiuixInfoCard(
                                    text = stringResource(R.string.rules_update_progress, done, total),
                                    cardColors = cardColors
                                )
                            }
                        }
                        if (filteredProviders.isEmpty()) {
                            item { RulesMiuixInfoCard(stringResource(R.string.rules_providers_empty), cardColors) }
                        } else {
                            items(filteredProviders, key = { it.name }) { provider ->
                                RulesMiuixProviderCard(
                                    provider = provider,
                                    updating = provider.name in state.updatingProviderNames,
                                    cardColors = cardColors,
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

    RulesMiuixProxyChainDialog(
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
    RulesMiuixProxyGroupSelectDialog(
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
private fun RulesMiuixInfoCard(
    text: String,
    cardColors: top.yukonga.miuix.kmp.basic.CardColors
) {
    MiuixEmptyStateCard(
        title = text,
        colors = cardColors
    )
}

@Composable
private fun RulesMiuixApiUnavailableCard(
    cardColors: top.yukonga.miuix.kmp.basic.CardColors
) {
    MiuixEmptyStateCard(
        title = apiPanelUnavailableTitle(),
        subtitle = apiPanelUnavailableHint(),
        colors = cardColors
    )
}

@Composable
private fun RulesMiuixLookupRow(
    row: RuleLookupRow,
    cardColors: top.yukonga.miuix.kmp.basic.CardColors,
    onOpenRule: () -> Unit
) {
    val title = row.providerName?.let {
        stringResource(R.string.rules_lookup_provider_hit, it)
    } ?: stringResource(R.string.rules_lookup_direct_hit)
    val summary = listOf(
        stringResource(
            R.string.rules_lookup_used_by_rule,
            buildRuleLookupText(row.rule)
        ),
        stringResource(
            R.string.rules_lookup_matched_rule,
            row.matchedLine.mode,
            row.matchedLine.value
        )
    ).joinToString("\n")

    MiuixCard(
        modifier = Modifier.fillMaxWidth(),
        colors = cardColors,
        showIndication = true,
        onClick = onOpenRule
    ) {
        BasicComponent(
            title = title,
            summary = summary,
            insideMargin = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            endActions = {
                MiuixText(
                    text = row.rule.proxy.ifBlank { "--" },
                    color = if (row.rule.disabled) {
                        MiuixTheme.colorScheme.onSurfaceVariantSummary
                    } else {
                        MiuixTheme.colorScheme.primary
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        )
    }
}

@Composable
private fun RulesMiuixLookupNoMatch(
    rule: RuleRepository.RuleItem?,
    cardColors: top.yukonga.miuix.kmp.basic.CardColors
) {
    MiuixEmptyStateCard(
        title = if (rule == null) {
            stringResource(R.string.rules_lookup_no_match)
        } else {
            stringResource(R.string.rules_lookup_no_match_final_policy)
        },
        subtitle = rule?.let(::buildRuleFullText),
        colors = cardColors
    )
}

@Composable
private fun RulesMiuixSectionTitle(text: String) {
    MiuixText(
        text = text,
        modifier = Modifier.padding(start = 4.dp, top = 4.dp),
        style = MiuixTheme.textStyles.body2,
        fontWeight = FontWeight.SemiBold,
        color = MiuixTheme.colorScheme.primary,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
    )
}

@Composable
private fun RulesMiuixRuleCard(
    rule: RuleRepository.RuleItem,
    cardColors: top.yukonga.miuix.kmp.basic.CardColors,
    canOpenProxy: Boolean,
    onOpenProxy: () -> Unit
) {
    val display = remember(rule) { buildRuleDisplay(rule) }
    MiuixCard(
        modifier = Modifier.fillMaxWidth(),
        colors = cardColors,
        showIndication = canOpenProxy,
        onClick = if (canOpenProxy) onOpenProxy else null
    ) {
        BasicComponent(
            title = display.title,
            summary = listOfNotNull(
                display.summary,
                buildRuleMeta(rule)
            ).joinToString("\n"),
            insideMargin = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            endActions = {
                MiuixText(
                    text = rule.proxy.ifBlank { "--" },
                    color = if (rule.disabled) {
                        MiuixTheme.colorScheme.onSurfaceVariantSummary
                    } else {
                        MiuixTheme.colorScheme.primary
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        )
    }
}

@Composable
private fun RulesMiuixProviderCard(
    provider: RuleRepository.RuleProviderItem,
    updating: Boolean,
    cardColors: top.yukonga.miuix.kmp.basic.CardColors,
    onUpdate: () -> Unit
) {
    val meta = buildProviderMeta(provider)
    val updatedAt = buildProviderUpdatedAt(provider)
    MiuixCard(
        modifier = Modifier.fillMaxWidth(),
        colors = cardColors
    ) {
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
                    MiuixText(
                        text = provider.name,
                        modifier = Modifier.weight(1f, fill = false),
                        style = MiuixTheme.textStyles.body1,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    provider.ruleCount?.let {
                        MiuixText(
                            text = stringResource(R.string.rules_provider_count, it),
                            style = MiuixTheme.textStyles.footnote1,
                            color = MiuixTheme.colorScheme.primary,
                            maxLines = 1
                        )
                    }
                }
                MiuixText(
                    text = meta,
                    style = MiuixTheme.textStyles.body2,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                updatedAt?.let {
                    MiuixText(
                        text = it,
                        style = MiuixTheme.textStyles.footnote1,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (provider.updatable) {
                MiuixIconButton(
                    onClick = onUpdate,
                    enabled = !updating
                ) {
                    if (updating) {
                        InfiniteProgressIndicator(
                            color = MiuixTheme.colorScheme.primary,
                            size = 18.dp,
                            strokeWidth = 1.7.dp,
                            orbitingDotSize = 1.7.dp
                        )
                    } else {
                        MiuixIcon(
                            imageVector = MiuixIcons.Download,
                            contentDescription = stringResource(R.string.tools_update_action),
                            tint = MiuixTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RulesMiuixProxyChainDialog(
    rule: RuleRepository.RuleItem?,
    proxyGroups: List<ProxySelectorRepository.ProxyGroup>,
    proxyGroupsLoading: Boolean,
    proxyGroupsError: String?,
    onOpenProxyGroup: (ProxySelectorRepository.ProxyGroup) -> Unit,
    onDismissRequest: () -> Unit
) {
    if (rule == null) return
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
    WindowDialog(
        show = true,
        title = rule.proxy.ifBlank { "--" },
        onDismissRequest = onDismissRequest
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(0.dp)
        ) {
            MiuixDialogScrollableContent {
                RulesMiuixProxySection {
                    RulesMiuixProxyRuleSummary(rule = rule)
                }
                RulesMiuixProxySection {
                    proxyGroupsError?.takeIf { it.isNotBlank() }?.let { error ->
                        MiuixText(
                            text = error,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            color = MiuixTheme.colorScheme.error,
                            fontSize = 12.sp
                        )
                    }
                    when {
                        proxyGroupsLoading -> RulesMiuixProxyChainLoading()
                        chainSegments.isNotEmpty() -> {
                            RulesMiuixProxyChainTimeline(
                                segments = chainSegments,
                                onOpenProxyGroup = onOpenProxyGroup
                            )
                            if (!hasSelectableGroup) {
                                MiuixText(
                                    text = stringResource(R.string.rules_proxy_no_selectable_group),
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                    fontSize = 11.sp
                                )
                            }
                        }
                        else -> {
                            MiuixText(
                                text = stringResource(R.string.rules_proxy_no_selectable_group),
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                fontSize = 12.sp
                            )
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                MiuixTextButton(
                    text = stringResource(android.R.string.ok),
                    onClick = onDismissRequest,
                    modifier = Modifier.fillMaxWidth(),
                    colors = MiuixButtonDefaults.textButtonColorsPrimary()
                )
            }
        }
    }
}

@Composable
private fun RulesMiuixProxyRuleSummary(rule: RuleRepository.RuleItem) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        MiuixText(
            text = buildRuleDisplay(rule).title,
            color = MiuixTheme.colorScheme.onSurface,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        MiuixText(
            text = listOf(rule.type, rule.payload)
                .filter { it.isNotBlank() }
                .joinToString(RULES_INLINE_SEPARATOR),
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            fontSize = 12.sp,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun RulesMiuixProxySection(
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 2.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        MiuixCard(
            modifier = Modifier.fillMaxWidth(),
            colors = MiuixPopupDefaults.cardColors(),
            content = content
        )
    }
}

@Composable
private fun RulesMiuixDialogActionStrip(
    title: String,
    summary: String? = null,
    modifier: Modifier = Modifier,
    action: @Composable RowScope.() -> Unit
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .miuixCardBackground(
                color = MiuixTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.58f),
                cornerRadius = 12.dp
            )
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            MiuixText(
                text = title,
                color = MiuixTheme.colorScheme.onSurface,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            summary?.takeIf { it.isNotBlank() }?.let {
                MiuixText(
                    text = it,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        action()
    }
}

@Composable
private fun RulesMiuixProxyChainLoading() {
    Row(
        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        InfiniteProgressIndicator(
            modifier = Modifier.size(14.dp),
            color = MiuixTheme.colorScheme.primary
        )
        MiuixText(
            text = stringResource(R.string.net_speed_connection_chain_loading),
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            fontSize = 11.sp
        )
    }
}

@Composable
private fun RulesMiuixProxyChainTimeline(
    segments: List<RuleProxyChainSegment>,
    onOpenProxyGroup: (ProxySelectorRepository.ProxyGroup) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        segments.forEachIndexed { index, segment ->
            RulesMiuixProxyChainRow(
                isLast = index == segments.lastIndex,
                segment = segment,
                onOpenProxyGroup = onOpenProxyGroup
            )
        }
    }
}

@Composable
private fun RulesMiuixProxyChainRow(
    isLast: Boolean,
    segment: RuleProxyChainSegment,
    onOpenProxyGroup: (ProxySelectorRepository.ProxyGroup) -> Unit
) {
    val group = segment.group
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = segment.selectableGroup != null) {
                segment.selectableGroup?.let(onOpenProxyGroup)
            }
            .padding(horizontal = 14.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        ProxyInlineIcon(icon = segment.icon, size = 20.dp, cornerRadius = 5.dp)
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            MiuixText(
                text = segment.name,
                color = if (segment.selectableGroup != null) MiuixTheme.colorScheme.primary else MiuixTheme.colorScheme.onSurface,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!isLast) {
                MiuixText(
                    text = if (group != null) group.ruleProxySummary() else segment.name,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        MiuixLatencyBadge(latencyMs = segment.latencyMs, enabled = false)
    }
}

@Composable
private fun RulesMiuixProxyGroupSelectDialog(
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
    WindowDialog(
        show = true,
        title = group.name,
        summary = buildString {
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
        onDismissRequest = onDismissRequest
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            RulesMiuixDialogActionStrip(
                title = stringResource(R.string.home_latency_title),
                summary = stringResource(
                    R.string.proxy_selector_measured_count,
                    measuredCount,
                    group.proxies.size
                )
            ) {
                MiuixLatencyBadge(
                    latencyMs = selectedLatency,
                    busy = testing,
                    enabled = group.proxies.isNotEmpty() && !testing,
                    onClick = { onTestGroup(group) }
                )
            }
            if (group.proxies.isEmpty()) {
                MiuixText(
                    text = stringResource(R.string.net_speed_connection_select_proxy_empty),
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    fontSize = 13.sp
                )
            } else {
                MiuixDialogLazyContent {
                    items(group.proxies, key = { it.apiName }) { proxy ->
                        val selected = group.now == proxy.apiName
                        val proxyKey = "${group.name}\n${proxy.apiName}"
                        MiuixNodeTile(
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
            MiuixTextButton(
                text = stringResource(android.R.string.cancel),
                onClick = onDismissRequest,
                modifier = Modifier.fillMaxWidth(),
                colors = MiuixButtonDefaults.textButtonColorsPrimary()
            )
        }
    }
}
