@file:OptIn(ExperimentalFoundationApi::class)

package com.box.app.ui.screen.home.material
import com.box.app.ui.screen.home.*

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.add
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeFlexibleTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.box.app.ui.component.material.MaterialExpressiveDropdownMenu as DropdownMenu
import com.box.app.R
import com.box.app.ui.app.BoxAppRoute
import com.box.app.ui.app.LocalBoxAppRouteNavigator
import com.box.app.data.ProxySelectorLayoutMode
import com.box.app.data.ProxySelectorNodeSortMode
import com.box.app.data.ProxySelectorPreferences
import com.box.app.data.backend.ClashApiClient
import com.box.app.data.backend.HomeServiceRepository
import com.box.app.data.backend.ProxySelectorRepository
import com.box.app.ui.component.ApiLinkedPage
import com.box.app.ui.component.material.ApiLinkedPagesMaterialTabs
import com.box.app.ui.component.rememberPullRefreshBinding
import com.box.app.ui.component.material.ApiConfigMaterialValueRow
import com.box.app.ui.component.ApiConfigRevealKeys
import com.box.app.ui.component.material.MaterialEmptyStateCard
import com.box.app.ui.component.material.MaterialExpressiveActionDropdownMenuItem
import com.box.app.ui.component.material.MaterialExpressiveCheckedDropdownMenuItem
import com.box.app.ui.component.material.MaterialExpressiveDropdownMenuGroup
import com.box.app.ui.component.material.MaterialExpressiveSelectableDropdownMenuItem
import com.box.app.ui.component.material.MaterialMonetActionIconButton
import com.box.app.ui.component.material.materialMonetCardContainerColor
import com.box.app.ui.component.material.materialMonetActionIconColor
import com.box.app.ui.component.material.materialMonetNestedCardContainerColor
import com.box.app.ui.component.material.materialMonetPageContainerColor
import com.box.app.ui.component.material.materialMonetTopAppBarBlur
import com.box.app.ui.component.material.materialMonetBlurSource
import com.box.app.ui.component.material.materialMonetTopAppBarContainerColor
import com.box.app.ui.theme.LocalPureBlackDarkTheme
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import coil3.compose.AsyncImage
import coil3.request.CachePolicy
import coil3.request.ImageRequest
import coil3.request.crossfade
import top.yukonga.miuix.kmp.icon.extended.Search

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ProxySelectorMaterialScreen(
    onBack: () -> Unit,
    onOpenNetSpeed: () -> Unit,
    onOpenSubscription: () -> Unit,
    onOpenRules: () -> Unit,
    showProxySelectorEntry: Boolean,
    showBackButton: Boolean = true,
    embeddedInApiPanel: Boolean = false,
    showApiConfigCard: Boolean = true,
    panelActionsMode: ProxySelectorPanelActionsMode = ProxySelectorPanelActionsMode.Full,
    embeddedContainerColor: Color? = null,
    embeddedHorizontalPadding: Dp = 16.dp,
    embeddedTopPadding: Dp = 0.dp,
    embeddedRefreshTopPadding: Dp = 0.dp,
    embeddedScrollModifier: Modifier = Modifier,
    onPanelActions: ((@Composable RowScope.() -> Unit) -> Unit)? = null,
    onPanelTopExtra: ((@Composable () -> Unit) -> Unit)? = null,
    bottomPadding: Dp = 0.dp,
    modifier: Modifier = Modifier
) {
    val navigateToRoute = LocalBoxAppRouteNavigator.current
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val configuration = LocalConfiguration.current
    val layoutDirection = LocalLayoutDirection.current
    val scope = rememberCoroutineScope()
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(rememberTopAppBarState())
    val listState = rememberLazyListState()
    val pullToRefreshState = rememberPullToRefreshState()
    val serviceState by HomeServiceRepository.state.collectAsState()
    val externalTrafficMode by ProxySelectorRepository.trafficModeChanges.collectAsState()
    val serviceRunning = serviceState.info.isRunning
    var state by remember {
        mutableStateOf(ProxySelectorRepository.cachedLoad()?.toUiState() ?: ProxySelectorUiState())
    }
    val policyIconOverridesVersion by ProxySelectorPreferences.policyIconOverridesVersion.collectAsState()
    val policyIconOverrides = remember(context, policyIconOverridesVersion) {
        ProxySelectorPreferences.loadPolicyIconOverrides(context)
    }
    var isSearching by rememberSaveable { mutableStateOf(false) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var expandedGroups by rememberSaveable { mutableStateOf(emptyList<String>()) }
    var collapsedProviderSections by rememberSaveable { mutableStateOf(emptyList<String>()) }
    val collapsedProviderSectionKeys = remember(collapsedProviderSections) {
        collapsedProviderSections.toSet()
    }
    var groupJumpMenuExpanded by remember { mutableStateOf(false) }
    var layoutMode by rememberSaveable {
        mutableStateOf(ProxySelectorPreferences.loadLayoutMode(context))
    }
    var nodeSortMode by rememberSaveable {
        mutableStateOf(ProxySelectorPreferences.loadNodeSortMode(context))
    }
    var groupMultiColumn by rememberSaveable {
        mutableStateOf(ProxySelectorPreferences.loadGroupMultiColumn(context))
    }
    var showHiddenGroups by rememberSaveable {
        mutableStateOf(ProxySelectorPreferences.loadShowHiddenGroups(context))
    }
    var groupByProvider by rememberSaveable {
        mutableStateOf(ProxySelectorPreferences.loadGroupByProvider(context))
    }
    var detectIpv6OnLatencyTest by rememberSaveable {
        mutableStateOf(ProxySelectorPreferences.loadDetectIpv6OnLatencyTest(context))
    }
    var scrollOverflowingNodeNames by rememberSaveable {
        mutableStateOf(ProxySelectorPreferences.loadScrollOverflowingNodeNames(context))
    }
    var displayGlobalByMode by rememberSaveable {
        mutableStateOf(ProxySelectorPreferences.loadDisplayGlobalByMode(context))
    }
    var disconnectOnSelect by rememberSaveable {
        mutableStateOf(ProxySelectorPreferences.loadDisconnectOnSelect(context))
    }
    var collapsePreviousGroupOnExpand by rememberSaveable {
        mutableStateOf(ProxySelectorPreferences.loadCollapsePreviousGroupOnExpand(context))
    }
    var busyKeys by remember { mutableStateOf(emptySet<String>()) }
    var latencyOverrides by remember { mutableStateOf(emptyMap<ProxySelectorLatencyOverrideKey, Int>()) }
    var ipv6Overrides by remember { mutableStateOf(emptyMap<String, Boolean>()) }
    val leadingItemCount = if (showApiConfigCard) 2 else 0

    fun applyLoadResult(
        result: ProxySelectorRepository.LoadResult,
        clearTransientOverrides: Boolean = false
    ) {
        state = result.toUiState()
        if (clearTransientOverrides && result.error.isNullOrBlank() && result.groups.isNotEmpty()) {
            latencyOverrides = latencyOverrides.retainProxySelectorKnownLatencyNames(
                groups = result.groups,
                proxyMap = result.proxyMap
            )
            ipv6Overrides = ipv6Overrides.retainProxySelectorKnownProxyNames(
                groups = result.groups,
                proxyMap = result.proxyMap
            )
        }
    }

    fun applyLatencyMeasurements(
        latencyByName: Map<String, Int>,
        testUrl: String?,
        proxyGroupMap: Map<String, ProxySelectorRepository.ProxyGroup>,
        includeFailureMarker: Boolean = false
    ) {
        if (latencyByName.isEmpty()) return
        latencyOverrides = latencyOverrides.withProxySelectorLatencyMeasurements(
            latencyByName = latencyByName,
            testUrl = testUrl,
            proxyGroupMap = proxyGroupMap,
            includeFailureMarker = includeFailureMarker
        )
        state = state.withProxySelectorLatencyMeasurements(
            latencyByName = latencyByName,
            testUrl = testUrl,
            proxyGroupMap = proxyGroupMap,
            includeFailureMarker = includeFailureMarker
        )
    }

    fun applyGroupLatencyMeasurements(
        result: ProxySelectorRepository.LatencyResult,
        groupTestUrl: String?,
        proxyGroupMap: Map<String, ProxySelectorRepository.ProxyGroup>
    ) {
        if (result.groupLatenciesByUrl.isNotEmpty()) {
            result.groupLatenciesByUrl.forEach { (measurementUrl, latencies) ->
                applyLatencyMeasurements(
                    latencyByName = latencies,
                    testUrl = measurementUrl,
                    proxyGroupMap = proxyGroupMap,
                    includeFailureMarker = latencies.values.any { it <= 0 }
                )
            }
        } else if (result.groupLatencies.isNotEmpty()) {
            applyLatencyMeasurements(
                latencyByName = result.groupLatencies,
                testUrl = groupTestUrl,
                proxyGroupMap = proxyGroupMap,
                includeFailureMarker = result.groupLatencies.values.any { it <= 0 }
            )
        }
    }

    suspend fun syncProxyGroupsAfterLatencyTest(): Map<String, ProxySelectorRepository.ProxyGroup> {
        val result = ProxySelectorRepository.load(includeSessionLatencyOverrides = true)
        if (result.error.isNullOrBlank() && result.groups.isNotEmpty()) {
            applyLoadResult(result)
        } else if (!result.error.isNullOrBlank()) {
            state = state.copy(error = result.error)
        }
        return state.groups.associateBy { it.name }
    }

    fun applyLatencyTestRefresh(result: ProxySelectorRepository.LatencyResult): Boolean {
        val refreshed = result.refreshedLoad ?: return false
        applyLoadResult(refreshed, clearTransientOverrides = true)
        return true
    }

    var silentRefreshInFlight by remember { mutableStateOf(false) }

    fun refresh(
        initial: Boolean = false,
        force: Boolean = false,
        silent: Boolean = false
    ) {
        if (silent) silentRefreshInFlight = true
        scope.launch {
            try {
            if (!serviceRunning) {
                val stoppedMessage = context.getString(R.string.home_api_config_error_service_stopped)
                ProxySelectorRepository.invalidateLoadCache()
                state = ProxySelectorUiState(
                    loading = false,
                    refreshing = false,
                    status = ClashApiClient.ApiStatus(
                        loading = false,
                        available = false,
                        error = stoppedMessage
                    ),
                    error = stoppedMessage
                )
                busyKeys = emptySet()
                latencyOverrides = emptyMap()
                ipv6Overrides = emptyMap()
                return@launch
            }
            if (initial && !force) {
                val cached = ProxySelectorRepository.cachedLoad()
                if (cached != null) {
                    applyLoadResult(cached)
                    return@launch
                }
            }
            val showInitialLoading = initial && state.groups.isEmpty()
            state = state.copy(
                loading = showInitialLoading,
                refreshing = !showInitialLoading,
                status = state.status.copy(loading = showInitialLoading),
                error = null
            )
            try {
                val result = ProxySelectorRepository.load(includeSessionLatencyOverrides = true)
                applyLoadResult(result, clearTransientOverrides = true)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (throwable: Throwable) {
                val errorMessage = throwable.message?.takeIf { it.isNotBlank() } ?: "unknown"
                state = state.copy(
                    loading = false,
                    refreshing = false,
                    status = state.status.copy(
                        loading = false,
                        available = false,
                        error = errorMessage
                    ),
                    error = errorMessage
                )
            }
            } finally {
                if (silent) silentRefreshInFlight = false
            }
        }
    }

    fun clearStoppedServiceState() {
        val stoppedMessage = context.getString(R.string.home_api_config_error_service_stopped)
        ProxySelectorRepository.invalidateLoadCache()
        state = ProxySelectorUiState(
            loading = false,
            refreshing = false,
            status = ClashApiClient.ApiStatus(
                loading = false,
                available = false,
                error = stoppedMessage
            ),
            error = stoppedMessage
        )
        busyKeys = emptySet()
        latencyOverrides = emptyMap()
        ipv6Overrides = emptyMap()
    }

    LaunchedEffect(serviceState.loading, serviceRunning) {
        if (serviceState.loading) return@LaunchedEffect
        if (serviceRunning) {
            ProxySelectorRepository.invalidateLoadCache()
            refresh(initial = true, force = true, silent = embeddedInApiPanel)
        } else {
            clearStoppedServiceState()
        }
    }
    LaunchedEffect(externalTrafficMode) {
        val mode = externalTrafficMode
        if (mode != null && mode != state.trafficMode) {
            state = state.copy(trafficMode = mode, trafficModeBusy = false)
        }
    }

    fun setLayoutMode(mode: ProxySelectorLayoutMode) {
        layoutMode = mode
        ProxySelectorPreferences.saveLayoutMode(context, mode)
    }

    fun setNodeSortMode(mode: ProxySelectorNodeSortMode) {
        nodeSortMode = mode
        ProxySelectorPreferences.saveNodeSortMode(context, mode)
    }

    fun setGroupMultiColumn(enabled: Boolean) {
        groupMultiColumn = enabled
        ProxySelectorPreferences.saveGroupMultiColumn(context, enabled)
    }

    fun setShowHiddenGroups(show: Boolean) {
        showHiddenGroups = show
        ProxySelectorPreferences.saveShowHiddenGroups(context, show)
    }

    fun setGroupByProvider(enabled: Boolean) {
        groupByProvider = enabled
        ProxySelectorPreferences.saveGroupByProvider(context, enabled)
    }

    fun setDetectIpv6OnLatencyTest(enabled: Boolean) {
        detectIpv6OnLatencyTest = enabled
        ProxySelectorPreferences.saveDetectIpv6OnLatencyTest(context, enabled)
    }

    fun setScrollOverflowingNodeNames(enabled: Boolean) {
        scrollOverflowingNodeNames = enabled
        ProxySelectorPreferences.saveScrollOverflowingNodeNames(context, enabled)
    }

    fun setDisplayGlobalByMode(enabled: Boolean) {
        displayGlobalByMode = enabled
        ProxySelectorPreferences.saveDisplayGlobalByMode(context, enabled)
    }

    fun setDisconnectOnSelect(enabled: Boolean) {
        disconnectOnSelect = enabled
        ProxySelectorPreferences.saveDisconnectOnSelect(context, enabled)
    }

    fun setCollapsePreviousGroupOnExpand(enabled: Boolean) {
        collapsePreviousGroupOnExpand = enabled
        ProxySelectorPreferences.saveCollapsePreviousGroupOnExpand(context, enabled)
        if (enabled && expandedGroups.size > 1) {
            expandedGroups = expandedGroups.takeLast(1)
        }
    }

    fun selectNode(groupName: String, proxyName: String) {
        val key = "select:$groupName:$proxyName"
        if (busyKeys.contains(key)) return
        busyKeys = busyKeys + key
        scope.launch {
            try {
                val currentProxyGroupMap = state.groups.associateBy { it.name }
                val result = ProxySelectorRepository.selectProxy(groupName, proxyName)
                if (result.isSuccess) {
                    latencyOverrides = latencyOverrides.withoutProxySelectorLatencyForNames(
                        collectProxySelectorAncestorGroupNames(groupName, currentProxyGroupMap) + groupName
                    )
                    state = state.withSelectedProxy(groupName, proxyName)
                    if (disconnectOnSelect) {
                        val disconnectResult = ProxySelectorRepository.disconnectConnectionsForGroup(groupName)
                        if (!disconnectResult.isSuccess && !disconnectResult.error.isNullOrBlank()) {
                            state = state.copy(error = disconnectResult.error)
                        }
                    }
                } else if (!result.error.isNullOrBlank()) {
                    state = state.copy(error = result.error)
                }
            } catch (error: kotlinx.coroutines.CancellationException) {
                throw error
            } catch (error: Exception) {
                state = state.copy(error = error.message)
            } finally {
                busyKeys = busyKeys - key
            }
        }
    }

    fun setTrafficMode(mode: ProxySelectorRepository.TrafficMode) {
        if (state.trafficModeBusy || mode == state.trafficMode) return
        val previousMode = state.trafficMode
        state = state.copy(trafficMode = mode, trafficModeBusy = true, error = null)
        scope.launch {
            val result = ProxySelectorRepository.setTrafficMode(mode)
            state = if (result.isSuccess) {
                state.copy(trafficMode = mode, trafficModeBusy = false)
            } else {
                state.copy(
                    trafficMode = previousMode,
                    trafficModeBusy = false,
                    error = result.error
                )
            }
        }
    }

    fun testProxy(name: String, testUrl: String? = null) {
        val key = "delay:$name"
        if (busyKeys.contains(key)) return
        busyKeys = busyKeys + key
        scope.launch {
            try {
                val latencyTestUrl = testUrl ?: ProxySelectorPreferences.loadLatencyTestUrl(context)
                val result = ProxySelectorRepository.testProxyConnectivity(
                    proxyName = name,
                    testUrl = latencyTestUrl,
                    detectIpv6 = detectIpv6OnLatencyTest
                )
                applyLatencyTestRefresh(result)
                val measuredLatency = result.latencyMs?.takeIf { it > 0 } ?: 0
                val currentProxyGroupMap = state.groups.associateBy { it.name }
                applyLatencyMeasurements(
                    latencyByName = buildMap {
                        put(name, measuredLatency)
                        result.resolvedProxyName
                            ?.takeIf { it.isNotBlank() }
                            ?.let { resolvedName -> put(resolvedName, measuredLatency) }
                    },
                    testUrl = latencyTestUrl,
                    proxyGroupMap = currentProxyGroupMap,
                    includeFailureMarker = measuredLatency == 0
                )
                if (!result.error.isNullOrBlank()) {
                    state = state.copy(error = result.error)
                }
                result.ipv6Available?.let { available ->
                    ipv6Overrides = buildMap {
                        putAll(ipv6Overrides)
                        put(name, available)
                        result.resolvedProxyName?.takeIf { it.isNotBlank() }?.let { resolvedName ->
                            put(resolvedName, available)
                        }
                    }.withNestedSelectedProxyIpv6Aliases(currentProxyGroupMap)
                }
            } finally {
                busyKeys = busyKeys - key
            }
        }
    }

    fun testGroup(name: String) {
        val key = "group_delay:$name"
        if (busyKeys.contains(key)) return
        val currentProxyGroupMap = state.groups.associateBy { it.name }
        latencyOverrides = latencyOverrides.withoutProxySelectorGroupLatencyOverrides(name, currentProxyGroupMap)
        if (detectIpv6OnLatencyTest) {
            ipv6Overrides = ipv6Overrides.withoutProxySelectorGroupOverrides(name, currentProxyGroupMap)
        }
        busyKeys = busyKeys + key
        scope.launch {
            try {
                val result = ProxySelectorRepository.testGroupLatency(
                    group = name,
                    testUrl = ProxySelectorPreferences.loadLatencyTestUrl(context),
                    detectIpv6 = detectIpv6OnLatencyTest
                ) { partialLatencies, measurementUrl ->
                    if (partialLatencies.isNotEmpty()) {
                        applyLatencyMeasurements(
                            latencyByName = partialLatencies,
                            testUrl = measurementUrl,
                            proxyGroupMap = currentProxyGroupMap,
                            includeFailureMarker = partialLatencies.values.any { it <= 0 }
                        )
                    }
                }
                val appliedRefresh = applyLatencyTestRefresh(result)
                val refreshedProxyGroupMap = if (appliedRefresh) {
                    state.groups.associateBy { it.name }
                } else {
                    currentProxyGroupMap
                }
                applyGroupLatencyMeasurements(result, null, refreshedProxyGroupMap)
                if (!result.error.isNullOrBlank()) {
                    state = state.copy(error = result.error)
                }
                if (result.groupIpv6Availability.isNotEmpty()) {
                    ipv6Overrides = (ipv6Overrides + result.groupIpv6Availability)
                        .withNestedSelectedProxyIpv6Aliases(refreshedProxyGroupMap)
                }
            } finally {
                busyKeys = busyKeys - key
            }
        }
    }

    val filteredGroups = remember(state.groups, searchQuery, showHiddenGroups, displayGlobalByMode, state.trafficMode) {
        state.groups.filteredGroups(
            query = searchQuery,
            showHiddenGroups = showHiddenGroups,
            displayGlobalByMode = displayGlobalByMode,
            trafficMode = state.trafficMode
        )
    }
    val proxyGroupMap = remember(state.groups) {
        state.groups.associateBy { it.name }
    }
    val proxyNodeMap = state.proxyMap
    val materialColumns = remember(layoutMode, configuration.screenWidthDp) {
        proxySelectorColumnCount(layoutMode, configuration.screenWidthDp.dp, horizontalPadding = 32.dp)
    }
    val materialGroupColumns = remember(groupMultiColumn, configuration.screenWidthDp) {
        proxySelectorGroupColumnCount(
            enabled = groupMultiColumn,
            screenWidth = configuration.screenWidthDp.dp,
            horizontalPadding = 32.dp
        )
    }
    LaunchedEffect(filteredGroups, materialGroupColumns, collapsePreviousGroupOnExpand) {
        val normalizedExpandedGroups = expandedGroups.ensureSingleExpandedProxySelectorGroupPerRow(
            groups = filteredGroups,
            columns = materialGroupColumns
        )
        expandedGroups = if (collapsePreviousGroupOnExpand) {
            normalizedExpandedGroups.takeLast(1)
        } else {
            normalizedExpandedGroups
        }
    }
    val locateTarget = rememberSelectedProxyTarget(
        groups = filteredGroups,
        expandedGroups = expandedGroups,
        columns = materialColumns,
        groupColumns = materialGroupColumns,
        groupByProvider = groupByProvider,
        collapsedProviderSections = collapsedProviderSectionKeys,
        nodeSortMode = nodeSortMode,
        latencyOverrides = latencyOverrides,
        proxyGroupMap = proxyGroupMap,
        proxyNodeMap = proxyNodeMap,
        listState = listState,
        leadingItemCount = leadingItemCount,
        extraTrailingItemCount = 0
    )
    val showLocateButton = locateTarget != null
    val groupJumpTargets = rememberProxySelectorGroupJumpTargets(
        groups = filteredGroups,
        expandedGroups = expandedGroups,
        columns = materialColumns,
        groupColumns = materialGroupColumns,
        groupByProvider = groupByProvider,
        collapsedProviderSections = collapsedProviderSectionKeys,
        nodeSortMode = nodeSortMode,
        latencyOverrides = latencyOverrides,
        proxyGroupMap = proxyGroupMap,
        proxyNodeMap = proxyNodeMap,
        includeSearchResultGroups = isSearching,
        leadingItemCount = leadingItemCount,
        extraTrailingItemCount = 0
    )
    val groupJumpLabel = groupJumpTargets.firstOrNull()?.title
    val showGroupJumpButton = groupJumpLabel != null
    LaunchedEffect(showGroupJumpButton) {
        if (!showGroupJumpButton) {
            groupJumpMenuExpanded = false
        }
    }
    fun openGroup(groupName: String) {
        val nextExpandedGroups = expandedGroups.openProxySelectorGroup(
            groupName = groupName,
            groups = filteredGroups,
            columns = materialGroupColumns,
            collapsePrevious = collapsePreviousGroupOnExpand
        )
        val targetIndex = findProxyGroupItemIndex(
            groups = filteredGroups,
            expandedGroups = nextExpandedGroups,
            columns = materialColumns,
            groupColumns = materialGroupColumns,
            groupByProvider = groupByProvider,
            collapsedProviderSections = collapsedProviderSectionKeys,
            nodeSortMode = nodeSortMode,
            latencyOverrides = latencyOverrides,
            proxyGroupMap = proxyGroupMap,
            proxyNodeMap = proxyNodeMap,
            leadingItemCount = leadingItemCount,
            groupName = groupName
        )
        if (targetIndex < 0) return
        expandedGroups = nextExpandedGroups
        scope.launch {
            withFrameNanos { }
            listState.animateLocateProxySelectorItem(
                itemIndex = targetIndex,
                expectedItemKey = filteredGroups.proxySelectorGroupRowItemKey(
                    groupName = groupName,
                    columns = materialGroupColumns
                ),
                expectedTotalItems = filteredGroups.proxySelectorItemCount(
                    expandedGroups = nextExpandedGroups,
                    columns = materialColumns,
                    groupColumns = materialGroupColumns,
                    groupByProvider = groupByProvider,
                    collapsedProviderSections = collapsedProviderSectionKeys,
                    nodeSortMode = nodeSortMode,
                    latencyOverrides = latencyOverrides,
                    proxyGroupMap = proxyGroupMap,
                    proxyNodeMap = proxyNodeMap,
                    leadingItemCount = leadingItemCount,
                    extraTrailingItemCount = 0
                )
            )
        }
    }
    fun jumpToGroup(groupName: String) {
        val nextExpandedGroups = expandedGroups.openProxySelectorGroup(
            groupName = groupName,
            groups = filteredGroups,
            columns = materialGroupColumns,
            collapsePrevious = collapsePreviousGroupOnExpand
        )
        val targetIndex = findProxyGroupItemIndex(
            groups = filteredGroups,
            expandedGroups = nextExpandedGroups,
            columns = materialColumns,
            groupColumns = materialGroupColumns,
            groupByProvider = groupByProvider,
            collapsedProviderSections = collapsedProviderSectionKeys,
            nodeSortMode = nodeSortMode,
            latencyOverrides = latencyOverrides,
            proxyGroupMap = proxyGroupMap,
            proxyNodeMap = proxyNodeMap,
            leadingItemCount = leadingItemCount,
            groupName = groupName
        )
        if (targetIndex < 0) return
        expandedGroups = nextExpandedGroups
        scope.launch {
            withFrameNanos { }
            listState.animateLocateProxySelectorItem(
                itemIndex = targetIndex,
                expectedItemKey = filteredGroups.proxySelectorGroupRowItemKey(
                    groupName = groupName,
                    columns = materialGroupColumns
                ),
                expectedTotalItems = filteredGroups.proxySelectorItemCount(
                    expandedGroups = nextExpandedGroups,
                    columns = materialColumns,
                    groupColumns = materialGroupColumns,
                    groupByProvider = groupByProvider,
                    collapsedProviderSections = collapsedProviderSectionKeys,
                    nodeSortMode = nodeSortMode,
                    latencyOverrides = latencyOverrides,
                    proxyGroupMap = proxyGroupMap,
                    proxyNodeMap = proxyNodeMap,
                    leadingItemCount = leadingItemCount,
                    extraTrailingItemCount = 0
                )
            )
        }
    }

    val searchActionContent: @Composable RowScope.() -> Unit = {
        MaterialMonetActionIconButton(
            onClick = { isSearching = !isSearching },
            active = isSearching
        ) {
            Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = stringResource(R.string.module_files_search)
            )
        }
    }

    val actionsContent: @Composable RowScope.() -> Unit = actions@{
        searchActionContent()
        if (panelActionsMode == ProxySelectorPanelActionsMode.SearchOnly) return@actions
        ProxySelectorMaterialOptionsMenu(
            groupMultiColumn = groupMultiColumn,
            showHiddenGroups = showHiddenGroups,
            displayGlobalByMode = displayGlobalByMode,
            disconnectOnSelect = disconnectOnSelect,
            collapsePreviousGroupOnExpand = collapsePreviousGroupOnExpand,
            onGroupMultiColumnChange = ::setGroupMultiColumn,
            onShowHiddenGroupsChange = ::setShowHiddenGroups,
            onDisplayGlobalByModeChange = ::setDisplayGlobalByMode,
            onDisconnectOnSelectChange = ::setDisconnectOnSelect,
            onCollapsePreviousGroupOnExpandChange = ::setCollapsePreviousGroupOnExpand,
            onOpenCustomPolicyIcons = {
                focusManager.clearFocus(force = true)
                navigateToRoute(BoxAppRoute.CustomPolicyIcons)
            }
        )
        ProxySelectorMaterialNodeSortMenu(
            layoutMode = layoutMode,
            groupByProvider = groupByProvider,
            detectIpv6OnLatencyTest = detectIpv6OnLatencyTest,
            scrollOverflowingNodeNames = scrollOverflowingNodeNames,
            nodeSortMode = nodeSortMode,
            onLayoutModeChange = ::setLayoutMode,
            onGroupByProviderChange = ::setGroupByProvider,
            onDetectIpv6OnLatencyTestChange = ::setDetectIpv6OnLatencyTest,
            onScrollOverflowingNodeNamesChange = ::setScrollOverflowingNodeNames,
            onNodeSortModeChange = ::setNodeSortMode
        )
    }

    val topExtraContent: @Composable () -> Unit = {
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
                placeholder = { Text(stringResource(R.string.proxy_selector_search_hint)) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                },
                trailingIcon = {
                    if (searchQuery.isNotBlank()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            )
        }

        if (!embeddedInApiPanel) {
            ApiLinkedPagesMaterialTabs(
                currentPage = ApiLinkedPage.ProxySelector,
                showProxySelector = showProxySelectorEntry,
                onOpenProxySelector = {},
                onOpenNetSpeed = {
                    focusManager.clearFocus(force = true)
                    onOpenNetSpeed()
                },
                onOpenSubscription = {
                    focusManager.clearFocus(force = true)
                    onOpenSubscription()
                },
                onOpenRules = {
                    focusManager.clearFocus(force = true)
                    onOpenRules()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                    .padding(bottom = 8.dp)
            )
        }
    }

    if (embeddedInApiPanel) {
        DisposableEffect(Unit) {
            onPanelActions?.invoke(
                if (panelActionsMode == ProxySelectorPanelActionsMode.SearchOnly) {
                    searchActionContent
                } else {
                    actionsContent
                }
            )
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
            if (!embeddedInApiPanel) {
                Column(
                    modifier = Modifier
                        .materialMonetTopAppBarBlur()
                        .background(materialMonetTopAppBarContainerColor())
                ) {
                    LargeFlexibleTopAppBar(
                        title = {
                            Text(
                                text = stringResource(R.string.proxy_selector_title),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        navigationIcon = {
                            if (showBackButton) {
                                IconButton(onClick = onBack) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                        contentDescription = stringResource(R.string.back)
                                    )
                                }
                            }
                        },
                        actions = actionsContent,
                        colors = com.box.app.ui.component.material.materialMonetTopAppBarColors(),
                        windowInsets = WindowInsets.safeDrawing.only(
                            WindowInsetsSides.Top + WindowInsetsSides.Horizontal
                        ),
                        scrollBehavior = scrollBehavior
                    )

                    topExtraContent()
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
            val pullRefresh = rememberPullRefreshBinding(
                externalRefreshing = !silentRefreshInFlight && (
                    state.refreshing || (state.loading && state.groups.isEmpty())
                ),
                onRefresh = {
                    if (!serviceRunning) {
                        clearStoppedServiceState()
                    } else {
                        refresh(force = true)
                    }
                }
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
                                    if (embeddedInApiPanel) embeddedRefreshTopPadding else 0.dp
                            ),
                        isRefreshing = pullRefresh.isRefreshing,
                        state = pullToRefreshState
                    )
                }
            ) {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .then(
                        if (embeddedInApiPanel) {
                            embeddedScrollModifier
                        } else {
                            Modifier.nestedScroll(scrollBehavior.nestedScrollConnection)
                        }
                    )
                    .padding(
                        horizontal = if (embeddedInApiPanel) {
                            embeddedHorizontalPadding
                        } else {
                            16.dp
                        }
                    ),
                contentPadding = PaddingValues(
                    top = paddingValues.calculateTopPadding() +
                        if (embeddedInApiPanel) embeddedTopPadding else 0.dp,
                    bottom = paddingValues.calculateBottomPadding() +
                        if (embeddedInApiPanel) bottomPadding else 16.dp + bottomPadding
                ),
                verticalArrangement = Arrangement.spacedBy(0.dp)
            ) {
                if (showApiConfigCard) {
                    item {
                        ProxySelectorMaterialStatusCard(
                            status = state.status,
                            error = state.error,
                            loading = state.loading,
                            trafficMode = state.trafficMode,
                            trafficModeBusy = state.trafficModeBusy,
                            onTrafficModeChange = ::setTrafficMode
                        )
                    }
                    item { Spacer(modifier = Modifier.height(12.dp)) }
                }

                if (!state.loading) {
                    if (filteredGroups.isEmpty()) {
                        item {
                            if (state.apiUnavailable()) {
                                ProxySelectorMaterialUnavailableCard()
                            } else {
                                ProxySelectorMaterialEmptyCard(
                                    text = stringResource(R.string.proxy_selector_empty_groups)
                                )
                            }
                        }
                    }
                    filteredGroups.chunked(materialGroupColumns).forEachIndexed { rowIndex, groupRow ->
                        item(key = proxySelectorGroupRowItemKey(groupRow)) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .animateItem(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                groupRow.forEach { group ->
                                    val expanded = expandedGroups.contains(group.name)
                                    val displayGroup = group.copy(
                                        icon = policyIconOverrides[group.name]?.uri ?: group.icon
                                    )
                                    ProxySelectorMaterialGroupCard(
                                        group = displayGroup,
                                        metrics = group.proxySelectorMetrics(
                                            proxyGroupMap = proxyGroupMap,
                                            proxyNodeMap = proxyNodeMap,
                                            latencyOverrides = latencyOverrides,
                                            testUrl = null,
                                            preferGroupTestUrlForNestedGroups = false
                                        ),
                                        compact = materialGroupColumns > 1,
                                        busy = busyKeys.contains("group_delay:${group.name}"),
                                        expanded = expanded,
                                        scrollOverflowingNodeNames = scrollOverflowingNodeNames,
                                        onToggleExpanded = {
                                            expandedGroups = expandedGroups.toggleProxySelectorGroup(
                                                groupName = group.name,
                                                groups = filteredGroups,
                                                columns = materialGroupColumns,
                                                collapsePrevious = collapsePreviousGroupOnExpand
                                            )
                                        },
                                        onTestGroup = { testGroup(group.name) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                repeat(materialGroupColumns - groupRow.size) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                        val expandedGroup = groupRow.lastOpenedExpandedGroup(expandedGroups)
                        if (expandedGroup != null) {
                            val nodeItems = expandedGroup.proxies.proxySelectorNodeListItems(
                                groupName = expandedGroup.name,
                                groupByProvider = groupByProvider,
                                collapsedProviderSections = collapsedProviderSectionKeys,
                                columns = materialColumns,
                                nodeSortMode = nodeSortMode,
                                proxyGroupMap = proxyGroupMap,
                                proxyNodeMap = proxyNodeMap,
                                latencyOverrides = latencyOverrides,
                                groupTestUrl = null,
                                preferGroupTestUrlForNestedGroups = false
                            )
                            val detachedNodeCard = nodeItems.isNotEmpty()
                            val firstNodeItemKey = nodeItems.firstOrNull()?.key
                            if (detachedNodeCard && nodeItems.isNotEmpty()) {
                                item(key = proxySelectorExpandedGroupTopSpacerItemKey(expandedGroup.name)) {
                                    Spacer(
                                        modifier = Modifier
                                            .height(8.dp)
                                            .animateItem()
                                    )
                                }
                            }
                            items(
                                items = nodeItems,
                                key = { it.key }
                            ) { nodeItem ->
                                val detachedTop = detachedNodeCard && nodeItem.key == firstNodeItemKey
                                if (nodeItem.isProviderHeader) {
                                    val providerName = nodeItem.providerName.orEmpty()
                                    val providerSectionKey = proxySelectorProviderSectionCollapseKey(
                                        groupName = expandedGroup.name,
                                        providerName = providerName
                                    )
                                    ProxySelectorMaterialProviderHeader(
                                        providerName = providerName,
                                        hidden = expandedGroup.hidden,
                                        collapsed = providerSectionKey in collapsedProviderSectionKeys,
                                        detachedTop = detachedTop,
                                        detachedBottom = nodeItem.key == nodeItems.lastOrNull()?.key,
                                        onToggleCollapsed = {
                                            collapsedProviderSections = if (providerSectionKey in collapsedProviderSectionKeys) {
                                                collapsedProviderSections.filterNot { it == providerSectionKey }
                                            } else {
                                                collapsedProviderSections + providerSectionKey
                                            }
                                        },
                                        modifier = Modifier.animateItem()
                                    )
                                } else {
                                    MaterialNodeRow(
                                        nodes = nodeItem.nodes,
                                        columns = materialColumns,
                                        rowIndex = nodeItem.rowIndex,
                                        rowCount = nodeItem.rowCount,
                                        selectedName = expandedGroup.now,
                                        selectable = expandedGroup.selectable,
                                        scrollOverflowingNodeNames = scrollOverflowingNodeNames,
                                        hidden = expandedGroup.hidden,
                                        detachedTop = detachedTop,
                                        groupName = expandedGroup.name,
                                        groupTestUrl = null,
                                        preferGroupTestUrlForNestedGroups = false,
                                        proxyGroupMap = proxyGroupMap,
                                        proxyNodeMap = proxyNodeMap,
                                        latencyOverrides = latencyOverrides,
                                        busyKeys = busyKeys,
                                        ipv6Overrides = ipv6Overrides,
                                        onSelectNode = { node -> selectNode(expandedGroup.name, node.apiName) },
                                        onTestNode = { testProxy(it.apiName) },
                                        onOpenGroup = { openGroup(it) },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .animateItem()
                                    )
                                }
                            }
                        }
                        item(key = proxySelectorGroupRowSpacerItemKey(rowIndex, groupRow)) {
                            Spacer(
                                modifier = Modifier
                                    .height(12.dp)
                                    .animateItem()
                            )
                        }
                    }
                }
            }
            AnimatedVisibility(
                visible = showGroupJumpButton || showLocateButton,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom))
                    .padding(end = 16.dp, bottom = 16.dp + bottomPadding)
            ) {
                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    AnimatedVisibility(
                        visible = showLocateButton,
                        enter = fadeIn(),
                        exit = fadeOut()
                    ) {
                        ProxySelectorMaterialLocateButton(
                            onClick = {
                                locateTarget?.let { target ->
                                    scope.launch {
                                        listState.animateLocateProxySelectorItem(
                                            itemIndex = target.itemIndex,
                                            expectedItemKey = target.itemKey,
                                            expectedTotalItems = target.expectedTotalItems
                                        )
                                    }
                                }
                            }
                        )
                    }
                    AnimatedVisibility(
                        visible = showGroupJumpButton,
                        enter = fadeIn(),
                        exit = fadeOut()
                    ) {
                        ProxySelectorMaterialGroupJumpButton(
                            label = groupJumpLabel.orEmpty(),
                            targets = groupJumpTargets,
                            expanded = groupJumpMenuExpanded,
                            onExpandedChange = { groupJumpMenuExpanded = it },
                            onJumpToGroup = { target ->
                                groupJumpMenuExpanded = false
                                jumpToGroup(target.groupName)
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
private fun ProxySelectorMaterialNodeSortMenu(
    layoutMode: ProxySelectorLayoutMode,
    groupByProvider: Boolean,
    detectIpv6OnLatencyTest: Boolean,
    scrollOverflowingNodeNames: Boolean,
    nodeSortMode: ProxySelectorNodeSortMode,
    onLayoutModeChange: (ProxySelectorLayoutMode) -> Unit,
    onGroupByProviderChange: (Boolean) -> Unit,
    onDetectIpv6OnLatencyTestChange: (Boolean) -> Unit,
    onScrollOverflowingNodeNamesChange: (Boolean) -> Unit,
    onNodeSortModeChange: (ProxySelectorNodeSortMode) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    var showSortModeMenu by remember { mutableStateOf(false) }
    val sortCriterion = nodeSortMode.proxySelectorSortCriterion()
    val sortDescending = nodeSortMode.proxySelectorSortDescending()
    Box {
        IconButton(onClick = {
            showSortModeMenu = false
            expanded = true
        }) {
            Icon(
                imageVector = Icons.Rounded.SwapVert,
                contentDescription = stringResource(R.string.proxy_selector_node_sort_title),
                tint = materialMonetActionIconColor()
            )
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = {
                expanded = false
                showSortModeMenu = false
            }
        ) {
            if (showSortModeMenu) {
                    MaterialExpressiveDropdownMenuGroup(index = 0, count = 2) {
                        MaterialExpressiveActionDropdownMenuItem(
                            itemIndex = 0,
                            itemCount = 1,
                            text = { Text(stringResource(R.string.back)) },
                            onClick = { showSortModeMenu = false }
                        )
                    }
                    MaterialExpressiveDropdownMenuGroup(index = 1, count = 2) {
                        ProxySelectorNodeSortCriterion.entries.forEachIndexed { index, criterion ->
                            MaterialExpressiveSelectableDropdownMenuItem(
                                selected = sortCriterion == criterion,
                                itemIndex = index,
                                itemCount = ProxySelectorNodeSortCriterion.entries.size,
                                text = { Text(stringResource(criterion.proxySelectorLabelRes())) },
                                onClick = {
                                    onNodeSortModeChange(
                                        proxySelectorNodeSortMode(
                                            criterion = criterion,
                                            descending = sortDescending &&
                                                criterion != ProxySelectorNodeSortCriterion.Config
                                        )
                                    )
                                    expanded = false
                                    showSortModeMenu = false
                                }
                            )
                        }
                    }
            } else {
                    MaterialExpressiveDropdownMenuGroup(index = 0, count = 2) {
                        MaterialExpressiveCheckedDropdownMenuItem(
                            checked = layoutMode == ProxySelectorLayoutMode.Grid,
                            itemIndex = 0,
                            itemCount = 4,
                            text = { Text(stringResource(R.string.proxy_selector_multi_column)) },
                            onClick = {
                                onLayoutModeChange(
                                    if (layoutMode == ProxySelectorLayoutMode.Grid) {
                                        ProxySelectorLayoutMode.List
                                    } else {
                                        ProxySelectorLayoutMode.Grid
                                    }
                                )
                                expanded = false
                                showSortModeMenu = false
                            }
                        )
                        MaterialExpressiveCheckedDropdownMenuItem(
                            checked = groupByProvider,
                            itemIndex = 1,
                            itemCount = 4,
                            text = { Text(stringResource(R.string.proxy_selector_group_by_provider)) },
                            onClick = {
                                onGroupByProviderChange(!groupByProvider)
                                expanded = false
                                showSortModeMenu = false
                            }
                        )
                        MaterialExpressiveCheckedDropdownMenuItem(
                            checked = detectIpv6OnLatencyTest,
                            itemIndex = 2,
                            itemCount = 4,
                            text = { Text(stringResource(R.string.proxy_selector_detect_ipv6_on_latency_test)) },
                            onClick = {
                                onDetectIpv6OnLatencyTestChange(!detectIpv6OnLatencyTest)
                                expanded = false
                                showSortModeMenu = false
                            }
                        )
                        MaterialExpressiveCheckedDropdownMenuItem(
                            checked = scrollOverflowingNodeNames,
                            itemIndex = 3,
                            itemCount = 4,
                            text = { Text(stringResource(R.string.proxy_selector_scroll_overflowing_node_names)) },
                            onClick = {
                                onScrollOverflowingNodeNamesChange(!scrollOverflowingNodeNames)
                                expanded = false
                                showSortModeMenu = false
                            }
                        )
                    }
                    MaterialExpressiveDropdownMenuGroup(index = 1, count = 2) {
                        MaterialExpressiveActionDropdownMenuItem(
                            itemIndex = 0,
                            itemCount = 2,
                            text = { Text(stringResource(R.string.proxy_selector_node_sort_mode_title)) },
                            trailingIcon = {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.outline
                                )
                            },
                            onClick = { showSortModeMenu = true }
                        )
                        MaterialExpressiveCheckedDropdownMenuItem(
                            checked = sortDescending,
                            itemIndex = 1,
                            itemCount = 2,
                            enabled = sortCriterion != ProxySelectorNodeSortCriterion.Config,
                            text = { Text(stringResource(R.string.proxy_selector_node_sort_descending)) },
                            onClick = {
                                onNodeSortModeChange(
                                    proxySelectorNodeSortMode(
                                        criterion = sortCriterion,
                                        descending = !sortDescending
                                    )
                                )
                                expanded = false
                                showSortModeMenu = false
                            }
                        )
                    }
            }
        }
    }
}

@Composable
private fun ProxySelectorMaterialOptionsMenu(
    groupMultiColumn: Boolean,
    showHiddenGroups: Boolean,
    displayGlobalByMode: Boolean,
    disconnectOnSelect: Boolean,
    collapsePreviousGroupOnExpand: Boolean,
    alignment: Alignment = Alignment.TopEnd,
    onGroupMultiColumnChange: (Boolean) -> Unit,
    onShowHiddenGroupsChange: (Boolean) -> Unit,
    onDisplayGlobalByModeChange: (Boolean) -> Unit,
    onDisconnectOnSelectChange: (Boolean) -> Unit,
    onCollapsePreviousGroupOnExpandChange: (Boolean) -> Unit,
    onOpenCustomPolicyIcons: () -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { expanded = true }) {
            Icon(
                imageVector = Icons.Rounded.Tune,
                contentDescription = stringResource(R.string.proxy_selector_sort_filter_title),
                tint = materialMonetActionIconColor()
            )
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            MaterialExpressiveDropdownMenuGroup(index = 0, count = 3) {
                MaterialExpressiveCheckedDropdownMenuItem(
                    checked = groupMultiColumn,
                    itemIndex = 0,
                    itemCount = 3,
                    text = { Text(stringResource(R.string.proxy_selector_group_multi_column)) },
                    onClick = { onGroupMultiColumnChange(!groupMultiColumn) }
                )
                MaterialExpressiveCheckedDropdownMenuItem(
                    checked = collapsePreviousGroupOnExpand,
                    itemIndex = 1,
                    itemCount = 3,
                    text = { Text(stringResource(R.string.proxy_selector_collapse_previous_group_on_expand)) },
                    onClick = { onCollapsePreviousGroupOnExpandChange(!collapsePreviousGroupOnExpand) }
                )
                MaterialExpressiveCheckedDropdownMenuItem(
                    checked = showHiddenGroups,
                    itemIndex = 2,
                    itemCount = 3,
                    text = { Text(stringResource(R.string.proxy_selector_show_hidden_groups)) },
                    onClick = { onShowHiddenGroupsChange(!showHiddenGroups) }
                )
            }
            MaterialExpressiveDropdownMenuGroup(index = 1, count = 3) {
                MaterialExpressiveCheckedDropdownMenuItem(
                    checked = displayGlobalByMode,
                    itemIndex = 1,
                    itemCount = 3,
                    text = { Text(stringResource(R.string.proxy_selector_display_global_by_mode)) },
                    onClick = { onDisplayGlobalByModeChange(!displayGlobalByMode) }
                )
                MaterialExpressiveCheckedDropdownMenuItem(
                    checked = disconnectOnSelect,
                    itemIndex = 1,
                    itemCount = 3,
                    text = { Text(stringResource(R.string.proxy_selector_disconnect_on_select)) },
                    onClick = { onDisconnectOnSelectChange(!disconnectOnSelect) }
                )
            }
            MaterialExpressiveDropdownMenuGroup(index = 2, count = 3) {
                MaterialExpressiveActionDropdownMenuItem(
                    itemIndex = 0,
                    itemCount = 1,
                    text = { Text(stringResource(R.string.proxy_selector_custom_policy_icons)) },
                    onClick = {
                        expanded = false
                        onOpenCustomPolicyIcons()
                    }
                )
            }
        }
    }
}

@Composable
private fun ProxySelectorMaterialStatusCard(
    status: ClashApiClient.ApiStatus,
    error: String?,
    loading: Boolean,
    trafficMode: ProxySelectorRepository.TrafficMode?,
    trafficModeBusy: Boolean,
    onTrafficModeChange: (ProxySelectorRepository.TrafficMode) -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 12.dp),
        colors = CardDefaults.cardColors(
            containerColor = materialMonetCardContainerColor()
        ),
        shape = MaterialTheme.shapes.large
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 18.dp, top = 16.dp, end = 12.dp, bottom = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = stringResource(R.string.home_api_config_title),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                ProxySelectorMaterialInfoRow(
                    label = stringResource(R.string.home_api_config_endpoint),
                    value = when {
                        loading || status.loading -> stringResource(R.string.home_ip_loading)
                        status.available -> status.endpoint
                        else -> proxySelectorErrorLabel(error ?: status.error.orEmpty())
                    },
                    valueColor = if (!loading && !status.loading && !status.available) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                    obscurable = status.available && status.endpoint.isNotBlank(),
                    revealKey = ApiConfigRevealKeys.Endpoint
                )
                ProxySelectorMaterialInfoRow(
                    label = stringResource(R.string.home_api_config_secret),
                    value = when {
                        loading || status.loading -> stringResource(R.string.home_ip_loading)
                        status.available -> status.secret?.takeIf { it.isNotBlank() }
                            ?: stringResource(R.string.home_api_config_secret_missing)
                        else -> stringResource(R.string.home_api_config_unavailable)
                    },
                    valueColor = if (!loading && !status.loading && !status.available) {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                    obscurable = status.available && !status.secret.isNullOrBlank(),
                    revealKey = ApiConfigRevealKeys.Secret
                )
            }
            ProxySelectorMaterialTrafficModeMenu(
                selectedMode = trafficMode,
                busy = trafficModeBusy,
                enabled = status.available && !loading && !status.loading,
                onModeChange = onTrafficModeChange
            )
        }
    }
}

@Composable
private fun ProxySelectorMaterialTrafficModeMenu(
    selectedMode: ProxySelectorRepository.TrafficMode?,
    busy: Boolean,
    enabled: Boolean,
    onModeChange: (ProxySelectorRepository.TrafficMode) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val openMenu = { if (enabled && !busy) expanded = true }
    Box {
        Row(
            horizontalArrangement = Arrangement.spacedBy(ProxySelectorTrailingButtonSpacing),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .width(ProxySelectorTrafficModeChipWidth)
                    .height(ProxySelectorTrailingButtonSize),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(start = 8.dp, end = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.End
                ) {
                    if (busy) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(14.dp),
                            strokeWidth = 1.8.dp
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                    }
                    Text(
                        text = selectedMode?.label() ?: stringResource(R.string.proxy_selector_mode_unknown),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = if (enabled) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            ProxySelectorMaterialExpandButton(
                expanded = expanded,
                onClick = openMenu
            )
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            MaterialExpressiveDropdownMenuGroup {
                ProxySelectorRepository.TrafficMode.entries.forEachIndexed { index, mode ->
                    MaterialExpressiveSelectableDropdownMenuItem(
                        selected = selectedMode == mode,
                        itemIndex = index,
                        itemCount = ProxySelectorRepository.TrafficMode.entries.size,
                        text = { Text(mode.label()) },
                        onClick = {
                            expanded = false
                            onModeChange(mode)
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun ProxySelectorMaterialInfoRow(
    label: String,
    value: String,
    valueColor: Color = MaterialTheme.colorScheme.onSurface,
    obscurable: Boolean = false,
    revealKey: String? = null
) {
    ApiConfigMaterialValueRow(
        label = label,
        value = value,
        obscurable = obscurable,
        revealKey = revealKey,
        modifier = Modifier.fillMaxWidth(),
        valueColor = valueColor,
        labelWidth = 56.dp
    )
}

@Composable
private fun ProxySelectorMaterialGroupCard(
    group: ProxySelectorRepository.ProxyGroup,
    metrics: ProxySelectorGroupMetrics,
    compact: Boolean,
    busy: Boolean,
    expanded: Boolean,
    scrollOverflowingNodeNames: Boolean,
    onToggleExpanded: () -> Unit,
    onTestGroup: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(12.dp)
    Surface(
        onClick = onToggleExpanded,
        modifier = modifier.fillMaxWidth(),
        shape = shape,
        color = materialGroupContainerColor(group.hidden)
    ) {
        if (compact) {
            ProxySelectorMaterialCompactGroupHeader(
                group = group,
                metrics = metrics,
                busy = busy,
                expanded = expanded,
                label = group.materialStatusLabel(),
                scrollOverflowingNodeNames = scrollOverflowingNodeNames,
                onToggleExpanded = onToggleExpanded,
                onTestGroup = onTestGroup
            )
        } else {
            val countText = stringResource(
                R.string.proxy_selector_measured_count,
                metrics.measuredCount,
                metrics.totalCount
            )
            ProxySelectorMaterialHeader(
                icon = group.icon,
                title = group.name,
                summary = buildString {
                    append(group.type)
                    if (!metrics.selectedName.isNullOrBlank()) {
                        append(ProxySelectorTextSeparator)
                        append(metrics.selectedName)
                    }
                    append(ProxySelectorTextSeparator)
                    append(countText)
                },
                expanded = expanded,
                enabledLabel = group.materialStatusLabel(),
                hidden = group.hidden,
                trailingAction = {
                    MaterialLatencyBadge(
                        latencyMs = metrics.selectedLatencyMs,
                        busy = busy,
                        enabled = group.proxies.isNotEmpty() && !busy,
                        onClick = onTestGroup
                    )
                },
                onToggleExpanded = onToggleExpanded
            )
        }
    }
}

@Composable
private fun ProxySelectorMaterialCompactGroupHeader(
    group: ProxySelectorRepository.ProxyGroup,
    metrics: ProxySelectorGroupMetrics,
    busy: Boolean,
    expanded: Boolean,
    label: String?,
    scrollOverflowingNodeNames: Boolean,
    onToggleExpanded: () -> Unit,
    onTestGroup: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 12.dp, top = 10.dp, end = 10.dp, bottom = 8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = group.name,
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!label.isNullOrBlank()) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (group.hidden) {
                        Text(
                            text = stringResource(R.string.proxy_selector_hidden),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = group.type,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = stringResource(
                            R.string.proxy_selector_measured_count,
                            metrics.measuredCount,
                            metrics.totalCount
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Box(
                modifier = Modifier.height(40.dp),
                contentAlignment = Alignment.Center
            ) {
                if (group.icon.hasProxyIcon()) {
                    ProxySelectorMaterialIconBadge(
                        icon = group.icon,
                        size = ProxySelectorTrailingButtonSize
                    )
                } else {
                    ProxySelectorMaterialExpandButton(
                        expanded = expanded,
                        onClick = onToggleExpanded
                    )
                }
            }
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = metrics.selectedName ?: "--",
                modifier = Modifier
                    .weight(1f)
                    .then(
                        if (scrollOverflowingNodeNames) Modifier.basicMarquee() else Modifier
                    ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Clip,
                softWrap = false
            )
            MaterialLatencyBadge(
                latencyMs = metrics.selectedLatencyMs,
                busy = busy,
                enabled = group.proxies.isNotEmpty() && !busy,
                onClick = onTestGroup
            )
        }
    }
}

@Composable
private fun ProxySelectorRepository.ProxyGroup.materialStatusLabel(): String? {
    val labels = buildList {
        if (!selectable && !automatic) add(stringResource(R.string.proxy_selector_read_only))
    }
    return labels.joinToString(ProxySelectorTextSeparator).takeIf { it.isNotBlank() }
}

@Composable
private fun ProxySelectorMaterialHeader(
    icon: String?,
    title: String,
    summary: String,
    expanded: Boolean,
    enabledLabel: String?,
    hidden: Boolean,
    trailingAction: (@Composable () -> Unit)? = null,
    onToggleExpanded: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, top = 12.dp, end = 12.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (icon.hasProxyIcon()) {
            ProxySelectorMaterialIconBadge(icon = icon)
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = summary,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (!enabledLabel.isNullOrBlank()) {
            Text(
                text = enabledLabel,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (hidden) {
            Text(
                text = stringResource(R.string.proxy_selector_hidden),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        trailingAction?.invoke()
        ProxySelectorMaterialExpandButton(
            expanded = expanded,
            onClick = onToggleExpanded
        )
    }
}

@Composable
private fun ProxySelectorMaterialIconBadge(
    icon: String?,
    modifier: Modifier = Modifier,
    size: androidx.compose.ui.unit.Dp = 36.dp
) {
    val normalizedIcon = remember(icon) { normalizeProxyIconUri(icon) }
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(10.dp)),
        contentAlignment = Alignment.Center
    ) {
        if (normalizedIcon != null) {
            AsyncImage(
                model = ImageRequest.Builder(LocalContext.current)
                    .data(normalizedIcon)
                    .memoryCachePolicy(CachePolicy.ENABLED)
                    .diskCachePolicy(CachePolicy.ENABLED)
                    .crossfade(true)
                    .build(),
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
        }
    }
}

@Composable
private fun ProxySelectorMaterialGroupJumpButton(
    label: String,
    targets: List<ProxySelectorGroupJumpTarget>,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    onJumpToGroup: (ProxySelectorGroupJumpTarget) -> Unit
) {
    Box {
        FloatingActionButton(
            onClick = { onExpandedChange(true) },
            shape = CircleShape,
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
        ) {
            Row(
                modifier = Modifier
                    .widthIn(max = 184.dp)
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.ExpandMore,
                    contentDescription = stringResource(R.string.proxy_selector_group_jump),
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { onExpandedChange(false) }
        ) {
            MaterialExpressiveDropdownMenuGroup {
                targets.forEachIndexed { index, target ->
                    MaterialExpressiveActionDropdownMenuItem(
                        itemIndex = index,
                        itemCount = targets.size,
                        text = {
                            Column {
                                Text(
                                    text = target.title,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = target.summary,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    style = MaterialTheme.typography.bodySmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        },
                        onClick = { onJumpToGroup(target) }
                    )
                }
            }
        }
    }
}

@Composable
private fun ProxySelectorMaterialLocateButton(
    onClick: () -> Unit
) {
    FloatingActionButton(
        onClick = onClick,
        shape = CircleShape,
        containerColor = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
    ) {
        Icon(
            imageVector = Icons.Rounded.MyLocation,
            contentDescription = stringResource(R.string.proxy_selector_locate_selected),
            modifier = Modifier.size(24.dp)
        )
    }
}

@Composable
private fun ProxySelectorMaterialExpandButton(
    expanded: Boolean,
    onClick: () -> Unit
) {
    val rotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        label = "proxy-selector-material-expand-rotation"
    )
    Box(
        modifier = Modifier
            .size(ProxySelectorTrailingButtonSize)
            .clip(CircleShape)
            .background(materialMonetNestedCardContainerColor())
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Rounded.ExpandMore,
            contentDescription = null,
            modifier = Modifier
                .size(20.dp)
                .rotate(rotation),
            tint = MaterialTheme.colorScheme.primary
        )
    }
}

@Composable
internal fun MaterialLatencyBadge(
    latencyMs: Int?,
    selected: Boolean = false,
    busy: Boolean = false,
    enabled: Boolean = true,
    onClick: (() -> Unit)? = null
) {
    val latencyText = when {
        latencyMs == null -> "--"
        latencyMs <= 0 -> stringResource(R.string.proxy_selector_delay_timeout)
        else -> stringResource(R.string.proxy_selector_delay_ms, latencyMs)
    }
    val color = materialLatencyColor(latencyMs)
    val containerColor = materialLatencyBadgeContainerColor(latencyMs, color, selected)
    val shape = RoundedCornerShape(999.dp)
    Surface(
        modifier = Modifier
            .clip(shape)
            .then(
                if (onClick != null) {
                    Modifier.clickable(enabled = enabled, onClick = onClick)
                } else {
                    Modifier
                }
            ),
        shape = shape,
        color = containerColor
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            if (busy) {
                CircularProgressIndicator(
                    modifier = Modifier.size(11.dp),
                    strokeWidth = 1.4.dp,
                    color = color
                )
            }
            AnimatedContent(
                targetState = latencyText,
                transitionSpec = {
                    (slideInVertically(animationSpec = tween(220)) { it / 2 } +
                        fadeIn(animationSpec = tween(220))) togetherWith
                        (slideOutVertically(animationSpec = tween(220)) { -it / 2 } +
                            fadeOut(animationSpec = tween(180)))
                },
                label = "proxy_selector_material_latency_value"
            ) { valueText ->
                Text(
                    text = valueText,
                    style = MaterialTheme.typography.labelSmall,
                    color = color,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
internal fun MaterialIpv6Badge(
    ipv6Available: Boolean?,
    busy: Boolean = false,
    enabled: Boolean = true,
    onClick: (() -> Unit)? = null
) {
    val statusText = when (ipv6Available) {
        true -> "IPv6"
        false -> "IPv6×"
        null -> "IPv6"
    }
    val color = when (ipv6Available) {
        true -> MaterialTheme.colorScheme.primary
        false -> materialProxyLatencyErrorColor()
        null -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    val containerColor = when (ipv6Available) {
        null -> materialNodeLatencyBadgeContainerColor()
        else -> color.copy(alpha = 0.20f)
    }
    val shape = RoundedCornerShape(999.dp)
    Surface(
        modifier = Modifier
            .clip(shape)
            .then(
                if (onClick != null) {
                    Modifier.clickable(enabled = enabled, onClick = onClick)
                } else {
                    Modifier
                }
            ),
        shape = shape,
        color = containerColor
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            if (busy) {
                CircularProgressIndicator(
                    modifier = Modifier.size(11.dp),
                    strokeWidth = 1.4.dp,
                    color = color
                )
            }
            Text(
                text = statusText,
                style = MaterialTheme.typography.labelSmall,
                color = color,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun materialLatencyColor(latencyMs: Int?): Color {
    return when {
        latencyMs == null -> MaterialTheme.colorScheme.onSurfaceVariant
        latencyMs <= 0 -> materialProxyLatencyErrorColor()
        latencyMs < 300 -> MaterialTheme.colorScheme.primary
        latencyMs < 800 -> materialProxyLatencyWarnColor()
        else -> materialProxyLatencyErrorColor()
    }
}

@Composable
private fun materialLatencyBadgeContainerColor(
    latencyMs: Int?,
    color: Color,
    selected: Boolean
): Color {
    return when {
        latencyMs == null || selected -> Color.Transparent
        latencyMs <= 0 -> color.copy(alpha = 0.18f)
        latencyMs < 300 -> color.copy(alpha = 0.14f)
        latencyMs < 800 -> color.copy(alpha = 0.16f)
        else -> color.copy(alpha = 0.18f)
    }
}

@Composable
private fun materialProxyLatencyWarnColor(): Color {
    return if (MaterialTheme.colorScheme.surface.luminance() < 0.5f) {
        Color(0xFFF2C365)
    } else {
        Color(0xFFB7791F)
    }
}

@Composable
private fun materialProxyLatencyErrorColor(): Color {
    return if (MaterialTheme.colorScheme.surface.luminance() < 0.5f) {
        Color(0xFFFF8A80)
    } else {
        MaterialTheme.colorScheme.error
    }
}

@Composable
private fun ProxySelectorMaterialProviderHeader(
    providerName: String,
    hidden: Boolean,
    collapsed: Boolean,
    detachedTop: Boolean = false,
    detachedBottom: Boolean = false,
    onToggleCollapsed: () -> Unit,
    modifier: Modifier = Modifier
) {
    val rotation by animateFloatAsState(
        targetValue = if (collapsed) 0f else 180f,
        label = "proxy-selector-material-provider-expand-rotation"
    )
    val shape = RoundedCornerShape(
        topStart = if (detachedTop) 12.dp else 0.dp,
        topEnd = if (detachedTop) 12.dp else 0.dp,
        bottomStart = if (detachedBottom) 12.dp else 0.dp,
        bottomEnd = if (detachedBottom) 12.dp else 0.dp
    )
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(materialGroupContainerColor(hidden))
            .clickable(onClick = onToggleCollapsed)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, top = 8.dp, end = 12.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = providerName,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Icon(
                imageVector = Icons.Rounded.ExpandMore,
                contentDescription = null,
                modifier = Modifier
                    .size(20.dp)
                    .rotate(rotation),
                tint = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
private fun MaterialNodeRow(
    nodes: List<ProxySelectorRepository.ProxyNode>,
    columns: Int,
    rowIndex: Int,
    rowCount: Int,
    selectedName: String?,
    selectable: Boolean,
    scrollOverflowingNodeNames: Boolean,
    hidden: Boolean,
    detachedTop: Boolean = false,
    groupName: String,
    groupTestUrl: String?,
    proxyGroupMap: Map<String, ProxySelectorRepository.ProxyGroup>,
    proxyNodeMap: Map<String, ProxySelectorRepository.ProxyNode>,
    latencyOverrides: Map<ProxySelectorLatencyOverrideKey, Int>,
    preferGroupTestUrlForNestedGroups: Boolean,
    busyKeys: Set<String>,
    ipv6Overrides: Map<String, Boolean>,
    onSelectNode: (ProxySelectorRepository.ProxyNode) -> Unit,
    onTestNode: (ProxySelectorRepository.ProxyNode) -> Unit,
    onOpenGroup: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val lastRow = rowIndex == rowCount - 1
    val rowColumns = proxySelectorNodeRowColumns(
        nodesInRow = nodes.size,
        configuredColumns = columns,
        rowCount = rowCount
    )
    val horizontalPadding = 12.dp
    val itemSpacing = 8.dp
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(
            topStart = if (detachedTop) 12.dp else 0.dp,
            topEnd = if (detachedTop) 12.dp else 0.dp,
            bottomStart = if (lastRow) 12.dp else 0.dp,
            bottomEnd = if (lastRow) 12.dp else 0.dp
        ),
        color = materialGroupContainerColor(hidden)
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val cellWidth = proxySelectorNodeCellWidth(
                maxWidth = maxWidth,
                horizontalPadding = horizontalPadding,
                itemSpacing = itemSpacing,
                columns = rowColumns
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        start = horizontalPadding,
                        top = if (detachedTop) 12.dp else 0.dp,
                        end = horizontalPadding,
                        bottom = if (lastRow) 12.dp else 8.dp
                    ),
                horizontalArrangement = Arrangement.spacedBy(itemSpacing)
            ) {
                nodes.forEach { node ->
                    MaterialNodeTile(
                        node = node,
                        selected = node.apiName == selectedName,
                        selectable = selectable,
                        scrollOverflowingNodeNames = scrollOverflowingNodeNames,
                        nestedGroup = proxyGroupMap[node.apiName],
                        busy = busyKeys.contains("delay:${node.apiName}"),
                        latencyMs = node.effectiveLatency(
                            proxyGroupMap = proxyGroupMap,
                            proxyNodeMap = proxyNodeMap,
                            latencyOverrides = latencyOverrides,
                            testUrl = groupTestUrl,
                            preferGroupTestUrlForNestedGroups = preferGroupTestUrlForNestedGroups
                        ),
                        ipv6Available = node.effectiveIpv6Available(
                            proxyGroupMap = proxyGroupMap,
                            ipv6Overrides = ipv6Overrides
                        ),
                        onSelectNode = { onSelectNode(node) },
                        onTestNode = { onTestNode(node) },
                        onOpenGroup = { onOpenGroup(node.apiName) },
                        modifier = Modifier.width(cellWidth)
                    )
                }
                repeat(rowColumns - nodes.size) {
                    Spacer(modifier = Modifier.width(cellWidth))
                }
            }
        }
    }
}

@Composable
private fun materialGroupContainerColor(hidden: Boolean): Color {
    return if (hidden) {
        materialMonetCardContainerColor().copy(alpha = 0.58f)
    } else {
        materialMonetCardContainerColor()
    }
}

@Composable
internal fun MaterialNodeTile(
    node: ProxySelectorRepository.ProxyNode,
    selected: Boolean,
    selectable: Boolean,
    scrollOverflowingNodeNames: Boolean = true,
    nestedGroup: ProxySelectorRepository.ProxyGroup?,
    busy: Boolean,
    latencyMs: Int?,
    ipv6Available: Boolean?,
    onSelectNode: () -> Unit,
    onTestNode: () -> Unit,
    onOpenGroup: () -> Unit,
    modifier: Modifier = Modifier
) {
    val contentColor = materialNodeTileContentColor(selected)
    val supportColor = materialNodeTileSupportColor(selected)
    val shape = RoundedCornerShape(12.dp)
    Card(
        modifier = modifier
            .height(82.dp)
            .clip(shape)
            .combinedClickable(
                onClick = {
                    if (selectable && !selected) {
                        onSelectNode()
                    }
                },
                onLongClick = {
                    if (nestedGroup != null) {
                        onOpenGroup()
                    } else {
                        onTestNode()
                    }
                }
            ),
        shape = shape,
        colors = CardDefaults.cardColors(
            containerColor = materialNodeTileContainerColor(selected)
        ),
        border = materialNodeTileBorder(selected)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxHeight()
                    .padding(horizontal = 10.dp, vertical = 7.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (node.icon.hasProxyIcon()) {
                        ProxySelectorMaterialIconBadge(
                            icon = node.icon,
                            modifier = Modifier.size(28.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                    Text(
                        text = node.name,
                        modifier = Modifier
                            .weight(1f)
                            .then(
                                if (scrollOverflowingNodeNames) Modifier.basicMarquee() else Modifier
                            ),
                        style = MaterialTheme.typography.bodyMedium,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        color = contentColor,
                        maxLines = 1,
                        overflow = TextOverflow.Clip,
                        softWrap = false
                    )
                    if (selected) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = stringResource(R.string.proxy_selector_selected),
                            modifier = Modifier.size(18.dp),
                            tint = contentColor
                        )
                    }
                }
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = node.transportText(ipv6Available),
                        style = MaterialTheme.typography.bodySmall,
                        fontSize = 12.sp,
                        color = supportColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = node.type,
                            modifier = Modifier.weight(1f),
                            style = MaterialTheme.typography.bodySmall,
                            fontSize = 12.sp,
                            color = supportColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        MaterialLatencyBadge(
                            latencyMs = latencyMs,
                            selected = selected,
                            busy = busy,
                            enabled = !busy,
                            onClick = onTestNode
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun materialNodeTileContainerColor(selected: Boolean): Color {
    return if (selected) {
        MaterialTheme.colorScheme.tertiaryContainer
    } else {
        materialNodeTileUnselectedContainerColor()
    }
}

@Composable
private fun materialNodeTileUnselectedContainerColor(): Color {
    return materialMonetNestedCardContainerColor()
}

@Composable
private fun materialNodeLatencyBadgeContainerColor(): Color {
    val colorScheme = MaterialTheme.colorScheme
    return if (LocalPureBlackDarkTheme.current) {
        Color(0xFF222222)
    } else {
        colorScheme.surfaceContainerHighest
    }
}

@Composable
private fun materialNodeTileBorder(selected: Boolean): BorderStroke? {
    return if (selected) {
        BorderStroke(
            width = 1.dp,
            color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.32f)
        )
    } else {
        null
    }
}

@Composable
private fun materialNodeTileContentColor(selected: Boolean): Color {
    return if (selected) {
        MaterialTheme.colorScheme.onTertiaryContainer
    } else {
        MaterialTheme.colorScheme.onSurface
    }
}

@Composable
private fun materialNodeTileSupportColor(selected: Boolean): Color {
    return if (selected) {
        MaterialTheme.colorScheme.onTertiaryContainer
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }
}

@Composable
private fun ProxySelectorMaterialLoadingCard() {
    MaterialEmptyStateCard(
        title = stringResource(R.string.proxy_backend_loading),
        leadingContent = {
            CircularProgressIndicator(
                modifier = Modifier.size(18.dp),
                strokeWidth = 2.dp
            )
        }
    )
}

@Composable
private fun ProxySelectorMaterialEmptyCard(
    text: String
) {
    MaterialEmptyStateCard(title = text)
}

@Composable
private fun ProxySelectorMaterialUnavailableCard() {
    MaterialEmptyStateCard(
        title = apiPanelUnavailableTitle(),
        subtitle = apiPanelUnavailableHint()
    )
}
