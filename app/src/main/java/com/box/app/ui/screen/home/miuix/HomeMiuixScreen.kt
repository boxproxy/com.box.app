package com.box.app.ui.screen.home.miuix
import com.box.app.ui.screen.home.*

import android.widget.Toast
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.background
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DoNotDisturbOn
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Sync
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.box.app.R
import com.box.app.data.LatencyTargetsRepository
import com.box.app.data.backend.HomeIpRepository
import com.box.app.data.backend.HomeLatencyRepository
import com.box.app.data.backend.HomeNetSpeedRepository
import com.box.app.data.backend.HomePublicIpRepository
import com.box.app.data.backend.HomeServiceControlRepository
import com.box.app.data.backend.HomeServiceRepository
import com.box.app.data.backend.HomeSystemDetailsRepository
import com.box.app.data.backend.HomeSubscriptionRepository
import com.box.app.data.backend.HomeUiPreferencesRepository
import com.box.app.data.backend.ProxySettingsRepository
import com.box.app.data.backend.SubStoreRepository
import com.box.app.ui.component.miuix.MiuixPopupDefaults
import com.box.app.ui.component.miuix.rememberMiuixDialogContentMaxHeight
import com.box.app.ui.theme.LocalEnableBlur
import com.box.app.ui.theme.LocalMiuixAccentColorEnabled
import com.box.app.ui.util.miuixTopBarProgressiveBlur
import com.box.app.ui.util.miuixBlurSource
import com.box.app.ui.util.rememberMiuixBlurBackdrop
import com.box.app.ui.component.miuix.miuixCardClick
import com.box.app.ui.component.miuix.MiuixCard as Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.InfiniteProgressIndicator
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.LinearProgressIndicator
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.ProgressIndicatorDefaults
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.TopAppBar
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.ListView
import top.yukonga.miuix.kmp.icon.extended.Refresh
import top.yukonga.miuix.kmp.icon.extended.Tune
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.MiuixTheme.colorScheme
import top.yukonga.miuix.kmp.utils.PressFeedbackType
import top.yukonga.miuix.kmp.utils.overScrollVertical
import top.yukonga.miuix.kmp.utils.scrollEndHaptic
import top.yukonga.miuix.kmp.window.WindowDialog
import kotlinx.coroutines.launch
import java.util.Locale

