@file:OptIn(ExperimentalFoundationApi::class)

package com.box.app.ui.screen.home.miuix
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
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Search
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
import com.box.app.ui.component.miuix.ApiLinkedPagesMiuixTabs
import com.box.app.ui.component.rememberPullRefreshBinding
import com.box.app.ui.component.miuix.ApiConfigMiuixValueRow
import com.box.app.ui.component.ApiConfigRevealKeys
import com.box.app.ui.component.BoxListPopupDefaults
import com.box.app.ui.component.miuix.LocalMiuixPopupContent
import com.box.app.ui.component.miuix.MiuixEmptyStateCard
import com.box.app.ui.component.miuix.MiuixPopupDefaults
import com.box.app.ui.theme.LocalEnableBlur
import com.box.app.ui.theme.LocalIsDarkTheme
import com.box.app.ui.theme.LocalMiuixAccentColorEnabled
import com.box.app.ui.util.miuixTopBarProgressiveBlur
import com.box.app.ui.util.miuixBlurSource
import com.box.app.ui.util.rememberMiuixBlurBackdrop
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import coil3.compose.AsyncImage
import coil3.request.CachePolicy
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.box.app.ui.component.miuix.MiuixCard
import com.box.app.ui.component.miuix.miuixCardBackground
import com.box.app.ui.component.miuix.miuixCardClick
import top.yukonga.miuix.kmp.basic.CardDefaults as MiuixCardDefaults
import top.yukonga.miuix.kmp.basic.DropdownImpl
import top.yukonga.miuix.kmp.basic.DropdownEntry
import top.yukonga.miuix.kmp.basic.DropdownItem
import top.yukonga.miuix.kmp.basic.FloatingActionButton as MiuixFloatingActionButton
import top.yukonga.miuix.kmp.basic.HorizontalDivider as MiuixHorizontalDivider
import top.yukonga.miuix.kmp.basic.Icon as MiuixIcon
import top.yukonga.miuix.kmp.basic.IconButton as MiuixIconButton
import top.yukonga.miuix.kmp.basic.InfiniteProgressIndicator
import top.yukonga.miuix.kmp.basic.InputField
import top.yukonga.miuix.kmp.basic.ListPopupColumn
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.PopupPositionProvider
import top.yukonga.miuix.kmp.basic.PullToRefresh
import top.yukonga.miuix.kmp.basic.Scaffold as MiuixScaffold
import top.yukonga.miuix.kmp.basic.Text as MiuixText
import top.yukonga.miuix.kmp.basic.TopAppBar as MiuixTopAppBar
import top.yukonga.miuix.kmp.basic.rememberPullToRefreshState as rememberMiuixPullToRefreshState
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Back
import top.yukonga.miuix.kmp.icon.extended.Filter as MiuixFilter
import top.yukonga.miuix.kmp.icon.extended.Search
import top.yukonga.miuix.kmp.icon.extended.Sort
import top.yukonga.miuix.kmp.overlay.OverlayCascadingListPopup
import top.yukonga.miuix.kmp.squircle.squircleBorder
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.overScrollVertical
import top.yukonga.miuix.kmp.utils.scrollEndHaptic
import top.yukonga.miuix.kmp.utils.PressFeedbackType
import top.yukonga.miuix.kmp.window.WindowListPopup

