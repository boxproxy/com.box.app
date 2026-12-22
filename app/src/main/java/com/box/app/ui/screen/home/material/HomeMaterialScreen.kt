package com.box.app.ui.screen.home.material
import com.box.app.ui.screen.home.*

import android.widget.Toast
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DoNotDisturbOn
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeFlexibleTopAppBar
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.material3.surfaceColorAtElevation
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.box.app.R
import com.box.app.data.LatencyTargetsRepository
import com.box.app.data.backend.HomeIpRepository
import com.box.app.data.backend.HomeLatencyRepository
import com.box.app.data.backend.HomeNetSpeedRepository
import com.box.app.data.backend.HomePublicIpRepository
import com.box.app.data.backend.HomeServiceControlRepository
import com.box.app.data.backend.HomeSystemDetailsRepository
import com.box.app.data.backend.HomeServiceRepository
import com.box.app.data.backend.HomeSubscriptionRepository
import com.box.app.data.backend.HomeUiPreferencesRepository
import com.box.app.data.backend.ProxySettingsRepository
import com.box.app.data.backend.SubStoreRepository
import com.box.app.ui.component.material.MaterialSegmentedGroup
import com.box.app.ui.component.material.MaterialSegmentedSurface
import com.box.app.ui.component.material.materialMonetCardContainerColor
import com.box.app.ui.component.material.materialMonetPageContainerColor
import com.box.app.ui.component.material.materialMonetTopAppBarBlur
import com.box.app.ui.component.material.materialMonetBlurSource
import kotlinx.coroutines.launch
import java.util.Locale