private const val HomeForceErrorPreview = false
private fun formatUptimeText(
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

@Composable
fun HomeMiuixScreen(
    bottomPadding: Dp = 0.dp,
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
    val scrollBehavior = MiuixScrollBehavior()
    val listState = rememberLazyListState()
    var transitionAction by remember { mutableStateOf<HomeServiceTransitionAction?>(null) }
    var homeIpMode by rememberSaveable {
        mutableStateOf(
            if (HomeUiPreferencesRepository.isLanMode()) {
                HomeIpMode.Lan
            } else {
                HomeIpMode.Wan
            }
        )
    }
    var showIpDetailDialog by rememberSaveable { mutableStateOf(false) }
    var showSystemDetailDialog by rememberSaveable { mutableStateOf(false) }
    val context = LocalContext.current
    var coreName by rememberSaveable { mutableStateOf("") }
    var systemDetails by remember { mutableStateOf<HomeSystemDetailsRepository.SystemDetails?>(null) }
    var systemDetailsLoading by remember { mutableStateOf(false) }
    var systemDetailsError by remember { mutableStateOf<String?>(null) }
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
    val uptimeText = formatUptimeText(context, serviceInfo.uptimeMinutes)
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
            HomeForceErrorPreview -> buildPreviewErrorHomeStatusCardState()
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
        val data = result.data
        if (data != null) {
            coreName = context.getString(coreNameMap[data.core] ?: R.string.proxy_core_mihomo)
            modeName = context.getString(runModeMap[data.runMode] ?: R.string.proxy_mode_tun)
            activeConfigName = data.activeConfigName.orEmpty()
        }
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
    val latencyState = remember(
        latencyRepositoryState,
        latencyTargets
    ) {
        buildHomeLatencyCardState(
            refreshing = latencyRepositoryState.loading,
            measured = latencyRepositoryState.measured,
            results = latencyRepositoryState.results,
            targets = latencyTargets
        )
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
        buildPreviewHomeOverviewMetricsState(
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
    val enableBlur = LocalEnableBlur.current
    val blurBackdrop = rememberMiuixBlurBackdrop(
        enabled = enableBlur,
        backgroundColor = MiuixTheme.colorScheme.surface
    )
    val blurActive = blurBackdrop != null
    val useThemeAccent = LocalMiuixAccentColorEnabled.current
    val animatedStatusCardColor by animateColorAsState(
        targetValue = miuixStatusContainerColor(
            status = statusState.status,
            useThemeAccent = useThemeAccent
        ),
        animationSpec = tween(durationMillis = 420),
        label = "home_status_card_color"
    )
    val serviceReloadSuccessText = stringResource(R.string.home_service_reload_success)

    LaunchedEffect(homeIpMode) {
        HomeUiPreferencesRepository.setSavedIpMode(homeIpMode == HomeIpMode.Lan)
        if (homeIpMode == HomeIpMode.Lan) {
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

    LaunchedEffect(serviceState, transitionAction, serviceActionInFlight) {
        val action = transitionAction
        if (action != null && !serviceActionInFlight && serviceInfo.isRunning == action.targetRunning) {
            transitionAction = null
        }
    }

    LaunchedEffect(latencyTargets) {
        HomeLatencyRepository.ensureLoaded(latencyTargets)
    }

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .background(MiuixTheme.colorScheme.surface),
        topBar = {
                Box(
                    modifier = Modifier.miuixTopBarProgressiveBlur(
                        backdrop = blurBackdrop
                    )
                ) {
                TopAppBar(
                    color = if (blurActive) Color.Transparent else MiuixTheme.colorScheme.surface,
                    title = stringResource(R.string.page_home_title),
                    scrollBehavior = scrollBehavior
                )
            }
        },
        popupHost = { },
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
                    .padding(horizontal = 12.dp),
                state = listState,
                contentPadding = innerPadding,
                overscrollEffect = null
            ) {
                item {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 12.dp),
                        colors = CardDefaults.defaultColors(
                            color = animatedStatusCardColor,
                            contentColor = colorScheme.onSurface
                        ),
                        pressFeedbackType = PressFeedbackType.Tilt,
                        showIndication = true,
                        onClick = if (statusState.status == HomeServiceStatus.Stopped) {
                            onOpenProxyConfig
                        } else {
                            null
                        }
                    ) {
                        HomeMiuixStatusCardCompact(
                            state = statusState,
                            useThemeAccent = useThemeAccent,
                            transitionAction = transitionAction
                        )
                    }
                }
                item {
                    HomeServiceActionsRow(
                        modifier = Modifier.padding(top = 12.dp),
                        status = statusState.status,
                        transitionAction = transitionAction,
                        onStart = {
                            if (serviceActionInFlight) return@HomeServiceActionsRow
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
                            if (serviceActionInFlight) return@HomeServiceActionsRow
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
                            if (serviceActionInFlight) return@HomeServiceActionsRow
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
                            if (serviceActionInFlight) return@HomeServiceActionsRow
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
                    HomeQuickActionsRow(
                        modifier = Modifier.padding(top = 12.dp),
                        onOpenWebUi = onOpenWebUi,
                        showSubStore = subStoreInstalled,
                        onOpenSubStore = onOpenSubStore,
                        onOpenLogs = onOpenLogViewer
                    )
                }
                item {
                    HomeLatencyCard(
                        modifier = Modifier.padding(top = 12.dp),
                        state = latencyState,
                        onOpenSettings = onOpenLatencyTargets,
                        onRefresh = {
                            scope.launch { HomeLatencyRepository.refresh(latencyTargets) }
                        }
                    )
                }
                item {
                HomeMetricsGrid(
                    modifier = Modifier.padding(top = 12.dp),
                    state = overviewMetricsState,
                    onOpenIp = {
                        val nextMode = if (homeIpMode == HomeIpMode.Wan) {
                            HomeIpMode.Lan
                        } else {
                            HomeIpMode.Wan
                        }
                        homeIpMode = nextMode
                        scope.launch {
                            if (nextMode == HomeIpMode.Lan) {
                                HomeIpRepository.refresh()
                            } else {
                                HomePublicIpRepository.refresh()
                            }
                        }
                    },
                    onOpenIpDetails = {
                        if (overviewMetricsState.ip.mode == HomeIpMode.Wan) {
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
                item {
                    val bottomSpacerHeight = 12.dp + bottomPadding
                    if (bottomSpacerHeight > 0.dp) {
                        Spacer(modifier = Modifier.height(bottomSpacerHeight))
                    }
                }
            }
        }

        HomeIpDetailDialog(
            show = showIpDetailDialog,
            state = overviewMetricsState.ip,
            onDismissRequest = { showIpDetailDialog = false }
        )
        HomeSystemDetailDialog(
            show = showSystemDetailDialog,
            loading = systemDetailsLoading,
            details = systemDetails,
            errorMessage = systemDetailsError,
            onDismissRequest = { showSystemDetailDialog = false }
        )
    }
}

@Composable
private fun HomeServiceActionsRow(
    status: HomeServiceStatus,
    transitionAction: HomeServiceTransitionAction?,
    onStart: () -> Unit,
    onReload: () -> Unit,
    onStop: () -> Unit,
    onRestart: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.defaultColors(
            color = colorScheme.surfaceContainer.copy(alpha = 0.96f),
            contentColor = colorScheme.onSurface
        )
    ) {
        when (status) {
            HomeServiceStatus.Running -> {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    HomeServiceActionSegment(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        text = stringResource(R.string.home_action_reload),
                        textColor = colorScheme.primary,
                        onClick = onReload
                    )
                    HomeServiceActionDivider()
                    HomeServiceActionSegment(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        text = stringResource(R.string.home_action_stop),
                        textColor = colorScheme.error,
                        onClick = onStop
                    )
                    HomeServiceActionDivider()
                    HomeServiceActionSegment(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        text = stringResource(R.string.home_action_restart),
                        textColor = miuixTransitionAccentColor(),
                        onClick = onRestart
                    )
                }
            }

            HomeServiceStatus.Stopped -> {
                HomeServiceActionSegment(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    text = stringResource(R.string.home_action_start),
                    textColor = colorScheme.primary,
                    onClick = onStart
                )
            }

            HomeServiceStatus.Transition -> {
                HomeServiceActionSegment(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    text = stringResource(
                        transitionAction?.statusTextRes ?: R.string.home_service_status_transition
                    ),
                    textColor = miuixTransitionAccentColor(),
                    enabled = false,
                    showLoading = true
                )
            }

            HomeServiceStatus.Error -> {
                HomeServiceActionSegment(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    text = stringResource(R.string.home_service_status_error),
                    textColor = colorScheme.error,
                    enabled = false
                )
            }
        }
    }
}

@Composable
private fun HomeServiceActionSegment(
    text: String,
    modifier: Modifier = Modifier,
    textColor: Color = colorScheme.onSurface,
    enabled: Boolean = true,
    showLoading: Boolean = false,
    onClick: () -> Unit = {}
) {
    Box(
        modifier = modifier
            .miuixCardClick(enabled = enabled, onClick = onClick)
            .padding(horizontal = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (showLoading) {
                InfiniteProgressIndicator(
                    color = textColor.copy(alpha = 0.72f),
                    size = 14.dp,
                    strokeWidth = 1.6.dp,
                    orbitingDotSize = 1.6.dp
                )
                Spacer(modifier = Modifier.width(8.dp))
            }
            Text(
                text = text,
                color = if (enabled) textColor else textColor.copy(alpha = 0.46f),
                fontWeight = FontWeight.SemiBold,
                fontSize = 15.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun HomeServiceActionDivider() {
    Box(
        modifier = Modifier
            .fillMaxHeight(0.42f)
            .width(1.dp)
            .background(colorScheme.outline.copy(alpha = 0.24f))
    )
}

@Composable
private fun miuixSpeedUploadAccentColor(): Color {
    return colorScheme.secondary
}

@Composable
private fun miuixSpeedDownloadAccentColor(): Color {
    return colorScheme.primary
}

@Composable
private fun miuixSubscriptionAccentColor(progress: Float): Color = when {
    progress >= 0.95f -> colorScheme.error
    progress >= 0.80f -> if (colorScheme.surface.luminance() < 0.5f) {
        Color(0xFFF2C365)
    } else {
        Color(0xFFB7791F)
    }
    else -> colorScheme.primary
}

@Composable
private fun miuixSystemCpuAccentColor(progress: Float): Color = when {
    progress >= 0.90f -> colorScheme.error
    progress >= 0.80f -> if (colorScheme.surface.luminance() < 0.5f) {
        Color(0xFFF2C365)
    } else {
        Color(0xFFB7791F)
    }
    else -> colorScheme.primary
}

@Composable
private fun HomeQuickActionsRow(
    modifier: Modifier = Modifier,
    onOpenWebUi: () -> Unit,
    showSubStore: Boolean,
    onOpenSubStore: () -> Unit,
    onOpenLogs: () -> Unit
) {
    val items = buildList {
        add(
            HomeQuickActionItem(
                titleRes = R.string.home_quick_webui_title,
                subtitleRes = R.string.home_quick_webui_subtitle,
                onClick = onOpenWebUi
            )
        )
        if (showSubStore) {
            add(
                HomeQuickActionItem(
                    titleRes = R.string.home_quick_substore_title,
                    subtitleRes = R.string.home_quick_substore_subtitle,
                    onClick = onOpenSubStore
                )
            )
        }
        add(
            HomeQuickActionItem(
                titleRes = R.string.home_quick_logs_title,
                subtitleRes = R.string.home_quick_logs_subtitle,
                onClick = onOpenLogs
            )
        )
    }

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items.forEach { item ->
            HomeQuickActionCard(
                modifier = Modifier.weight(1f),
                title = stringResource(item.titleRes),
                subtitle = stringResource(item.subtitleRes),
                onClick = item.onClick
            )
        }
    }
}

@Composable
private fun HomeQuickActionCard(
    modifier: Modifier = Modifier,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Card(
        modifier = modifier,
        pressFeedbackType = PressFeedbackType.Sink,
        showIndication = true,
        onClick = onClick
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            Column {
                Text(
                    text = title,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = colorScheme.onSurface.copy(alpha = 0.62f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun HomeLatencyCard(
    state: HomeLatencyCardState,
    onOpenSettings: () -> Unit,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(24.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.home_latency_title),
                    color = colorScheme.onSurface,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 16.sp,
                    modifier = Modifier.weight(1f)
                )
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .miuixCardClick(onClick = onOpenSettings),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = MiuixIcons.Tune,
                        contentDescription = stringResource(R.string.home_latency_settings),
                        modifier = Modifier.size(16.dp),
                        tint = colorScheme.onSurfaceVariantSummary
                    )
                }
                Box(
                    modifier = Modifier.size(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (state.loading) {
                        InfiniteProgressIndicator(
                            color = colorScheme.primary,
                            size = 16.dp,
                            strokeWidth = 1.7.dp,
                            orbitingDotSize = 1.7.dp
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .miuixCardClick(onClick = onRefresh),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = MiuixIcons.Refresh,
                                contentDescription = stringResource(R.string.home_latency_refresh),
                                modifier = Modifier.size(16.dp),
                                tint = colorScheme.onSurfaceVariantSummary
                            )
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(7.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                state.metrics.forEachIndexed { index, metric ->
                    HomeLatencyMetric(
                        modifier = Modifier.weight(1f),
                        state = metric
                    )
                        if (index != state.metrics.lastIndex) {
                            Box(
                                modifier = Modifier
                                    .width(1.dp)
                                    .height(36.dp)
                                    .background(colorScheme.outline.copy(alpha = 0.24f))
                            )
                        }
                    }
                }
            }
    }
}

@Composable
private fun HomeLatencyMetric(
    state: HomeLatencyMetricState,
    modifier: Modifier = Modifier
) {
    val accentColor by animateColorAsState(
        targetValue = latencyMetricAccentColor(state.level),
        animationSpec = tween(durationMillis = 240),
        label = "miuix_latency_value_color"
    )

    Column(
        modifier = modifier.height(38.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = state.label,
            color = colorScheme.onSurface.copy(alpha = 0.62f),
            fontWeight = FontWeight.Medium,
            fontSize = 11.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(2.dp))
        AnimatedContent(
            targetState = state.valueKey to state.valueText,
            transitionSpec = {
                (slideInVertically(animationSpec = tween(220)) { it / 2 } +
                    fadeIn(animationSpec = tween(220))) togetherWith
                    (slideOutVertically(animationSpec = tween(220)) { -it / 2 } +
                        fadeOut(animationSpec = tween(180)))
            },
            label = "miuix_latency_value"
        ) { (_, valueText) ->
            Text(
                text = valueText,
                color = accentColor,
                fontWeight = FontWeight.SemiBold,
                fontSize = 15.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun HomeMetricsGrid(
    state: HomeOverviewMetricsState,
    onOpenIp: () -> Unit,
    onOpenIpDetails: () -> Unit,
    onOpenSpeed: () -> Unit,
    onOpenSubscription: () -> Unit,
    onOpenSystem: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            HomeIpMetricCard(
                modifier = Modifier.weight(1f),
                state = state.ip,
                onClick = onOpenIp,
                onOpenDetails = onOpenIpDetails
            )
            HomeSpeedMetricCard(
                modifier = Modifier.weight(1f),
                state = state.speed,
                onClick = onOpenSpeed
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            HomeSubscriptionMetricCard(
                modifier = Modifier.weight(1f),
                state = state.subscription,
                onClick = onOpenSubscription
            )
            HomeSystemMetricCard(
                modifier = Modifier.weight(1f),
                state = state.system,
                onClick = onOpenSystem
            )
        }
    }
}

@Composable
private fun HomeMetricCardShell(
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        pressFeedbackType = PressFeedbackType.Sink,
        showIndication = true,
        onClick = onClick
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .height(102.dp)
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.Top
        ) {
            content()
        }
    }
}

@Composable
private fun HomeIpMetricCard(
    state: HomeIpCardState,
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
    HomeMetricCardShell(
        modifier = modifier,
        onClick = onClick
    ) {
        HomeMetricTitleRow(
            title = stringResource(
                if (state.mode == HomeIpMode.Wan) {
                    R.string.home_ip_mode_wan
                } else {
                    R.string.home_ip_mode_lan
                }
            ),
            trailingContent = {
                if (state.mode == HomeIpMode.Wan && !state.isLoading && hasDetails) {
                    HomeIpDetailActionButton(onClick = onOpenDetails)
                }
            }
        )
        Spacer(modifier = Modifier.height(6.dp))
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            verticalArrangement = Arrangement.Center
        ) {
            if (state.isLoading) {
                HomeSpeedSummaryRow(
                    label = "IP",
                    value = stringResource(R.string.home_ip_loading),
                    tint = colorScheme.onSurface,
                    modifier = Modifier.fillMaxWidth()
                )
            } else {
                HomeSpeedSummaryRow(
                    label = "IP",
                    value = addressText.orEmpty(),
                    tint = colorScheme.onSurface,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            HomeSpeedSummaryRow(
                label = stringResource(
                    if (state.mode == HomeIpMode.Wan) {
                        R.string.home_ip_geo_field_location
                    } else {
                        R.string.home_ip_interface_label
                    }
                ),
                value = detailText,
                tint = colorScheme.onSurface,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun HomeIpDetailActionButton(
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .clip(CircleShape)
            .miuixCardClick(onClick = onClick)
            .background(colorScheme.primary.copy(alpha = 0.14f))
            .padding(horizontal = 9.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = stringResource(R.string.home_ip_details_action),
            color = colorScheme.primary,
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun HomeIpDetailDialog(
    show: Boolean,
    state: HomeIpCardState,
    onDismissRequest: () -> Unit
) {
    val details = state.details ?: return
    val detailContentMaxHeight = rememberMiuixDialogContentMaxHeight()

    WindowDialog(
        show = show && state.mode == HomeIpMode.Wan,
        title = stringResource(R.string.home_ip_geo_sheet_title),
        summary = stringResource(R.string.home_ip_geo_sheet_subtitle),
        onDismissRequest = onDismissRequest
    ) {
        val detailScrollState = rememberScrollState()
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = detailContentMaxHeight),
                    colors = MiuixPopupDefaults.cardColors()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(detailScrollState)
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        HomeIpDetailGroup(
                            title = stringResource(R.string.home_ip_geo_ipv4_title),
                            info = details.ipv4
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(1.dp)
                                .background(colorScheme.onSurface.copy(alpha = 0.08f))
                        )
                        HomeIpDetailGroup(
                            title = stringResource(R.string.home_ip_geo_ipv6_title),
                            info = details.ipv6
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
private fun HomeIpDetailGroup(
    title: String,
    info: HomeIpGeoInfo?
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = title,
            color = colorScheme.onSurfaceVariantSummary,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium
        )
        if (info == null) {
            Text(
                text = stringResource(R.string.home_ip_geo_unavailable),
                color = colorScheme.onSurfaceVariantSummary,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium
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
            HomeIpDetailFieldRow(
                label = stringResource(R.string.home_ip_geo_field_ip),
                value = info.ip.takeUnless { it.isBlank() || it == "-" }
                    ?: stringResource(R.string.home_ip_geo_unavailable),
                multilineValue = true
            )
            HomeIpDetailFieldRow(
                label = stringResource(R.string.home_ip_geo_field_location),
                value = locationValue.takeUnless { it.isBlank() || it == "-" }
                    ?: stringResource(R.string.home_ip_geo_unavailable)
            )
            HomeIpDetailFieldRow(
                label = stringResource(R.string.home_ip_geo_field_isp),
                value = info.isp.takeUnless { it.isBlank() || it == "-" }
                    ?: stringResource(R.string.home_ip_geo_unavailable)
            )
            HomeIpDetailFieldRow(
                label = stringResource(R.string.home_ip_geo_field_asn),
                value = asnValue.takeUnless { it.isBlank() || it == "-" }
                    ?: stringResource(R.string.home_ip_geo_unavailable)
            )
        }
    }
}

@Composable
private fun HomeIpDetailFieldRow(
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
            color = colorScheme.onSurfaceVariantSummary,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.width(70.dp)
        )
        Text(
            text = value.ifBlank { "-" },
            color = colorScheme.onSurface,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            maxLines = if (multilineValue) Int.MAX_VALUE else 1,
            overflow = if (multilineValue) TextOverflow.Clip else TextOverflow.Ellipsis,
            softWrap = multilineValue,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun HomeSystemDetailDialog(
    show: Boolean,
    loading: Boolean,
    details: HomeSystemDetailsRepository.SystemDetails?,
    errorMessage: String?,
    onDismissRequest: () -> Unit
) {
    val detailContentMaxHeight = rememberMiuixDialogContentMaxHeight()
    if (!show) return

    WindowDialog(
        show = true,
        title = stringResource(R.string.home_system_detail_title),
        summary = stringResource(R.string.home_system_detail_subtitle),
        onDismissRequest = onDismissRequest
    ) {
        val detailScrollState = rememberScrollState()
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = detailContentMaxHeight),
                colors = MiuixPopupDefaults.cardColors()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(detailScrollState)
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (loading) {
                        Text(
                            text = stringResource(R.string.home_system_detail_loading),
                            color = colorScheme.onSurfaceVariantSummary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium
                        )
                    } else if (details != null) {
                        HomeSystemDetailFieldRow(
                            label = stringResource(R.string.home_system_detail_field_pid),
                            value = details.pidText
                        )
                        HomeSystemDetailFieldRow(
                            label = stringResource(R.string.home_system_detail_field_core_version),
                            value = details.coreVersionText,
                            multilineValue = true
                        )
                        HomeSystemDetailFieldRow(
                            label = stringResource(R.string.home_system_detail_field_cpu_affinity),
                            value = details.cpuAffinityText,
                            multilineValue = true
                        )
                        HomeSystemDetailFieldRow(
                            label = stringResource(R.string.home_system_detail_field_current_cpu_thread),
                            value = details.currentCpuThreadText,
                            multilineValue = true
                        )
                    } else {
                        Text(
                            text = errorMessage?.takeIf { it.isNotBlank() }
                                ?: stringResource(R.string.home_system_detail_unavailable),
                            color = colorScheme.onSurfaceVariantSummary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium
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
private fun HomeSystemDetailFieldRow(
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
            color = colorScheme.onSurfaceVariantSummary,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.width(118.dp)
        )
        Text(
            text = value.ifBlank { stringResource(R.string.home_ip_geo_unavailable) },
            color = colorScheme.onSurface,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            maxLines = if (multilineValue) Int.MAX_VALUE else 2,
            overflow = if (multilineValue) TextOverflow.Clip else TextOverflow.Ellipsis,
            softWrap = multilineValue,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun HomeSpeedMetricCard(
    state: HomeSpeedCardState,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    HomeMetricCardShell(
        modifier = modifier,
        onClick = onClick
    ) {
        HomeMetricTitleRow(title = stringResource(R.string.home_card_net_speed))
        Spacer(modifier = Modifier.height(6.dp))
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.Center
        ) {
            HomeSpeedSummaryRow(
                label = stringResource(R.string.home_net_speed_upload),
                value = if (state.isLoading) stringResource(R.string.home_ip_loading) else state.uploadText,
                tint = colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(8.dp))
            HomeSpeedSummaryRow(
                label = stringResource(R.string.home_net_speed_download),
                value = if (state.isLoading) stringResource(R.string.home_ip_loading) else state.downloadText,
                tint = colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun HomeSubscriptionMetricCard(
    state: HomeSubscriptionCardState,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val hasUsageData = state.usedText != "-" && state.totalText != "-"
    val remainingProgress = (1f - state.progress).coerceIn(0f, 1f)
    val progressAccentColor = miuixSubscriptionAccentColor(state.progress)
    val animatedProgress by animateFloatAsState(
        targetValue = state.progress.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 420),
        label = "miuix_subscription_progress"
    )
    val remainingText = stringResource(
        R.string.home_subscription_remaining_inline,
        "${(remainingProgress * 100).toInt().coerceIn(0, 100)}%"
    )

    HomeMetricCardShell(
        modifier = modifier,
        onClick = onClick
    ) {
        HomeMetricTitleRow(
            title = stringResource(R.string.home_card_subscription),
            trailingText = if (hasUsageData) remainingText else null
        )
        Spacer(modifier = Modifier.height(6.dp))
        if (state.isLoading) {
            HomeMetricDisabledHint(
                text = stringResource(R.string.home_ip_loading)
            )
        } else if (hasUsageData) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                HomeSystemSummaryRow(
                    label = stringResource(R.string.home_subscription_used_label),
                    valueText = state.usedText
                )
                HomeSystemSummaryRow(
                    label = stringResource(R.string.home_subscription_total_label),
                    valueText = state.totalText
                )
                LinearProgressIndicator(
                    progress = animatedProgress,
                    colors = ProgressIndicatorDefaults.progressIndicatorColors(
                        foregroundColor = progressAccentColor,
                        backgroundColor = progressAccentColor.copy(alpha = 0.18f)
                    ),
                    height = 4.dp
                )
            }
        } else {
            HomeMetricDisabledHint(
                text = stringResource(R.string.home_subscription_disabled_hint)
            )
        }
    }
}

@Composable
private fun HomeSystemMetricCard(
    state: HomeSystemCardState,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cpuAccentColor = miuixSystemCpuAccentColor(state.cpuProgress)
    val animatedCpuProgress by animateFloatAsState(
        targetValue = state.cpuProgress.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 420),
        label = "miuix_system_cpu_progress"
    )

    HomeMetricCardShell(
        modifier = modifier,
        onClick = onClick
    ) {
        HomeMetricTitleRow(title = stringResource(R.string.home_card_system))
        Spacer(modifier = Modifier.height(6.dp))
        if (state.active) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                HomeSystemSummaryRow(
                    label = stringResource(R.string.home_memory_label),
                    valueText = state.memoryText
                )
                HomeSystemSummaryRow(
                    label = stringResource(R.string.home_cpu_label),
                    valueText = state.cpuText
                )
                LinearProgressIndicator(
                    progress = animatedCpuProgress,
                    colors = ProgressIndicatorDefaults.progressIndicatorColors(
                        foregroundColor = cpuAccentColor,
                        backgroundColor = cpuAccentColor.copy(alpha = 0.18f)
                    ),
                    height = 4.dp
                )
            }
        } else {
            HomeMetricDisabledHint(text = stringResource(R.string.home_system_disabled_hint))
        }
    }
}

@Composable
private fun HomeMetricTitleRow(
    title: String,
    trailingText: String? = null,
    trailingContent: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            color = colorScheme.onSurfaceVariantSummary,
            fontWeight = FontWeight.Medium,
            fontSize = 13.sp,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (!trailingText.isNullOrBlank()) {
            Text(
                text = trailingText,
                color = colorScheme.onSurfaceVariantSummary,
                fontWeight = FontWeight.Medium,
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        trailingContent?.invoke()
    }
}

@Composable
private fun HomeSpeedSummaryRow(
    label: String,
    value: String,
    tint: Color,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            color = colorScheme.onSurfaceVariantSummary,
            fontWeight = FontWeight.Medium,
            fontSize = 14.sp,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = value.ifBlank { "-" },
            color = tint,
            fontWeight = FontWeight.SemiBold,
            fontSize = 16.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun HomeSystemSummaryRow(
    label: String,
    valueText: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            color = colorScheme.onSurface.copy(alpha = 0.62f),
            fontWeight = FontWeight.Medium,
            fontSize = 12.sp,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = valueText,
            color = colorScheme.onSurface,
            fontWeight = FontWeight.SemiBold,
            fontSize = 14.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun ColumnScope.HomeMetricDisabledHint(text: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .weight(1f),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = colorScheme.onSurface.copy(alpha = 0.68f),
            fontWeight = FontWeight.Medium,
            fontSize = 13.sp,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun HomeMiuixStatusCardCompact(
    state: HomeStatusCardState,
    useThemeAccent: Boolean,
    transitionAction: HomeServiceTransitionAction?
) {
    val activeTransitionAction = transitionAction ?: HomeServiceTransitionAction.Start
    val statusLabel = when (state.status) {
        HomeServiceStatus.Transition -> stringResource(activeTransitionAction.statusTextRes)
        else -> stringResource(statusTextRes(state.status))
    }
    val runtimeConfigLine = buildHomeRuntimeConfigLine(
        coreName = state.coreName,
        modeName = state.modeName,
        activeConfigName = state.activeConfigName,
        missingConfigText = stringResource(R.string.home_service_config_missing),
        emptyConfigText = stringResource(R.string.home_service_config_open_hint)
    )
    val runtimeCoreModeText = if (runtimeConfigLine.hasConfigName) {
        runtimeConfigLine.coreModeText
    } else {
        runtimeConfigLine.text
    }
    val detailText = when (state.status) {
        HomeServiceStatus.Running -> state.uptimeText
            .ifBlank { stringResource(R.string.home_uptime_placeholder) }
        HomeServiceStatus.Transition -> runtimeCoreModeText
        HomeServiceStatus.Error -> stringResource(R.string.home_error_root_body)
        HomeServiceStatus.Stopped -> runtimeCoreModeText
    }
    val supportingText = when (state.status) {
        HomeServiceStatus.Running -> runtimeCoreModeText
        HomeServiceStatus.Error -> stringResource(R.string.home_error_root_title)
        else -> ""
    }
    val detailIsRuntimeConfig = state.status == HomeServiceStatus.Transition ||
        state.status == HomeServiceStatus.Stopped
    val supportingIsRuntimeConfig = state.status == HomeServiceStatus.Running
    val textColor = colorScheme.onSurface
    val statusColor = if (state.status == HomeServiceStatus.Transition) {
        miuixTransitionAccentColor()
    } else {
        miuixStatusAccentColor(state.status, useThemeAccent)
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(132.dp)
    ) {
        AnimatedContent(
            targetState = state.status,
            transitionSpec = {
                fadeIn(animationSpec = tween(durationMillis = 220)) togetherWith
                    fadeOut(animationSpec = tween(durationMillis = 180))
            },
            label = "home_status_content_compact"
        ) { targetStatus ->
            Box(modifier = Modifier.fillMaxSize()) {
                if (targetStatus != HomeServiceStatus.Transition) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .offset(x = 28.dp, y = 32.dp),
                        contentAlignment = Alignment.BottomEnd
                    ) {
                        Icon(
                            modifier = Modifier.size(126.dp),
                            imageVector = miuixStatusCardIcon(targetStatus),
                            contentDescription = null,
                            tint = miuixStatusAccentColor(
                                status = targetStatus,
                                useThemeAccent = useThemeAccent
                            )
                        )
                    }
                }
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 18.dp, vertical = 10.dp)
                ) {
                    HomeMiuixStatusHeadline(
                        text = statusLabel,
                        color = statusColor
                    )
                    if (targetStatus == HomeServiceStatus.Transition) {
                        HomeMiuixTransitionLoadingLine(
                            text = detailText,
                            textColor = textColor,
                            accentColor = miuixTransitionAccentColor()
                        )
                        HomeMiuixConfigNameMarqueeLine(
                            runtimeConfigLine = runtimeConfigLine,
                            color = textColor,
                            fontWeight = FontWeight.Medium,
                            fontSize = 15.sp,
                            lineHeight = 22.dp
                        )
                        Spacer(modifier = Modifier.weight(1f))
                        HomeMiuixTransitionLoadingBar(
                            accentColor = miuixTransitionAccentColor()
                        )
                    } else {
                        HomeMiuixStatusAnimatedLine(
                            text = detailText,
                            color = textColor,
                            fontWeight = FontWeight.Medium,
                            fontSize = 15.sp,
                            lineHeight = 22.dp
                        )
                        if (supportingText.isNotBlank()) {
                            HomeMiuixStatusAnimatedLine(
                                text = supportingText,
                                color = textColor,
                                fontWeight = FontWeight.Medium,
                                fontSize = 15.sp,
                                lineHeight = 24.dp
                            )
                        }
                        if (runtimeConfigLine.hasConfigName && (supportingIsRuntimeConfig || detailIsRuntimeConfig)) {
                            HomeMiuixConfigNameMarqueeLine(
                                runtimeConfigLine = runtimeConfigLine,
                                color = textColor,
                                fontWeight = FontWeight.Medium,
                                fontSize = 15.sp,
                                lineHeight = 20.dp
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun HomeMiuixStatusCard(
    state: HomeStatusCardState,
    useThemeAccent: Boolean,
    transitionAction: HomeServiceTransitionAction?
) {
    val activeTransitionAction = transitionAction ?: HomeServiceTransitionAction.Start
    val statusLabel = when (state.status) {
        HomeServiceStatus.Transition -> stringResource(activeTransitionAction.statusTextRes)
        else -> stringResource(statusTextRes(state.status))
    }
    val runtimeConfigLine = buildHomeRuntimeConfigLine(
        coreName = state.coreName,
        modeName = state.modeName,
        activeConfigName = state.activeConfigName,
        missingConfigText = stringResource(R.string.home_service_config_missing),
        emptyConfigText = stringResource(R.string.home_service_config_open_hint)
    )
    val runtimeCoreModeText = if (runtimeConfigLine.hasConfigName) {
        runtimeConfigLine.coreModeText
    } else {
        runtimeConfigLine.text
    }
    val detailText = when (state.status) {
        HomeServiceStatus.Running -> state.uptimeText
            .ifBlank { stringResource(R.string.home_uptime_placeholder) }
        HomeServiceStatus.Transition -> runtimeCoreModeText
        HomeServiceStatus.Error -> stringResource(R.string.home_error_root_body)
        else -> ""
    }
    val textColor = colorScheme.onSurface
    val supportingText = when (state.status) {
        HomeServiceStatus.Running -> runtimeCoreModeText
        HomeServiceStatus.Error -> stringResource(R.string.home_error_root_title)
        else -> ""
    }
    val detailIsRuntimeConfig = state.status == HomeServiceStatus.Transition
    val supportingIsRuntimeConfig = state.status == HomeServiceStatus.Running
    val statusColor = if (state.status == HomeServiceStatus.Transition) {
        miuixTransitionAccentColor()
    } else {
        miuixStatusAccentColor(state.status, useThemeAccent)
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(132.dp)
    ) {
        AnimatedContent(
            targetState = state.status,
            transitionSpec = {
                fadeIn(animationSpec = tween(durationMillis = 220)) togetherWith
                    fadeOut(animationSpec = tween(durationMillis = 180))
            },
            label = "home_status_content"
        ) { targetStatus ->
            Box(modifier = Modifier.fillMaxSize()) {
                if (targetStatus != HomeServiceStatus.Transition) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .offset(x = 30.dp, y = 28.dp),
                        contentAlignment = Alignment.BottomEnd
                    ) {
                        Icon(
                            modifier = Modifier.size(126.dp),
                            imageVector = miuixStatusCardIcon(targetStatus),
                            contentDescription = null,
                            tint = miuixStatusAccentColor(
                                status = targetStatus,
                                useThemeAccent = useThemeAccent
                            )
                        )
                    }
                }
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 18.dp, vertical = 10.dp)
                ) {
                    HomeMiuixStatusHeadline(
                        text = statusLabel,
                        color = statusColor
                    )
                    HomeMiuixStatusAnimatedLine(
                        text = detailText,
                        color = textColor,
                        fontWeight = FontWeight.Medium,
                        fontSize = 15.sp,
                        lineHeight = 22.dp
                    )
                    if (targetStatus == HomeServiceStatus.Transition) {
                        HomeMiuixTransitionLoadingLine(
                            text = detailText,
                            textColor = textColor,
                            accentColor = miuixTransitionAccentColor()
                        )
                        HomeMiuixConfigNameMarqueeLine(
                            runtimeConfigLine = runtimeConfigLine,
                            color = textColor,
                            fontWeight = FontWeight.Medium,
                            fontSize = 15.sp,
                            lineHeight = 22.dp
                        )
                        Spacer(modifier = Modifier.weight(1f))
                        HomeMiuixTransitionLoadingBar(
                            accentColor = miuixTransitionAccentColor()
                        )
                    } else {
                        if (supportingText.isNotBlank()) {
                            HomeMiuixStatusAnimatedLine(
                                text = supportingText,
                                color = textColor,
                                fontWeight = FontWeight.Medium,
                                fontSize = 15.sp,
                                lineHeight = 24.dp
                            )
                        }
                        if (runtimeConfigLine.hasConfigName && (supportingIsRuntimeConfig || detailIsRuntimeConfig)) {
                            HomeMiuixConfigNameMarqueeLine(
                                runtimeConfigLine = runtimeConfigLine,
                                color = textColor,
                                fontWeight = FontWeight.Medium,
                                fontSize = 15.sp,
                                lineHeight = 20.dp
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeMiuixStatusHeadline(
    text: String,
    color: Color
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(34.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        AnimatedContent(
            targetState = text,
            transitionSpec = {
                (fadeIn(animationSpec = tween(durationMillis = 220, delayMillis = 30)) +
                    slideInVertically(animationSpec = tween(durationMillis = 220)) { it / 3 }) togetherWith
                    (fadeOut(animationSpec = tween(durationMillis = 160)) +
                        slideOutVertically(animationSpec = tween(durationMillis = 160)) { -it / 4 })
            },
            label = "home_status_headline"
        ) { targetText ->
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .background(color = color, shape = CircleShape)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = targetText,
                    color = color,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 22.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun HomeMiuixStatusAnimatedLine(
    text: String,
    color: Color,
    fontWeight: FontWeight,
    fontSize: androidx.compose.ui.unit.TextUnit,
    lineHeight: Dp
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(lineHeight),
        contentAlignment = Alignment.CenterStart
    ) {
        AnimatedContent(
            targetState = text,
            transitionSpec = {
                (fadeIn(animationSpec = tween(durationMillis = 220, delayMillis = 30)) +
                    slideInVertically(animationSpec = tween(durationMillis = 220)) { it / 3 }) togetherWith
                    (fadeOut(animationSpec = tween(durationMillis = 160)) +
                        slideOutVertically(animationSpec = tween(durationMillis = 160)) { -it / 4 })
            },
            label = "home_status_text_line"
        ) { targetText ->
            if (targetText.isNotBlank()) {
                Text(
                    text = targetText,
                    color = color,
                    fontWeight = fontWeight,
                    fontSize = fontSize,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            } else {
                Spacer(modifier = Modifier.fillMaxWidth())
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun HomeMiuixConfigNameMarqueeLine(
    runtimeConfigLine: HomeRuntimeConfigLineState,
    color: Color,
    fontWeight: FontWeight,
    fontSize: androidx.compose.ui.unit.TextUnit,
    lineHeight: Dp,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(lineHeight),
        contentAlignment = Alignment.CenterStart
    ) {
        if (!runtimeConfigLine.hasConfigName) {
            Spacer(modifier = Modifier.fillMaxWidth())
        } else {
            Text(
                text = runtimeConfigLine.configName,
                modifier = Modifier
                    .fillMaxWidth()
                    .basicMarquee(),
                color = color,
                fontWeight = fontWeight,
                fontSize = fontSize,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun miuixStatusContainerColor(
    status: HomeServiceStatus,
    useThemeAccent: Boolean
): Color = when (status) {
    HomeServiceStatus.Running -> when {
        useThemeAccent -> colorScheme.secondaryContainer
        colorScheme.surface.luminance() < 0.5f -> Color(0xFF1A3825)
        else -> Color(0xFFDFFAE4)
    }
    HomeServiceStatus.Error -> when {
        useThemeAccent -> colorScheme.errorContainer
        colorScheme.surface.luminance() < 0.5f -> Color(0xFF310808)
        else -> Color(0xFFFDE7E9)
    }
    HomeServiceStatus.Stopped -> colorScheme.surfaceContainerHigh.copy(alpha = 0.96f)
    HomeServiceStatus.Transition -> when {
        colorScheme.surface.luminance() < 0.5f -> Color(0xFF3B2B13)
        else -> Color(0xFFF4E3BF)
    }
}

@Composable
private fun miuixTransitionAccentColor(): Color = when {
    colorScheme.surface.luminance() < 0.5f -> Color(0xFFF2C365)
    else -> Color(0xFF9F6A14)
}

@Composable
private fun HomeMiuixTransitionLoadingLine(
    text: String,
    textColor: Color,
    accentColor: Color
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(24.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        InfiniteProgressIndicator(
            color = accentColor,
            size = 14.dp,
            strokeWidth = 1.6.dp,
            orbitingDotSize = 1.6.dp
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = text,
            modifier = Modifier.weight(1f),
            color = textColor.copy(alpha = 0.82f),
            fontWeight = FontWeight.Medium,
            fontSize = 15.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun HomeMiuixTransitionLoadingBar(
    accentColor: Color
) {
    val transition = rememberInfiniteTransition(label = "home_transition_bar")
    val leadingOffset by transition.animateFloat(
        initialValue = -0.34f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1280, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "home_transition_bar_leading"
    )
    val trailingOffset by transition.animateFloat(
        initialValue = -0.62f,
        targetValue = 0.82f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1280, easing = LinearEasing, delayMillis = 140),
            repeatMode = RepeatMode.Restart
        ),
        label = "home_transition_bar_trailing"
    )

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .height(4.dp)
            .clip(CircleShape)
            .background(accentColor.copy(alpha = 0.16f))
    ) {
        val leadingWidth = maxWidth * 0.28f
        val trailingWidth = maxWidth * 0.18f

        Box(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .offset(x = maxWidth * trailingOffset)
                .width(trailingWidth)
                .fillMaxHeight()
                .clip(CircleShape)
                .background(
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            accentColor.copy(alpha = 0f),
                            accentColor.copy(alpha = 0.18f),
                            accentColor.copy(alpha = 0.42f),
                            accentColor.copy(alpha = 0f)
                        )
                    )
                )
        )

        Box(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .offset(x = maxWidth * leadingOffset)
                .width(leadingWidth)
                .fillMaxHeight()
                .clip(CircleShape)
                .background(
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            accentColor.copy(alpha = 0f),
                            accentColor.copy(alpha = 0.4f),
                            accentColor.copy(alpha = 0.95f),
                            accentColor.copy(alpha = 0.4f),
                            accentColor.copy(alpha = 0f)
                        )
                    )
                )
        )
    }
}

@Composable
private fun miuixStatusAccentColor(
    status: HomeServiceStatus,
    useThemeAccent: Boolean
): Color = when (status) {
    HomeServiceStatus.Running -> if (useThemeAccent) {
        colorScheme.primary.copy(alpha = 0.8f)
    } else {
        Color(0xFF36D167)
    }
    HomeServiceStatus.Error -> if (useThemeAccent) {
        colorScheme.error.copy(alpha = 0.92f)
    } else {
        Color(0xFFE5484D)
    }
    HomeServiceStatus.Stopped -> colorScheme.onSurface.copy(alpha = 0.38f)
    HomeServiceStatus.Transition -> miuixTransitionAccentColor()
}

private fun miuixStatusCardIcon(status: HomeServiceStatus): ImageVector = when (status) {
    HomeServiceStatus.Running -> Icons.Rounded.CheckCircleOutline
    HomeServiceStatus.Stopped -> Icons.Outlined.DoNotDisturbOn
    HomeServiceStatus.Error -> Icons.Rounded.ErrorOutline
    HomeServiceStatus.Transition -> Icons.Rounded.Sync
}

private data class HomeQuickActionItem(
    val titleRes: Int,
    val subtitleRes: Int,
    val onClick: () -> Unit
)

private data class HomeLatencyCardState(
    val loading: Boolean,
    val metrics: List<HomeLatencyMetricState>
)

private data class HomeLatencyMetricState(
    val label: String,
    val valueText: String,
    val valueKey: String,
    val latencyMs: Int?,
    val level: HomeLatencyLevel
)

private enum class HomeLatencyLevel {
    Good,
    Warning,
    Error,
    Unavailable,
    Loading
}

private data class HomeOverviewMetricsState(
    val ip: HomeIpCardState,
    val speed: HomeSpeedCardState,
    val subscription: HomeSubscriptionCardState,
    val system: HomeSystemCardState
)

private data class HomeIpCardState(
    val mode: HomeIpMode,
    val addressText: String,
    val detailText: String,
    val isLoading: Boolean = false,
    val details: HomeIpDetails? = null
)

private data class HomeIpDetails(
    val ipv4: HomeIpGeoInfo? = null,
    val ipv6: HomeIpGeoInfo? = null
)

private data class HomeIpGeoInfo(
    val ip: String,
    val country: String,
    val countryCode: String,
    val flagEmoji: String,
    val isp: String,
    val asn: String,
    val asnOrganization: String
)

private enum class HomeIpMode {
    Lan,
    Wan
}

private data class HomeSpeedCardState(
    val uploadText: String,
    val downloadText: String,
    val uploadProgress: Float,
    val downloadProgress: Float,
    val isLoading: Boolean = false
)

private data class HomeSubscriptionCardState(
    val usedText: String,
    val totalText: String,
    val progress: Float,
    val isLoading: Boolean,
    val isApiMode: Boolean
)

private data class HomeSystemCardState(
    val active: Boolean,
    val cpuText: String,
    val cpuProgress: Float,
    val memoryText: String
)

private fun buildHomeLatencyCardState(
    refreshing: Boolean,
    measured: Boolean,
    results: List<HomeLatencyRepository.MeasureResult?>,
    targets: List<com.box.app.data.LatencyTarget>
): HomeLatencyCardState {
    val metrics = List(3) { index ->
        val targetName = targets.getOrNull(index)?.name ?: when (index) {
            0 -> "Baidu"
            1 -> "Cloudflare"
            else -> "Google"
        }
        when (val result = results.getOrNull(index)) {
            is HomeLatencyRepository.MeasureResult.Success -> {
                val valueText = "${result.latencyMs} ms"
                HomeLatencyMetricState(
                    label = targetName,
                    valueText = valueText,
                    valueKey = result.latencyMs.toString(),
                    latencyMs = result.latencyMs.toInt(),
                    level = homeLatencyLevel(result.latencyMs)
                )
            }
            HomeLatencyRepository.MeasureResult.NotAvailable -> HomeLatencyMetricState(
                label = targetName,
                valueText = "--",
                valueKey = "unavailable",
                latencyMs = null,
                level = HomeLatencyLevel.Unavailable
            )
            null -> HomeLatencyMetricState(
                label = targetName,
                valueText = if (refreshing || !measured) "..." else "--",
                valueKey = if (refreshing || !measured) "loading" else "unavailable",
                latencyMs = null,
                level = if (refreshing || !measured) {
                    HomeLatencyLevel.Loading
                } else {
                    HomeLatencyLevel.Unavailable
                }
            )
        }
    }
    return HomeLatencyCardState(
        loading = refreshing,
        metrics = metrics
    )
}

private fun homeLatencyLevel(latencyMs: Long): HomeLatencyLevel {
    return when {
        latencyMs >= 500L -> HomeLatencyLevel.Error
        latencyMs >= 300L -> HomeLatencyLevel.Warning
        else -> HomeLatencyLevel.Good
    }
}

private fun speedProgress(bytesPerSec: Long): Float {
    return (bytesPerSec.toFloat() / (1024f * 1024f * 4f)).coerceIn(0f, 1f)
}

private fun buildPreviewHomeOverviewMetricsState(
    serviceInfo: HomeServiceRepository.ServiceInfo,
    ipMode: HomeIpMode,
    lanIpInfo: HomeIpRepository.LanIpInfo,
    lanIpLoading: Boolean,
    wanIpState: HomePublicIpRepository.PublicIpState,
    wanIpLoading: Boolean,
    netSpeedState: HomeNetSpeedRepository.NetSpeedState,
    subscriptionState: HomeSubscriptionRepository.SubscriptionState,
    useSubscriptionClashApi: Boolean
): HomeOverviewMetricsState = HomeOverviewMetricsState(
    ip = HomeIpCardState(
        mode = ipMode,
        addressText = if (ipMode == HomeIpMode.Wan) {
            (wanIpState.ipv4 ?: wanIpState.summary)?.ip ?: "-"
        } else {
            lanIpInfo.ip
        },
        detailText = if (ipMode == HomeIpMode.Wan) {
            formatWanRegion(wanIpState.ipv4 ?: wanIpState.summary)
        } else {
            lanIpInfo.iface
        },
        isLoading = if (ipMode == HomeIpMode.Wan) wanIpLoading else lanIpLoading,
        details = HomeIpDetails(
            ipv4 = wanIpState.ipv4?.toHomeIpGeoInfo(),
            ipv6 = wanIpState.ipv6?.toHomeIpGeoInfo()
        )
    ),
    speed = HomeSpeedCardState(
        uploadText = netSpeedState.uploadText,
        downloadText = netSpeedState.downloadText,
        uploadProgress = speedProgress(netSpeedState.uploadBytesPerSec),
        downloadProgress = speedProgress(netSpeedState.downloadBytesPerSec),
        isLoading = netSpeedState.loading
    ),
    subscription = buildHomeSubscriptionCardState(
        subscriptionState = subscriptionState,
        useSubscriptionClashApi = useSubscriptionClashApi
    ),
    system = if (serviceInfo.isRunning) {
        val cpuUsagePercent = serviceInfo.cpuUsagePercent.coerceAtLeast(0f)
        HomeSystemCardState(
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
        HomeSystemCardState(
            active = false,
            cpuText = "--",
            cpuProgress = 0f,
            memoryText = "--"
        )
    }
)

private fun buildHomeSubscriptionCardState(
    subscriptionState: HomeSubscriptionRepository.SubscriptionState,
    useSubscriptionClashApi: Boolean
): HomeSubscriptionCardState {
    val modeMatches = subscriptionState.useApiMode == useSubscriptionClashApi
    val hasUsageData = modeMatches && subscriptionState.totalBytes > 0L
    return HomeSubscriptionCardState(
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

private fun formatWanRegion(info: HomePublicIpRepository.PublicGeoIpInfo?): String {
    if (info == null) return "-"
    val flag = countryCodeToFlagEmoji(info.countryCode)
    return listOf(flag, info.country)
        .filter { it.isNotBlank() && it != "-" }
        .joinToString(" ")
        .ifBlank { "-" }
}

private fun HomePublicIpRepository.PublicGeoIpInfo.toHomeIpGeoInfo(): HomeIpGeoInfo {
    return HomeIpGeoInfo(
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

@Composable
private fun latencyMetricAccentColor(level: HomeLatencyLevel): Color {
    return when (level) {
        HomeLatencyLevel.Good -> colorScheme.primary
        HomeLatencyLevel.Warning -> miuixLatencyWarnColor()
        HomeLatencyLevel.Error -> miuixLatencyErrorColor()
        HomeLatencyLevel.Unavailable -> colorScheme.onSurface.copy(alpha = 0.42f)
        HomeLatencyLevel.Loading -> colorScheme.primary
    }
}

@Composable
private fun miuixLatencyWarnColor(): Color {
    return if (colorScheme.surface.luminance() < 0.5f) {
        Color(0xFFF2C365)
    } else {
        Color(0xFFB7791F)
    }
}

@Composable
private fun miuixLatencyErrorColor(): Color {
    return if (colorScheme.surface.luminance() < 0.5f) {
        Color(0xFFFF8A80)
    } else {
        colorScheme.error
    }
}