@Composable
fun ProxySelectorMiuixScreen(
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
    embeddedHorizontalPadding: Dp = 12.dp,
    onPanelNavigation: ((@Composable () -> Unit) -> Unit)? = null,
    onPanelActions: ((@Composable RowScope.() -> Unit) -> Unit)? = null,
    onPanelTopExtra: ((@Composable () -> Unit) -> Unit)? = null,
    embeddedTopPadding: Dp = 0.dp,
    embeddedRefreshTopPadding: Dp = 0.dp,
    embeddedScrollModifier: Modifier = Modifier,
    bottomPadding: Dp = 0.dp,
    modifier: Modifier = Modifier
) {
    val navigateToRoute = LocalBoxAppRouteNavigator.current
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val configuration = LocalConfiguration.current
    val layoutDirection = LocalLayoutDirection.current
    val scope = rememberCoroutineScope()
    val scrollBehavior = MiuixScrollBehavior()
    val listState = rememberLazyListState()
    val pullToRefreshState = rememberMiuixPullToRefreshState()
    val refreshTexts = listOf(
        stringResource(R.string.refresh_pulling),
        stringResource(R.string.refresh_release),
        stringResource(R.string.refresh_refresh),
        stringResource(R.string.refresh_complete)
    )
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
    val leadingItemCount = if (showApiConfigCard) 2 else 1
    val trailingItemCount = if (embeddedInApiPanel) 0 else 1
    val enableBlur = LocalEnableBlur.current
    val blurBackdrop = rememberMiuixBlurBackdrop(
        enabled = enableBlur,
        backgroundColor = MiuixTheme.colorScheme.surface
    )
    val blurActive = blurBackdrop != null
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
    val miuixColumns = remember(layoutMode, configuration.screenWidthDp) {
        proxySelectorColumnCount(layoutMode, configuration.screenWidthDp.dp, horizontalPadding = 24.dp)
    }
    val miuixGroupColumns = remember(groupMultiColumn, configuration.screenWidthDp) {
        proxySelectorGroupColumnCount(
            enabled = groupMultiColumn,
            screenWidth = configuration.screenWidthDp.dp,
            horizontalPadding = 24.dp
        )
    }
    LaunchedEffect(filteredGroups, miuixGroupColumns, collapsePreviousGroupOnExpand) {
        val normalizedExpandedGroups = expandedGroups.ensureSingleExpandedProxySelectorGroupPerRow(
            groups = filteredGroups,
            columns = miuixGroupColumns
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
        columns = miuixColumns,
        groupColumns = miuixGroupColumns,
        groupByProvider = groupByProvider,
        collapsedProviderSections = collapsedProviderSectionKeys,
        nodeSortMode = nodeSortMode,
        latencyOverrides = latencyOverrides,
        proxyGroupMap = proxyGroupMap,
        proxyNodeMap = proxyNodeMap,
        listState = listState,
        leadingItemCount = leadingItemCount,
        extraTrailingItemCount = trailingItemCount
    )
    val showLocateButton = locateTarget != null
    val groupJumpTargets = rememberProxySelectorGroupJumpTargets(
        groups = filteredGroups,
        expandedGroups = expandedGroups,
        columns = miuixColumns,
        groupColumns = miuixGroupColumns,
        groupByProvider = groupByProvider,
        collapsedProviderSections = collapsedProviderSectionKeys,
        nodeSortMode = nodeSortMode,
        latencyOverrides = latencyOverrides,
        proxyGroupMap = proxyGroupMap,
        proxyNodeMap = proxyNodeMap,
        includeSearchResultGroups = isSearching,
        leadingItemCount = leadingItemCount,
        extraTrailingItemCount = trailingItemCount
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
            columns = miuixGroupColumns,
            collapsePrevious = collapsePreviousGroupOnExpand
        )
        val targetIndex = findProxyGroupItemIndex(
            groups = filteredGroups,
            expandedGroups = nextExpandedGroups,
            columns = miuixColumns,
            groupColumns = miuixGroupColumns,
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
                    columns = miuixGroupColumns
                ),
                expectedTotalItems = filteredGroups.proxySelectorItemCount(
                    expandedGroups = nextExpandedGroups,
                    columns = miuixColumns,
                    groupColumns = miuixGroupColumns,
                    groupByProvider = groupByProvider,
                    collapsedProviderSections = collapsedProviderSectionKeys,
                    nodeSortMode = nodeSortMode,
                    latencyOverrides = latencyOverrides,
                    proxyGroupMap = proxyGroupMap,
                    proxyNodeMap = proxyNodeMap,
                    leadingItemCount = leadingItemCount,
                    extraTrailingItemCount = trailingItemCount
                )
            )
        }
    }
    fun jumpToGroup(groupName: String) {
        val nextExpandedGroups = expandedGroups.openProxySelectorGroup(
            groupName = groupName,
            groups = filteredGroups,
            columns = miuixGroupColumns,
            collapsePrevious = collapsePreviousGroupOnExpand
        )
        val targetIndex = findProxyGroupItemIndex(
            groups = filteredGroups,
            expandedGroups = nextExpandedGroups,
            columns = miuixColumns,
            groupColumns = miuixGroupColumns,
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
                    columns = miuixGroupColumns
                ),
                expectedTotalItems = filteredGroups.proxySelectorItemCount(
                    expandedGroups = nextExpandedGroups,
                    columns = miuixColumns,
                    groupColumns = miuixGroupColumns,
                    groupByProvider = groupByProvider,
                    collapsedProviderSections = collapsedProviderSectionKeys,
                    nodeSortMode = nodeSortMode,
                    latencyOverrides = latencyOverrides,
                    proxyGroupMap = proxyGroupMap,
                    proxyNodeMap = proxyNodeMap,
                    leadingItemCount = leadingItemCount,
                    extraTrailingItemCount = trailingItemCount
                )
            )
        }
    }

    val navigationContent: @Composable () -> Unit = navigation@{
        MiuixIconButton(onClick = { isSearching = !isSearching }) {
            MiuixIcon(
                imageVector = MiuixIcons.Search,
                contentDescription = stringResource(R.string.module_files_search),
                tint = if (isSearching) {
                    MiuixTheme.colorScheme.primary
                } else {
                    MiuixTheme.colorScheme.onSurface
                }
            )
        }
        if (panelActionsMode == ProxySelectorPanelActionsMode.SearchOnly) return@navigation
        ProxySelectorMiuixOptionsMenu(
            groupMultiColumn = groupMultiColumn,
            showHiddenGroups = showHiddenGroups,
            displayGlobalByMode = displayGlobalByMode,
            disconnectOnSelect = disconnectOnSelect,
            collapsePreviousGroupOnExpand = collapsePreviousGroupOnExpand,
            alignment = PopupPositionProvider.Align.TopStart,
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
    }

    val actionsContent: @Composable RowScope.() -> Unit = actions@{
        if (panelActionsMode == ProxySelectorPanelActionsMode.SearchOnly) return@actions
        ProxySelectorMiuixNodeSortMenu(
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
            InputField(
                query = searchQuery,
                onQueryChange = { searchQuery = it },
                onSearch = {},
                expanded = isSearching,
                onExpandedChange = { expanded ->
                    if (!expanded) {
                        isSearching = false
                        searchQuery = ""
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(
                        WindowInsets.systemBars.add(WindowInsets.displayCutout)
                            .only(WindowInsetsSides.Horizontal)
                    )
                    .padding(start = 12.dp, end = 12.dp, bottom = 8.dp),
                label = stringResource(R.string.proxy_selector_search_hint)
            )
        }
        if (!embeddedInApiPanel) {
            ApiLinkedPagesMiuixTabs(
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
                    .windowInsetsPadding(
                        WindowInsets.systemBars.add(WindowInsets.displayCutout)
                            .only(WindowInsetsSides.Horizontal)
                    )
                    .padding(bottom = 8.dp)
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
            if (!embeddedInApiPanel) {
                Box(
                    modifier = Modifier.miuixTopBarProgressiveBlur(
                        backdrop = blurBackdrop
                    )
                ) {
                    Column {
                        MiuixTopAppBar(
                            color = if (blurActive) Color.Transparent else MiuixTheme.colorScheme.surface,
                            title = stringResource(R.string.proxy_selector_title),
                            navigationIcon = {
                                when {
                                    showBackButton -> {
                                        MiuixIconButton(onClick = onBack) {
                                            MiuixIcon(
                                                imageVector = MiuixIcons.Back,
                                                contentDescription = stringResource(R.string.back),
                                                tint = MiuixTheme.colorScheme.onSurface
                                            )
                                        }
                                    }

                                    else -> {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            navigationContent()
                                        }
                                    }
                                }
                            },
                            actions = actionsContent,
                            scrollBehavior = scrollBehavior
                        )
                        topExtraContent()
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
        ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .miuixBlurSource(blurBackdrop)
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
            PullToRefresh(
                modifier = Modifier.fillMaxSize(),
                isRefreshing = pullRefresh.isRefreshing,
                onRefresh = { pullRefresh.refresh() },
                pullToRefreshState = pullToRefreshState,
                refreshTexts = refreshTexts,
                contentPadding = PaddingValues(
                    top = innerPadding.calculateTopPadding() +
                        if (embeddedInApiPanel) embeddedRefreshTopPadding else 0.dp
                )
            ) {
            LazyColumn(
                state = listState,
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
                    .padding(
                        horizontal = if (embeddedInApiPanel) {
                            embeddedHorizontalPadding
                        } else {
                            12.dp
                        }
                    ),
                contentPadding = PaddingValues(
                    start = innerPadding.calculateStartPadding(layoutDirection),
                    top = innerPadding.calculateTopPadding() + embeddedTopPadding,
                    end = innerPadding.calculateEndPadding(layoutDirection),
                    bottom = innerPadding.calculateBottomPadding() + bottomPadding
                ),
                verticalArrangement = Arrangement.spacedBy(0.dp),
                overscrollEffect = null
            ) {
                if (showApiConfigCard) {
                    item {
                        Box(
                            modifier = Modifier.padding(top = 12.dp),
                        ) {
                            ProxySelectorMiuixStatusCard(
                                status = state.status,
                                error = state.error,
                                loading = state.loading,
                                trafficMode = state.trafficMode,
                                trafficModeBusy = state.trafficModeBusy,
                                onTrafficModeChange = ::setTrafficMode
                            )
                        }
                    }
                    item { Spacer(modifier = Modifier.height(12.dp)) }
                } else {
                    item { Box(modifier = Modifier.padding(top = 12.dp)) }
                }

                if (!state.loading) {
                    if (filteredGroups.isEmpty()) {
                        item {
                            if (state.apiUnavailable()) {
                                ProxySelectorMiuixUnavailableCard()
                            } else {
                                ProxySelectorMiuixEmptyCard(
                                    text = stringResource(R.string.proxy_selector_empty_groups)
                                )
                            }
                        }
                    }
                    filteredGroups.chunked(miuixGroupColumns).forEachIndexed { rowIndex, groupRow ->
                        item(key = proxySelectorGroupRowItemKey(groupRow)) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .animateItem(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                groupRow.forEach { group ->
                                    val expanded = expandedGroups.contains(group.name)
                                    val displayGroup = group.copy(
                                        icon = policyIconOverrides[group.name]?.uri ?: group.icon
                                    )
                                    ProxySelectorMiuixGroupCard(
                                        group = displayGroup,
                                        metrics = group.proxySelectorMetrics(
                                            proxyGroupMap = proxyGroupMap,
                                            proxyNodeMap = proxyNodeMap,
                                            latencyOverrides = latencyOverrides,
                                            testUrl = null,
                                            preferGroupTestUrlForNestedGroups = false
                                        ),
                                        compact = miuixGroupColumns > 1,
                                        busy = busyKeys.contains("group_delay:${group.name}"),
                                        expanded = expanded,
                                        scrollOverflowingNodeNames = scrollOverflowingNodeNames,
                                        onToggleExpanded = {
                                            expandedGroups = expandedGroups.toggleProxySelectorGroup(
                                                groupName = group.name,
                                                groups = filteredGroups,
                                                columns = miuixGroupColumns,
                                                collapsePrevious = collapsePreviousGroupOnExpand
                                            )
                                        },
                                        onTestGroup = { testGroup(group.name) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                repeat(miuixGroupColumns - groupRow.size) {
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
                                columns = miuixColumns,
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
                                    ProxySelectorMiuixProviderHeader(
                                        providerName = providerName,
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
                                    MiuixNodeRow(
                                        nodes = nodeItem.nodes,
                                        columns = miuixColumns,
                                        rowIndex = nodeItem.rowIndex,
                                        rowCount = nodeItem.rowCount,
                                        selectedName = expandedGroup.now,
                                        selectable = expandedGroup.selectable,
                                        scrollOverflowingNodeNames = scrollOverflowingNodeNames,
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
                if (!embeddedInApiPanel) {
                    item { Spacer(modifier = Modifier.height(4.dp)) }
                }
            }
            }
            AnimatedVisibility(
                visible = showGroupJumpButton || showLocateButton,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .windowInsetsPadding(WindowInsets.systemBars.only(WindowInsetsSides.Bottom))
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
                        ProxySelectorMiuixLocateButton(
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
                        ProxySelectorMiuixGroupJumpButton(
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

@Composable
private fun ProxySelectorMiuixLeadingActions(
    isSearching: Boolean,
    onSearchToggle: () -> Unit,
    groupMultiColumn: Boolean,
    showHiddenGroups: Boolean,
    displayGlobalByMode: Boolean,
    disconnectOnSelect: Boolean,
    collapsePreviousGroupOnExpand: Boolean,
    onGroupMultiColumnChange: (Boolean) -> Unit,
    onShowHiddenGroupsChange: (Boolean) -> Unit,
    onDisplayGlobalByModeChange: (Boolean) -> Unit,
    onDisconnectOnSelectChange: (Boolean) -> Unit,
    onCollapsePreviousGroupOnExpandChange: (Boolean) -> Unit,
    onOpenCustomPolicyIcons: () -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    Row(verticalAlignment = Alignment.CenterVertically) {
        MiuixIconButton(onClick = onSearchToggle) {
            MiuixIcon(
                imageVector = MiuixIcons.Search,
                contentDescription = stringResource(R.string.module_files_search),
                tint = if (isSearching) {
                    MiuixTheme.colorScheme.primary
                } else {
                    MiuixTheme.colorScheme.onSurface
                }
            )
        }
        Box {
            WindowListPopup(
                show = expanded,
                popupPositionProvider = BoxListPopupDefaults.StartMenuPositionProvider,
                alignment = PopupPositionProvider.Align.TopStart,
                onDismissRequest = { expanded = false }
            ) {
                ProxySelectorMiuixOptionsMenuContent(
                    groupMultiColumn = groupMultiColumn,
                    showHiddenGroups = showHiddenGroups,
                    displayGlobalByMode = displayGlobalByMode,
                    disconnectOnSelect = disconnectOnSelect,
                    collapsePreviousGroupOnExpand = collapsePreviousGroupOnExpand,
                    onGroupMultiColumnChange = onGroupMultiColumnChange,
                    onShowHiddenGroupsChange = onShowHiddenGroupsChange,
                    onDisplayGlobalByModeChange = onDisplayGlobalByModeChange,
                    onDisconnectOnSelectChange = onDisconnectOnSelectChange,
                    onCollapsePreviousGroupOnExpandChange = onCollapsePreviousGroupOnExpandChange,
                    onOpenCustomPolicyIcon = {
                        expanded = false
                        onOpenCustomPolicyIcons()
                    }
                )
            }
            ProxySelectorMiuixOptionsButton(
                expanded = expanded,
                onClick = { expanded = true }
            )
        }
    }
}

@Composable
private fun ProxySelectorMiuixOptionsMenu(
    groupMultiColumn: Boolean,
    showHiddenGroups: Boolean,
    displayGlobalByMode: Boolean,
    disconnectOnSelect: Boolean,
    collapsePreviousGroupOnExpand: Boolean,
    alignment: PopupPositionProvider.Align = PopupPositionProvider.Align.TopEnd,
    onGroupMultiColumnChange: (Boolean) -> Unit,
    onShowHiddenGroupsChange: (Boolean) -> Unit,
    onDisplayGlobalByModeChange: (Boolean) -> Unit,
    onDisconnectOnSelectChange: (Boolean) -> Unit,
    onCollapsePreviousGroupOnExpandChange: (Boolean) -> Unit,
    onOpenCustomPolicyIcons: () -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        val isStartAligned = alignment == PopupPositionProvider.Align.TopStart ||
            alignment == PopupPositionProvider.Align.BottomStart ||
            alignment == PopupPositionProvider.Align.Start
        WindowListPopup(
            show = expanded,
            popupPositionProvider = if (isStartAligned) {
                BoxListPopupDefaults.StartMenuPositionProvider
            } else {
                BoxListPopupDefaults.MenuPositionProvider
            },
            alignment = alignment,
            onDismissRequest = { expanded = false }
        ) {
            ProxySelectorMiuixOptionsMenuContent(
                groupMultiColumn = groupMultiColumn,
                showHiddenGroups = showHiddenGroups,
                displayGlobalByMode = displayGlobalByMode,
                disconnectOnSelect = disconnectOnSelect,
                collapsePreviousGroupOnExpand = collapsePreviousGroupOnExpand,
                onGroupMultiColumnChange = onGroupMultiColumnChange,
                onShowHiddenGroupsChange = onShowHiddenGroupsChange,
                onDisplayGlobalByModeChange = onDisplayGlobalByModeChange,
                onDisconnectOnSelectChange = onDisconnectOnSelectChange,
                onCollapsePreviousGroupOnExpandChange = onCollapsePreviousGroupOnExpandChange,
                onOpenCustomPolicyIcon = {
                    expanded = false
                    onOpenCustomPolicyIcons()
                }
            )
        }
        ProxySelectorMiuixOptionsButton(
            expanded = expanded,
            onClick = { expanded = true }
        )
    }
}

@Composable
private fun ProxySelectorMiuixNodeSortMenu(
    layoutMode: ProxySelectorLayoutMode,
    groupByProvider: Boolean,
    detectIpv6OnLatencyTest: Boolean,
    scrollOverflowingNodeNames: Boolean,
    nodeSortMode: ProxySelectorNodeSortMode,
    alignment: PopupPositionProvider.Align = PopupPositionProvider.Align.TopEnd,
    onLayoutModeChange: (ProxySelectorLayoutMode) -> Unit,
    onGroupByProviderChange: (Boolean) -> Unit,
    onDetectIpv6OnLatencyTestChange: (Boolean) -> Unit,
    onScrollOverflowingNodeNamesChange: (Boolean) -> Unit,
    onNodeSortModeChange: (ProxySelectorNodeSortMode) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val sortCriterion = nodeSortMode.proxySelectorSortCriterion()
    val sortDescending = nodeSortMode.proxySelectorSortDescending()
    Box {
        OverlayCascadingListPopup(
            show = expanded,
            entries = listOf(
                DropdownEntry(
                    items = listOf(
                        DropdownItem(
                            text = stringResource(R.string.proxy_selector_multi_column),
                            selected = layoutMode == ProxySelectorLayoutMode.Grid,
                            onClick = {
                                onLayoutModeChange(
                                    if (layoutMode == ProxySelectorLayoutMode.Grid) {
                                        ProxySelectorLayoutMode.List
                                    } else {
                                        ProxySelectorLayoutMode.Grid
                                    }
                                )
                            }
                        ),
                        DropdownItem(
                            text = stringResource(R.string.proxy_selector_group_by_provider),
                            selected = groupByProvider,
                            onClick = { onGroupByProviderChange(!groupByProvider) }
                        ),
                        DropdownItem(
                            text = stringResource(R.string.proxy_selector_detect_ipv6_on_latency_test),
                            selected = detectIpv6OnLatencyTest,
                            onClick = { onDetectIpv6OnLatencyTestChange(!detectIpv6OnLatencyTest) }
                        ),
                        DropdownItem(
                            text = stringResource(R.string.proxy_selector_scroll_overflowing_node_names),
                            selected = scrollOverflowingNodeNames,
                            onClick = {
                                onScrollOverflowingNodeNamesChange(!scrollOverflowingNodeNames)
                            }
                        )
                    )
                ),
                DropdownEntry(
                    items = listOf(
                        DropdownItem(
                            text = stringResource(R.string.proxy_selector_node_sort_mode_title),
                            children = ProxySelectorNodeSortCriterion.entries.map { criterion ->
                                DropdownItem(
                                    text = stringResource(criterion.proxySelectorLabelRes()),
                                    selected = sortCriterion == criterion,
                                    onClick = {
                                        onNodeSortModeChange(
                                            proxySelectorNodeSortMode(
                                                criterion = criterion,
                                                descending = sortDescending &&
                                                    criterion != ProxySelectorNodeSortCriterion.Config
                                            )
                                        )
                                    }
                                )
                            }
                        ),
                        DropdownItem(
                            text = stringResource(R.string.proxy_selector_node_sort_descending),
                            enabled = sortCriterion != ProxySelectorNodeSortCriterion.Config,
                            selected = sortDescending,
                            onClick = {
                                onNodeSortModeChange(
                                    proxySelectorNodeSortMode(
                                        criterion = sortCriterion,
                                        descending = !sortDescending
                                    )
                                )
                            }
                        )
                    )
                )
            ),
            popupPositionProvider = BoxListPopupDefaults.MenuPositionProvider,
            alignment = alignment,
            onDismissRequest = { expanded = false }
        )
        MiuixIconButton(
            onClick = { expanded = true },
            holdDownState = expanded
        ) {
            MiuixIcon(
                imageVector = MiuixIcons.Sort,
                contentDescription = stringResource(R.string.proxy_selector_node_sort_title),
                tint = MiuixTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun ProxySelectorMiuixOptionsMenuContent(
    groupMultiColumn: Boolean,
    showHiddenGroups: Boolean,
    displayGlobalByMode: Boolean,
    disconnectOnSelect: Boolean,
    collapsePreviousGroupOnExpand: Boolean,
    onGroupMultiColumnChange: (Boolean) -> Unit,
    onShowHiddenGroupsChange: (Boolean) -> Unit,
    onDisplayGlobalByModeChange: (Boolean) -> Unit,
    onDisconnectOnSelectChange: (Boolean) -> Unit,
    onCollapsePreviousGroupOnExpandChange: (Boolean) -> Unit,
    onOpenCustomPolicyIcon: () -> Unit
) {
    ListPopupColumn {
        DropdownImpl(
            text = stringResource(R.string.proxy_selector_group_multi_column),
            optionSize = 3,
            isSelected = groupMultiColumn,
            index = 0,
            onSelectedIndexChange = { onGroupMultiColumnChange(!groupMultiColumn) }
        )
        DropdownImpl(
            text = stringResource(R.string.proxy_selector_collapse_previous_group_on_expand),
            optionSize = 3,
            isSelected = collapsePreviousGroupOnExpand,
            index = 1,
            onSelectedIndexChange = { onCollapsePreviousGroupOnExpandChange(!collapsePreviousGroupOnExpand) }
        )
        DropdownImpl(
            text = stringResource(R.string.proxy_selector_show_hidden_groups),
            optionSize = 3,
            isSelected = showHiddenGroups,
            index = 2,
            onSelectedIndexChange = { onShowHiddenGroupsChange(!showHiddenGroups) }
        )
        MiuixHorizontalDivider()
        DropdownImpl(
            text = stringResource(R.string.proxy_selector_display_global_by_mode),
            optionSize = 2,
            isSelected = displayGlobalByMode,
            index = 0,
            onSelectedIndexChange = { onDisplayGlobalByModeChange(!displayGlobalByMode) }
        )
        DropdownImpl(
            text = stringResource(R.string.proxy_selector_disconnect_on_select),
            optionSize = 2,
            isSelected = disconnectOnSelect,
            index = 1,
            onSelectedIndexChange = { onDisconnectOnSelectChange(!disconnectOnSelect) }
        )
        MiuixHorizontalDivider()
        DropdownImpl(
            text = stringResource(R.string.proxy_selector_custom_policy_icons),
            optionSize = 1,
            isSelected = false,
            index = 0,
            onSelectedIndexChange = { onOpenCustomPolicyIcon() }
        )
    }
}

@Composable
private fun ProxySelectorMiuixOptionsButton(
    expanded: Boolean,
    onClick: () -> Unit
) {
    MiuixIconButton(
        onClick = onClick,
        holdDownState = expanded
    ) {
        MiuixIcon(
            imageVector = MiuixIcons.MiuixFilter,
            contentDescription = stringResource(R.string.proxy_selector_sort_filter_title),
            tint = MiuixTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun ProxySelectorMiuixStatusCard(
    status: ClashApiClient.ApiStatus,
    error: String?,
    loading: Boolean,
    trafficMode: ProxySelectorRepository.TrafficMode?,
    trafficModeBusy: Boolean,
    onTrafficModeChange: (ProxySelectorRepository.TrafficMode) -> Unit
) {
    val colors = if (LocalMiuixPopupContent.current) {
        MiuixPopupDefaults.cardColors()
    } else {
        MiuixCardDefaults.defaultColors(
            color = MiuixTheme.colorScheme.surfaceContainer,
            contentColor = MiuixTheme.colorScheme.onSurface
        )
    }
    MiuixCard(
        modifier = Modifier.fillMaxWidth(),
        colors = colors
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, top = 14.dp, end = 10.dp, bottom = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                MiuixText(
                    text = stringResource(R.string.home_api_config_title),
                    fontWeight = FontWeight.SemiBold,
                    color = MiuixTheme.colorScheme.onSurface,
                    fontSize = 15.sp
                )
                ProxySelectorMiuixInfoRow(
                    label = stringResource(R.string.home_api_config_endpoint),
                    value = when {
                        loading || status.loading -> stringResource(R.string.home_ip_loading)
                        status.available -> status.endpoint
                        else -> proxySelectorErrorLabel(error ?: status.error.orEmpty())
                    },
                    valueColor = if (!loading && !status.loading && !status.available) {
                        MiuixTheme.colorScheme.error
                    } else {
                        MiuixTheme.colorScheme.onSurface
                    },
                    obscurable = status.available && status.endpoint.isNotBlank(),
                    revealKey = ApiConfigRevealKeys.Endpoint
                )
                ProxySelectorMiuixInfoRow(
                    label = stringResource(R.string.home_api_config_secret),
                    value = when {
                        loading || status.loading -> stringResource(R.string.home_ip_loading)
                        status.available -> status.secret?.takeIf { it.isNotBlank() }
                            ?: stringResource(R.string.home_api_config_secret_missing)
                        else -> stringResource(R.string.home_api_config_unavailable)
                    },
                    valueColor = if (!loading && !status.loading && !status.available) {
                        MiuixTheme.colorScheme.onSurfaceVariantSummary
                    } else {
                        MiuixTheme.colorScheme.onSurface
                    },
                    obscurable = status.available && !status.secret.isNullOrBlank(),
                    revealKey = ApiConfigRevealKeys.Secret
                )
            }
            ProxySelectorMiuixTrafficModeMenu(
                selectedMode = trafficMode,
                busy = trafficModeBusy,
                enabled = status.available && !loading && !status.loading,
                onModeChange = onTrafficModeChange
            )
        }
    }
}

@Composable
private fun ProxySelectorMiuixTrafficModeMenu(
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
                        InfiniteProgressIndicator(
                            color = MiuixTheme.colorScheme.primary,
                            size = 14.dp,
                            strokeWidth = 1.8.dp,
                            orbitingDotSize = 1.8.dp
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                    }
                    MiuixText(
                        text = selectedMode?.label() ?: stringResource(R.string.proxy_selector_mode_unknown),
                        color = if (enabled) {
                            MiuixTheme.colorScheme.primary
                        } else {
                            MiuixTheme.colorScheme.onSurfaceVariantSummary
                        },
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 15.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            ProxySelectorMiuixExpandButton(
                expanded = expanded,
                onClick = openMenu
            )
        }
        WindowListPopup(
            show = expanded,
            popupPositionProvider = BoxListPopupDefaults.MenuPositionProvider,
            alignment = PopupPositionProvider.Align.TopEnd,
            onDismissRequest = { expanded = false }
        ) {
            ListPopupColumn {
                ProxySelectorRepository.TrafficMode.entries.forEachIndexed { index, mode ->
                    DropdownImpl(
                        text = mode.label(),
                        optionSize = ProxySelectorRepository.TrafficMode.entries.size,
                        isSelected = selectedMode == mode,
                        index = index,
                        onSelectedIndexChange = {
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
private fun ProxySelectorMiuixInfoRow(
    label: String,
    value: String,
    valueColor: Color = MiuixTheme.colorScheme.onSurface,
    obscurable: Boolean = false,
    revealKey: String? = null
) {
    ApiConfigMiuixValueRow(
        label = label,
        value = value,
        obscurable = obscurable,
        revealKey = revealKey,
        modifier = Modifier.fillMaxWidth(),
        valueColor = valueColor,
        labelWidth = 48.dp
    )
}

@Composable
private fun ProxySelectorMiuixGroupCard(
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
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(ProxySelectorMiuixCardCornerRadius))
            .miuixCardBackground(
                color = miuixGroupContainerColor(),
                cornerRadius = ProxySelectorMiuixCardCornerRadius
            )
            .miuixCardClick(
                showIndication = true,
                onClick = onToggleExpanded
            )
    ) {
        if (compact) {
            ProxySelectorMiuixCompactGroupHeader(
                group = group,
                metrics = metrics,
                busy = busy,
                expanded = expanded,
                label = group.miuixStatusLabel(),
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
            ProxySelectorMiuixHeader(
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
                label = group.miuixStatusLabel(),
                hidden = group.hidden,
                trailingAction = {
                    MiuixLatencyBadge(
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
private fun ProxySelectorMiuixCompactGroupHeader(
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
                    MiuixText(
                        text = group.name,
                        modifier = Modifier.weight(1f),
                        fontWeight = FontWeight.SemiBold,
                        color = MiuixTheme.colorScheme.onSurface,
                        fontSize = 15.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!label.isNullOrBlank()) {
                        MiuixText(
                            text = label,
                            color = MiuixTheme.colorScheme.primary,
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (group.hidden) {
                        MiuixText(
                            text = stringResource(R.string.proxy_selector_hidden),
                            color = MiuixTheme.colorScheme.primary,
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    MiuixText(
                        text = group.type,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        fontSize = 13.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    MiuixText(
                        text = stringResource(
                            R.string.proxy_selector_measured_count,
                            metrics.measuredCount,
                            metrics.totalCount
                        ),
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        fontSize = 12.sp,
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
                    ProxySelectorMiuixIconBadge(
                        icon = group.icon,
                        size = ProxySelectorTrailingButtonSize
                    )
                } else {
                    ProxySelectorMiuixExpandButton(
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
            MiuixText(
                text = metrics.selectedName ?: "--",
                modifier = Modifier
                    .weight(1f)
                    .then(
                        if (scrollOverflowingNodeNames) Modifier.basicMarquee() else Modifier
                    ),
                color = MiuixTheme.colorScheme.onSurface,
                fontSize = 13.sp,
                maxLines = 1,
                overflow = TextOverflow.Clip,
                softWrap = false
            )
            MiuixLatencyBadge(
                latencyMs = metrics.selectedLatencyMs,
                busy = busy,
                enabled = group.proxies.isNotEmpty() && !busy,
                onClick = onTestGroup
            )
        }
    }
}

@Composable
private fun ProxySelectorRepository.ProxyGroup.miuixStatusLabel(): String? {
    val labels = buildList {
        if (!selectable && !automatic) add(stringResource(R.string.proxy_selector_read_only))
    }
    return labels.joinToString(ProxySelectorTextSeparator).takeIf { it.isNotBlank() }
}

@Composable
private fun ProxySelectorMiuixHeader(
    icon: String?,
    title: String,
    summary: String,
    expanded: Boolean,
    label: String?,
    hidden: Boolean,
    trailingAction: (@Composable () -> Unit)? = null,
    onToggleExpanded: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, top = 12.dp, end = 10.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (icon.hasProxyIcon()) {
            ProxySelectorMiuixIconBadge(icon = icon)
        }
        Column(modifier = Modifier.weight(1f)) {
            MiuixText(
                text = title,
                fontWeight = FontWeight.SemiBold,
                color = MiuixTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            MiuixText(
                text = summary,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                fontSize = 13.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (!label.isNullOrBlank()) {
            MiuixText(
                text = label,
                color = MiuixTheme.colorScheme.primary,
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (hidden) {
            MiuixText(
                text = stringResource(R.string.proxy_selector_hidden),
                color = MiuixTheme.colorScheme.primary,
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        trailingAction?.invoke()
        ProxySelectorMiuixExpandButton(
            expanded = expanded,
            onClick = onToggleExpanded
        )
    }
}

@Composable
private fun ProxySelectorMiuixGroupSummary(
    type: String,
    selectedName: String?,
    countText: String,
    scrollOverflowingNodeNames: Boolean = false
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        MiuixText(
            text = type,
            modifier = Modifier.weight(0.32f, fill = false),
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            fontSize = 13.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        MiuixText(
            text = ProxySelectorTextSeparator,
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            fontSize = 13.sp,
            maxLines = 1
        )
        if (!selectedName.isNullOrBlank()) {
            MiuixText(
                text = selectedName,
                modifier = Modifier
                    .weight(1f)
                    .then(
                        if (scrollOverflowingNodeNames) Modifier.basicMarquee() else Modifier
                    ),
                color = MiuixTheme.colorScheme.onSurface,
                fontSize = 13.sp,
                maxLines = 1,
                overflow = TextOverflow.Clip,
                softWrap = false
            )
            MiuixText(
                text = ProxySelectorTextSeparator,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                fontSize = 13.sp,
                maxLines = 1
            )
        }
        MiuixText(
            text = countText,
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            fontSize = 13.sp,
            maxLines = 1
        )
    }
}

@Composable
private fun ProxySelectorMiuixIconBadge(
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
private fun ProxySelectorMiuixGroupJumpButton(
    label: String,
    targets: List<ProxySelectorGroupJumpTarget>,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    onJumpToGroup: (ProxySelectorGroupJumpTarget) -> Unit
) {
    Box {
        MiuixFloatingActionButton(
            onClick = { onExpandedChange(true) },
            shape = CircleShape,
            containerColor = MiuixTheme.colorScheme.primary,
            minWidth = 56.dp,
            minHeight = 56.dp
        ) {
            Row(
                modifier = Modifier
                    .widthIn(max = 184.dp)
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MiuixIcon(
                    imageVector = Icons.Rounded.ExpandMore,
                    contentDescription = stringResource(R.string.proxy_selector_group_jump),
                    modifier = Modifier.size(20.dp),
                    tint = MiuixTheme.colorScheme.onPrimary
                )
                MiuixText(
                    text = label,
                    color = MiuixTheme.colorScheme.onPrimary,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        WindowListPopup(
            show = expanded,
            popupPositionProvider = BoxListPopupDefaults.MenuPositionProvider,
            alignment = PopupPositionProvider.Align.TopEnd,
            onDismissRequest = { onExpandedChange(false) }
        ) {
            ListPopupColumn {
                targets.forEach { target ->
                    ProxySelectorMiuixGroupJumpItem(
                        target = target,
                        onClick = { onJumpToGroup(target) }
                    )
                }
            }
        }
    }
}

@Composable
private fun ProxySelectorMiuixGroupJumpItem(
    target: ProxySelectorGroupJumpTarget,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(modifier = Modifier.widthIn(min = 172.dp, max = 240.dp)) {
            MiuixText(
                text = target.title,
                color = MiuixTheme.colorScheme.onSurface,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            MiuixText(
                text = target.summary,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ProxySelectorMiuixLocateButton(
    onClick: () -> Unit
) {
    MiuixFloatingActionButton(
        onClick = onClick,
        shape = CircleShape,
        containerColor = MiuixTheme.colorScheme.primary,
        minWidth = 56.dp,
        minHeight = 56.dp
    ) {
        MiuixIcon(
            imageVector = Icons.Rounded.MyLocation,
            contentDescription = stringResource(R.string.proxy_selector_locate_selected),
            modifier = Modifier.size(24.dp),
            tint = MiuixTheme.colorScheme.onPrimary
        )
    }
}

@Composable
private fun ProxySelectorMiuixExpandButton(
    expanded: Boolean,
    onClick: () -> Unit
) {
    val rotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        label = "proxy-selector-miuix-expand-rotation"
    )
    Box(
        modifier = Modifier
            .size(ProxySelectorTrailingButtonSize)
            .clip(CircleShape)
            .background(MiuixTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.82f))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        MiuixIcon(
            imageVector = Icons.Rounded.ExpandMore,
            contentDescription = null,
            modifier = Modifier
                .size(20.dp)
                .rotate(rotation),
            tint = MiuixTheme.colorScheme.onSurfaceVariantSummary
        )
    }
}

@Composable
internal fun MiuixLatencyBadge(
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
    val color = miuixLatencyColor(latencyMs)
    val containerColor = miuixLatencyBadgeContainerColor(latencyMs, color, selected)
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(containerColor)
            .then(
                if (onClick != null) {
                    Modifier.clickable(enabled = enabled, onClick = onClick)
                } else {
                    Modifier
                }
            )
            .padding(horizontal = 8.dp, vertical = 3.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            if (busy) {
                InfiniteProgressIndicator(
                    color = color,
                    size = 11.dp,
                    strokeWidth = 1.4.dp,
                    orbitingDotSize = 1.4.dp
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
                label = "proxy_selector_miuix_latency_value"
            ) { valueText ->
                MiuixText(
                    text = valueText,
                    color = color,
                    fontSize = 12.sp,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
internal fun MiuixIpv6Badge(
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
        true -> MiuixTheme.colorScheme.primary
        false -> MiuixTheme.colorScheme.error
        null -> MiuixTheme.colorScheme.onSurfaceVariantSummary
    }
    val containerColor = when (ipv6Available) {
        null -> miuixNodeLatencyBadgeContainerColor()
        else -> color.copy(alpha = 0.20f)
    }
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(containerColor)
            .then(
                if (onClick != null) {
                    Modifier.clickable(enabled = enabled, onClick = onClick)
                } else {
                    Modifier
                }
            )
            .padding(horizontal = 8.dp, vertical = 3.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            if (busy) {
                InfiniteProgressIndicator(
                    color = color,
                    size = 11.dp,
                    strokeWidth = 1.4.dp,
                    orbitingDotSize = 1.4.dp
                )
            }
            MiuixText(
                text = statusText,
                color = color,
                fontSize = 12.sp,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun miuixLatencyColor(latencyMs: Int?): Color {
    return when {
        latencyMs == null -> MiuixTheme.colorScheme.onSurfaceVariantSummary
        latencyMs <= 0 -> miuixProxyLatencyErrorColor()
        latencyMs < 300 -> MiuixTheme.colorScheme.primary
        latencyMs < 800 -> miuixProxyLatencyWarnColor()
        else -> miuixProxyLatencyErrorColor()
    }
}

@Composable
private fun miuixLatencyBadgeContainerColor(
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
private fun miuixProxyLatencyWarnColor(): Color {
    return if (MiuixTheme.colorScheme.surface.luminance() < 0.5f) {
        Color(0xFFF2C365)
    } else {
        Color(0xFFB7791F)
    }
}

@Composable
private fun miuixProxyLatencyErrorColor(): Color {
    return if (MiuixTheme.colorScheme.surface.luminance() < 0.5f) {
        Color(0xFFFF8A80)
    } else {
        MiuixTheme.colorScheme.error
    }
}

@Composable
private fun ProxySelectorMiuixProviderHeader(
    providerName: String,
    collapsed: Boolean,
    detachedTop: Boolean = false,
    detachedBottom: Boolean = false,
    onToggleCollapsed: () -> Unit,
    modifier: Modifier = Modifier
) {
    val rotation by animateFloatAsState(
        targetValue = if (collapsed) 0f else 180f,
        label = "proxy-selector-miuix-provider-expand-rotation"
    )
    val shape = RoundedCornerShape(
        topStart = if (detachedTop) ProxySelectorMiuixCardCornerRadius else 0.dp,
        topEnd = if (detachedTop) ProxySelectorMiuixCardCornerRadius else 0.dp,
        bottomEnd = if (detachedBottom) ProxySelectorMiuixCardCornerRadius else 0.dp,
        bottomStart = if (detachedBottom) ProxySelectorMiuixCardCornerRadius else 0.dp
    )
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .miuixCardBackground(
                color = miuixGroupContainerColor(),
                topStart = if (detachedTop) ProxySelectorMiuixCardCornerRadius else 0.dp,
                topEnd = if (detachedTop) ProxySelectorMiuixCardCornerRadius else 0.dp,
                bottomEnd = if (detachedBottom) ProxySelectorMiuixCardCornerRadius else 0.dp,
                bottomStart = if (detachedBottom) ProxySelectorMiuixCardCornerRadius else 0.dp
            )
            .miuixCardClick(
                showIndication = true,
                onClick = onToggleCollapsed
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, top = 8.dp, end = 12.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            MiuixText(
                text = providerName,
                color = MiuixTheme.colorScheme.primary,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            MiuixIcon(
                imageVector = Icons.Rounded.ExpandMore,
                contentDescription = null,
                modifier = Modifier
                    .size(20.dp)
                    .rotate(rotation),
                tint = MiuixTheme.colorScheme.primary
            )
        }
    }
}

@Composable
private fun MiuixNodeRow(
    nodes: List<ProxySelectorRepository.ProxyNode>,
    columns: Int,
    rowIndex: Int,
    rowCount: Int,
    selectedName: String?,
    selectable: Boolean,
    scrollOverflowingNodeNames: Boolean,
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
    Box(
        modifier = modifier
            .fillMaxWidth()
            .miuixCardBackground(
                color = miuixGroupContainerColor(),
                topStart = if (detachedTop) ProxySelectorMiuixCardCornerRadius else 0.dp,
                topEnd = if (detachedTop) ProxySelectorMiuixCardCornerRadius else 0.dp,
                bottomEnd = if (lastRow) ProxySelectorMiuixCardCornerRadius else 0.dp,
                bottomStart = if (lastRow) ProxySelectorMiuixCardCornerRadius else 0.dp
            )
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
                    MiuixNodeTile(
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
private fun miuixGroupContainerColor(): Color {
    if (LocalMiuixPopupContent.current) {
        return MiuixTheme.colorScheme.secondaryContainer
    }
    return MiuixTheme.colorScheme.surfaceContainer
}

@Composable
internal fun MiuixNodeTile(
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
    val contentColor = miuixNodeTileContentColor(selected)
    val supportColor = miuixNodeTileSupportColor(selected)
    Box(
        modifier = modifier
            .height(82.dp)
    ) {
        MiuixCard(
            modifier = Modifier
                .fillMaxSize(),
            cornerRadius = ProxySelectorMiuixNodeTileCornerRadius,
            colors = MiuixCardDefaults.defaultColors(
                color = miuixNodeTileContainerColor(selected),
                contentColor = contentColor
            ),
            insideMargin = PaddingValues(0.dp),
            pressFeedbackType = PressFeedbackType.Sink,
            showIndication = true,
            onClick = {
                if (selectable && !selected) {
                    onSelectNode()
                }
            },
            onLongPress = {
                if (nestedGroup != null) {
                    onOpenGroup()
                } else {
                    onTestNode()
                }
            }
        ) {
            Box(
                modifier = Modifier.fillMaxSize()
            ) {
                if (selected) {
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .squircleBorder(
                                width = 1.dp,
                                color = MiuixTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.32f),
                                cornerRadius = ProxySelectorMiuixNodeTileCornerRadius
                            )
                    )
                }
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (node.icon.hasProxyIcon()) {
                            ProxySelectorMiuixIconBadge(
                                icon = node.icon,
                                modifier = Modifier.size(28.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                        }
                        MiuixText(
                            text = node.name,
                            modifier = Modifier
                                .weight(1f)
                                .then(
                                    if (scrollOverflowingNodeNames) Modifier.basicMarquee() else Modifier
                                ),
                            fontWeight = FontWeight.Medium,
                            fontSize = 14.sp,
                            color = contentColor,
                            maxLines = 1,
                            overflow = TextOverflow.Clip,
                            softWrap = false
                        )
                        if (selected) {
                            MiuixIcon(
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
                        MiuixText(
                            text = node.transportText(ipv6Available),
                            color = supportColor,
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            MiuixText(
                                text = node.type,
                                modifier = Modifier.weight(1f),
                                color = supportColor,
                                fontSize = 12.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            MiuixLatencyBadge(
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
}

@Composable
private fun miuixNodeTileContainerColor(selected: Boolean): Color {
    return if (selected) {
        MiuixTheme.colorScheme.tertiaryContainer
    } else {
        miuixNodeTileUnselectedContainerColor()
    }
}

@Composable
private fun miuixNodeTileUnselectedContainerColor(): Color {
    val colors = MiuixTheme.colorScheme
    return when {
        LocalMiuixAccentColorEnabled.current -> colors.surfaceContainerHigh
        LocalIsDarkTheme.current -> colors.surfaceContainerHighest
        else -> colors.secondaryContainerVariant
    }
}

@Composable
private fun miuixNodeLatencyBadgeContainerColor(): Color {
    return MiuixTheme.colorScheme.surfaceContainerHighest
}

@Composable
private fun miuixNodeTileContentColor(selected: Boolean): Color {
    return if (selected) {
        MiuixTheme.colorScheme.onTertiaryContainer
    } else {
        MiuixTheme.colorScheme.onSurface
    }
}

@Composable
private fun miuixNodeTileSupportColor(selected: Boolean): Color {
    return if (selected) {
        MiuixTheme.colorScheme.onTertiaryContainer
    } else {
        MiuixTheme.colorScheme.onSurfaceVariantSummary
    }
}

@Composable
private fun ProxySelectorMiuixLoadingCard() {
    ProxySelectorMiuixEmptyCard(
        text = stringResource(R.string.proxy_backend_loading),
        leading = {
            InfiniteProgressIndicator(
                color = MiuixTheme.colorScheme.primary,
                size = 18.dp,
                strokeWidth = 1.7.dp,
                orbitingDotSize = 1.7.dp
            )
        }
    )
}

@Composable
private fun ProxySelectorMiuixUnavailableCard() {
    ProxySelectorMiuixEmptyCard(
        text = apiPanelUnavailableTitle(),
        subtitle = apiPanelUnavailableHint()
    )
}

@Composable
private fun ProxySelectorMiuixEmptyCard(
    text: String,
    subtitle: String? = null,
    leading: @Composable (() -> Unit)? = null
) {
    MiuixEmptyStateCard(
        title = text,
        subtitle = subtitle,
        colors = if (LocalMiuixPopupContent.current) {
            MiuixPopupDefaults.cardColors()
        } else {
            null
        },
        leadingContent = leading
    )
}