private fun formatMaterialUptimeText(
    context: android.content.Context,
    minutes: Int?
): String {
    if (minutes == null) return ""
    val days = minutes / 1440
    val hours = (minutes % 1440) / 60
    val mins = minutes % 60
    return when {
        days > 0 -> context.getString(R.string.home_uptime_days_hours_minutes, days, hours, mins)
        hours > 0 -> context.getString(R.string.home_uptime_hours_minutes, hours, mins)
        mins > 0 -> context.getString(R.string.home_uptime_minutes, mins)
        else -> context.getString(R.string.home_uptime_less_than_minute)
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun HomeMaterialScreen(
    bottomPadding: Dp = 0.dp,
    sideRailActive: Boolean = false,
    isPageActive: Boolean = true,
    useNetSpeedClashApi: Boolean = false,
    useSubscriptionClashApi: Boolean = false,
    onOpenProxyConfig: () -> Unit = {},
    onOpenWebUi: () -> Unit = {},
    onOpenSubStore: () -> Unit = {},
    onOpenLatencyTargets: () -> Unit = {},
    onOpenLogViewer: () -> Unit = {},
    onOpenNetSpeedDetails: () -> Unit = {},
    onOpenSubscriptionDetails: () -> Unit = {}
) {
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(rememberTopAppBarState())
    val listState = rememberLazyListState()
    var transitionAction by remember { mutableStateOf<HomeServiceTransitionAction?>(null) }
    var homeIpMode by rememberSaveable {
        mutableStateOf(
            if (HomeUiPreferencesRepository.isLanMode()) {
                MaterialIpMode.Lan
            } else {
                MaterialIpMode.Wan
            }
        )
    }
    var showIpDetailDialog by rememberSaveable { mutableStateOf(false) }
    var showSystemDetailDialog by rememberSaveable { mutableStateOf(false) }
    val context = LocalContext.current
    var systemDetails by remember { mutableStateOf<HomeSystemDetailsRepository.SystemDetails?>(null) }
    var systemDetailsLoading by remember { mutableStateOf(false) }
    var systemDetailsError by remember { mutableStateOf<String?>(null) }
    var coreName by rememberSaveable { mutableStateOf("") }
    var modeName by rememberSaveable { mutableStateOf("") }
    var activeConfigName by rememberSaveable { mutableStateOf("") }
    var serviceActionInFlight by remember { mutableStateOf(false) }
    val latencyTargets by LatencyTargetsRepository.targets.collectAsState()
    val scope = rememberCoroutineScope()
    val serviceActionFailedText = stringResource(R.string.home_service_action_failed)
    val netSpeedState = rememberHomeNetSpeedState(active = isPageActive)
    val serviceState by HomeServiceRepository.state.collectAsState()
    val subStoreInstalled by SubStoreRepository.installedState.collectAsState()
    val lanIpState by HomeIpRepository.state.collectAsState()
    val wanIpStateCache by HomePublicIpRepository.state.collectAsState()
    val latencyRepositoryState by HomeLatencyRepository.state.collectAsState()
    val subscriptionState by HomeSubscriptionRepository.state.collectAsState()
    val serviceInfo = serviceState.info
    val isServiceRunning = serviceInfo.isRunning
    val pidText = serviceInfo.pidText
    val uptimeText = formatMaterialUptimeText(context, serviceInfo.uptimeMinutes)
    var lastSubscriptionApiServiceRunning by remember { mutableStateOf<Boolean?>(null) }

    val statusState = remember(
        isServiceRunning,
        transitionAction,
        coreName,
        modeName,
        activeConfigName,
        pidText,
        uptimeText
    ) {
        when {
            transitionAction != null -> buildPreviewTransitionHomeStatusCardState()
            isServiceRunning -> buildPreviewHomeStatusCardState()
            else -> buildPreviewStoppedHomeStatusCardState()
        }.copy(
            coreName = coreName,
            modeName = modeName,
            activeConfigName = activeConfigName,
            pidText = pidText,
            uptimeText = uptimeText
        )
    }
    val coreNameMap = remember {
        mapOf(
            ProxySettingsRepository.RootProxyCore.Mihomo to R.string.proxy_core_mihomo,
            ProxySettingsRepository.RootProxyCore.SingBox to R.string.proxy_core_sing_box,
            ProxySettingsRepository.RootProxyCore.Xray to R.string.proxy_core_xray,
            ProxySettingsRepository.RootProxyCore.V2fly to R.string.proxy_core_v2fly,
            ProxySettingsRepository.RootProxyCore.Hysteria to R.string.proxy_core_hysteria
        )
    }
    val runModeMap = remember {
        mapOf(
            ProxySettingsRepository.RootProxyRunMode.Tun to R.string.proxy_mode_tun,
            ProxySettingsRepository.RootProxyRunMode.TProxy to R.string.proxy_mode_tproxy,
            ProxySettingsRepository.RootProxyRunMode.Redirect to R.string.proxy_mode_redirect,
            ProxySettingsRepository.RootProxyRunMode.Mixed to R.string.proxy_mode_mixed,
            ProxySettingsRepository.RootProxyRunMode.Enhance to R.string.proxy_mode_enhance
        )
    }
    LaunchedEffect(isPageActive, serviceInfo.pidText) {
        if (!isPageActive) return@LaunchedEffect
        val result = ProxySettingsRepository.loadBasicProxyConfig()
        val data = result.data ?: return@LaunchedEffect
        coreName = context.getString(coreNameMap[data.core] ?: R.string.proxy_core_mihomo)
        modeName = context.getString(runModeMap[data.runMode] ?: R.string.proxy_mode_tun)
        activeConfigName = data.activeConfigName.orEmpty()
    }
    LaunchedEffect(Unit) {
        HomeIpRepository.ensureLoaded()
        HomePublicIpRepository.ensureLoaded()
        HomeSubscriptionRepository.ensureLoaded(useSubscriptionClashApi)
    }
    LaunchedEffect(isPageActive, useNetSpeedClashApi) {
        if (isPageActive) {
            HomeNetSpeedRepository.setUseClashApi(useNetSpeedClashApi)
        }
    }
    LaunchedEffect(isPageActive, useSubscriptionClashApi) {
        if (isPageActive) {
            HomeSubscriptionRepository.ensureLoaded(useSubscriptionClashApi)
        }
    }
    LaunchedEffect(useSubscriptionClashApi) {
        HomeSubscriptionRepository.ensureLoaded(useSubscriptionClashApi)
    }
    LaunchedEffect(isServiceRunning, useSubscriptionClashApi) {
        val previous = lastSubscriptionApiServiceRunning
        lastSubscriptionApiServiceRunning = isServiceRunning
        if (useSubscriptionClashApi && previous != null && previous != isServiceRunning) {
            HomeSubscriptionRepository.refresh(useApiMode = true)
        }
    }
    LaunchedEffect(serviceState, transitionAction, serviceActionInFlight) {
        val action = transitionAction
        if (action != null && !serviceActionInFlight && serviceInfo.isRunning == action.targetRunning) {
            transitionAction = null
        }
    }
    val latencyState = remember(
        latencyRepositoryState,
        latencyTargets
    ) {
        buildMaterialLatencyCardState(
            refreshing = latencyRepositoryState.loading,
            measured = latencyRepositoryState.measured,
            results = latencyRepositoryState.results,
            targets = latencyTargets
        )
    }
    LaunchedEffect(homeIpMode) {
        HomeUiPreferencesRepository.setSavedIpMode(homeIpMode == MaterialIpMode.Lan)
        if (homeIpMode == MaterialIpMode.Lan) {
            HomeIpRepository.ensureLoaded()
        } else {
            HomePublicIpRepository.ensureLoaded()
        }
    }
    LaunchedEffect(showSystemDetailDialog, serviceInfo.pidText) {
        if (!showSystemDetailDialog) return@LaunchedEffect
        systemDetailsLoading = true
        systemDetailsError = null
        systemDetails = null
        val result = HomeSystemDetailsRepository.loadSystemDetails()
        systemDetails = result.data
        systemDetailsError = result.error
        systemDetailsLoading = false
    }

    val overviewMetricsState = remember(
        isServiceRunning,
        homeIpMode,
        lanIpState,
        wanIpStateCache,
        netSpeedState,
        subscriptionState,
        useSubscriptionClashApi
    ) {
        buildPreviewMaterialOverviewMetricsState(
            serviceInfo = serviceInfo,
            ipMode = homeIpMode,
            lanIpInfo = lanIpState.data,
            lanIpLoading = lanIpState.loading,
            wanIpState = wanIpStateCache.data,
            wanIpLoading = wanIpStateCache.loading,
            netSpeedState = netSpeedState,
            subscriptionState = subscriptionState,
            useSubscriptionClashApi = useSubscriptionClashApi
        )
    }
    val topBarInsetsSides = if (sideRailActive) {
        WindowInsetsSides.Top + WindowInsetsSides.End
    } else {
        WindowInsetsSides.Top + WindowInsetsSides.Horizontal
    }
    val contentInsetsSides = if (sideRailActive) {
        WindowInsetsSides.Top + WindowInsetsSides.End
    } else {
        WindowInsetsSides.Top + WindowInsetsSides.Horizontal
    }
    val serviceReloadSuccessText = stringResource(R.string.home_service_reload_success)
    val layoutDirection = LocalLayoutDirection.current

    LaunchedEffect(latencyTargets) {
        HomeLatencyRepository.ensureLoaded(latencyTargets)
    }

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .background(materialMonetPageContainerColor()),
        containerColor = materialMonetPageContainerColor(),
        topBar = {
            LargeFlexibleTopAppBar(
                modifier = Modifier.materialMonetTopAppBarBlur(),
                title = { Text(stringResource(R.string.page_home_title)) },
                colors = com.box.app.ui.component.material.materialMonetTopAppBarColors(),
                windowInsets = WindowInsets.safeDrawing.only(topBarInsetsSides),
                scrollBehavior = scrollBehavior
            )
        },
        contentWindowInsets = WindowInsets.safeDrawing.only(contentInsetsSides)
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .materialMonetBlurSource()
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .nestedScroll(scrollBehavior.nestedScrollConnection)
                    .padding(horizontal = 16.dp),
                state = listState,
                contentPadding = PaddingValues(
                    start = paddingValues.calculateStartPadding(layoutDirection),
                    top = paddingValues.calculateTopPadding(),
                    end = paddingValues.calculateEndPadding(layoutDirection),
                    bottom = paddingValues.calculateBottomPadding()
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
            item {
                HomeMaterialStatusCard(
                    state = statusState,
                    transitionAction = transitionAction,
                    canOpenProxyConfig = statusState.status == HomeServiceStatus.Stopped,
                    onOpenProxyConfig = onOpenProxyConfig
                )
            }
            item {
                HomeMaterialServiceActionsRow(
                    status = statusState.status,
                    transitionAction = transitionAction,
                    onStart = {
                        if (serviceActionInFlight) return@HomeMaterialServiceActionsRow
                        transitionAction = HomeServiceTransitionAction.Start
                        serviceActionInFlight = true
                        scope.launch {
                            val result = HomeServiceControlRepository.startService()
                            if (result.isSuccess) {
                                transitionAction = HomeServiceTransitionAction.Start
                            } else {
                                transitionAction = null
                                Toast.makeText(
                                    context,
                                    result.output.ifBlank { serviceActionFailedText },
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                            serviceActionInFlight = false
                        }
                    },
                    onReload = {
                        if (serviceActionInFlight) return@HomeMaterialServiceActionsRow
                        serviceActionInFlight = true
                        scope.launch {
                            val result = HomeServiceControlRepository.reloadService()
                            if (result.isSuccess) {
                                Toast.makeText(
                                    context,
                                    serviceReloadSuccessText,
                                    Toast.LENGTH_SHORT
                                ).show()
                            } else {
                                Toast.makeText(
                                    context,
                                    result.output.ifBlank { serviceActionFailedText },
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                            serviceActionInFlight = false
                        }
                    },
                    onStop = {
                        if (serviceActionInFlight) return@HomeMaterialServiceActionsRow
                        transitionAction = HomeServiceTransitionAction.Stop
                        serviceActionInFlight = true
                        scope.launch {
                            val result = HomeServiceControlRepository.stopService()
                            if (result.isSuccess) {
                                transitionAction = HomeServiceTransitionAction.Stop
                            } else {
                                transitionAction = null
                                Toast.makeText(
                                    context,
                                    result.output.ifBlank { serviceActionFailedText },
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                            serviceActionInFlight = false
                        }
                    },
                    onRestart = {
                        if (serviceActionInFlight) return@HomeMaterialServiceActionsRow
                        transitionAction = HomeServiceTransitionAction.Restart
                        serviceActionInFlight = true
                        scope.launch {
                            val result = HomeServiceControlRepository.restartService()
                            if (result.isSuccess) {
                                transitionAction = HomeServiceTransitionAction.Restart
                            } else {
                                transitionAction = null
                                Toast.makeText(
                                    context,
                                    result.output.ifBlank { serviceActionFailedText },
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                            serviceActionInFlight = false
                        }
                    }
                )
            }
            item {
                HomeMaterialQuickActionsRow(
                    onOpenWebUi = onOpenWebUi,
                    showSubStore = subStoreInstalled,
                    onOpenSubStore = onOpenSubStore,
                    onOpenLogs = onOpenLogViewer
                )
            }
            item {
                HomeMaterialLatencyCard(
                    state = latencyState,
                    onOpenSettings = onOpenLatencyTargets,
                    onRefresh = {
                        scope.launch { HomeLatencyRepository.refresh(latencyTargets) }
                    }
                )
            }
            item {
                HomeMaterialMetricsGrid(
                    state = overviewMetricsState,
                    onOpenIp = {
                        val nextMode = if (homeIpMode == MaterialIpMode.Wan) {
                            MaterialIpMode.Lan
                        } else {
                            MaterialIpMode.Wan
                        }
                        homeIpMode = nextMode
                        scope.launch {
                            if (nextMode == MaterialIpMode.Lan) {
                                HomeIpRepository.refresh()
                            } else {
                                HomePublicIpRepository.refresh()
                            }
                        }
                    },
                    onOpenIpDetails = {
                        if (overviewMetricsState.ip.mode == MaterialIpMode.Wan) {
                            showIpDetailDialog = true
                        }
                    },
                    onOpenSpeed = onOpenNetSpeedDetails,
                    onOpenSubscription = onOpenSubscriptionDetails,
                    onOpenSystem = {
                        if (overviewMetricsState.system.active) {
                            showSystemDetailDialog = true
                        }
                    }
                )
            }
            item { Spacer(modifier = Modifier.height(12.dp + bottomPadding)) }
            }
        }
    }

    HomeMaterialIpDetailDialog(
        show = showIpDetailDialog,
        state = overviewMetricsState.ip,
        onDismissRequest = { showIpDetailDialog = false }
    )
    HomeMaterialSystemDetailDialog(
        show = showSystemDetailDialog,
        loading = systemDetailsLoading,
        details = systemDetails,
        errorMessage = systemDetailsError,
        onDismissRequest = { showSystemDetailDialog = false }
    )
}

@Composable
@OptIn(ExperimentalFoundationApi::class)
private fun HomeMaterialStatusCard(
    state: HomeStatusCardState,
    transitionAction: HomeServiceTransitionAction?,
    canOpenProxyConfig: Boolean,
    onOpenProxyConfig: () -> Unit
) {
    val containerColor by animateColorAsState(
        targetValue = materialStatusContainerColor(state.status),
        animationSpec = tween(durationMillis = 420),
        label = "material_status_container"
    )
    val contentColor = materialStatusContentColor(state.status)
    val activeTransitionAction = transitionAction ?: HomeServiceTransitionAction.Start
    val runtimeConfigLine = buildHomeRuntimeConfigLine(
        coreName = state.coreName,
        modeName = state.modeName,
        activeConfigName = state.activeConfigName,
        missingConfigText = stringResource(R.string.home_service_config_missing),
        emptyConfigText = stringResource(R.string.home_service_config_open_hint)
    )
    val statusLine = if (state.status == HomeServiceStatus.Transition) {
        stringResource(activeTransitionAction.statusTextRes)
    } else if (state.status == HomeServiceStatus.Running) {
        val uptime = state.uptimeText.ifBlank { stringResource(R.string.home_uptime_placeholder) }
        "${stringResource(statusTextRes(state.status))} · $uptime"
    } else {
        stringResource(statusTextRes(state.status))
    }
    val detailLine = when (state.status) {
        HomeServiceStatus.Running -> runtimeConfigLine.text
        HomeServiceStatus.Transition -> runtimeConfigLine.text
        HomeServiceStatus.Error -> stringResource(R.string.home_error_root_body)
        else -> runtimeConfigLine.text
    }
    val textContent = HomeStatusTextContent(
        statusLine = statusLine,
        detailLine = detailLine,
        runtimeConfigLine = runtimeConfigLine,
        detailIsRuntimeConfig = state.status != HomeServiceStatus.Error
    )
    val bodyColor = contentColor.copy(alpha = 0.82f)
    val iconTint = materialStatusIconTint(state.status)

    Card(
        modifier = Modifier.fillMaxWidth(),
        onClick = {
            if (canOpenProxyConfig) {
                onOpenProxyConfig()
            }
        },
        colors = CardDefaults.cardColors(
            containerColor = containerColor,
            contentColor = contentColor
        ),
        shape = MaterialTheme.shapes.large
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier.size(28.dp),
                contentAlignment = Alignment.Center
            ) {
                AnimatedContent(
                    targetState = state.status,
                    transitionSpec = {
                        fadeIn(animationSpec = tween(220)) togetherWith
                            fadeOut(animationSpec = tween(180))
                    },
                    label = "material_status_icon"
                ) { targetStatus ->
                    Icon(
                        imageVector = materialStatusIcon(targetStatus),
                        contentDescription = null,
                        tint = materialStatusIconTint(targetStatus)
                    )
                }
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                AnimatedContent(
                    targetState = textContent,
                    transitionSpec = {
                        fadeIn(animationSpec = tween(220)) togetherWith
                            fadeOut(animationSpec = tween(180))
                    },
                    label = "material_status_text"
                ) { currentContent ->
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = currentContent.statusLine,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Medium,
                            color = contentColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (!currentContent.detailIsRuntimeConfig || !currentContent.runtimeConfigLine.hasConfigName) {
                            Text(
                                text = currentContent.detailLine,
                                style = MaterialTheme.typography.bodyMedium,
                                color = bodyColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        } else {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "${currentContent.runtimeConfigLine.coreModeText} · ",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = bodyColor,
                                    maxLines = 1,
                                    softWrap = false
                                )
                                Text(
                                    text = currentContent.runtimeConfigLine.configName,
                                    modifier = Modifier
                                        .weight(1f)
                                        .basicMarquee(),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = bodyColor,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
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
private fun HomeMaterialServiceActionsRow(
    status: HomeServiceStatus,
    transitionAction: HomeServiceTransitionAction?,
    onStart: () -> Unit,
    onReload: () -> Unit,
    onStop: () -> Unit,
    onRestart: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = materialMonetCardContainerColor(),
            contentColor = MaterialTheme.colorScheme.onSurface
        ),
        shape = MaterialTheme.shapes.large
    ) {
        when (status) {
            HomeServiceStatus.Running -> {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    HomeMaterialActionSegment(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxSize(),
                        text = stringResource(R.string.home_action_reload),
                        textColor = MaterialTheme.colorScheme.primary,
                        onClick = onReload
                    )
                    HomeMaterialActionDivider()
                    HomeMaterialActionSegment(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxSize(),
                        text = stringResource(R.string.home_action_stop),
                        textColor = MaterialTheme.colorScheme.error,
                        onClick = onStop
                    )
                    HomeMaterialActionDivider()
                    HomeMaterialActionSegment(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxSize(),
                        text = stringResource(R.string.home_action_restart),
                        textColor = materialLatencyColor(MaterialLatencyLevel.Warning),
                        onClick = onRestart
                    )
                }
            }

            HomeServiceStatus.Stopped -> {
                HomeMaterialActionSegment(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    text = stringResource(R.string.home_action_start),
                    textColor = MaterialTheme.colorScheme.primary,
                    onClick = onStart
                )
            }

            HomeServiceStatus.Transition -> {
                HomeMaterialActionSegment(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    text = stringResource(
                        transitionAction?.statusTextRes ?: R.string.home_service_status_transition
                    ),
                    textColor = MaterialTheme.colorScheme.tertiary,
                    enabled = false,
                    showLoading = true
                )
            }

            HomeServiceStatus.Error -> {
                HomeMaterialActionSegment(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    text = stringResource(R.string.home_service_status_error),
                    textColor = MaterialTheme.colorScheme.error,
                    enabled = false
                )
            }
        }
    }
}

@Composable
private fun HomeMaterialActionSegment(
    text: String,
    modifier: Modifier = Modifier,
    textColor: Color = MaterialTheme.colorScheme.onSurface,
    enabled: Boolean = true,
    showLoading: Boolean = false,
    onClick: () -> Unit = {}
) {
    Box(
        modifier = modifier
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (showLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(14.dp),
                    strokeWidth = 1.8.dp,
                    color = textColor.copy(alpha = 0.88f)
                )
                Spacer(modifier = Modifier.width(8.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = if (enabled) textColor else textColor.copy(alpha = 0.46f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun HomeMaterialActionDivider() {
    Box(
        modifier = Modifier
            .height(22.dp)
            .width(1.dp)
            .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
    )
}

@Composable
private fun HomeMaterialQuickActionsRow(
    onOpenWebUi: () -> Unit,
    showSubStore: Boolean,
    onOpenSubStore: () -> Unit,
    onOpenLogs: () -> Unit
) {
    val items = buildList {
        add(
            MaterialQuickActionItem(
                title = stringResource(R.string.home_quick_webui_title),
                subtitle = stringResource(R.string.home_quick_webui_subtitle),
                onClick = onOpenWebUi
            )
        )
        if (showSubStore) {
            add(
                MaterialQuickActionItem(
                    title = stringResource(R.string.home_quick_substore_title),
                    subtitle = stringResource(R.string.home_quick_substore_subtitle),
                    onClick = onOpenSubStore
                )
            )
        }
        add(
            MaterialQuickActionItem(
                title = stringResource(R.string.home_quick_logs_title),
                subtitle = stringResource(R.string.home_quick_logs_subtitle),
                onClick = onOpenLogs
            )
        )
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items.forEach { item ->
            Card(
                modifier = Modifier.weight(1f),
                onClick = item.onClick,
                colors = CardDefaults.cardColors(
                    containerColor = materialMonetCardContainerColor()
                ),
                shape = MaterialTheme.shapes.large
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .padding(horizontal = 14.dp, vertical = 7.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(0.dp)
                    ) {
                        Text(
                            text = item.title,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = item.subtitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeMaterialLatencyCard(
    state: MaterialLatencyCardState,
    onOpenSettings: () -> Unit,
    onRefresh: () -> Unit
) {
    MaterialSegmentedGroup(
        modifier = Modifier.fillMaxWidth(),
        title = stringResource(R.string.home_latency_title),
        titleTrailingContent = {
            Row(
                modifier = Modifier.height(28.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                HomeMaterialLatencyHeaderIconButton(
                    imageVector = Icons.Outlined.Tune,
                    contentDescription = stringResource(R.string.home_latency_settings),
                    onClick = onOpenSettings
                )
                Box(modifier = Modifier.size(28.dp), contentAlignment = Alignment.Center) {
                    if (state.loading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 1.8.dp
                        )
                    } else {
                        HomeMaterialLatencyHeaderIconButton(
                            imageVector = Icons.Outlined.Refresh,
                            contentDescription = stringResource(R.string.home_latency_refresh),
                            onClick = onRefresh
                        )
                    }
                }
            }
        },
        content = listOf {
            MaterialSegmentedSurface(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    state.metrics.forEachIndexed { index, metric ->
                        HomeMaterialLatencyMetricCard(
                            modifier = Modifier.weight(1f),
                            state = metric
                        )
                        if (index != state.metrics.lastIndex) {
                            Box(
                                modifier = Modifier
                                    .width(1.dp)
                                    .height(38.dp)
                                    .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
                            )
                        }
                    }
                }
            }
        }
    )
}

@Composable
private fun HomeMaterialLatencyHeaderIconButton(
    imageVector: ImageVector,
    contentDescription: String,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(28.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = imageVector,
            contentDescription = contentDescription,
            modifier = Modifier.size(20.dp),
            tint = MaterialTheme.colorScheme.primary
        )
    }
}

@Composable
private fun HomeMaterialLatencyMetricCard(
    state: MaterialLatencyMetricState,
    modifier: Modifier = Modifier
) {
    val valueColor by animateColorAsState(
        targetValue = materialLatencyColor(state.level),
        animationSpec = tween(durationMillis = 240),
        label = "material_latency_value_color"
    )
    Column(
        modifier = modifier
            .padding(horizontal = 8.dp, vertical = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Text(
            text = state.label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        AnimatedContent(
            targetState = state.valueKey to state.valueText,
            transitionSpec = {
                (slideInVertically(animationSpec = tween(220)) { it / 2 } +
                    fadeIn(animationSpec = tween(220))) togetherWith
                    (slideOutVertically(animationSpec = tween(220)) { -it / 2 } +
                        fadeOut(animationSpec = tween(180)))
            },
            label = "material_latency_value"
        ) { (_, valueText) ->
            Text(
                text = valueText,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = valueColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun HomeMaterialMetricsGrid(
    state: MaterialOverviewMetricsState,
    onOpenIp: () -> Unit,
    onOpenIpDetails: () -> Unit,
    onOpenSpeed: () -> Unit,
    onOpenSubscription: () -> Unit,
    onOpenSystem: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            HomeMaterialIpCard(
                modifier = Modifier.weight(1f),
                state = state.ip,
                onClick = onOpenIp,
                onOpenDetails = onOpenIpDetails
            )
            HomeMaterialSpeedCard(
                modifier = Modifier.weight(1f),
                state = state.speed,
                onClick = onOpenSpeed
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            HomeMaterialSubscriptionCard(
                modifier = Modifier.weight(1f),
                state = state.subscription,
                onClick = onOpenSubscription
            )
            HomeMaterialSystemCard(
                modifier = Modifier.weight(1f),
                state = state.system,
                onClick = onOpenSystem
            )
        }
    }
}

@Composable
private fun HomeMaterialMetricCardShell(
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        onClick = onClick,
        colors = CardDefaults.cardColors(
            containerColor = materialMonetCardContainerColor()
        ),
        shape = MaterialTheme.shapes.large
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 92.dp)
                .padding(horizontal = 13.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.Top
        ) {
            content()
        }
    }
}

@Composable
private fun HomeMaterialIpCard(
    state: MaterialIpCardState,
    onClick: () -> Unit,
    onOpenDetails: () -> Unit,
    modifier: Modifier = Modifier
) {
    val hasDetails = state.details?.let { it.ipv4 != null || it.ipv6 != null } == true
    val addressText = if (state.isLoading) {
        null
    } else {
        state.addressText.takeUnless { it.isBlank() || it == "-" }
            ?: stringResource(R.string.home_ip_geo_unavailable)
    }
    val detailText = if (state.isLoading) {
        stringResource(R.string.home_ip_loading_detail)
    } else {
        state.detailText.takeUnless { it.isBlank() || it == "-" }
            ?: stringResource(R.string.home_ip_geo_unavailable)
    }
    HomeMaterialMetricCardShell(
        modifier = modifier,
        onClick = onClick
    ) {
        HomeMaterialMetricTitleRow(
            title = stringResource(
                if (state.mode == MaterialIpMode.Wan) {
                    R.string.home_ip_mode_wan
                } else {
                    R.string.home_ip_mode_lan
                }
            ),
            trailingContent = {
                if (state.mode == MaterialIpMode.Wan && !state.isLoading && hasDetails) {
                    HomeMaterialIpDetailActionButton(onClick = onOpenDetails)
                }
            }
        )
        Spacer(modifier = Modifier.height(4.dp))
        Column(
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (state.isLoading) {
                HomeMaterialSpeedSummaryRow(
                    label = "IP",
                    value = stringResource(R.string.home_ip_loading),
                    tint = MaterialTheme.colorScheme.onSurface
                )
            } else {
                HomeMaterialSpeedSummaryRow(
                    label = "IP",
                    value = addressText.orEmpty(),
                    tint = MaterialTheme.colorScheme.onSurface
                )
            }
            HomeMaterialSpeedSummaryRow(
                label = stringResource(
                    if (state.mode == MaterialIpMode.Wan) {
                        R.string.home_ip_geo_field_location
                    } else {
                        R.string.home_ip_interface_label
                    }
                ),
                value = detailText,
                tint = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun HomeMaterialIpDetailActionButton(
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .clickable(onClick = onClick)
            .background(MaterialTheme.colorScheme.primaryContainer)
            .padding(horizontal = 8.dp, vertical = 3.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = stringResource(R.string.home_ip_details_action),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun HomeMaterialIpDetailDialog(
    show: Boolean,
    state: MaterialIpCardState,
    onDismissRequest: () -> Unit
) {
    val details = state.details ?: return
    val scrollState = rememberScrollState()
    if (!show || state.mode != MaterialIpMode.Wan) return

    AlertDialog(
        onDismissRequest = onDismissRequest,
        title = { Text(text = stringResource(R.string.home_ip_geo_sheet_title)) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 320.dp)
                    .verticalScroll(scrollState),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                MaterialSegmentedGroup(
                    modifier = Modifier.fillMaxWidth(),
                    content = listOf(
                        {
                            HomeMaterialIpDetailGroup(
                                title = stringResource(R.string.home_ip_geo_ipv4_title),
                                info = details.ipv4
                            )
                        },
                        {
                            HomeMaterialIpDetailGroup(
                                title = stringResource(R.string.home_ip_geo_ipv6_title),
                                info = details.ipv6
                            )
                        }
                    )
                )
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
private fun HomeMaterialIpDetailGroup(
    title: String,
    info: MaterialIpGeoInfo?
) {
    MaterialSegmentedSurface(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (info == null) {
                Text(
                    text = stringResource(R.string.home_ip_geo_unavailable),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                val locationName = info.country.takeIf { it.isNotBlank() && it != "-" } ?: info.countryCode
                val locationValue = listOf(info.flagEmoji.takeIf { it.isNotBlank() }, locationName)
                    .filterNotNull()
                    .joinToString(" ")
                    .ifBlank { "-" }
                val asnValue = buildString {
                    val asnRaw = info.asn.trim()
                    val orgRaw = info.asnOrganization.trim()
                    val asnPart = if (asnRaw.isBlank() || asnRaw == "-") {
                        ""
                    } else if (asnRaw.startsWith("AS", ignoreCase = true)) {
                        asnRaw
                    } else {
                        "AS$asnRaw"
                    }
                    if (asnPart.isNotBlank()) append(asnPart)
                    if (orgRaw.isNotBlank() && orgRaw != "-") {
                        if (isNotBlank()) append(" ")
                        append(orgRaw)
                    }
                    if (isBlank()) append("-")
                }
                HomeMaterialIpDetailFieldRow(
                    label = stringResource(R.string.home_ip_geo_field_ip),
                    value = info.ip.takeUnless { it.isBlank() || it == "-" }
                        ?: stringResource(R.string.home_ip_geo_unavailable),
                    multilineValue = true
                )
                HomeMaterialIpDetailFieldRow(
                    label = stringResource(R.string.home_ip_geo_field_location),
                    value = locationValue.takeUnless { it.isBlank() || it == "-" }
                        ?: stringResource(R.string.home_ip_geo_unavailable)
                )
                HomeMaterialIpDetailFieldRow(
                    label = stringResource(R.string.home_ip_geo_field_isp),
                    value = info.isp.takeUnless { it.isBlank() || it == "-" }
                        ?: stringResource(R.string.home_ip_geo_unavailable)
                )
                HomeMaterialIpDetailFieldRow(
                    label = stringResource(R.string.home_ip_geo_field_asn),
                    value = asnValue.takeUnless { it.isBlank() || it == "-" }
                        ?: stringResource(R.string.home_ip_geo_unavailable)
                )
            }
        }
    }
}

@Composable
private fun HomeMaterialIpDetailFieldRow(
    label: String,
    value: String,
    multilineValue: Boolean = false
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = if (multilineValue) Alignment.Top else Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.width(70.dp)
        )
        Text(
            text = value.ifBlank { "-" },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = if (multilineValue) Int.MAX_VALUE else 1,
            overflow = if (multilineValue) TextOverflow.Clip else TextOverflow.Ellipsis,
            softWrap = multilineValue,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun HomeMaterialSystemDetailDialog(
    show: Boolean,
    loading: Boolean,
    details: HomeSystemDetailsRepository.SystemDetails?,
    errorMessage: String?,
    onDismissRequest: () -> Unit
) {
    if (!show) return
    val scrollState = rememberScrollState()

    AlertDialog(
        onDismissRequest = onDismissRequest,
        title = { Text(text = stringResource(R.string.home_system_detail_title)) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 320.dp)
                    .verticalScroll(scrollState),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                MaterialSegmentedGroup(
                    modifier = Modifier.fillMaxWidth(),
                    content = listOf(
                        {
                            MaterialSegmentedSurface(modifier = Modifier.fillMaxWidth()) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    if (loading) {
                                        Text(
                                            text = stringResource(R.string.home_system_detail_loading),
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    } else if (details != null) {
                                        HomeMaterialSystemDetailFieldRow(
                                            label = stringResource(R.string.home_system_detail_field_pid),
                                            value = details.pidText
                                        )
                                        HomeMaterialSystemDetailFieldRow(
                                            label = stringResource(R.string.home_system_detail_field_core_version),
                                            value = details.coreVersionText,
                                            multilineValue = true
                                        )
                                        HomeMaterialSystemDetailFieldRow(
                                            label = stringResource(R.string.home_system_detail_field_cpu_affinity),
                                            value = details.cpuAffinityText,
                                            multilineValue = true
                                        )
                                        HomeMaterialSystemDetailFieldRow(
                                            label = stringResource(R.string.home_system_detail_field_current_cpu_thread),
                                            value = details.currentCpuThreadText,
                                            multilineValue = true
                                        )
                                    } else {
                                        Text(
                                            text = errorMessage?.takeIf { it.isNotBlank() }
                                                ?: stringResource(R.string.home_system_detail_unavailable),
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    )
                )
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
private fun HomeMaterialSystemDetailFieldRow(
    label: String,
    value: String,
    multilineValue: Boolean = false
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = if (multilineValue) Alignment.Top else Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.width(118.dp)
        )
        Text(
            text = value.ifBlank { stringResource(R.string.home_ip_geo_unavailable) },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = if (multilineValue) Int.MAX_VALUE else 2,
            overflow = if (multilineValue) TextOverflow.Clip else TextOverflow.Ellipsis,
            softWrap = multilineValue,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun HomeMaterialSpeedCard(
    state: MaterialSpeedCardState,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    HomeMaterialMetricCardShell(
        modifier = modifier,
        onClick = onClick
    ) {
        HomeMaterialMetricTitleRow(title = stringResource(R.string.home_card_net_speed))
        Spacer(modifier = Modifier.height(4.dp))
        Column(
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            HomeMaterialSpeedSummaryRow(
                label = stringResource(R.string.home_net_speed_upload),
                value = if (state.isLoading) stringResource(R.string.home_ip_loading) else state.uploadText,
                tint = MaterialTheme.colorScheme.onSurface
            )
            HomeMaterialSpeedSummaryRow(
                label = stringResource(R.string.home_net_speed_download),
                value = if (state.isLoading) stringResource(R.string.home_ip_loading) else state.downloadText,
                tint = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun HomeMaterialSubscriptionCard(
    state: MaterialSubscriptionCardState,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val hasUsageData = state.usedText != "-" && state.totalText != "-"
    val progressAccentColor = materialSubscriptionAccentColor(state.progress)
    val animatedProgress by animateFloatAsState(
        targetValue = state.progress.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 420),
        label = "material_subscription_progress"
    )
    val remainingText = stringResource(
        R.string.home_subscription_remaining_inline,
        "${((1f - state.progress).coerceIn(0f, 1f) * 100).toInt().coerceIn(0, 100)}%"
    )

    HomeMaterialMetricCardShell(
        modifier = modifier,
        onClick = onClick
    ) {
        HomeMaterialMetricTitleRow(
            title = stringResource(R.string.home_card_subscription),
            trailingText = if (hasUsageData) remainingText else null
        )
        Spacer(modifier = Modifier.height(4.dp))
        if (state.isLoading) {
            HomeMaterialDisabledHint(text = stringResource(R.string.home_ip_loading))
        } else if (hasUsageData) {
            Column(
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                HomeMaterialSystemSummaryRow(
                    label = stringResource(R.string.home_subscription_used_label),
                    valueText = state.usedText
                )
                HomeMaterialSystemSummaryRow(
                    label = stringResource(R.string.home_subscription_total_label),
                    valueText = state.totalText
                )
                LinearProgressIndicator(
                    progress = { animatedProgress },
                    modifier = Modifier.fillMaxWidth(),
                    color = progressAccentColor,
                    trackColor = progressAccentColor.copy(alpha = 0.18f)
                )
            }
        } else {
            HomeMaterialDisabledHint(text = stringResource(R.string.home_subscription_disabled_hint))
        }
    }
}

@Composable
private fun materialSubscriptionAccentColor(progress: Float): Color = when {
    progress >= 0.95f -> MaterialTheme.colorScheme.error
    progress >= 0.80f -> MaterialTheme.colorScheme.tertiary
    else -> MaterialTheme.colorScheme.primary
}

@Composable
private fun materialSystemAccentColor(progress: Float): Color = when {
    progress >= 0.90f -> MaterialTheme.colorScheme.error
    progress >= 0.80f -> MaterialTheme.colorScheme.tertiary
    else -> MaterialTheme.colorScheme.primary
}

@Composable
private fun HomeMaterialSystemCard(
    state: MaterialSystemCardState,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cpuAccentColor = materialSystemAccentColor(state.cpuProgress)
    val animatedCpuProgress by animateFloatAsState(
        targetValue = state.cpuProgress.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 420),
        label = "material_system_cpu_progress"
    )
    HomeMaterialMetricCardShell(
        modifier = modifier,
        onClick = onClick
    ) {
        HomeMaterialMetricTitleRow(title = stringResource(R.string.home_card_system))
        Spacer(modifier = Modifier.height(4.dp))
        if (state.active) {
            Column(
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                HomeMaterialSystemSummaryRow(
                    label = stringResource(R.string.home_memory_label),
                    valueText = state.memoryText
                )
                HomeMaterialSystemSummaryRow(
                    label = stringResource(R.string.home_cpu_label),
                    valueText = state.cpuText
                )
                LinearProgressIndicator(
                    progress = { animatedCpuProgress },
                    modifier = Modifier.fillMaxWidth(),
                    color = cpuAccentColor,
                    trackColor = cpuAccentColor.copy(alpha = 0.18f)
                )
            }
        } else {
            HomeMaterialDisabledHint(text = stringResource(R.string.home_system_disabled_hint))
        }
    }
}

@Composable
private fun HomeMaterialMetricTitleRow(
    title: String,
    trailingText: String? = null,
    trailingContent: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(22.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (!trailingText.isNullOrBlank()) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(materialMonetCardContainerColor())
                    .padding(horizontal = 7.dp, vertical = 2.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = trailingText,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        trailingContent?.invoke()
    }
}

@Composable
private fun HomeMaterialSpeedSummaryRow(
    label: String,
    value: String,
    tint: Color
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = value.ifBlank { "-" },
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = tint,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun HomeMaterialSystemSummaryRow(
    label: String,
    valueText: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = valueText,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun ColumnScope.HomeMaterialDisabledHint(text: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 34.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun materialStatusContainerColor(status: HomeServiceStatus): Color = when (status) {
    HomeServiceStatus.Running -> MaterialTheme.colorScheme.secondaryContainer
    HomeServiceStatus.Error -> MaterialTheme.colorScheme.errorContainer
    HomeServiceStatus.Stopped -> materialMonetCardContainerColor()
    HomeServiceStatus.Transition -> MaterialTheme.colorScheme.tertiaryContainer
}

@Composable
private fun materialStatusContentColor(status: HomeServiceStatus): Color = when (status) {
    HomeServiceStatus.Running -> MaterialTheme.colorScheme.onSecondaryContainer
    HomeServiceStatus.Error -> MaterialTheme.colorScheme.onErrorContainer
    HomeServiceStatus.Stopped -> MaterialTheme.colorScheme.onSurface
    HomeServiceStatus.Transition -> MaterialTheme.colorScheme.onTertiaryContainer
}

@Composable
private fun materialStatusIconTint(status: HomeServiceStatus): Color = when (status) {
    HomeServiceStatus.Running -> MaterialTheme.colorScheme.primary
    HomeServiceStatus.Error -> MaterialTheme.colorScheme.error
    HomeServiceStatus.Stopped -> MaterialTheme.colorScheme.onSurfaceVariant
    HomeServiceStatus.Transition -> MaterialTheme.colorScheme.tertiary
}

private fun materialStatusIcon(status: HomeServiceStatus): ImageVector = when (status) {
    HomeServiceStatus.Running -> Icons.Outlined.CheckCircle
    HomeServiceStatus.Stopped -> Icons.Outlined.DoNotDisturbOn
    HomeServiceStatus.Error -> Icons.Outlined.ErrorOutline
    HomeServiceStatus.Transition -> Icons.Outlined.Sync
}

@Composable
private fun materialLatencyColor(level: MaterialLatencyLevel): Color = when (level) {
    MaterialLatencyLevel.Good -> MaterialTheme.colorScheme.primary
    MaterialLatencyLevel.Warning -> materialLatencyWarnColor()
    MaterialLatencyLevel.Error -> materialLatencyErrorColor()
    MaterialLatencyLevel.Unavailable -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.42f)
    MaterialLatencyLevel.Loading -> MaterialTheme.colorScheme.primary
}

@Composable
private fun materialLatencyWarnColor(): Color {
    return if (MaterialTheme.colorScheme.surface.luminance() < 0.5f) {
        Color(0xFFF2C365)
    } else {
        Color(0xFFB7791F)
    }
}

@Composable
private fun materialLatencyErrorColor(): Color {
    return if (MaterialTheme.colorScheme.surface.luminance() < 0.5f) {
        Color(0xFFFF8A80)
    } else {
        MaterialTheme.colorScheme.error
    }
}

private data class MaterialQuickActionItem(
    val title: String,
    val subtitle: String,
    val onClick: () -> Unit
)

private data class MaterialLatencyCardState(
    val loading: Boolean,
    val metrics: List<MaterialLatencyMetricState>
)

private data class MaterialLatencyMetricState(
    val label: String,
    val valueText: String,
    val valueKey: String,
    val level: MaterialLatencyLevel
)

private enum class MaterialLatencyLevel {
    Good,
    Warning,
    Error,
    Unavailable,
    Loading
}

private data class MaterialOverviewMetricsState(
    val ip: MaterialIpCardState,
    val speed: MaterialSpeedCardState,
    val subscription: MaterialSubscriptionCardState,
    val system: MaterialSystemCardState
)

private data class MaterialIpCardState(
    val mode: MaterialIpMode,
    val addressText: String,
    val detailText: String,
    val isLoading: Boolean = false,
    val details: MaterialIpDetails? = null
)

private data class MaterialIpDetails(
    val ipv4: MaterialIpGeoInfo? = null,
    val ipv6: MaterialIpGeoInfo? = null
)

private data class MaterialIpGeoInfo(
    val ip: String,
    val country: String,
    val countryCode: String,
    val flagEmoji: String,
    val isp: String,
    val asn: String,
    val asnOrganization: String
)

private enum class MaterialIpMode {
    Lan,
    Wan
}

private data class MaterialSpeedCardState(
    val uploadText: String,
    val downloadText: String,
    val isLoading: Boolean = false
)

private data class MaterialSubscriptionCardState(
    val usedText: String,
    val totalText: String,
    val progress: Float,
    val isLoading: Boolean,
    val isApiMode: Boolean
)

private data class MaterialSystemCardState(
    val active: Boolean,
    val cpuText: String,
    val cpuProgress: Float,
    val memoryText: String
)

private fun buildMaterialLatencyCardState(
    refreshing: Boolean,
    measured: Boolean,
    results: List<HomeLatencyRepository.MeasureResult?>,
    targets: List<com.box.app.data.LatencyTarget>
): MaterialLatencyCardState {
    val metrics = List(3) { index ->
        val targetName = targets.getOrNull(index)?.name ?: when (index) {
            0 -> "Baidu"
            1 -> "Cloudflare"
            else -> "Google"
        }
        when (val result = results.getOrNull(index)) {
            is HomeLatencyRepository.MeasureResult.Success -> {
                val valueText = "${result.latencyMs} ms"
                MaterialLatencyMetricState(
                    label = targetName,
                    valueText = valueText,
                    valueKey = result.latencyMs.toString(),
                    level = materialLatencyLevel(result.latencyMs)
                )
            }
            HomeLatencyRepository.MeasureResult.NotAvailable -> MaterialLatencyMetricState(
                label = targetName,
                valueText = "--",
                valueKey = "unavailable",
                level = MaterialLatencyLevel.Unavailable
            )
            null -> MaterialLatencyMetricState(
                label = targetName,
                valueText = if (refreshing || !measured) "..." else "--",
                valueKey = if (refreshing || !measured) "loading" else "unavailable",
                level = if (refreshing || !measured) {
                    MaterialLatencyLevel.Loading
                } else {
                    MaterialLatencyLevel.Unavailable
                }
            )
        }
    }
    return MaterialLatencyCardState(
        loading = refreshing,
        metrics = metrics
    )
}

private fun materialLatencyLevel(latencyMs: Long): MaterialLatencyLevel {
    return when {
        latencyMs >= 500L -> MaterialLatencyLevel.Error
        latencyMs >= 300L -> MaterialLatencyLevel.Warning
        else -> MaterialLatencyLevel.Good
    }
}

private fun buildPreviewMaterialOverviewMetricsState(
    serviceInfo: HomeServiceRepository.ServiceInfo,
    ipMode: MaterialIpMode,
    lanIpInfo: HomeIpRepository.LanIpInfo,
    lanIpLoading: Boolean,
    wanIpState: HomePublicIpRepository.PublicIpState,
    wanIpLoading: Boolean,
    netSpeedState: HomeNetSpeedRepository.NetSpeedState,
    subscriptionState: HomeSubscriptionRepository.SubscriptionState,
    useSubscriptionClashApi: Boolean
): MaterialOverviewMetricsState = MaterialOverviewMetricsState(
    ip = MaterialIpCardState(
        mode = ipMode,
        addressText = if (ipMode == MaterialIpMode.Wan) {
            (wanIpState.ipv4 ?: wanIpState.summary)?.ip ?: "-"
        } else {
            lanIpInfo.ip
        },
        detailText = if (ipMode == MaterialIpMode.Wan) {
            formatMaterialWanRegion(wanIpState.ipv4 ?: wanIpState.summary)
        } else {
            lanIpInfo.iface
        },
        isLoading = if (ipMode == MaterialIpMode.Wan) wanIpLoading else lanIpLoading,
        details = MaterialIpDetails(
            ipv4 = wanIpState.ipv4?.toMaterialIpGeoInfo(),
            ipv6 = wanIpState.ipv6?.toMaterialIpGeoInfo()
        )
    ),
    speed = MaterialSpeedCardState(
        uploadText = netSpeedState.uploadText,
        downloadText = netSpeedState.downloadText,
        isLoading = netSpeedState.loading
    ),
    subscription = buildMaterialSubscriptionCardState(
        subscriptionState = subscriptionState,
        useSubscriptionClashApi = useSubscriptionClashApi
    ),
    system = if (serviceInfo.isRunning) {
        val cpuUsagePercent = serviceInfo.cpuUsagePercent.coerceAtLeast(0f)
        MaterialSystemCardState(
            active = true,
            cpuText = if (cpuUsagePercent > 0f) {
                String.format(Locale.US, "%.1f%%", cpuUsagePercent)
            } else {
                "0.0%"
            },
            cpuProgress = cpuUsagePercent / 100f,
            memoryText = if (serviceInfo.memoryPssMb > 0) {
                "${serviceInfo.memoryPssMb}MB"
            } else {
                "--"
            }
        )
    } else {
        MaterialSystemCardState(
            active = false,
            cpuText = "--",
            cpuProgress = 0f,
            memoryText = "--"
        )
    }
)

private fun buildMaterialSubscriptionCardState(
    subscriptionState: HomeSubscriptionRepository.SubscriptionState,
    useSubscriptionClashApi: Boolean
): MaterialSubscriptionCardState {
    val modeMatches = subscriptionState.useApiMode == useSubscriptionClashApi
    val hasUsageData = modeMatches && subscriptionState.totalBytes > 0L
    return MaterialSubscriptionCardState(
        usedText = if (hasUsageData) {
            HomeSubscriptionRepository.formatBytes(subscriptionState.usedBytes)
        } else {
            "-"
        },
        totalText = if (hasUsageData) {
            HomeSubscriptionRepository.formatBytes(subscriptionState.totalBytes)
        } else {
            "-"
        },
        progress = if (modeMatches) subscriptionState.progress else 0f,
        isLoading = modeMatches &&
            (!subscriptionState.loaded || (subscriptionState.loading && subscriptionState.items.isEmpty())),
        isApiMode = useSubscriptionClashApi
    )
}

private fun formatMaterialWanRegion(info: HomePublicIpRepository.PublicGeoIpInfo?): String {
    if (info == null) return "-"
    val flag = countryCodeToFlagEmoji(info.countryCode)
    return listOf(flag, info.country)
        .filter { it.isNotBlank() && it != "-" }
        .joinToString(" ")
        .ifBlank { "-" }
}

private fun HomePublicIpRepository.PublicGeoIpInfo.toMaterialIpGeoInfo(): MaterialIpGeoInfo {
    return MaterialIpGeoInfo(
        ip = ip,
        country = country,
        countryCode = countryCode,
        flagEmoji = countryCodeToFlagEmoji(countryCode),
        isp = isp,
        asn = asn,
        asnOrganization = asnOrganization
    )
}

private fun countryCodeToFlagEmoji(countryCode: String): String {
    val normalized = countryCode.trim().uppercase(Locale.getDefault())
    if (normalized.length != 2 || normalized.any { !it.isLetter() }) return ""
    val first = Character.codePointAt(normalized, 0) - 'A'.code + 0x1F1E6
    val second = Character.codePointAt(normalized, 1) - 'A'.code + 0x1F1E6
    return String(Character.toChars(first)) + String(Character.toChars(second))
}
