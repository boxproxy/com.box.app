package com.box.app.ui.screen.home.miuix
import com.box.app.ui.screen.home.*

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
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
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
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTopAppBarState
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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.box.app.R
import com.box.app.data.ProxySelectorPreferences
import com.box.app.data.backend.HomeNetSpeedRepository
import com.box.app.data.backend.HomeSubscriptionRepository
import com.box.app.data.backend.ProxySelectorRepository
import com.box.app.ui.component.ApiLinkedPage
import com.box.app.ui.component.miuix.ApiLinkedPagesMiuixTabs
import com.box.app.ui.component.ApiConfigRevealKeys
import com.box.app.ui.component.material.ApiConfigMaterialValueRow
import com.box.app.ui.component.miuix.ApiConfigMiuixValueRow
import com.box.app.ui.component.AppIconImage
import com.box.app.ui.component.ProxyInlineIcon
import com.box.app.ui.component.rememberPullRefreshBinding
import com.box.app.ui.component.proxyIconUriOrNull
import com.box.app.ui.component.miuix.MiuixDialogLazyContent
import com.box.app.ui.component.miuix.MiuixDialogScrollableContent
import com.box.app.ui.component.miuix.MiuixEmptyStateCard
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
import com.box.app.ui.component.miuix.MiuixPopupDefaults
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.DropdownEntry
import top.yukonga.miuix.kmp.basic.DropdownImpl
import top.yukonga.miuix.kmp.basic.DropdownItem
import top.yukonga.miuix.kmp.basic.InputField
import top.yukonga.miuix.kmp.basic.Icon as MiuixIcon
import top.yukonga.miuix.kmp.basic.IconButton as MiuixIconButton
import top.yukonga.miuix.kmp.basic.InfiniteProgressIndicator
import top.yukonga.miuix.kmp.basic.ListPopupColumn
import top.yukonga.miuix.kmp.basic.LinearProgressIndicator as MiuixLinearProgressIndicator
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.PopupPositionProvider
import top.yukonga.miuix.kmp.basic.ProgressIndicatorDefaults as MiuixProgressIndicatorDefaults
import top.yukonga.miuix.kmp.basic.PullToRefresh
import top.yukonga.miuix.kmp.basic.Scaffold as MiuixScaffold
import top.yukonga.miuix.kmp.basic.Text as MiuixText
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.TopAppBar as MiuixTopAppBar
import top.yukonga.miuix.kmp.basic.rememberPullToRefreshState
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Back
import top.yukonga.miuix.kmp.icon.extended.Filter as MiuixFilter
import top.yukonga.miuix.kmp.icon.extended.Link
import top.yukonga.miuix.kmp.icon.extended.Refresh
import top.yukonga.miuix.kmp.icon.extended.Search
import top.yukonga.miuix.kmp.icon.extended.Sort
import top.yukonga.miuix.kmp.icon.extended.Settings
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.squircle.squircleBorder
import top.yukonga.miuix.kmp.utils.PressFeedbackType
import top.yukonga.miuix.kmp.utils.overScrollVertical
import top.yukonga.miuix.kmp.utils.scrollEndHaptic
import com.box.app.ui.component.BoxListPopupDefaults
import top.yukonga.miuix.kmp.overlay.OverlayCascadingListPopup
import top.yukonga.miuix.kmp.window.WindowDialog
import top.yukonga.miuix.kmp.window.WindowListPopup


