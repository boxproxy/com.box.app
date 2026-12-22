package com.box.app.ui.screen.home.material
import com.box.app.ui.screen.home.*

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.foundation.text.appendInlineContent
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeFlexibleTopAppBar
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.material3.surfaceColorAtElevation
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.Placeholder
import androidx.compose.ui.text.PlaceholderVerticalAlign
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.box.app.ui.component.material.MaterialExpressiveDropdownMenu as DropdownMenu
import com.box.app.R
import com.box.app.data.ProxySelectorPreferences
import com.box.app.data.backend.HomeNetSpeedRepository
import com.box.app.data.backend.HomeSubscriptionRepository
import com.box.app.data.backend.ProxySelectorRepository
import com.box.app.ui.component.ApiLinkedPage
import com.box.app.ui.component.material.ApiLinkedPagesMaterialTabs
import com.box.app.ui.component.ApiConfigRevealKeys
import com.box.app.ui.component.material.ApiConfigMaterialValueRow
import com.box.app.ui.component.miuix.ApiConfigMiuixValueRow
import com.box.app.ui.component.AppIconImage
import com.box.app.ui.component.ProxyInlineIcon
import com.box.app.ui.component.material.MaterialSegmentedGroup
import com.box.app.ui.component.material.MaterialSegmentedItem
import com.box.app.ui.component.material.MaterialSegmentedSurface
import com.box.app.ui.component.rememberPullRefreshBinding
import com.box.app.ui.component.proxyIconUriOrNull
import com.box.app.ui.component.material.MaterialEmptyStateCard
import com.box.app.ui.component.material.MaterialExpressiveActionDropdownMenuItem
import com.box.app.ui.component.material.MaterialExpressiveCheckedDropdownMenuItem
import com.box.app.ui.component.material.MaterialExpressiveDropdownMenuGroup
import com.box.app.ui.component.material.MaterialExpressiveSelectableDropdownMenuItem
import com.box.app.ui.component.material.MaterialMonetActionIconButton
import com.box.app.ui.component.material.materialMonetActionIconColor
import com.box.app.ui.component.material.materialMonetCardContainerColor
import com.box.app.ui.component.material.materialMonetPageContainerColor
import com.box.app.ui.component.material.materialMonetTopAppBarBlur
import com.box.app.ui.component.material.materialMonetBlurSource
import com.box.app.ui.component.material.materialMonetTopAppBarContainerColor
import com.box.app.ui.modifier.noRippleClickable
import com.box.app.ui.theme.LocalEnableBlur
import com.box.app.ui.util.miuixTopBarProgressiveBlur
import com.box.app.ui.util.miuixBlurSource
import com.box.app.ui.util.rememberMiuixBlurBackdrop
import com.patrykandpatrick.vico.compose.cartesian.CartesianChartHost
import com.patrykandpatrick.vico.compose.cartesian.CartesianDrawingContext
import com.patrykandpatrick.vico.compose.cartesian.data.CartesianChartModelProducer
import com.patrykandpatrick.vico.compose.cartesian.data.CartesianLayerRangeProvider
import com.patrykandpatrick.vico.compose.cartesian.marker.DefaultCartesianMarker
import com.patrykandpatrick.vico.compose.cartesian.marker.LineCartesianLayerMarkerTarget
import com.patrykandpatrick.vico.compose.cartesian.axis.rememberAxisGuidelineComponent
import com.patrykandpatrick.vico.compose.cartesian.layer.LineCartesianLayer
import com.patrykandpatrick.vico.compose.cartesian.layer.rememberLine
import com.patrykandpatrick.vico.compose.cartesian.layer.rememberLineCartesianLayer
import com.patrykandpatrick.vico.compose.cartesian.rememberCartesianChart
import com.patrykandpatrick.vico.compose.cartesian.rememberVicoScrollState
import com.patrykandpatrick.vico.compose.common.Fill
import com.patrykandpatrick.vico.compose.common.Insets
import com.patrykandpatrick.vico.compose.common.LayeredComponent
import com.patrykandpatrick.vico.compose.common.Position
import com.patrykandpatrick.vico.compose.common.ProvideVicoTheme
import com.patrykandpatrick.vico.compose.common.component.Component
import com.patrykandpatrick.vico.compose.common.component.LineComponent
import com.patrykandpatrick.vico.compose.common.component.ShapeComponent
import com.patrykandpatrick.vico.compose.common.component.TextComponent
import com.patrykandpatrick.vico.compose.common.component.rememberShapeComponent
import com.patrykandpatrick.vico.compose.common.component.rememberTextComponent
import com.patrykandpatrick.vico.compose.common.VicoTheme
import kotlin.math.ceil
import kotlin.math.min
import kotlinx.coroutines.launch
import com.box.app.ui.component.miuix.MiuixCard
import top.yukonga.miuix.kmp.basic.InputField
import top.yukonga.miuix.kmp.basic.Icon as MiuixIcon
import top.yukonga.miuix.kmp.basic.IconButton as MiuixIconButton
import top.yukonga.miuix.kmp.basic.InfiniteProgressIndicator
import top.yukonga.miuix.kmp.basic.LinearProgressIndicator as MiuixLinearProgressIndicator
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.ProgressIndicatorDefaults as MiuixProgressIndicatorDefaults
import top.yukonga.miuix.kmp.basic.Scaffold as MiuixScaffold
import top.yukonga.miuix.kmp.basic.Text as MiuixText
import top.yukonga.miuix.kmp.basic.TopAppBar as MiuixTopAppBar
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Link
import top.yukonga.miuix.kmp.icon.extended.Refresh
import top.yukonga.miuix.kmp.icon.extended.Search
import top.yukonga.miuix.kmp.icon.extended.Settings
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.overScrollVertical
import top.yukonga.miuix.kmp.utils.scrollEndHaptic