@Composable
fun NetSpeedDetailsMiuixScreen(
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
    embeddedTopPadding: Dp = 0.dp,
    embeddedRefreshTopPadding: Dp = 0.dp,
    embeddedHorizontalPadding: Dp = 12.dp,
    embeddedScrollModifier: Modifier = Modifier,
    bottomPadding: Dp = 0.dp,
    onPanelNavigation: ((@Composable () -> Unit) -> Unit)? = null,
    onPanelActions: ((@Composable RowScope.() -> Unit) -> Unit)? = null,
    onPanelTopExtra: ((@Composable () -> Unit) -> Unit)? = null,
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
    val scope = rememberCoroutineScope()
    var silentPanelRefreshInFlight by remember { mutableStateOf(false) }
    val refreshing = speedState.refreshing || (
        speedState.loading &&
            speedState.apiConnections.isEmpty() &&
            speedState.uploadHistory.isEmpty() &&
            speedState.downloadHistory.isEmpty()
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
    val searchAction: @Composable () -> Unit = {
        if (useSubscriptionClashApi) {
            MiuixIconButton(
                onClick = {
                    if (isSearching) {
                        closeSearch()
                    } else {
                        isSearching = true
                    }
                }
            ) {
                MiuixIcon(
                    imageVector = MiuixIcons.Search,
                    contentDescription = stringResource(R.string.net_speed_api_search),
                    tint = if (isSearching) {
                        MiuixTheme.colorScheme.primary
                    } else {
                        MiuixTheme.colorScheme.onSurface
                    }
                )
            }
        }
    }
    val navigationContent: @Composable () -> Unit = {
        searchAction()
        if (useSubscriptionClashApi) {
            NetSpeedConnectionSourceIpFilterMenuMiuix(
                selectedSourceIp = sourceIpFilter,
                sourceIps = sourceIpOptions,
                onSourceIpChange = {
                    sourceIpFilter = it
                    saveNetSpeedConnectionSourceIpFilter(context, it)
                }
            )
        }
    }
    val actionsContent: @Composable RowScope.() -> Unit = {
        if (useSubscriptionClashApi && showConnectionSortAction) {
            NetSpeedConnectionSortMenuMiuix(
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
        if (useSubscriptionClashApi && showApiConfigAction) {
            MiuixIconButton(onClick = { showApiConfigDialog = true }) {
                MiuixIcon(
                    imageVector = MiuixIcons.Settings,
                    contentDescription = stringResource(R.string.home_api_config_title)
                )
            }
        }
        if (!embeddedInApiPanel) {
            searchAction()
        }
        if (showModeToggle) {
            MiuixIconButton(onClick = { onUseSubscriptionClashApiChange(!useSubscriptionClashApi) }) {
                HomeDetailMiuixToggleActionIcon(
                    imageVector = MiuixIcons.Link,
                    checked = useSubscriptionClashApi
                )
            }
        }
    }
    val topExtraContent: @Composable () -> Unit = {
        if (showApiLinkedTabs) {
            ApiLinkedPagesMiuixTabs(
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
            HomeNetSpeedApiSearchFieldMiuix(
                visible = isSearching,
                query = searchQuery,
                onQueryChange = { searchQuery = it },
                onDismiss = closeSearch,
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
                    )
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
    HomeDetailMiuixScreenFrame(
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
        }
    ) {
        if (apiUnavailable) {
            HomeApiUnavailableMiuixCard()
        } else if (showApiContent) {
            if (searchState.hasResults || filteredConnections.isNotEmpty()) {
                if (
                    searchState.showUploadMetric ||
                    searchState.showDownloadMetric ||
                    (useSubscriptionClashApi && searchState.showTotalTraffic)
                ) {
                    NetSpeedDetailsMiuixCurrentSpeedSection(
                        speedState = speedState,
                        trendState = trendState,
                        showTotalTraffic = useSubscriptionClashApi && searchState.showTotalTraffic,
                        showUploadMetric = searchState.showUploadMetric,
                        showDownloadMetric = searchState.showDownloadMetric
                    )
                }
                if (searchState.showTrend) {
                    NetSpeedDetailsMiuixTrendSection(trendState = trendState)
                }
                if (useSubscriptionClashApi) {
                    NetSpeedDetailsMiuixConnectionsSection(
                        connections = filteredConnections,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            } else {
                HomeNetSpeedSearchEmptyMiuix()
            }
        }
    }
    if (showApiConfigDialog) {
        HomeApiConfigMiuixDialog(
            apiStatus = apiStatus.toDisplayState(),
            onDismissRequest = { showApiConfigDialog = false }
        )
    }
}

@Composable
fun SubscriptionDetailsMiuixScreen(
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
    embeddedTopPadding: Dp = 0.dp,
    embeddedRefreshTopPadding: Dp = 0.dp,
    embeddedHorizontalPadding: Dp = 12.dp,
    embeddedScrollModifier: Modifier = Modifier,
    bottomPadding: Dp = 0.dp,
    onPanelActions: ((@Composable RowScope.() -> Unit) -> Unit)? = null,
    onPanelTopExtra: ((@Composable () -> Unit) -> Unit)? = null,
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
            MiuixIconButton(onClick = { showApiConfigDialog = true }) {
                MiuixIcon(
                    imageVector = MiuixIcons.Settings,
                    contentDescription = stringResource(R.string.home_api_config_title)
                )
            }
        }
        if (showModeToggle) {
            MiuixIconButton(onClick = { onUseSubscriptionClashApiChange(!useSubscriptionClashApi) }) {
                HomeDetailMiuixToggleActionIcon(
                    imageVector = MiuixIcons.Link,
                    checked = useSubscriptionClashApi
                )
            }
        }
        if (showSubscriptionManagementAction) {
            MiuixIconButton(onClick = onOpenSubscriptionManagement) {
                MiuixIcon(
                    imageVector = MiuixIcons.Settings,
                    contentDescription = stringResource(R.string.tools_subscription_management_title)
                )
            }
        }
    }
    val topExtraContent: @Composable () -> Unit = {
        if (showApiLinkedTabs) {
            ApiLinkedPagesMiuixTabs(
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

    HomeDetailMiuixScreenFrame(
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
                HomeApiUnavailableMiuixCard()
            }

            subscriptionCards.isEmpty() && useSubscriptionClashApi -> {
                HomeApiUnavailableMiuixCard()
            }

            subscriptionCards.isEmpty() -> {
                SubscriptionDetailsMiuixEmptyCard(
                    title = stringResource(R.string.subscription_detail_empty),
                    subtitle = stringResource(R.string.subscription_detail_empty_hint)
                )
            }

            else -> {
                subscriptionCards.forEach { card ->
                    SubscriptionDetailsMiuixCard(
                        card = card,
                        isRefreshing = refreshingUrls.contains(card.url),
                        onClick = if (useSubscriptionClashApi && card.nodes.isNotEmpty()) {
                            { selectedSubscriptionUrl = card.url }
                        } else {
                            null
                        },
                        onRefresh = {
                            if (refreshingUrls.contains(card.url)) return@SubscriptionDetailsMiuixCard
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
        HomeApiConfigMiuixDialog(
            apiStatus = apiStatus.toDisplayState(),
            onDismissRequest = { showApiConfigDialog = false }
        )
    }
    if (selectedSubscriptionCard != null) {
        SubscriptionNodesMiuixDialog(
            card = selectedSubscriptionCard,
            testingProvider = testingProviderUrl == selectedSubscriptionCard.url,
            testingNodeKeys = testingNodeKeys,
            onTestProvider = {
                if (testingProviderUrl != null) return@SubscriptionNodesMiuixDialog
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
                if (nodeKey in testingNodeKeys) return@SubscriptionNodesMiuixDialog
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
private fun HomeDetailMiuixToggleActionIcon(
    imageVector: ImageVector,
    checked: Boolean
) {
    MiuixIcon(
        imageVector = imageVector,
        contentDescription = null,
        tint = if (checked) {
            MiuixTheme.colorScheme.primary
        } else {
            MiuixTheme.colorScheme.onSurface
        }
    )
}

@Composable
private fun HomeApiConfigMiuixCard(
    apiStatus: HomeApiConfigDisplayState
) {
    MiuixCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            MiuixText(
                text = stringResource(R.string.home_api_config_title),
                color = MiuixTheme.colorScheme.onSurface,
                fontWeight = FontWeight.SemiBold,
                fontSize = 15.sp
            )
            HomeApiConfigMiuixRow(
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
            HomeApiConfigMiuixRow(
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
private fun HomeApiConfigMiuixDialog(
    apiStatus: HomeApiConfigDisplayState,
    onDismissRequest: () -> Unit
) {
    WindowDialog(
        show = true,
        title = stringResource(R.string.home_api_config_title),
        onDismissRequest = onDismissRequest
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            HomeApiConfigMiuixCard(apiStatus = apiStatus)
            TextButton(
                text = stringResource(android.R.string.ok),
                onClick = onDismissRequest,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.textButtonColorsPrimary()
            )
        }
    }
}

@Composable
private fun HomeApiConfigMiuixRow(
    label: String,
    value: String,
    obscurable: Boolean,
    revealKey: String
) {
    ApiConfigMiuixValueRow(
        label = label,
        value = value,
        obscurable = obscurable,
        revealKey = revealKey,
        modifier = Modifier.fillMaxWidth(),
        valueColor = MiuixTheme.colorScheme.onSurface,
        labelWidth = 48.dp
    )
}

@Composable
private fun HomeDetailMiuixScreenFrame(
    title: String,
    onBack: () -> Unit,
    showBackButton: Boolean = true,
    embeddedInApiPanel: Boolean = false,
    embeddedContainerColor: Color? = null,
    embeddedTopPadding: Dp = 0.dp,
    embeddedRefreshTopPadding: Dp = 0.dp,
    embeddedHorizontalPadding: Dp = 12.dp,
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
    val scrollBehavior = MiuixScrollBehavior()
    val pullToRefreshState = rememberPullToRefreshState()
    val pullRefresh = onRefresh?.let {
        rememberPullRefreshBinding(
            externalRefreshing = isRefreshing,
            onRefresh = it
        )
    }
    val refreshTexts = listOf(
        stringResource(R.string.refresh_pulling),
        stringResource(R.string.refresh_release),
        stringResource(R.string.refresh_refresh),
        stringResource(R.string.refresh_complete)
    )
    val enableBlur = LocalEnableBlur.current
    val blurBackdrop = rememberMiuixBlurBackdrop(
        enabled = enableBlur,
        backgroundColor = MiuixTheme.colorScheme.surface
    )
    val blurActive = blurBackdrop != null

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
                            title = title,
                            navigationIcon = {
                                if (showBackButton) {
                                    MiuixIconButton(onClick = onBack) {
                                        MiuixIcon(
                                            imageVector = MiuixIcons.Back,
                                            contentDescription = stringResource(R.string.back)
                                        )
                                    }
                                }
                            },
                            actions = actions,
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
            WindowInsets.systemBars.add(WindowInsets.displayCutout)
                .only(WindowInsetsSides.Horizontal)
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .miuixBlurSource(blurBackdrop)
        ) {
            PullToRefresh(
                modifier = Modifier.fillMaxSize(),
                isRefreshing = if (showRefreshIndicator) {
                    pullRefresh?.isRefreshing ?: isRefreshing
                } else {
                    false
                },
                onRefresh = { pullRefresh?.refresh() ?: onRefresh?.invoke() },
                pullToRefreshState = pullToRefreshState,
                refreshTexts = refreshTexts,
                contentPadding = if (embeddedInApiPanel) {
                    PaddingValues(top = embeddedRefreshTopPadding)
                } else {
                    paddingValues
                }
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
                        top = embeddedTopPadding,
                        bottom = paddingValues.calculateBottomPadding() + bottomPadding
                    )
                } else {
                    paddingValues
                },
                verticalArrangement = Arrangement.spacedBy(12.dp),
                overscrollEffect = null
            ) {
                item {
                    Column(
                        modifier = Modifier.padding(vertical = 12.dp),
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
private fun NetSpeedDetailsMiuixCurrentSpeedSection(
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
            NetSpeedDetailsMiuixTotalTrafficRow(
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
                    NetSpeedDetailsMiuixMetricCard(
                        state = metric,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun HomeNetSpeedApiSearchFieldMiuix(
    visible: Boolean,
    query: String,
    onQueryChange: (String) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = visible,
        enter = expandVertically() + fadeIn(),
        exit = shrinkVertically() + fadeOut()
    ) {
        InputField(
            query = query,
            onQueryChange = onQueryChange,
            onSearch = {},
            expanded = true,
            onExpandedChange = { expanded ->
                if (!expanded) onDismiss()
            },
            modifier = modifier,
            label = stringResource(R.string.net_speed_api_search_hint)
        )
    }
}

@Composable
private fun HomeNetSpeedSearchEmptyMiuix() {
    MiuixEmptyStateCard(title = stringResource(R.string.home_detail_search_no_results))
}

@Composable
private fun HomeApiUnavailableMiuixCard() {
    SubscriptionDetailsMiuixEmptyCard(
        title = apiPanelUnavailableTitle(),
        subtitle = apiPanelUnavailableHint()
    )
}

@Composable
private fun NetSpeedDetailsMiuixTotalTrafficRow(
    uploadTraffic: String,
    downloadTraffic: String,
    modifier: Modifier = Modifier
) {
    val uploadColor = netSpeedMiuixAccentColor(NetSpeedDirection.Upload)
    val downloadColor = netSpeedMiuixAccentColor(NetSpeedDirection.Download)
    val dividerColor = MiuixTheme.colorScheme.onSurfaceVariantSummary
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
    MiuixCard(modifier = modifier) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            MiuixText(
                text = stringResource(R.string.home_net_speed_total_traffic),
                modifier = Modifier.weight(1f),
                color = MiuixTheme.colorScheme.onSurface,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold
            )
            MiuixText(
                text = summaryText,
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun NetSpeedDetailsMiuixMetricCard(
    state: NetSpeedMetricState,
    modifier: Modifier = Modifier
) {
    val accentColor = netSpeedMiuixAccentColor(state.direction)
    MiuixCard(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 15.dp),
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
                    MiuixIcon(
                        imageVector = state.icon,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    MiuixText(
                        text = state.label,
                        color = MiuixTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 15.sp
                    )
                    MiuixText(
                        text = stringResource(R.string.net_speed_metric_current),
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        fontSize = 12.sp
                    )
                }
            }

            MiuixText(
                text = state.value,
                color = accentColor,
                fontWeight = FontWeight.SemiBold,
                fontSize = 24.sp,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun NetSpeedDetailsMiuixTrendSection(
    trendState: NetSpeedTrendState,
    modifier: Modifier = Modifier
) {
    val downloadColor = netSpeedMiuixAccentColor(NetSpeedDirection.Download)
    val uploadColor = netSpeedMiuixAccentColor(NetSpeedDirection.Upload)
    val dividerColor = MiuixTheme.colorScheme.onSurfaceVariantSummary.copy(alpha = 0.22f)
    val labelColor = MiuixTheme.colorScheme.onSurfaceVariantSummary

    MiuixCard(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 16.dp),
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
                    MiuixText(
                        text = stringResource(R.string.net_speed_chart_title),
                        color = MiuixTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 16.sp
                    )
                    MiuixText(
                        text = stringResource(R.string.net_speed_chart_subtitle),
                        color = labelColor,
                        fontSize = 12.sp
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NetSpeedLegendBadgeMiuix(
                        text = stringResource(R.string.home_net_speed_upload),
                        accentColor = uploadColor
                    )
                    NetSpeedLegendBadgeMiuix(
                        text = stringResource(R.string.home_net_speed_download),
                        accentColor = downloadColor
                    )
                }
            }

            NetSpeedTrendChart(
                state = trendState,
                downloadColor = downloadColor,
                uploadColor = uploadColor,
                markerContainerColor = MiuixTheme.colorScheme.surface,
                markerContentColor = MiuixTheme.colorScheme.onSurface,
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
private fun NetSpeedLegendBadgeMiuix(
    text: String,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .background(
                color = accentColor.copy(alpha = 0.14f),
                shape = RoundedCornerShape(999.dp)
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
        MiuixText(
            text = text,
            color = accentColor,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
private fun NetSpeedConnectionSourceIpFilterMenuMiuix(
    selectedSourceIp: String?,
    sourceIps: List<String>,
    onSourceIpChange: (String?) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        WindowListPopup(
            show = expanded,
            popupPositionProvider = BoxListPopupDefaults.StartMenuPositionProvider,
            alignment = PopupPositionProvider.Align.TopStart,
            onDismissRequest = { expanded = false }
        ) {
            ListPopupColumn {
                DropdownImpl(
                    text = stringResource(R.string.net_speed_connection_filter_all),
                    optionSize = sourceIps.size + 1,
                    isSelected = selectedSourceIp == null,
                    index = 0,
                    onSelectedIndexChange = {
                        onSourceIpChange(null)
                        expanded = false
                    }
                )
                sourceIps.forEachIndexed { index, sourceIp ->
                    DropdownImpl(
                        text = sourceIp,
                        optionSize = sourceIps.size + 1,
                        isSelected = selectedSourceIp == sourceIp,
                        index = index + 1,
                        onSelectedIndexChange = {
                            onSourceIpChange(sourceIp)
                            expanded = false
                        }
                    )
                }
            }
        }
        MiuixIconButton(
            onClick = { expanded = true },
            holdDownState = expanded
        ) {
            MiuixIcon(
                imageVector = MiuixIcons.MiuixFilter,
                contentDescription = stringResource(R.string.net_speed_connection_filter_source_ip),
                tint = if (selectedSourceIp != null) {
                    MiuixTheme.colorScheme.primary
                } else {
                    MiuixTheme.colorScheme.onSurface
                }
            )
        }
    }
}

@Composable
private fun NetSpeedConnectionSortMenuMiuix(
    sortMode: NetSpeedConnectionSortMode,
    reverseSort: Boolean,
    onSortModeChange: (NetSpeedConnectionSortMode) -> Unit,
    onReverseSortChange: (Boolean) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        OverlayCascadingListPopup(
            show = expanded,
            entries = listOf(
                DropdownEntry(
                    items = listOf(
                        DropdownItem(
                            text = stringResource(R.string.net_speed_connection_sort_mode_title),
                            children = NetSpeedConnectionSortMode.entries.map { mode ->
                                DropdownItem(
                                    text = mode.label(),
                                    selected = sortMode == mode,
                                    onClick = { onSortModeChange(mode) }
                                )
                            }
                        ),
                        DropdownItem(
                            text = stringResource(R.string.net_speed_connection_sort_reverse),
                            selected = reverseSort,
                            onClick = { onReverseSortChange(!reverseSort) }
                        )
                    )
                )
            ),
            popupPositionProvider = BoxListPopupDefaults.MenuPositionProvider,
            alignment = PopupPositionProvider.Align.TopEnd,
            onDismissRequest = { expanded = false }
        )
        MiuixIconButton(
            onClick = { expanded = true },
            holdDownState = expanded
        ) {
            MiuixIcon(
                imageVector = MiuixIcons.Sort,
                contentDescription = stringResource(R.string.net_speed_connection_sort_title),
                tint = MiuixTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun NetSpeedDetailsMiuixConnectionsSection(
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
            MiuixText(
                text = stringResource(R.string.home_net_speed_connections_title),
                color = MiuixTheme.colorScheme.onSurface,
                fontWeight = FontWeight.SemiBold,
                fontSize = 16.sp,
                modifier = Modifier.weight(1f)
            )
            MiuixText(
                text = connections.size.toString(),
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                fontSize = 13.sp
            )
            MiuixIconButton(
                onClick = {
                    if (closingConnectionId != null || closingVisibleConnections || connections.isEmpty()) return@MiuixIconButton
                    pendingCloseVisibleConnections = connections.toList()
                },
                enabled = connections.isNotEmpty() && !closingVisibleConnections && closingConnectionId == null
            ) {
                if (closingVisibleConnections) {
                    InfiniteProgressIndicator(
                        color = MiuixTheme.colorScheme.primary,
                        size = 18.dp,
                        strokeWidth = 1.7.dp,
                        orbitingDotSize = 1.7.dp
                    )
                } else {
                    MiuixIcon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.net_speed_connection_close_visible),
                        tint = MiuixTheme.colorScheme.onSurfaceVariantSummary
                    )
                }
            }
        }
        if (connections.isEmpty()) {
            MiuixCard {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 16.dp)
                ) {
                    MiuixText(
                        text = stringResource(R.string.home_net_speed_connections_empty),
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        fontSize = 13.sp
                    )
                }
            }
        } else {
            connections.forEach { connection ->
                NetSpeedConnectionCardMiuix(
                    connection = connection,
                    proxyGroups = proxyGroups,
                    onClick = { selectedConnection = connection }
                )
            }
        }
    }
    NetSpeedConnectionDetailDialogMiuix(
        connection = selectedConnection,
        proxyGroups = proxyGroups,
        proxyGroupsLoading = proxyGroupsLoading,
        isClosingConnection = selectedConnection?.id == closingConnectionId,
        onOpenProxyGroup = { selectingGroup = it },
        onCloseConnection = { connection ->
            if (closingConnectionId != null) return@NetSpeedConnectionDetailDialogMiuix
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
    NetSpeedCloseVisibleConnectionsDialogMiuix(
        connections = pendingCloseVisibleConnections,
        isClosing = closingVisibleConnections,
        onConfirm = { targetConnections ->
            if (closingConnectionId != null || closingVisibleConnections || targetConnections.isEmpty()) {
                return@NetSpeedCloseVisibleConnectionsDialogMiuix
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
    NetSpeedProxyGroupSelectDialogMiuix(
        group = selectingGroup?.let { selected ->
            proxyGroups.firstOrNull { it.name == selected.name } ?: selected
        },
        proxyGroups = proxyGroups,
        selectingProxyKey = selectingProxyKey,
        testingGroupName = testingGroupName,
        testingProxyKeys = testingProxyKeys,
        onTestGroup = { group ->
            if (testingGroupName != null || testingProxyKeys.isNotEmpty()) return@NetSpeedProxyGroupSelectDialogMiuix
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
            if (testingGroupName != null || proxyKey in testingProxyKeys) return@NetSpeedProxyGroupSelectDialogMiuix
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
                return@NetSpeedProxyGroupSelectDialogMiuix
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
private fun NetSpeedCloseVisibleConnectionsDialogMiuix(
    connections: List<HomeNetSpeedRepository.ApiConnection>?,
    isClosing: Boolean,
    onConfirm: (List<HomeNetSpeedRepository.ApiConnection>) -> Unit,
    onDismissRequest: () -> Unit
) {
    val targetConnections = connections?.takeIf { it.isNotEmpty() } ?: return
    WindowDialog(
        show = true,
        title = stringResource(R.string.net_speed_connection_close_visible_confirm_title),
        onDismissRequest = {
            if (!isClosing) {
                onDismissRequest()
            }
        }
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            MiuixText(
                text = stringResource(
                    R.string.net_speed_connection_close_visible_confirm_message,
                    targetConnections.size
                ),
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                fontSize = 14.sp
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                TextButton(
                    text = stringResource(android.R.string.cancel),
                    onClick = onDismissRequest,
                    enabled = !isClosing,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(20.dp))
                TextButton(
                    text = if (isClosing) {
                        stringResource(R.string.net_speed_connection_closing)
                    } else {
                        stringResource(R.string.net_speed_connection_close)
                    },
                    onClick = { onConfirm(targetConnections) },
                    enabled = !isClosing,
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.textButtonColors(
                        color = MiuixTheme.colorScheme.error,
                        textColor = MiuixTheme.colorScheme.onError
                    )
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun NetSpeedConnectionCardMiuix(
    connection: HomeNetSpeedRepository.ApiConnection,
    proxyGroups: List<ProxySelectorRepository.ProxyGroup>,
    onClick: () -> Unit
) {
    val policyIconUris = rememberPolicyIconUris()
    val chainSegments = remember(connection.chains, proxyGroups, policyIconUris) {
        connection.netSpeedProxyChainSegments(proxyGroups, policyIconUris)
    }
    val resolvedApp = rememberResolvedConnectionApp(connection)
    MiuixCard {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            NetSpeedConnectionCardHeaderMiuix(connection)
            NetSpeedConnectionRuleRateRowMiuix(connection, resolvedApp)
            NetSpeedConnectionSummaryLineMiuix(
                connection = connection,
                chainSegments = chainSegments
            )
        }
    }
}

@Composable
private fun NetSpeedConnectionRuleRateRowMiuix(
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
            MiuixText(
                text = connection.destinationTypeDisplayText(),
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (appText.isNotBlank()) {
                MiuixText(
                    text = appText,
                    color = MiuixTheme.colorScheme.onSurface,
                    fontSize = 11.sp,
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
            NetSpeedConnectionCompactRateMiuix(
                label = stringResource(R.string.home_net_speed_upload),
                value = connection.uploadText,
                accentColor = netSpeedMiuixAccentColor(NetSpeedDirection.Upload)
            )
            NetSpeedConnectionCompactRateMiuix(
                label = stringResource(R.string.home_net_speed_download),
                value = connection.downloadText,
                accentColor = netSpeedMiuixAccentColor(NetSpeedDirection.Download)
            )
        }
    }
}

@Composable
private fun NetSpeedConnectionCompactRateRowMiuix(
    connection: HomeNetSpeedRepository.ApiConnection,
    uploadColor: Color,
    downloadColor: Color
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        NetSpeedConnectionCompactRateMiuix(
            label = stringResource(R.string.home_net_speed_upload),
            value = connection.uploadText,
            accentColor = uploadColor,
            modifier = Modifier.weight(1f)
        )
        NetSpeedConnectionCompactRateMiuix(
            label = stringResource(R.string.home_net_speed_download),
            value = connection.downloadText,
            accentColor = downloadColor,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun NetSpeedConnectionCompactRateMiuix(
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
        MiuixText(
            text = label,
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            fontSize = 10.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        MiuixText(
            text = connectionDisplayValue(value),
            color = MiuixTheme.colorScheme.onSurface,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun NetSpeedConnectionDetailDialogMiuix(
    connection: HomeNetSpeedRepository.ApiConnection?,
    proxyGroups: List<ProxySelectorRepository.ProxyGroup>,
    proxyGroupsLoading: Boolean,
    isClosingConnection: Boolean,
    onOpenProxyGroup: (ProxySelectorRepository.ProxyGroup) -> Unit,
    onCloseConnection: (HomeNetSpeedRepository.ApiConnection) -> Unit,
    onDismissRequest: () -> Unit
) {
    if (connection == null) return
    val policyIconUris = rememberPolicyIconUris()
    val chainSegments = remember(connection.chains, proxyGroups, policyIconUris) {
        connection.netSpeedProxyChainSegments(proxyGroups, policyIconUris)
    }
    val resolvedApp = rememberResolvedConnectionApp(connection)
    WindowDialog(
        show = true,
        title = connection.title,
        summary = connection.startedText,
        onDismissRequest = {
            if (!isClosingConnection) {
                onDismissRequest()
            }
        }
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(0.dp)
        ) {
            MiuixDialogScrollableContent {
                NetSpeedConnectionMiuixSection(
                    rows = emptyList(),
                    leadingContent = { NetSpeedConnectionTrafficOverviewMiuix(connection) }
                )
                NetSpeedConnectionMiuixSection(
                    rows = listOf(
                        stringResource(R.string.net_speed_connection_source) to connection.sourceText,
                        stringResource(R.string.net_speed_connection_destination) to connection.destinationText,
                        stringResource(R.string.net_speed_connection_host) to connection.destinationHost,
                        stringResource(R.string.net_speed_connection_sniff_host) to connection.sniffHost,
                        stringResource(R.string.net_speed_connection_remote_destination) to connection.remoteDestination,
                        stringResource(R.string.net_speed_connection_destination_type) to connection.destinationType
                    )
                )
                NetSpeedConnectionMiuixSection(
                    rows = listOf(
                        stringResource(R.string.net_speed_connection_network) to connection.network.uppercase(),
                        stringResource(R.string.net_speed_connection_type) to connection.connectionType,
                        stringResource(R.string.net_speed_connection_rule) to connection.ruleLabel
                    )
                )
                NetSpeedConnectionMiuixSection(
                    rows = listOf(
                        stringResource(R.string.net_speed_connection_inbound_name) to connection.inboundName,
                        stringResource(R.string.net_speed_connection_inbound_user) to connection.inboundUser,
                        stringResource(R.string.net_speed_connection_inbound_port) to connection.inboundPort
                    )
                )
                NetSpeedConnectionMiuixSection(
                    rows = listOf(
                        stringResource(R.string.net_speed_connection_process) to connection.processDisplayName(),
                        stringResource(R.string.net_speed_connection_process_path) to connection.processPathDisplay(),
                        stringResource(R.string.net_speed_connection_uid) to connection.uid,
                        "ID" to connection.id
                    ),
                    leadingContent = resolvedApp?.let { { NetSpeedConnectionAppIdentityRowMiuix(it) } }
                )
                NetSpeedConnectionMiuixSection(
                    rows = emptyList(),
                    leadingContent = {
                        if (proxyGroupsLoading) {
                            NetSpeedConnectionChainLoadingMiuix()
                        } else {
                            NetSpeedConnectionProxyChainMiuix(
                                segments = chainSegments,
                                fallbackText = connection.chainsText,
                                onOpenProxyGroup = onOpenProxyGroup
                            )
                        }
                    }
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                TextButton(
                    text = if (isClosingConnection) {
                        stringResource(R.string.net_speed_connection_closing)
                    } else {
                        stringResource(R.string.net_speed_connection_close)
                    },
                    onClick = { onCloseConnection(connection) },
                    enabled = !isClosingConnection && connection.id.isNotBlank(),
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.textButtonColors(
                        color = MiuixTheme.colorScheme.error,
                        textColor = MiuixTheme.colorScheme.onError
                    )
                )
                Spacer(modifier = Modifier.width(20.dp))
                TextButton(
                    text = stringResource(android.R.string.ok),
                    onClick = onDismissRequest,
                    enabled = !isClosingConnection,
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.textButtonColorsPrimary()
                )
            }
        }
    }
}

@Composable
private fun NetSpeedConnectionProxyChainMiuix(
    segments: List<NetSpeedProxyChainSegment>,
    fallbackText: String,
    onOpenProxyGroup: (ProxySelectorRepository.ProxyGroup) -> Unit
) {
    if (segments.isEmpty()) {
        MiuixText(
            text = connectionDisplayValue(fallbackText),
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            fontSize = 12.sp,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis
        )
        return
    }
    Column(modifier = Modifier.fillMaxWidth()) {
        segments.forEachIndexed { index, segment ->
            NetSpeedConnectionProxyChainRowMiuix(
                segment = segment,
                showSummary = index < segments.lastIndex,
                onOpenProxyGroup = onOpenProxyGroup
            )
        }
    }
}

@Composable
private fun NetSpeedConnectionProxyChainRowMiuix(
    segment: NetSpeedProxyChainSegment,
    showSummary: Boolean,
    onOpenProxyGroup: (ProxySelectorRepository.ProxyGroup) -> Unit
) {
    val group = segment.group
    val selectableGroup = segment.selectableGroup
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = selectableGroup != null) {
                selectableGroup?.let(onOpenProxyGroup)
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
                color = if (selectableGroup != null) MiuixTheme.colorScheme.primary else MiuixTheme.colorScheme.onSurface,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (showSummary) {
                MiuixText(
                    text = if (group != null) group.netSpeedProxySummaryMiuix() else segment.name,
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
private fun ProxySelectorRepository.ProxyGroup.netSpeedProxySummaryMiuix(): String {
    return listOf(
        type,
        now?.takeIf { it.isNotBlank() }
    )
        .filterNotNull()
        .filter { it.isNotBlank() }
        .joinToString(" · ")
        .ifBlank { "--" }
}

@Composable
private fun NetSpeedConnectionMiuixSection(
    rows: List<Pair<String, String>>,
    leadingContent: (@Composable ColumnScope.() -> Unit)? = null
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 2.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        MiuixCard(
            modifier = Modifier.fillMaxWidth(),
            colors = MiuixPopupDefaults.cardColors()
        ) {
            leadingContent?.invoke(this)
            NetSpeedConnectionDetailRowsMiuix(rows)
        }
    }
}

@Composable
private fun NetSpeedConnectionChainLoadingMiuix() {
    Row(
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
private fun NetSpeedConnectionTrafficOverviewMiuix(
    connection: HomeNetSpeedRepository.ApiConnection
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        NetSpeedConnectionTrafficMetricMiuix(
            label = stringResource(R.string.home_net_speed_upload),
            speed = connection.uploadText,
            total = connection.totalUploadText,
            accentColor = netSpeedMiuixAccentColor(NetSpeedDirection.Upload),
            modifier = Modifier.weight(1f)
        )
        Box(
            modifier = Modifier
                .height(42.dp)
                .width(1.dp)
                .background(MiuixTheme.colorScheme.dividerLine.copy(alpha = 0.65f))
        )
        NetSpeedConnectionTrafficMetricMiuix(
            label = stringResource(R.string.home_net_speed_download),
            speed = connection.downloadText,
            total = connection.totalDownloadText,
            accentColor = netSpeedMiuixAccentColor(NetSpeedDirection.Download),
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun NetSpeedConnectionTrafficMetricMiuix(
    label: String,
    speed: String,
    total: String,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(3.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        MiuixText(
            text = label,
            modifier = Modifier.fillMaxWidth(),
            color = accentColor,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        MiuixText(
            text = connectionDisplayValue(speed),
            modifier = Modifier.fillMaxWidth(),
            color = MiuixTheme.colorScheme.onSurface,
            fontSize = 17.sp,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        MiuixText(
            text = stringResource(R.string.net_speed_connection_total_format, connectionDisplayValue(total)),
            modifier = Modifier.fillMaxWidth(),
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            fontSize = 11.sp,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun NetSpeedProxyGroupSelectDialogMiuix(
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
    WindowDialog(
        show = true,
        title = group.name,
        summary = buildString {
            append(group.type)
            group.now?.takeIf { it.isNotBlank() }?.let {
                append(" · ")
                append(it)
            }
            append(" · ")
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
            MiuixDialogActionStrip(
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
                            busy = selectingProxyKey == proxyKey ||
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
            TextButton(
                text = stringResource(android.R.string.cancel),
                onClick = onDismissRequest,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.textButtonColorsPrimary()
            )
        }
    }
}

@Composable
private fun MiuixDialogActionStrip(
    title: String,
    summary: String? = null,
    modifier: Modifier = Modifier,
    action: @Composable RowScope.() -> Unit
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(
                color = MiuixTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.58f),
                shape = RoundedCornerShape(16.dp)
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
private fun NetSpeedConnectionDetailRowsMiuix(
    rows: List<Pair<String, String>>
) {
    val displayRows = rows
        .map { (label, value) -> label to connectionDisplayValue(value) }
        .filter { (_, value) -> value != "-" }
    displayRows.forEach { (label, value) ->
        BasicComponent(
            title = label,
            summary = value,
            insideMargin = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
        )
    }
}

@Composable
private fun NetSpeedConnectionAppIdentityRowMiuix(
    resolvedApp: ResolvedConnectionApp
) {
    val context = LocalContext.current
    val canOpen = remember(resolvedApp.packageName) {
        resolvedApp.canOpenDetails && canOpenApplicationDetails(context, resolvedApp.packageName)
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = canOpen) { openApplicationDetails(context, resolvedApp.packageName) }
            .padding(horizontal = 14.dp, vertical = 12.dp),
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
                MiuixText(
                    text = resolvedApp.label,
                    color = MiuixTheme.colorScheme.onSurface,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!resolvedApp.label.equals(resolvedApp.packageName, ignoreCase = true)) {
                    MiuixText(
                        text = resolvedApp.packageName,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
    }
}

@Composable
private fun NetSpeedConnectionCardHeaderMiuix(connection: HomeNetSpeedRepository.ApiConnection) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        MiuixText(
            text = connection.title,
            color = MiuixTheme.colorScheme.onSurface,
            fontWeight = FontWeight.SemiBold,
            fontSize = 16.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        NetSpeedTrailingBadgeMiuix(connection.startedText)
    }
}

@Composable
private fun NetSpeedConnectionRateGridMiuix(
    connection: HomeNetSpeedRepository.ApiConnection,
    uploadColor: Color,
    downloadColor: Color
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        NetSpeedConnectionRateTileMiuix(
            label = stringResource(R.string.home_net_speed_upload),
            value = connection.uploadText,
            total = connection.totalUploadText,
            accentColor = uploadColor,
            modifier = Modifier.weight(1f)
        )
        NetSpeedConnectionRateTileMiuix(
            label = stringResource(R.string.home_net_speed_download),
            value = connection.downloadText,
            total = connection.totalDownloadText,
            accentColor = downloadColor,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun NetSpeedConnectionRateTileMiuix(
    label: String,
    value: String,
    total: String,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .background(
                color = accentColor.copy(alpha = 0.12f),
                shape = RoundedCornerShape(16.dp)
            )
            .padding(horizontal = 10.dp, vertical = 9.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        MiuixText(
            text = label,
            color = accentColor,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        MiuixText(
            text = connectionDisplayValue(value),
            color = MiuixTheme.colorScheme.onSurface,
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        MiuixText(
            text = stringResource(R.string.net_speed_connection_total_format, connectionDisplayValue(total)),
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            fontSize = 10.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun NetSpeedConnectionMetaRowMiuix(connection: HomeNetSpeedRepository.ApiConnection) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        NetSpeedConnectionInfoChipMiuix(
            label = stringResource(R.string.net_speed_connection_type),
            value = connection.trafficType
        )
        NetSpeedConnectionInfoChipMiuix(
            label = stringResource(R.string.net_speed_connection_inbound),
            value = connection.inboundLabel
        )
        NetSpeedConnectionInfoChipMiuix(
            label = stringResource(R.string.net_speed_connection_rule),
            value = connection.ruleLabel
        )
    }
}

@Composable
private fun NetSpeedConnectionInfoChipMiuix(
    label: String,
    value: String
) {
    Row(
        modifier = Modifier
            .background(
                color = MiuixTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.85f),
                shape = RoundedCornerShape(8.dp)
            )
            .padding(horizontal = 8.dp, vertical = 5.dp),
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        MiuixText(
            text = label,
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            fontSize = 10.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        MiuixText(
            text = connectionDisplayValue(value),
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun NetSpeedConnectionSummaryLineMiuix(
    connection: HomeNetSpeedRepository.ApiConnection,
    chainSegments: List<NetSpeedProxyChainSegment>
) {
    if (chainSegments.isNotEmpty()) {
        NetSpeedProxyInlineChainMiuix(
            segments = chainSegments,
            modifier = Modifier.fillMaxWidth()
        )
    } else if (connection.chainsText.isNotBlank()) {
        MiuixText(
            text = connection.chainsText,
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            fontSize = 11.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun NetSpeedProxyInlineChainMiuix(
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
        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
        fontSize = 11.sp,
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
private fun NetSpeedConnectionChainsMiuix(text: String) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                color = MiuixTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.48f),
                shape = RoundedCornerShape(10.dp)
            )
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        MiuixText(
            text = stringResource(R.string.net_speed_connection_chains),
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium
        )
        MiuixText(
            text = connectionDisplayValue(text),
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            fontSize = 12.sp,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun NetSpeedConnectionPathMiuix(connection: HomeNetSpeedRepository.ApiConnection) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        NetSpeedConnectionValueBlockMiuix(
            label = stringResource(R.string.net_speed_connection_source),
            value = connection.sourceText
        )
        NetSpeedConnectionValueBlockMiuix(
            label = stringResource(R.string.net_speed_connection_destination),
            value = connection.destinationText
        )
    }
}

@Composable
private fun NetSpeedConnectionValueBlockMiuix(
    label: String,
    value: String
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                color = MiuixTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.48f),
                shape = RoundedCornerShape(10.dp)
            )
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        MiuixText(
            text = label,
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium
        )
        MiuixText(
            text = connectionDisplayValue(value),
            color = MiuixTheme.colorScheme.onSurface,
            fontSize = 12.sp,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun NetSpeedTrailingBadgeMiuix(text: String) {
    Box(
        modifier = Modifier
            .background(
                color = MiuixTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.9f),
                shape = RoundedCornerShape(999.dp)
            )
            .padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
        MiuixText(
            text = text,
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            fontSize = 11.sp,
            maxLines = 1
        )
    }
}

@Composable
private fun SubscriptionDetailsMiuixCard(
    card: SubscriptionDetailCardState,
    isRefreshing: Boolean,
    onClick: (() -> Unit)?,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accentColor = subscriptionMiuixAccentColor(card.progress)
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
                MiuixText(
                    text = card.name,
                    modifier = Modifier.weight(1f),
                    color = MiuixTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 18.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                SubscriptionPercentBadgeMiuix(
                    text = "$remainingPercent%",
                    accentColor = accentColor
                )
                Box(
                    modifier = Modifier.size(36.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (isRefreshing) {
                        InfiniteProgressIndicator(
                            color = MiuixTheme.colorScheme.primary,
                            size = 18.dp,
                            strokeWidth = 1.8.dp,
                            orbitingDotSize = 1.8.dp
                        )
                    } else {
                        MiuixIconButton(onClick = onRefresh) {
                            MiuixIcon(
                                imageVector = MiuixIcons.Refresh,
                                contentDescription = stringResource(R.string.subscription_detail_refresh),
                                tint = MiuixTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                MiuixText(
                    text = stringResource(R.string.subscription_detail_expires, card.expireText),
                    modifier = Modifier.weight(1f),
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    fontSize = 13.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                MiuixText(
                    text = stringResource(R.string.subscription_detail_updated, card.updatedText),
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    fontSize = 13.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SubscriptionDetailsMiuixMetric(
                    value = card.uploadText,
                    label = stringResource(R.string.subscription_detail_upload),
                    highlight = false,
                    modifier = Modifier.weight(1f)
                )
                SubscriptionDetailsMiuixMetric(
                    value = card.downloadText,
                    label = stringResource(R.string.subscription_detail_download),
                    highlight = false,
                    modifier = Modifier.weight(1f)
                )
                SubscriptionDetailsMiuixMetric(
                    value = card.remainingText,
                    label = stringResource(R.string.subscription_detail_remaining),
                    highlight = true,
                    accentColor = accentColor,
                    modifier = Modifier.weight(1f)
                )
            }

            MiuixLinearProgressIndicator(
                progress = card.progress,
                colors = MiuixProgressIndicatorDefaults.progressIndicatorColors(
                    foregroundColor = accentColor,
                    backgroundColor = accentColor.copy(alpha = 0.18f)
                ),
                height = 4.dp
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                MiuixText(
                    text = stringResource(R.string.subscription_detail_used, card.usedText),
                    modifier = Modifier.weight(1f),
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    fontSize = 13.sp
                )
                MiuixText(
                    text = stringResource(R.string.subscription_detail_total, card.totalText),
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    fontSize = 13.sp
                )
            }
        }
    }
    if (onClick != null) {
        MiuixCard(
            modifier = modifier.fillMaxWidth(),
            onClick = onClick,
            showIndication = true,
            pressFeedbackType = PressFeedbackType.Sink,
            content = cardContent
        )
    } else {
        MiuixCard(
            modifier = modifier.fillMaxWidth(),
            content = cardContent
        )
    }
}

@Composable
private fun SubscriptionDetailsMiuixMetric(
    value: String,
    label: String,
    highlight: Boolean,
    modifier: Modifier = Modifier,
    accentColor: Color = MiuixTheme.colorScheme.onSurface
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        MiuixText(
            text = value,
            color = if (highlight) accentColor else MiuixTheme.colorScheme.onSurface,
            fontWeight = FontWeight.SemiBold,
            fontSize = 17.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        MiuixText(
            text = label,
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            fontSize = 12.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun SubscriptionNodesMiuixDialog(
    card: SubscriptionDetailCardState,
    testingProvider: Boolean,
    testingNodeKeys: Set<String>,
    onTestProvider: () -> Unit,
    onTestNode: (HomeSubscriptionRepository.SubscriptionNode) -> Unit,
    onDismissRequest: () -> Unit
) {
    WindowDialog(
        show = true,
        title = card.name,
        summary = stringResource(R.string.subscription_detail_nodes_summary, card.nodes.size),
        onDismissRequest = onDismissRequest
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            MiuixDialogActionStrip(
                title = stringResource(R.string.subscription_detail_nodes_test_all),
                summary = stringResource(R.string.subscription_detail_nodes_summary, card.nodes.size)
            ) {
                MiuixIconButton(
                    onClick = onTestProvider,
                    enabled = card.nodes.isNotEmpty() && !testingProvider
                ) {
                    if (testingProvider) {
                        InfiniteProgressIndicator(
                            color = MiuixTheme.colorScheme.primary,
                            size = 18.dp,
                            strokeWidth = 1.8.dp,
                            orbitingDotSize = 1.8.dp
                        )
                    } else {
                        MiuixIcon(
                            imageVector = MiuixIcons.Refresh,
                            contentDescription = stringResource(R.string.subscription_detail_nodes_test_all)
                        )
                    }
                }
            }
            if (card.nodes.isEmpty()) {
                MiuixText(
                    text = stringResource(R.string.subscription_detail_nodes_empty),
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    fontSize = 13.sp
                )
            } else {
                MiuixDialogLazyContent {
                    items(card.nodes, key = { it.name }) { node ->
                        val nodeKey = "${card.url}\n${node.name}"
                        SubscriptionNodeRowMiuix(
                            node = node,
                            testing = testingProvider || nodeKey in testingNodeKeys,
                            onTestNode = { onTestNode(node) },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
            TextButton(
                text = stringResource(android.R.string.ok),
                onClick = onDismissRequest,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.textButtonColorsPrimary()
            )
        }
    }
}

@Composable
private fun SubscriptionNodeRowMiuix(
    node: HomeSubscriptionRepository.SubscriptionNode,
    testing: Boolean,
    onTestNode: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .background(
                color = MiuixTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.72f),
                shape = RoundedCornerShape(16.dp)
            )
            .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        ProxyInlineIcon(icon = node.icon, size = 18.dp, cornerRadius = 4.dp)
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            MiuixText(
                text = node.name,
                color = MiuixTheme.colorScheme.onSurface,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            MiuixText(
                text = buildSubscriptionNodeSummary(node),
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        MiuixLatencyBadge(
            latencyMs = node.delayMs,
            busy = testing,
            enabled = !testing,
            onClick = onTestNode
        )
    }
}

@Composable
private fun SubscriptionDetailsMiuixEmptyCard(
    title: String,
    subtitle: String?,
    modifier: Modifier = Modifier
) {
    MiuixEmptyStateCard(
        title = title,
        subtitle = subtitle,
        modifier = modifier
    )
}

@Composable
private fun netSpeedMiuixAccentColor(direction: NetSpeedDirection): Color = when (direction) {
    NetSpeedDirection.Download -> MiuixTheme.colorScheme.primary
    NetSpeedDirection.Upload -> if (MiuixTheme.colorScheme.surface.luminance() < 0.5f) {
        Color(0xFF4ADE80)
    } else {
        Color(0xFF1FA35B)
    }
}

@Composable
private fun subscriptionMiuixAccentColor(progress: Float): Color = when {
    progress >= 0.95f -> MiuixTheme.colorScheme.error
    progress >= 0.80f -> if (MiuixTheme.colorScheme.surface.luminance() < 0.5f) {
        Color(0xFFF2C365)
    } else {
        Color(0xFFB7791F)
    }
    else -> MiuixTheme.colorScheme.primary
}

@Composable
private fun SubscriptionPercentBadgeMiuix(
    text: String,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .background(
                color = accentColor.copy(alpha = 0.14f),
                shape = RoundedCornerShape(10.dp)
            )
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        MiuixText(
            text = text,
            color = accentColor,
            fontWeight = FontWeight.SemiBold,
            fontSize = 13.sp
        )
    }
}