@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun NetSpeedDetailsMaterialScreen(
    onBack: () -> Unit,
    useSubscriptionClashApi: Boolean,
    onUseSubscriptionClashApiChange: (Boolean) -> Unit,
    showProxySelectorEntry: Boolean,
    showBackButton: Boolean = true,
    embeddedInApiPanel: Boolean = false,
    embeddedContainerColor: Color? = null,
    showApiLinkedTabs: Boolean = true,
    showModeToggle: Boolean = true,
    showApiConfigAction: Boolean = true,
    showConnectionSortAction: Boolean = true,
    onPanelActions: ((@Composable RowScope.() -> Unit) -> Unit)? = null,
    onPanelTopExtra: ((@Composable () -> Unit) -> Unit)? = null,
    embeddedTopPadding: Dp = 0.dp,
    embeddedRefreshTopPadding: Dp = 0.dp,
    embeddedHorizontalPadding: Dp = 16.dp,
    embeddedScrollModifier: Modifier = Modifier,
    bottomPadding: Dp = 0.dp,
    onOpenProxySelector: () -> Unit,
    onOpenSubscription: () -> Unit,
    onOpenRules: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var isSearching by rememberSaveable(useSubscriptionClashApi) { mutableStateOf(false) }
    var searchQuery by rememberSaveable(useSubscriptionClashApi) { mutableStateOf("") }
    val speedState by HomeNetSpeedRepository.state.collectAsState()
    val apiStatus by HomeNetSpeedRepository.apiStatus.collectAsState()
    val trendState = remember(speedState) { buildNetSpeedTrendState(speedState) }
    val searchState = rememberNetSpeedDetailSearchState(searchQuery, apiStatus)
    val scope = rememberCoroutineScope()
    var silentPanelRefreshInFlight by remember { mutableStateOf(false) }
    val refreshing = speedState.refreshing || (
        speedState.loading &&
            speedState.apiConnections.isEmpty() &&
            speedState.uploadHistory.isEmpty() &&
            speedState.downloadHistory.isEmpty()
        )
    var connectionSortMode by rememberSaveable {
        mutableStateOf(loadNetSpeedConnectionSortMode(context))
    }
    var reverseConnectionSort by rememberSaveable {
        mutableStateOf(loadNetSpeedConnectionReverseSort(context))
    }
    var sourceIpFilter by rememberSaveable {
        mutableStateOf(loadNetSpeedConnectionSourceIpFilter(context))
    }
    val sourceIpOptions = rememberNetSpeedSourceIpOptions(speedState.apiConnections)
    LaunchedEffect(sourceIpOptions) {
        if (speedState.apiConnections.isNotEmpty() && sourceIpFilter != null && sourceIpFilter !in sourceIpOptions) {
            sourceIpFilter = null
            saveNetSpeedConnectionSourceIpFilter(context, null)
        }
    }
    val filteredConnections = rememberFilteredNetSpeedConnections(
        query = searchQuery,
        connections = speedState.apiConnections,
        sourceIpFilter = sourceIpFilter,
        sortMode = connectionSortMode,
        reverseSort = reverseConnectionSort
    )
    val showApiContent = !useSubscriptionClashApi ||
        apiStatus.loading ||
        apiStatus.available ||
        speedState.apiConnections.isNotEmpty()
    val apiUnavailable = useSubscriptionClashApi &&
        !apiStatus.loading &&
        !apiStatus.available &&
        speedState.apiConnections.isEmpty()
    var showApiConfigDialog by rememberSaveable { mutableStateOf(false) }
    val closeSearch = {
        isSearching = false
        searchQuery = ""
    }
    LaunchedEffect(useSubscriptionClashApi) {
        HomeNetSpeedRepository.setUseClashApi(useSubscriptionClashApi)
        if (embeddedInApiPanel) {
            silentPanelRefreshInFlight = true
            try {
                HomeNetSpeedRepository.refreshData()
            } finally {
                silentPanelRefreshInFlight = false
            }
        }
    }
    BackHandler(enabled = useSubscriptionClashApi && isSearching) {
        closeSearch()
    }
    val actionsContent: @Composable RowScope.() -> Unit = {
        if (useSubscriptionClashApi) {
            MaterialMonetActionIconButton(
                onClick = {
                    if (isSearching) {
                        closeSearch()
                    } else {
                        isSearching = true
                    }
                },
                active = isSearching
            ) {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = stringResource(R.string.net_speed_api_search)
                )
            }
        }
        if (useSubscriptionClashApi) {
            NetSpeedConnectionSourceIpFilterMenuMaterial(
                selectedSourceIp = sourceIpFilter,
                sourceIps = sourceIpOptions,
                onSourceIpChange = {
                    sourceIpFilter = it
                    saveNetSpeedConnectionSourceIpFilter(context, it)
                }
            )
            if (showConnectionSortAction) {
                NetSpeedConnectionSortMenuMaterial(
                    sortMode = connectionSortMode,
                    reverseSort = reverseConnectionSort,
                    onSortModeChange = {
                        connectionSortMode = it
                        saveNetSpeedConnectionSortMode(context, it)
                    },
                    onReverseSortChange = {
                        reverseConnectionSort = it
                        saveNetSpeedConnectionReverseSort(context, it)
                    }
                )
            }
        }
        if (useSubscriptionClashApi && showApiConfigAction) {
            IconButton(onClick = { showApiConfigDialog = true }) {
                Icon(
                    imageVector = Icons.Outlined.Settings,
                    contentDescription = stringResource(R.string.home_api_config_title)
                )
            }
        }
        if (showModeToggle) {
            IconButton(onClick = { onUseSubscriptionClashApiChange(!useSubscriptionClashApi) }) {
                HomeDetailMaterialToggleActionIcon(
                    imageVector = Icons.Rounded.Link,
                    checked = useSubscriptionClashApi
                )
            }
        }
    }
    val topExtraContent: @Composable () -> Unit = {
        if (showApiLinkedTabs) {
            ApiLinkedPagesMaterialTabs(
                currentPage = ApiLinkedPage.NetSpeed,
                showProxySelector = showProxySelectorEntry,
                onOpenProxySelector = onOpenProxySelector,
                onOpenNetSpeed = {},
                onOpenSubscription = onOpenSubscription,
                onOpenRules = onOpenRules,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp)
            )
        }
        if (useSubscriptionClashApi) {
            HomeNetSpeedApiSearchFieldMaterial(
                visible = isSearching,
                query = searchQuery,
                onQueryChange = { searchQuery = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                    .padding(
                        start = if (embeddedInApiPanel) embeddedHorizontalPadding else 16.dp,
                        end = if (embeddedInApiPanel) embeddedHorizontalPadding else 16.dp,
                        bottom = 8.dp
                    )
            )
        }
    }
    if (embeddedInApiPanel) {
        DisposableEffect(Unit) {
            onPanelActions?.invoke(actionsContent)
            onPanelTopExtra?.invoke(topExtraContent)
            onDispose { }
        }
    }
    HomeDetailMaterialScreenFrame(
        title = buildModeDetailTitle(
            baseTitleResId = R.string.home_card_net_speed,
            useApiMode = useSubscriptionClashApi
        ),
        onBack = onBack,
        showBackButton = showBackButton,
        embeddedInApiPanel = embeddedInApiPanel,
        embeddedContainerColor = embeddedContainerColor,
        embeddedTopPadding = embeddedTopPadding,
        embeddedRefreshTopPadding = embeddedRefreshTopPadding,
        embeddedHorizontalPadding = embeddedHorizontalPadding,
        embeddedScrollModifier = embeddedScrollModifier,
        bottomPadding = bottomPadding,
        modifier = modifier,
        actions = actionsContent,
        topExtra = topExtraContent,
        isRefreshing = refreshing,
        showRefreshIndicator = !silentPanelRefreshInFlight,
        onRefresh = {
            scope.launch {
                HomeNetSpeedRepository.refreshData()
            }
        },
        content = {
            if (apiUnavailable) {
                HomeApiUnavailableMaterialCard()
            } else if (showApiContent) {
                if (searchState.hasResults || filteredConnections.isNotEmpty()) {
                    if (
                        searchState.showUploadMetric ||
                        searchState.showDownloadMetric ||
                        (useSubscriptionClashApi && searchState.showTotalTraffic)
                    ) {
                        NetSpeedDetailsMaterialCurrentSpeedSection(
                            speedState = speedState,
                            trendState = trendState,
                            showTotalTraffic = useSubscriptionClashApi && searchState.showTotalTraffic,
                            showUploadMetric = searchState.showUploadMetric,
                            showDownloadMetric = searchState.showDownloadMetric
                        )
                    }
                    if (searchState.showTrend) {
                        NetSpeedDetailsMaterialTrendSection(trendState = trendState)
                    }
                    if (useSubscriptionClashApi) {
                        NetSpeedDetailsMaterialConnectionsSection(
                            connections = filteredConnections,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                } else {
                    HomeNetSpeedSearchEmptyMaterial()
                }
            }
        }
    )
    if (showApiConfigDialog) {
        HomeApiConfigMaterialDialog(
            apiStatus = apiStatus.toDisplayState(),
            onDismissRequest = { showApiConfigDialog = false }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SubscriptionDetailsMaterialScreen(
    onBack: () -> Unit,
    useSubscriptionClashApi: Boolean,
    onUseSubscriptionClashApiChange: (Boolean) -> Unit,
    onOpenSubscriptionManagement: () -> Unit,
    showProxySelectorEntry: Boolean,
    showBackButton: Boolean = true,
    embeddedInApiPanel: Boolean = false,
    embeddedContainerColor: Color? = null,
    showApiLinkedTabs: Boolean = true,
    showModeToggle: Boolean = true,
    showApiConfigAction: Boolean = true,
    showSubscriptionManagementAction: Boolean = true,
    onPanelActions: ((@Composable RowScope.() -> Unit) -> Unit)? = null,
    onPanelTopExtra: ((@Composable () -> Unit) -> Unit)? = null,
    embeddedTopPadding: Dp = 0.dp,
    embeddedRefreshTopPadding: Dp = 0.dp,
    embeddedHorizontalPadding: Dp = 16.dp,
    embeddedScrollModifier: Modifier = Modifier,
    bottomPadding: Dp = 0.dp,
    onOpenProxySelector: () -> Unit,
    onOpenNetSpeed: () -> Unit,
    onOpenRules: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val title = buildModeDetailTitle(
        baseTitleResId = R.string.home_card_subscription,
        useApiMode = useSubscriptionClashApi
    )
    val apiStatus by HomeSubscriptionRepository.apiStatus.collectAsState()
    val subscriptionState by HomeSubscriptionRepository.state.collectAsState()
    val scope = rememberCoroutineScope()
    val subscriptionCards = remember(subscriptionState.items, subscriptionState.useApiMode) {
        subscriptionState.items.map(::buildSubscriptionDetailCardState)
    }
    val apiUnavailable = useSubscriptionClashApi &&
        !apiStatus.loading &&
        !apiStatus.available &&
        subscriptionCards.isEmpty()
    var showApiConfigDialog by rememberSaveable { mutableStateOf(false) }
    var silentPanelRefreshInFlight by remember { mutableStateOf(false) }
    var refreshingUrls by remember { mutableStateOf<Set<String>>(emptySet()) }
    var selectedSubscriptionUrl by rememberSaveable { mutableStateOf<String?>(null) }
    var testingNodeKeys by remember { mutableStateOf<Set<String>>(emptySet()) }
    var testingProviderUrl by remember { mutableStateOf<String?>(null) }
    val selectedSubscriptionCard = selectedSubscriptionUrl
        ?.takeIf { useSubscriptionClashApi }
        ?.let { selectedUrl ->
            subscriptionCards.firstOrNull { it.url == selectedUrl && it.nodes.isNotEmpty() }
        }
    LaunchedEffect(useSubscriptionClashApi) {
        if (!useSubscriptionClashApi) {
            selectedSubscriptionUrl = null
        }
    }

    LaunchedEffect(useSubscriptionClashApi) {
        if (useSubscriptionClashApi) {
            if (embeddedInApiPanel) {
                silentPanelRefreshInFlight = true
                try {
                    HomeSubscriptionRepository.refreshData(useApiMode = true)
                } finally {
                    silentPanelRefreshInFlight = false
                }
            } else {
                HomeSubscriptionRepository.refreshData(useApiMode = true)
            }
        } else {
            HomeSubscriptionRepository.ensureLoaded(useApiMode = false)
        }
    }

    DisposableEffect(lifecycleOwner, useSubscriptionClashApi, embeddedInApiPanel) {
        if (!useSubscriptionClashApi || embeddedInApiPanel) {
            onDispose { }
        } else {
            val observer = LifecycleEventObserver { _, event ->
                if (event == Lifecycle.Event.ON_RESUME) {
                    scope.launch {
                        HomeSubscriptionRepository.refreshData(useApiMode = true)
                    }
                }
            }
            lifecycleOwner.lifecycle.addObserver(observer)
            onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
        }
    }
    val actionsContent: @Composable RowScope.() -> Unit = {
        if (useSubscriptionClashApi && showApiConfigAction) {
            IconButton(onClick = { showApiConfigDialog = true }) {
                Icon(
                    imageVector = Icons.Outlined.Settings,
                    contentDescription = stringResource(R.string.home_api_config_title)
                )
            }
        }
        if (showModeToggle) {
            IconButton(onClick = { onUseSubscriptionClashApiChange(!useSubscriptionClashApi) }) {
                HomeDetailMaterialToggleActionIcon(
                    imageVector = Icons.Rounded.Link,
                    checked = useSubscriptionClashApi
                )
            }
        }
        if (showSubscriptionManagementAction) {
            IconButton(onClick = onOpenSubscriptionManagement) {
                Icon(
                    imageVector = Icons.Outlined.Settings,
                    contentDescription = stringResource(R.string.tools_subscription_management_title)
                )
            }
        }
    }
    val topExtraContent: @Composable () -> Unit = {
        if (showApiLinkedTabs) {
            ApiLinkedPagesMaterialTabs(
                currentPage = ApiLinkedPage.Subscription,
                showProxySelector = showProxySelectorEntry,
                onOpenProxySelector = onOpenProxySelector,
                onOpenNetSpeed = onOpenNetSpeed,
                onOpenSubscription = {},
                onOpenRules = onOpenRules,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp)
            )
        }
    }
    if (embeddedInApiPanel) {
        DisposableEffect(Unit) {
            onPanelActions?.invoke(actionsContent)
            onPanelTopExtra?.invoke(topExtraContent)
            onDispose { }
        }
    }

    HomeDetailMaterialScreenFrame(
        title = title,
        onBack = onBack,
        showBackButton = showBackButton,
        embeddedInApiPanel = embeddedInApiPanel,
        embeddedContainerColor = embeddedContainerColor,
        embeddedTopPadding = embeddedTopPadding,
        embeddedRefreshTopPadding = embeddedRefreshTopPadding,
        embeddedHorizontalPadding = embeddedHorizontalPadding,
        embeddedScrollModifier = embeddedScrollModifier,
        bottomPadding = bottomPadding,
        modifier = modifier,
        actions = actionsContent,
        topExtra = topExtraContent,
        isRefreshing = subscriptionState.refreshing || (
            subscriptionState.loading && subscriptionCards.isEmpty()
        ),
        showRefreshIndicator = !silentPanelRefreshInFlight,
        onRefresh = {
            scope.launch {
                HomeSubscriptionRepository.refreshData(useApiMode = useSubscriptionClashApi)
            }
        }
    ) {
        when {
            subscriptionState.loading && subscriptionCards.isEmpty() -> Unit

            apiUnavailable || (subscriptionState.errorMessage != null && subscriptionCards.isEmpty() && useSubscriptionClashApi) -> {
                HomeApiUnavailableMaterialCard()
            }

            subscriptionCards.isEmpty() && useSubscriptionClashApi -> {
                HomeApiUnavailableMaterialCard()
            }

            subscriptionCards.isEmpty() -> {
                SubscriptionDetailsMaterialEmptyCard(
                    title = stringResource(R.string.subscription_detail_empty),
                    subtitle = stringResource(R.string.subscription_detail_empty_hint)
                )
            }

            else -> {
                subscriptionCards.forEach { card ->
                    SubscriptionDetailsMaterialCard(
                        card = card,
                        isRefreshing = refreshingUrls.contains(card.url),
                        onClick = if (useSubscriptionClashApi && card.nodes.isNotEmpty()) {
                            { selectedSubscriptionUrl = card.url }
                        } else {
                            null
                        },
                        onRefresh = {
                            if (refreshingUrls.contains(card.url)) return@SubscriptionDetailsMaterialCard
                            scope.launch {
                                refreshingUrls = refreshingUrls + card.url
                                try {
                                    val result = HomeSubscriptionRepository.refreshItem(card.url, useSubscriptionClashApi)
                                    val message = if (result.success) {
                                        context.getString(R.string.subscription_management_update_success)
                                    } else {
                                        result.error ?: context.getString(R.string.common_update_failed_check_tool_log)
                                    }
                                    Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
                                } finally {
                                    refreshingUrls = refreshingUrls - card.url
                                }
                            }
                        }
                    )
                }
            }
        }
    }
    if (showApiConfigDialog) {
        HomeApiConfigMaterialDialog(
            apiStatus = apiStatus.toDisplayState(),
            onDismissRequest = { showApiConfigDialog = false }
        )
    }
    if (selectedSubscriptionCard != null) {
        SubscriptionNodesMaterialDialog(
            card = selectedSubscriptionCard,
            testingProvider = testingProviderUrl == selectedSubscriptionCard.url,
            testingNodeKeys = testingNodeKeys,
            onTestProvider = {
                if (testingProviderUrl != null) return@SubscriptionNodesMaterialDialog
                val providerUrl = selectedSubscriptionCard.url
                scope.launch {
                    testingProviderUrl = providerUrl
                    try {
                        val result = HomeSubscriptionRepository.healthCheckApiProvider(providerUrl)
                        if (!result.success) {
                            Toast.makeText(
                                context,
                                result.error ?: context.getString(R.string.common_update_failed_check_tool_log),
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    } finally {
                        testingProviderUrl = null
                    }
                }
            },
            onTestNode = { node ->
                val nodeKey = "${selectedSubscriptionCard.url}\n${node.name}"
                if (nodeKey in testingNodeKeys) return@SubscriptionNodesMaterialDialog
                scope.launch {
                    testingNodeKeys = testingNodeKeys + nodeKey
                    try {
                        val result = HomeSubscriptionRepository.testApiNodeLatency(
                            providerUrl = selectedSubscriptionCard.url,
                            nodeName = node.name
                        )
                        if (!result.success) {
                            Toast.makeText(
                                context,
                                result.error ?: context.getString(R.string.common_update_failed_check_tool_log),
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    } finally {
                        testingNodeKeys = testingNodeKeys - nodeKey
                    }
                }
            },
            onDismissRequest = { selectedSubscriptionUrl = null }
        )
    }
}

@Composable
private fun HomeDetailMaterialToggleActionIcon(
    imageVector: ImageVector,
    checked: Boolean
) {
    Icon(
        imageVector = imageVector,
        contentDescription = null,
        tint = materialMonetActionIconColor(active = checked)
    )
}

@Composable
private fun HomeApiConfigMaterialCard(
    apiStatus: HomeApiConfigDisplayState
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = materialMonetCardContainerColor()
        ),
        shape = MaterialTheme.shapes.large
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = stringResource(R.string.home_api_config_title),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            HomeApiConfigMaterialRow(
                label = stringResource(R.string.home_api_config_endpoint),
                value = if (apiStatus.available) {
                    apiStatus.endpointText
                } else if (apiStatus.loading) {
                    stringResource(R.string.home_ip_loading)
                } else {
                    apiStatusErrorText(apiStatus)
                },
                obscurable = apiStatus.available && apiStatus.endpointText.isNotBlank(),
                revealKey = ApiConfigRevealKeys.Endpoint
            )
            HomeApiConfigMaterialRow(
                label = stringResource(R.string.home_api_config_secret),
                value = if (apiStatus.available) {
                    apiStatus.secret?.takeIf { it.isNotBlank() }
                        ?: stringResource(R.string.home_api_config_secret_missing)
                } else if (apiStatus.loading) {
                    stringResource(R.string.home_ip_loading)
                } else {
                    stringResource(R.string.home_api_config_unavailable)
                },
                obscurable = apiStatus.available && !apiStatus.secret.isNullOrBlank(),
                revealKey = ApiConfigRevealKeys.Secret
            )
        }
    }
}

@Composable
private fun HomeApiConfigMaterialDialog(
    apiStatus: HomeApiConfigDisplayState,
    onDismissRequest: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismissRequest,
        confirmButton = {
            TextButton(onClick = onDismissRequest) {
                Text(text = stringResource(android.R.string.ok))
            }
        },
        title = {
            Text(text = stringResource(R.string.home_api_config_title))
        },
        text = {
            HomeApiConfigMaterialCard(apiStatus = apiStatus)
        }
    )
}

@Composable
private fun HomeApiConfigMaterialRow(
    label: String,
    value: String,
    obscurable: Boolean,
    revealKey: String
) {
    ApiConfigMaterialValueRow(
        label = label,
        value = value,
        obscurable = obscurable,
        revealKey = revealKey,
        modifier = Modifier.fillMaxWidth(),
        valueColor = MaterialTheme.colorScheme.onSurface,
        labelWidth = 56.dp
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun HomeDetailMaterialScreenFrame(
    title: String,
    onBack: () -> Unit,
    showBackButton: Boolean = true,
    embeddedInApiPanel: Boolean = false,
    embeddedContainerColor: Color? = null,
    embeddedTopPadding: Dp = 0.dp,
    embeddedRefreshTopPadding: Dp = 0.dp,
    embeddedHorizontalPadding: Dp = 16.dp,
    embeddedScrollModifier: Modifier = Modifier,
    bottomPadding: Dp = 0.dp,
    modifier: Modifier = Modifier,
    actions: @Composable RowScope.() -> Unit = {},
    topExtra: @Composable (() -> Unit)? = null,
    isRefreshing: Boolean = false,
    onRefresh: (() -> Unit)? = null,
    showRefreshIndicator: Boolean = true,
    content: @Composable ColumnScope.() -> Unit
) {
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(rememberTopAppBarState())
    val pullToRefreshState = rememberPullToRefreshState()
    val pullRefresh = onRefresh?.let {
        rememberPullRefreshBinding(
            externalRefreshing = isRefreshing,
            onRefresh = it
        )
    }
    val scaffoldContainerColor = embeddedContainerColor ?: materialMonetPageContainerColor()
    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .background(scaffoldContainerColor),
        containerColor = scaffoldContainerColor,
        topBar = {
            if (!embeddedInApiPanel) {
                Surface(
                modifier = Modifier.materialMonetTopAppBarBlur(),
                color = materialMonetTopAppBarContainerColor()
            ) {
                    Column {
                        LargeFlexibleTopAppBar(
                            title = { Text(text = title) },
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
                            actions = actions,
                            colors = com.box.app.ui.component.material.materialMonetTopAppBarColors(),
                            windowInsets = WindowInsets.safeDrawing.only(
                                WindowInsetsSides.Top + WindowInsetsSides.Horizontal
                            ),
                            scrollBehavior = scrollBehavior
                        )

                        topExtra?.invoke()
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
            PullToRefreshBox(
                modifier = Modifier.fillMaxSize(),
                isRefreshing = if (showRefreshIndicator) {
                    pullRefresh?.isRefreshing ?: isRefreshing
                } else {
                    false
                },
                onRefresh = { pullRefresh?.refresh() ?: onRefresh?.invoke() },
                state = pullToRefreshState,
                indicator = {
                    PullToRefreshDefaults.LoadingIndicator(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(
                                top = paddingValues.calculateTopPadding() +
                                    if (embeddedInApiPanel) embeddedRefreshTopPadding else 12.dp
                            ),
                        isRefreshing = if (showRefreshIndicator) {
                            pullRefresh?.isRefreshing ?: isRefreshing
                        } else {
                            false
                        },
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
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    content = content
                )
            }
            }
            }
        }
    }
}

@Composable
private fun NetSpeedDetailsMaterialCurrentSpeedSection(
    speedState: HomeNetSpeedRepository.NetSpeedState,
    trendState: NetSpeedTrendState,
    showTotalTraffic: Boolean,
    showUploadMetric: Boolean,
    showDownloadMetric: Boolean,
    modifier: Modifier = Modifier
) {
    val metrics = rememberNetSpeedMetrics(speedState).filter {
        when (it.direction) {
            NetSpeedDirection.Upload -> showUploadMetric
            NetSpeedDirection.Download -> showDownloadMetric
        }
    }
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (showTotalTraffic) {
            NetSpeedDetailsMaterialTotalTrafficRow(
                uploadTraffic = trendState.totalUploadText,
                downloadTraffic = trendState.totalDownloadText,
                modifier = Modifier.fillMaxWidth()
            )
        }
        if (metrics.isNotEmpty()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                metrics.forEach { metric ->
                    NetSpeedDetailsMaterialMetricCard(
                        state = metric,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun HomeNetSpeedApiSearchFieldMaterial(
    visible: Boolean,
    query: String,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = visible,
        enter = expandVertically() + fadeIn(),
        exit = shrinkVertically() + fadeOut()
    ) {
        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            modifier = modifier,
            singleLine = true,
            shape = RoundedCornerShape(28.dp),
            placeholder = {
                Text(stringResource(R.string.net_speed_api_search_hint))
            },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = null
                )
            },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(onClick = { onQueryChange("") }) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = null
                        )
                    }
                }
            }
        )
    }
}

@Composable
private fun HomeNetSpeedSearchEmptyMaterial() {
    MaterialEmptyStateCard(title = stringResource(R.string.home_detail_search_no_results))
}

@Composable
private fun HomeApiUnavailableMaterialCard() {
    MaterialEmptyStateCard(
        title = apiPanelUnavailableTitle(),
        subtitle = apiPanelUnavailableHint()
    )
}

@Composable
private fun NetSpeedDetailsMaterialTotalTrafficRow(
    uploadTraffic: String,
    downloadTraffic: String,
    modifier: Modifier = Modifier
) {
    val uploadColor = netSpeedMaterialAccentColor(NetSpeedDirection.Upload)
    val downloadColor = netSpeedMaterialAccentColor(NetSpeedDirection.Download)
    val dividerColor = MaterialTheme.colorScheme.onSurfaceVariant
    val summaryText = buildAnnotatedString {
        withStyle(SpanStyle(color = uploadColor)) {
            append(stringResource(R.string.home_net_speed_upload))
            append(" ")
            append(uploadTraffic)
        }
        withStyle(SpanStyle(color = dividerColor)) {
            append("  /  ")
        }
        withStyle(SpanStyle(color = downloadColor)) {
            append(stringResource(R.string.home_net_speed_download))
            append(" ")
            append(downloadTraffic)
        }
    }
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(
            containerColor = materialMonetCardContainerColor()
        ),
        shape = MaterialTheme.shapes.large
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.home_net_speed_total_traffic),
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = summaryText,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun NetSpeedDetailsMaterialMetricCard(
    state: NetSpeedMetricState,
    modifier: Modifier = Modifier
) {
    val accentColor = netSpeedMaterialAccentColor(state.direction)
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(
            containerColor = materialMonetCardContainerColor()
        ),
        shape = MaterialTheme.shapes.large
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .background(
                            color = accentColor.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(12.dp)
                        )
                        .padding(9.dp)
                ) {
                    Icon(
                        imageVector = state.icon,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = state.label,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = stringResource(R.string.net_speed_metric_current),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Text(
                text = state.value,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.SemiBold,
                color = accentColor,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun NetSpeedDetailsMaterialTrendSection(
    trendState: NetSpeedTrendState,
    modifier: Modifier = Modifier
) {
    val downloadColor = netSpeedMaterialAccentColor(NetSpeedDirection.Download)
    val uploadColor = netSpeedMaterialAccentColor(NetSpeedDirection.Upload)
    val dividerColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant

    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = materialMonetCardContainerColor()
        ),
        shape = MaterialTheme.shapes.large
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = stringResource(R.string.net_speed_chart_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = stringResource(R.string.net_speed_chart_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = labelColor
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NetSpeedLegendBadgeMaterial(
                        text = stringResource(R.string.home_net_speed_upload),
                        accentColor = uploadColor
                    )
                    NetSpeedLegendBadgeMaterial(
                        text = stringResource(R.string.home_net_speed_download),
                        accentColor = downloadColor
                    )
                }
            }

            NetSpeedTrendChart(
                state = trendState,
                downloadColor = downloadColor,
                uploadColor = uploadColor,
                markerContainerColor = materialMonetCardContainerColor(),
                markerContentColor = MaterialTheme.colorScheme.onSurface,
                markerOutlineColor = dividerColor,
                markerGuideLineColor = dividerColor,
                downloadLabel = stringResource(R.string.home_net_speed_download),
                uploadLabel = stringResource(R.string.home_net_speed_upload),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(132.dp)
            )
        }
    }
}

@Composable
private fun NetSpeedLegendBadgeMaterial(
    text: String,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .background(
                color = accentColor.copy(alpha = 0.14f),
                shape = MaterialTheme.shapes.small
            )
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .background(color = accentColor, shape = RoundedCornerShape(999.dp))
        )
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = accentColor,
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
private fun NetSpeedConnectionSourceIpFilterMenuMaterial(
    selectedSourceIp: String?,
    sourceIps: List<String>,
    onSourceIpChange: (String?) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        IconButton(
            onClick = { expanded = true }
        ) {
            Icon(
                imageVector = Icons.Rounded.Tune,
                contentDescription = stringResource(R.string.net_speed_connection_filter_source_ip),
                tint = materialMonetActionIconColor()
            )
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            MaterialExpressiveDropdownMenuGroup {
                val itemCount = sourceIps.size + 1
                MaterialExpressiveSelectableDropdownMenuItem(
                    selected = selectedSourceIp == null,
                    itemIndex = 0,
                    itemCount = itemCount,
                    text = { Text(stringResource(R.string.net_speed_connection_filter_all)) },
                    onClick = {
                        onSourceIpChange(null)
                        expanded = false
                    }
                )
                sourceIps.forEachIndexed { index, sourceIp ->
                    MaterialExpressiveSelectableDropdownMenuItem(
                        selected = selectedSourceIp == sourceIp,
                        itemIndex = index + 1,
                        itemCount = itemCount,
                        text = { Text(sourceIp) },
                        onClick = {
                            onSourceIpChange(sourceIp)
                            expanded = false
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun NetSpeedConnectionSortMenuMaterial(
    sortMode: NetSpeedConnectionSortMode,
    reverseSort: Boolean,
    onSortModeChange: (NetSpeedConnectionSortMode) -> Unit,
    onReverseSortChange: (Boolean) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    var showSortModeMenu by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = {
            showSortModeMenu = false
            expanded = true
        }) {
            Icon(
                imageVector = Icons.Rounded.SwapVert,
                contentDescription = stringResource(R.string.net_speed_connection_sort_title),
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
                        NetSpeedConnectionSortMode.entries.forEachIndexed { index, mode ->
                            MaterialExpressiveSelectableDropdownMenuItem(
                                selected = sortMode == mode,
                                itemIndex = index,
                                itemCount = NetSpeedConnectionSortMode.entries.size,
                                text = { Text(mode.label()) },
                                onClick = {
                                    onSortModeChange(mode)
                                    expanded = false
                                    showSortModeMenu = false
                                }
                            )
                        }
                    }
            } else {
                    MaterialExpressiveDropdownMenuGroup {
                        MaterialExpressiveActionDropdownMenuItem(
                            itemIndex = 0,
                            itemCount = 2,
                            text = { Text(stringResource(R.string.net_speed_connection_sort_mode_title)) },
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
                            checked = reverseSort,
                            itemIndex = 1,
                            itemCount = 2,
                            text = { Text(stringResource(R.string.net_speed_connection_sort_reverse)) },
                            onClick = {
                                onReverseSortChange(!reverseSort)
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
private fun NetSpeedDetailsMaterialConnectionsSection(
    connections: List<HomeNetSpeedRepository.ApiConnection>,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var selectedConnection by remember { mutableStateOf<HomeNetSpeedRepository.ApiConnection?>(null) }
    var proxyGroups by remember { mutableStateOf<List<ProxySelectorRepository.ProxyGroup>>(emptyList()) }
    var proxyGroupsLoading by remember { mutableStateOf(false) }
    var selectingGroup by remember { mutableStateOf<ProxySelectorRepository.ProxyGroup?>(null) }
    var selectingProxyKey by remember { mutableStateOf<String?>(null) }
    var testingGroupName by remember { mutableStateOf<String?>(null) }
    var testingProxyKeys by remember { mutableStateOf(emptySet<String>()) }
    var closingConnectionId by remember { mutableStateOf<String?>(null) }
    var closingVisibleConnections by remember { mutableStateOf(false) }
    var pendingCloseVisibleConnections by remember {
        mutableStateOf<List<HomeNetSpeedRepository.ApiConnection>?>(null)
    }

    LaunchedEffect(connections.isNotEmpty()) {
        if (connections.isNotEmpty() && proxyGroups.isEmpty() && !proxyGroupsLoading) {
            proxyGroupsLoading = true
            val result = ProxySelectorRepository.load(includeSessionLatencyOverrides = false)
            if (result.error.isNullOrBlank()) {
                proxyGroups = result.groups
            }
            proxyGroupsLoading = false
        }
    }

    fun applyLatencyRefresh(result: ProxySelectorRepository.LatencyResult): Boolean {
        val refreshed = result.refreshedLoad ?: return false
        if (!refreshed.error.isNullOrBlank() || refreshed.groups.isEmpty()) return false
        proxyGroups = refreshed.groups
        selectingGroup = selectingGroup?.let { selected ->
            refreshed.groups.firstOrNull { it.name == selected.name } ?: selected
        }
        return true
    }

    fun syncSelectingGroup(groupName: String) {
        selectingGroup = selectingGroup
            ?.takeIf { it.name == groupName }
            ?.let { updatedGroup ->
                proxyGroups.firstOrNull { it.name == updatedGroup.name } ?: updatedGroup
            }
            ?: selectingGroup
    }

    fun applyGroupLatencyResult(
        result: ProxySelectorRepository.LatencyResult,
        proxyGroupMap: Map<String, ProxySelectorRepository.ProxyGroup>
    ) {
        if (result.groupLatenciesByUrl.isNotEmpty()) {
            result.groupLatenciesByUrl.forEach { (measurementUrl, latencies) ->
                proxyGroups = proxyGroups.withProxyChainLatencyMeasurements(
                    latencyByName = latencies,
                    testUrl = measurementUrl,
                    proxyGroupMap = proxyGroupMap
                )
            }
        } else if (result.groupLatencies.isNotEmpty()) {
            proxyGroups = proxyGroups.withProxyChainLatencyMeasurements(
                latencyByName = result.groupLatencies,
                testUrl = null,
                proxyGroupMap = proxyGroupMap
            )
        }
    }

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.home_net_speed_connections_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = connections.size.toString(),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            IconButton(
                onClick = {
                    if (closingConnectionId != null || closingVisibleConnections || connections.isEmpty()) return@IconButton
                    pendingCloseVisibleConnections = connections.toList()
                },
                enabled = connections.isNotEmpty() && !closingVisibleConnections && closingConnectionId == null
            ) {
                if (closingVisibleConnections) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 1.8.dp
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.net_speed_connection_close_visible),
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
        if (connections.isEmpty()) {
            MaterialEmptyStateCard(title = stringResource(R.string.home_net_speed_connections_empty))
        } else {
            connections.forEach { connection ->
                NetSpeedConnectionCardMaterial(
                    connection = connection,
                    proxyGroups = proxyGroups,
                    onClick = { selectedConnection = connection }
                )
            }
        }
    }
    NetSpeedConnectionDetailDialogMaterial(
        connection = selectedConnection,
        proxyGroups = proxyGroups,
        proxyGroupsLoading = proxyGroupsLoading,
        isClosingConnection = selectedConnection?.id == closingConnectionId,
        onOpenProxyGroup = { selectingGroup = it },
        onCloseConnection = { connection ->
            if (closingConnectionId != null) return@NetSpeedConnectionDetailDialogMaterial
            scope.launch {
                closingConnectionId = connection.id
                val result = HomeNetSpeedRepository.closeConnection(connection.id)
                closingConnectionId = null
                if (result.isSuccess) {
                    selectedConnection = null
                    Toast.makeText(
                        context,
                        context.getString(R.string.net_speed_connection_closed),
                        Toast.LENGTH_SHORT
                    ).show()
                } else {
                    Toast.makeText(
                        context,
                        result.error ?: context.getString(R.string.proxy_selector_action_failed),
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        },
        onDismissRequest = { selectedConnection = null }
    )
    NetSpeedCloseVisibleConnectionsDialogMaterial(
        connections = pendingCloseVisibleConnections,
        isClosing = closingVisibleConnections,
        onConfirm = { targetConnections ->
            if (closingConnectionId != null || closingVisibleConnections || targetConnections.isEmpty()) {
                return@NetSpeedCloseVisibleConnectionsDialogMaterial
            }
            scope.launch {
                closingVisibleConnections = true
                val result = HomeNetSpeedRepository.closeConnections(targetConnections.map { it.id })
                closingVisibleConnections = false
                pendingCloseVisibleConnections = null
                if (!result.isSuccess) {
                    Toast.makeText(
                        context,
                        result.error ?: context.getString(R.string.proxy_selector_action_failed),
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        },
        onDismissRequest = {
            if (!closingVisibleConnections) {
                pendingCloseVisibleConnections = null
            }
        }
    )
    NetSpeedProxyGroupSelectDialogMaterial(
        group = selectingGroup?.let { selected ->
            proxyGroups.firstOrNull { it.name == selected.name } ?: selected
        },
        proxyGroups = proxyGroups,
        selectingProxyKey = selectingProxyKey,
        testingGroupName = testingGroupName,
        testingProxyKeys = testingProxyKeys,
        onTestGroup = { group ->
            if (testingGroupName != null || testingProxyKeys.isNotEmpty()) return@NetSpeedProxyGroupSelectDialogMaterial
            scope.launch {
                testingGroupName = group.name
                val currentProxyGroupMap = proxyGroups.associateBy { it.name }
                proxyGroups = proxyGroups.withGroupProxyLatencies(group.name, emptyMap())
                val result = ProxySelectorRepository.testGroupLatency(
                    group = group.name,
                    testUrl = ProxySelectorPreferences.loadLatencyTestUrl(context)
                ) { partialLatencies, measurementUrl ->
                    if (partialLatencies.isNotEmpty()) {
                        proxyGroups = proxyGroups.withProxyChainLatencyMeasurements(
                            latencyByName = partialLatencies,
                            testUrl = measurementUrl,
                            proxyGroupMap = currentProxyGroupMap
                        )
                        selectingGroup = selectingGroup
                            ?.takeIf { it.name == group.name }
                            ?.let { updatedGroup ->
                                proxyGroups.firstOrNull { it.name == updatedGroup.name } ?: updatedGroup
                            }
                            ?: selectingGroup
                    }
                }
                testingGroupName = null
                val appliedRefresh = applyLatencyRefresh(result)
                val refreshedProxyGroupMap = if (appliedRefresh) {
                    proxyGroups.associateBy { it.name }
                } else {
                    currentProxyGroupMap
                }
                applyGroupLatencyResult(result, refreshedProxyGroupMap)
                syncSelectingGroup(group.name)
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
        },
        onTestProxy = { group, proxy ->
            val proxyKey = "${group.name}\n${proxy.apiName}"
            if (testingGroupName != null || proxyKey in testingProxyKeys) return@NetSpeedProxyGroupSelectDialogMaterial
            scope.launch {
                val currentProxyGroupMap = proxyGroups.associateBy { it.name }
                testingProxyKeys = testingProxyKeys + proxyKey
                val result = ProxySelectorRepository.testProxyLatency(proxy.apiName)
                testingProxyKeys = testingProxyKeys - proxyKey
                val appliedRefresh = applyLatencyRefresh(result)
                val refreshedProxyGroupMap = if (appliedRefresh) {
                    proxyGroups.associateBy { it.name }
                } else {
                    currentProxyGroupMap
                }
                result.latencyMs?.let { latency ->
                    val latencies = buildMap {
                        put(proxy.apiName, latency)
                        put(proxy.name, latency)
                        result.resolvedProxyName
                            ?.takeIf { it.isNotBlank() }
                            ?.let { put(it, latency) }
                    }
                    proxyGroups = proxyGroups.withProxyChainLatencyMeasurements(
                        latencyByName = latencies,
                        testUrl = null,
                        proxyGroupMap = refreshedProxyGroupMap
                    )
                    syncSelectingGroup(group.name)
                }
                if (!result.isSuccess && result.latencyMs == null) {
                    Toast.makeText(
                        context,
                        context.getString(R.string.proxy_selector_action_failed),
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        },
        onSelectProxy = { group, proxy ->
            if (selectingProxyKey != null || testingGroupName != null) {
                return@NetSpeedProxyGroupSelectDialogMaterial
            }
            scope.launch {
                selectingProxyKey = "${group.name}\n${proxy.apiName}"
                val result = ProxySelectorRepository.selectProxy(group.name, proxy.apiName)
                selectingProxyKey = null
                if (result.isSuccess) {
                    proxyGroups = proxyGroups.withSelectedProxy(group.name, proxy.apiName)
                    selectedConnection = selectedConnection?.copy()
                    selectingGroup = selectingGroup?.takeIf { it.name == group.name }?.copy(now = proxy.apiName)
                        ?: selectingGroup
                    if (ProxySelectorPreferences.loadDisconnectOnSelect(context)) {
                        val disconnectResult = ProxySelectorRepository.disconnectConnectionsForGroup(group.name)
                        if (!disconnectResult.isSuccess && !disconnectResult.error.isNullOrBlank()) {
                            Toast.makeText(
                                context,
                                disconnectResult.error,
                                Toast.LENGTH_SHORT
                            ).show()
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
        },
        onDismissRequest = { selectingGroup = null }
    )
}

@Composable
private fun NetSpeedCloseVisibleConnectionsDialogMaterial(
    connections: List<HomeNetSpeedRepository.ApiConnection>?,
    isClosing: Boolean,
    onConfirm: (List<HomeNetSpeedRepository.ApiConnection>) -> Unit,
    onDismissRequest: () -> Unit
) {
    val targetConnections = connections?.takeIf { it.isNotEmpty() } ?: return
    AlertDialog(
        onDismissRequest = {
            if (!isClosing) {
                onDismissRequest()
            }
        },
        title = { Text(stringResource(R.string.net_speed_connection_close_visible_confirm_title)) },
        text = {
            Text(
                text = stringResource(
                    R.string.net_speed_connection_close_visible_confirm_message,
                    targetConnections.size
                )
            )
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(targetConnections) },
                enabled = !isClosing
            ) {
                Text(
                    text = if (isClosing) {
                        stringResource(R.string.net_speed_connection_closing)
                    } else {
                        stringResource(R.string.net_speed_connection_close)
                    }
                )
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismissRequest,
                enabled = !isClosing
            ) {
                Text(stringResource(android.R.string.cancel))
            }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun NetSpeedConnectionCardMaterial(
    connection: HomeNetSpeedRepository.ApiConnection,
    proxyGroups: List<ProxySelectorRepository.ProxyGroup>,
    onClick: () -> Unit
) {
    val policyIconUris = rememberPolicyIconUris()
    val chainSegments = remember(connection.chains, proxyGroups, policyIconUris) {
        connection.netSpeedProxyChainSegments(proxyGroups, policyIconUris)
    }
    val resolvedApp = rememberResolvedConnectionApp(connection)
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = materialMonetCardContainerColor()
        ),
        shape = MaterialTheme.shapes.medium
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            NetSpeedConnectionCardHeaderMaterial(connection)
            NetSpeedConnectionRuleRateRowMaterial(connection, resolvedApp)
            NetSpeedConnectionSummaryLineMaterial(
                connection = connection,
                chainSegments = chainSegments
            )
        }
    }
}

@Composable
private fun NetSpeedConnectionRuleRateRowMaterial(
    connection: HomeNetSpeedRepository.ApiConnection,
    resolvedApp: ResolvedConnectionApp?
) {
    val appText = resolvedApp?.label ?: connection.processPackageDisplayName()
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = connection.destinationTypeDisplayText(),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (appText.isNotBlank()) {
                Text(
                    text = appText,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
            }
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            NetSpeedConnectionCompactRateMaterial(
                label = stringResource(R.string.home_net_speed_upload),
                value = connection.uploadText,
                accentColor = netSpeedMaterialAccentColor(NetSpeedDirection.Upload)
            )
            NetSpeedConnectionCompactRateMaterial(
                label = stringResource(R.string.home_net_speed_download),
                value = connection.downloadText,
                accentColor = netSpeedMaterialAccentColor(NetSpeedDirection.Download)
            )
        }
    }
}

@Composable
private fun NetSpeedConnectionCompactRateRowMaterial(
    connection: HomeNetSpeedRepository.ApiConnection,
    uploadColor: Color,
    downloadColor: Color
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        NetSpeedConnectionCompactRateMaterial(
            label = stringResource(R.string.home_net_speed_upload),
            value = connection.uploadText,
            accentColor = uploadColor,
            modifier = Modifier.weight(1f)
        )
        NetSpeedConnectionCompactRateMaterial(
            label = stringResource(R.string.home_net_speed_download),
            value = connection.downloadText,
            accentColor = downloadColor,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun NetSpeedConnectionCompactRateMaterial(
    label: String,
    value: String,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .background(accentColor, RoundedCornerShape(999.dp))
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = connectionDisplayValue(value),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurface,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun NetSpeedConnectionDetailDialogMaterial(
    connection: HomeNetSpeedRepository.ApiConnection?,
    proxyGroups: List<ProxySelectorRepository.ProxyGroup>,
    proxyGroupsLoading: Boolean,
    isClosingConnection: Boolean,
    onOpenProxyGroup: (ProxySelectorRepository.ProxyGroup) -> Unit,
    onCloseConnection: (HomeNetSpeedRepository.ApiConnection) -> Unit,
    onDismissRequest: () -> Unit
) {
    if (connection == null) return
    val scrollState = rememberScrollState()
    val policyIconUris = rememberPolicyIconUris()
    val chainSegments = remember(connection.chains, proxyGroups, policyIconUris) {
        connection.netSpeedProxyChainSegments(proxyGroups, policyIconUris)
    }
    val resolvedApp = rememberResolvedConnectionApp(connection)
    AlertDialog(
        onDismissRequest = {
            if (!isClosingConnection) {
                onDismissRequest()
            }
        },
        title = {
            Text(
                text = connection.title,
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
                    content = listOf {
                        NetSpeedConnectionDetailSectionMaterial {
                            NetSpeedConnectionTrafficOverviewMaterial(connection)
                        }
                    }
                )
                NetSpeedConnectionDetailsGroupMaterial(
                    stringResource(R.string.net_speed_connection_source) to connection.sourceText,
                    stringResource(R.string.net_speed_connection_destination) to connection.destinationText,
                    stringResource(R.string.net_speed_connection_host) to connection.destinationHost,
                    stringResource(R.string.net_speed_connection_sniff_host) to connection.sniffHost,
                    stringResource(R.string.net_speed_connection_remote_destination) to connection.remoteDestination,
                    stringResource(R.string.net_speed_connection_destination_type) to connection.destinationType
                )
                NetSpeedConnectionDetailsGroupMaterial(
                    stringResource(R.string.net_speed_connection_network) to connection.network.uppercase(),
                    stringResource(R.string.net_speed_connection_type) to connection.connectionType,
                    stringResource(R.string.net_speed_connection_rule) to connection.ruleLabel
                )
                NetSpeedConnectionDetailsGroupMaterial(
                    stringResource(R.string.net_speed_connection_inbound_name) to connection.inboundName,
                    stringResource(R.string.net_speed_connection_inbound_user) to connection.inboundUser,
                    stringResource(R.string.net_speed_connection_inbound_port) to connection.inboundPort
                )
                resolvedApp?.let { app ->
                    MaterialSegmentedGroup(
                        modifier = Modifier.fillMaxWidth(),
                        content = listOf {
                            MaterialSegmentedSurface(modifier = Modifier.fillMaxWidth()) {
                                NetSpeedConnectionAppIdentityRowMaterial(app)
                            }
                        }
                    )
                }
                NetSpeedConnectionDetailsGroupMaterial(
                    stringResource(R.string.net_speed_connection_process) to connection.processDisplayName(),
                    stringResource(R.string.net_speed_connection_process_path) to connection.processPathDisplay(),
                    stringResource(R.string.net_speed_connection_uid) to connection.uid,
                    "ID" to connection.id
                )
                NetSpeedConnectionProxyChainMaterial(
                    segments = chainSegments,
                    fallbackText = connection.chainsText,
                    loading = proxyGroupsLoading,
                    onOpenProxyGroup = onOpenProxyGroup
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismissRequest,
                enabled = !isClosingConnection
            ) {
                Text(text = stringResource(android.R.string.ok))
            }
        },
        dismissButton = {
            TextButton(
                onClick = { onCloseConnection(connection) },
                enabled = !isClosingConnection && connection.id.isNotBlank(),
                colors = androidx.compose.material3.ButtonDefaults.textButtonColors(
                    contentColor = MaterialTheme.colorScheme.error
                )
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (isClosingConnection) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.error
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = null
                        )
                    }
                    Text(
                        text = if (isClosingConnection) {
                            stringResource(R.string.net_speed_connection_closing)
                        } else {
                            stringResource(R.string.net_speed_connection_close)
                        }
                    )
                }
            }
        }
    )
}

@Composable
private fun NetSpeedConnectionProxyChainMaterial(
    segments: List<NetSpeedProxyChainSegment>,
    fallbackText: String,
    loading: Boolean,
    onOpenProxyGroup: (ProxySelectorRepository.ProxyGroup) -> Unit
) {
    MaterialSegmentedGroup(
        modifier = Modifier.fillMaxWidth(),
        content = when {
            loading -> listOf {
                MaterialSegmentedItem(
                    onClick = {},
                    enabled = false,
                    headlineContent = { NetSpeedConnectionChainLoadingMaterial() }
                )
            }
            segments.isEmpty() -> listOf {
                MaterialSegmentedItem(
                    onClick = {},
                    enabled = false,
                    headlineContent = {
                        Text(
                            text = connectionDisplayValue(fallbackText),
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                )
            }
            else -> segments.mapIndexed { index, segment ->
                {
                    NetSpeedConnectionProxyChainGroupItemMaterial(
                        segment = segment,
                        isLast = index == segments.lastIndex,
                        onOpenProxyGroup = onOpenProxyGroup
                    )
                }
            }
        }
    )
}

@Composable
private fun NetSpeedConnectionProxyChainGroupItemMaterial(
    segment: NetSpeedProxyChainSegment,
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
                    text = if (group != null) group.netSpeedProxySummaryMaterial() else segment.name,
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
private fun NetSpeedConnectionProxyChainRowMaterial(
    index: Int,
    isFirst: Boolean,
    isLast: Boolean,
    segment: NetSpeedProxyChainSegment,
    onOpenProxyGroup: (ProxySelectorRepository.ProxyGroup) -> Unit
) {
    val group = segment.group
    val selectableGroup = segment.selectableGroup
    val clickableModifier = if (selectableGroup != null) {
        Modifier.noRippleClickable { onOpenProxyGroup(selectableGroup) }
    } else {
        Modifier
    }
    val active = selectableGroup != null && !isLast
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
            modifier = Modifier.padding(vertical = 2.dp),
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
                            text = if (group != null) group.netSpeedProxySummaryMaterial() else segment.name,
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
private fun ProxySelectorRepository.ProxyGroup.netSpeedProxySummaryMaterial(): String {
    return listOf(
        type,
        now?.takeIf { it.isNotBlank() }
    )
        .filterNotNull()
        .filter { it.isNotBlank() }
        .joinToString(" \u00B7 ")
        .ifBlank { "--" }
}

@Composable
private fun NetSpeedConnectionDetailSectionMaterial(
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
private fun NetSpeedConnectionChainLoadingMaterial() {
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
private fun NetSpeedConnectionTrafficOverviewMaterial(
    connection: HomeNetSpeedRepository.ApiConnection
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        NetSpeedConnectionTrafficMetricMaterial(
            label = stringResource(R.string.home_net_speed_upload),
            speed = connection.uploadText,
            total = connection.totalUploadText,
            accentColor = netSpeedMaterialAccentColor(NetSpeedDirection.Upload),
            modifier = Modifier.weight(1f)
        )
        Box(
            modifier = Modifier
                .height(42.dp)
                .width(1.dp)
                .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
        )
        NetSpeedConnectionTrafficMetricMaterial(
            label = stringResource(R.string.home_net_speed_download),
            speed = connection.downloadText,
            total = connection.totalDownloadText,
            accentColor = netSpeedMaterialAccentColor(NetSpeedDirection.Download),
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun NetSpeedConnectionTrafficMetricMaterial(
    label: String,
    speed: String,
    total: String,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Text(
            text = label,
            modifier = Modifier.fillMaxWidth(),
            style = MaterialTheme.typography.labelMedium,
            color = accentColor,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = connectionDisplayValue(speed),
            modifier = Modifier.fillMaxWidth(),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = stringResource(R.string.net_speed_connection_total_format, connectionDisplayValue(total)),
            modifier = Modifier.fillMaxWidth(),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun NetSpeedProxyGroupSelectDialogMaterial(
    group: ProxySelectorRepository.ProxyGroup?,
    proxyGroups: List<ProxySelectorRepository.ProxyGroup>,
    selectingProxyKey: String?,
    testingGroupName: String?,
    testingProxyKeys: Set<String>,
    onTestGroup: (ProxySelectorRepository.ProxyGroup) -> Unit,
    onTestProxy: (
        ProxySelectorRepository.ProxyGroup,
        ProxySelectorRepository.ProxyNode
    ) -> Unit,
    onSelectProxy: (
        ProxySelectorRepository.ProxyGroup,
        ProxySelectorRepository.ProxyNode
    ) -> Unit,
    onDismissRequest: () -> Unit
) {
    if (group == null) return
    val groupMap = remember(proxyGroups) { proxyGroups.associateBy { it.name } }
    val testing = testingGroupName == group.name
    val measuredCount = remember(group.proxies, groupMap, group.testUrl) {
        group.proxies.count { it.netSpeedEffectiveLatency(groupMap, group.testUrl) != null }
    }
    val selectedLatency = remember(group.proxies, group.now, groupMap, group.testUrl) {
        group.proxies.firstOrNull { it.name == group.now }
            ?.netSpeedEffectiveLatency(groupMap, group.testUrl)
    }
    AlertDialog(
        onDismissRequest = onDismissRequest,
        title = {
            NetSpeedProxyGroupDialogTitleMaterial(
                group = group,
                measuredCount = measuredCount,
                selectedLatency = selectedLatency,
                testing = testing,
                onTestGroup = { onTestGroup(group) }
            )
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
                        val selecting = selectingProxyKey == proxyKey
                        MaterialNodeTile(
                            node = proxy,
                            selected = selected,
                            selectable = true,
                            nestedGroup = null,
                            busy = selecting ||
                                testing ||
                                proxyKey in testingProxyKeys,
                            latencyMs = proxy.netSpeedEffectiveLatency(groupMap, group.testUrl),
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

@Composable
private fun NetSpeedProxyGroupDialogTitleMaterial(
    group: ProxySelectorRepository.ProxyGroup,
    measuredCount: Int,
    selectedLatency: Int?,
    testing: Boolean,
    onTestGroup: () -> Unit
) {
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
                    append(group.type)
                    group.now?.takeIf { it.isNotBlank() }?.let {
                        append(" \u00B7 ")
                        append(it)
                    }
                    append(" \u00B7 ")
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
            onClick = onTestGroup
        )
    }
}

@Composable
private fun NetSpeedConnectionDetailsGroupMaterial(
    vararg rows: Pair<String, String>
) {
    val displayRows = rows
        .map { (label, value) -> label to connectionDisplayValue(value) }
        .filter { (_, value) -> value != "-" }
    if (displayRows.isEmpty()) return

    MaterialSegmentedGroup(
        modifier = Modifier.fillMaxWidth(),
        content = displayRows.map { (label, value) ->
            {
                MaterialSegmentedSurface(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = value,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    )
}

@Composable
private fun NetSpeedConnectionAppIdentityRowMaterial(
    resolvedApp: ResolvedConnectionApp
) {
    val context = LocalContext.current
    val canOpen = remember(resolvedApp.packageName) {
        resolvedApp.canOpenDetails && canOpenApplicationDetails(context, resolvedApp.packageName)
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (canOpen) {
                    Modifier.noRippleClickable {
                        openApplicationDetails(context, resolvedApp.packageName)
                    }
                } else {
                    Modifier
                }
            )
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
            AppIconImage(
                packageName = resolvedApp.packageName,
                label = resolvedApp.label,
                size = 22.dp
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = resolvedApp.label,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!resolvedApp.label.equals(resolvedApp.packageName, ignoreCase = true)) {
                    Text(
                        text = resolvedApp.packageName,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
    }
}

@Composable
private fun NetSpeedConnectionCardHeaderMaterial(connection: HomeNetSpeedRepository.ApiConnection) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = connection.title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        NetSpeedTrailingBadgeMaterial(connection.startedText)
    }
}

@Composable
private fun NetSpeedConnectionRateGridMaterial(
    connection: HomeNetSpeedRepository.ApiConnection,
    uploadColor: Color,
    downloadColor: Color
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        NetSpeedConnectionRateTileMaterial(
            label = stringResource(R.string.home_net_speed_upload),
            value = connection.uploadText,
            total = connection.totalUploadText,
            accentColor = uploadColor,
            modifier = Modifier.weight(1f)
        )
        NetSpeedConnectionRateTileMaterial(
            label = stringResource(R.string.home_net_speed_download),
            value = connection.downloadText,
            total = connection.totalDownloadText,
            accentColor = downloadColor,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun NetSpeedConnectionRateTileMaterial(
    label: String,
    value: String,
    total: String,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(
            containerColor = accentColor.copy(alpha = 0.12f)
        )
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = accentColor,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = connectionDisplayValue(value),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = stringResource(R.string.net_speed_connection_total_format, connectionDisplayValue(total)),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        }
    }
}

@Composable
private fun NetSpeedConnectionMetaRowMaterial(connection: HomeNetSpeedRepository.ApiConnection) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        NetSpeedConnectionInfoChipMaterial(
            label = stringResource(R.string.net_speed_connection_type),
            value = connection.trafficType
        )
        NetSpeedConnectionInfoChipMaterial(
            label = stringResource(R.string.net_speed_connection_inbound),
            value = connection.inboundLabel
        )
        NetSpeedConnectionInfoChipMaterial(
            label = stringResource(R.string.net_speed_connection_rule),
            value = connection.ruleLabel
        )
    }
}

@Composable
private fun NetSpeedConnectionInfoChipMaterial(
    label: String,
    value: String
) {
    Row(
        modifier = Modifier
            .background(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                shape = RoundedCornerShape(8.dp)
            )
            .padding(horizontal = 8.dp, vertical = 5.dp),
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = connectionDisplayValue(value),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun NetSpeedConnectionSummaryLineMaterial(
    connection: HomeNetSpeedRepository.ApiConnection,
    chainSegments: List<NetSpeedProxyChainSegment>
) {
    if (chainSegments.isNotEmpty()) {
        NetSpeedProxyInlineChainMaterial(
            segments = chainSegments,
            modifier = Modifier.fillMaxWidth()
        )
    } else if (connection.chainsText.isNotBlank()) {
        Text(
            text = connection.chainsText,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun NetSpeedProxyInlineChainMaterial(
    segments: List<NetSpeedProxyChainSegment>,
    modifier: Modifier = Modifier
) {
    val text = remember(segments) {
        buildNetSpeedProxyInlineChainText(segments)
    }
    val inlineContent = netSpeedProxyInlineChainContent(segments)
    Text(
        text = text,
        inlineContent = inlineContent,
        modifier = modifier,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
    )
}

private fun buildNetSpeedProxyInlineChainText(
    segments: List<NetSpeedProxyChainSegment>
) = buildAnnotatedString {
    segments.forEachIndexed { index, segment ->
        if (index > 0) append(" / ")
        if (proxyIconUriOrNull(segment.icon) != null) {
            appendInlineContent(netSpeedProxyInlineIconId(index), " ")
            append(" ")
        }
        append(segment.name)
    }
}

@Composable
private fun netSpeedProxyInlineChainContent(
    segments: List<NetSpeedProxyChainSegment>
): Map<String, InlineTextContent> = segments.mapIndexedNotNull { index, segment ->
    if (proxyIconUriOrNull(segment.icon) == null) {
        null
    } else {
        netSpeedProxyInlineIconId(index) to InlineTextContent(
            placeholder = Placeholder(
                width = 0.95.em,
                height = 0.95.em,
                placeholderVerticalAlign = PlaceholderVerticalAlign.TextCenter
            )
        ) {
            ProxyInlineIcon(icon = segment.icon, size = 10.dp, cornerRadius = 2.dp)
        }
    }
}.toMap()

private fun netSpeedProxyInlineIconId(index: Int): String = "proxy_icon_$index"

@Composable
private fun NetSpeedConnectionChainsMaterial(text: String) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.48f),
                shape = MaterialTheme.shapes.medium
            )
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = stringResource(R.string.net_speed_connection_chains),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = FontWeight.Medium
        )
        Text(
            text = connectionDisplayValue(text),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun NetSpeedConnectionPathMaterial(connection: HomeNetSpeedRepository.ApiConnection) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        NetSpeedConnectionValueBlockMaterial(
            label = stringResource(R.string.net_speed_connection_source),
            value = connection.sourceText
        )
        NetSpeedConnectionValueBlockMaterial(
            label = stringResource(R.string.net_speed_connection_destination),
            value = connection.destinationText
        )
    }
}

@Composable
private fun NetSpeedConnectionValueBlockMaterial(
    label: String,
    value: String
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.48f),
                shape = MaterialTheme.shapes.medium
            )
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = FontWeight.Medium
        )
        Text(
            text = connectionDisplayValue(value),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun NetSpeedTrailingBadgeMaterial(text: String) {
    Box(
        modifier = Modifier
            .background(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.8f),
                shape = RoundedCornerShape(999.dp)
            )
            .padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun SubscriptionDetailsMaterialCard(
    card: SubscriptionDetailCardState,
    isRefreshing: Boolean,
    onClick: (() -> Unit)?,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accentColor = subscriptionMaterialAccentColor(card.progress)
    val remainingPercent = ((1f - card.progress).coerceIn(0f, 1f) * 100).toInt().coerceIn(0, 100)

    val cardContent: @Composable ColumnScope.() -> Unit = {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = card.name,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                SubscriptionPercentBadgeMaterial(
                    text = "$remainingPercent%",
                    accentColor = accentColor
                )
                Box(
                    modifier = Modifier.size(36.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (isRefreshing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp
                        )
                    } else {
                        IconButton(onClick = onRefresh) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = stringResource(R.string.subscription_detail_refresh),
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.subscription_detail_expires, card.expireText),
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = stringResource(R.string.subscription_detail_updated, card.updatedText),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SubscriptionDetailsMaterialMetric(
                    value = card.uploadText,
                    label = stringResource(R.string.subscription_detail_upload),
                    highlight = false,
                    modifier = Modifier.weight(1f)
                )
                SubscriptionDetailsMaterialMetric(
                    value = card.downloadText,
                    label = stringResource(R.string.subscription_detail_download),
                    highlight = false,
                    modifier = Modifier.weight(1f)
                )
                SubscriptionDetailsMaterialMetric(
                    value = card.remainingText,
                    label = stringResource(R.string.subscription_detail_remaining),
                    highlight = true,
                    accentColor = accentColor,
                    modifier = Modifier.weight(1f)
                )
            }

            LinearProgressIndicator(
                progress = { card.progress },
                modifier = Modifier.fillMaxWidth(),
                color = accentColor,
                trackColor = accentColor.copy(alpha = 0.18f)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.subscription_detail_used, card.usedText),
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = stringResource(R.string.subscription_detail_total, card.totalText),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
    if (onClick != null) {
        Card(
            onClick = onClick,
            modifier = modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = materialMonetCardContainerColor()
            ),
            shape = MaterialTheme.shapes.large,
            content = cardContent
        )
    } else {
        Card(
            modifier = modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = materialMonetCardContainerColor()
            ),
            shape = MaterialTheme.shapes.large,
            content = cardContent
        )
    }
}

@Composable
private fun SubscriptionDetailsMaterialEmptyCard(
    title: String,
    subtitle: String?,
    modifier: Modifier = Modifier
) {
    MaterialEmptyStateCard(
        title = title,
        subtitle = subtitle,
        modifier = modifier
    )
}

@Composable
private fun SubscriptionDetailsMaterialMetric(
    value: String,
    label: String,
    highlight: Boolean,
    modifier: Modifier = Modifier,
    accentColor: Color = MaterialTheme.colorScheme.onSurface
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = if (highlight) accentColor else MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun SubscriptionNodesMaterialDialog(
    card: SubscriptionDetailCardState,
    testingProvider: Boolean,
    testingNodeKeys: Set<String>,
    onTestProvider: () -> Unit,
    onTestNode: (HomeSubscriptionRepository.SubscriptionNode) -> Unit,
    onDismissRequest: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismissRequest,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = card.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = stringResource(R.string.subscription_detail_nodes_summary, card.nodes.size),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = onTestProvider,
                    enabled = card.nodes.isNotEmpty() && !testingProvider
                ) {
                    if (testingProvider) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = stringResource(R.string.subscription_detail_nodes_test_all)
                        )
                    }
                }
            }
        },
        text = {
            if (card.nodes.isEmpty()) {
                Text(
                    text = stringResource(R.string.subscription_detail_nodes_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 420.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(card.nodes, key = { it.name }) { node ->
                        val nodeKey = "${card.url}\n${node.name}"
                        SubscriptionNodeRowMaterial(
                            node = node,
                            testing = testingProvider || nodeKey in testingNodeKeys,
                            onTestNode = { onTestNode(node) },
                            modifier = Modifier.fillMaxWidth()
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
private fun SubscriptionNodeRowMaterial(
    node: HomeSubscriptionRepository.SubscriptionNode,
    testing: Boolean,
    onTestNode: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(
            containerColor = materialMonetCardContainerColor()
        )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            ProxyInlineIcon(icon = node.icon, size = 18.dp, cornerRadius = 4.dp)
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = node.name,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = buildSubscriptionNodeSummary(node),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            MaterialLatencyBadge(
                latencyMs = node.delayMs,
                busy = testing,
                enabled = !testing,
                onClick = onTestNode
            )
        }
    }
}

@Composable
private fun netSpeedMaterialAccentColor(direction: NetSpeedDirection): Color = when (direction) {
    NetSpeedDirection.Download -> MaterialTheme.colorScheme.primary
    NetSpeedDirection.Upload -> MaterialTheme.colorScheme.tertiary
}

@Composable
private fun subscriptionMaterialAccentColor(progress: Float): Color = when {
    progress >= 0.95f -> MaterialTheme.colorScheme.error
    progress >= 0.80f -> MaterialTheme.colorScheme.tertiary
    else -> MaterialTheme.colorScheme.primary
}

@Composable
private fun SubscriptionPercentBadgeMaterial(
    text: String,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .background(
                color = accentColor.copy(alpha = 0.14f),
                shape = MaterialTheme.shapes.small
            )
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = accentColor
        )
    }
}
