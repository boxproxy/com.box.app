package com.box.app.ui.app

import android.Manifest
import android.annotation.SuppressLint
import android.content.pm.ApplicationInfo
import android.content.res.Configuration
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import com.box.app.R
import com.box.app.data.AppBackupRepository
import com.box.app.data.AppSettings
import com.box.app.data.AppSettingsRepository
import com.box.app.data.HomePanelEntryMode
import com.box.app.data.LatencyTargetsRepository
import com.box.app.data.backend.HomeNetSpeedRepository
import com.box.app.data.backend.HomeServiceRepository
import com.box.app.data.backend.ModuleFilesRepository
import com.box.app.data.backend.ProxySettingsRepository
import com.box.app.data.backend.SubStoreRepository
import com.box.app.notification.BoxNotificationController
import com.box.app.notification.NotificationNavigation
import com.box.app.notification.NotificationPermissionHelper
import com.box.app.ui.component.ApiLinkedPage
import com.box.app.ui.component.bottombar.BottomBar
import com.box.app.ui.component.bottombar.BottomBarDestination
import com.box.app.ui.component.bottombar.LocalMainPagerState
import com.box.app.ui.component.bottombar.MainPagerState
import com.box.app.ui.component.bottombar.SideRail
import com.box.app.ui.component.bottombar.destinationAt
import com.box.app.ui.component.bottombar.pageOf
import com.box.app.ui.component.bottombar.rememberMainPagerState
import com.box.app.ui.component.bottombar.visibleBottomBarDestinations
import com.box.app.ui.component.material.MaterialMonetBlurProvider
import com.box.app.ui.component.material.materialMonetPageContainerColor
import com.box.app.ui.screen.about.material.AboutLibraryMaterialScreen
import com.box.app.ui.screen.about.material.AboutLibraryMaterialDetailScreen
import com.box.app.ui.screen.about.miuix.AboutLibraryMiuixScreen
import com.box.app.ui.screen.about.miuix.AboutLibraryMiuixDetailScreen
import com.box.app.ui.screen.about.material.AboutMaterialScreen
import com.box.app.ui.screen.about.material.AboutSponsorshipMaterialScreen
import com.box.app.ui.screen.about.miuix.AboutMiuixScreen
import com.box.app.ui.screen.about.miuix.AboutSponsorshipMiuixScreen
import com.box.app.ui.screen.home.material.HomeMaterialScreen
import com.box.app.ui.screen.home.material.NetSpeedDetailsMaterialScreen
import com.box.app.ui.screen.home.miuix.NetSpeedDetailsMiuixScreen
import com.box.app.ui.screen.home.miuix.HomeMiuixScreen
import com.box.app.ui.screen.home.material.LatencyTargetsMaterialScreen
import com.box.app.ui.screen.home.miuix.LatencyTargetsMiuixScreen
import com.box.app.ui.screen.home.material.CustomPolicyIconsMaterialScreen
import com.box.app.ui.screen.home.miuix.CustomPolicyIconsMiuixScreen
import com.box.app.ui.screen.home.material.SubscriptionDetailsMaterialScreen
import com.box.app.ui.screen.home.miuix.SubscriptionDetailsMiuixScreen
import com.box.app.ui.screen.onboarding.OnboardingFlowScreen
import com.box.app.ui.screen.settings.material.ProxyConfigMaterialScreen
import com.box.app.ui.screen.settings.miuix.ProxyConfigMiuixScreen
import com.box.app.ui.screen.settings.material.OtherProxyConfigMaterialScreen
import com.box.app.ui.screen.settings.miuix.OtherProxyConfigMiuixScreen
import com.box.app.ui.screen.settings.material.NotificationSettingsMaterialScreen
import com.box.app.ui.screen.settings.miuix.NotificationSettingsMiuixScreen
import com.box.app.ui.screen.settings.ThemeLabActions
import com.box.app.ui.screen.settings.material.SettingsMaterialScreen
import com.box.app.ui.screen.settings.miuix.SettingsMiuixScreen
import com.box.app.ui.screen.settings.material.ThemeSettingsMaterialScreen
import com.box.app.ui.screen.settings.miuix.ThemeSettingsMiuixScreen
import com.box.app.ui.screen.tools.material.AppManagementMaterialScreen
import com.box.app.ui.screen.tools.miuix.AppManagementMiuixScreen
import com.box.app.ui.screen.tools.material.BypassRulesMaterialScreen
import com.box.app.ui.screen.tools.miuix.BypassRulesMiuixScreen
import com.box.app.ui.screen.tools.material.CnipSettingsMaterialScreen
import com.box.app.ui.screen.tools.miuix.CnipSettingsMiuixScreen
import com.box.app.ui.screen.tools.material.LogViewerMaterialScreen
import com.box.app.ui.screen.tools.miuix.LogViewerMiuixScreen
import com.box.app.ui.screen.tools.material.ModuleFileEditorMaterialScreen
import com.box.app.ui.screen.tools.miuix.ModuleFileEditorMiuixScreen
import com.box.app.ui.screen.tools.material.ModuleFilesMaterialScreen
import com.box.app.ui.screen.tools.miuix.ModuleFilesMiuixScreen
import com.box.app.ui.screen.tools.material.ShellScriptsMaterialScreen
import com.box.app.ui.screen.tools.miuix.ShellScriptsMiuixScreen
import com.box.app.ui.screen.tools.material.SubscriptionManagementMaterialScreen
import com.box.app.ui.screen.tools.miuix.SubscriptionManagementMiuixScreen
import com.box.app.ui.screen.tools.material.HotspotConfigMaterialScreen
import com.box.app.ui.screen.tools.miuix.HotspotConfigMiuixScreen
import com.box.app.ui.screen.tools.material.ToolsMaterialScreen
import com.box.app.ui.screen.tools.miuix.ToolsMiuixScreen
import com.box.app.ui.screen.tools.material.WifiMatchMaterialScreen
import com.box.app.ui.screen.tools.miuix.WifiMatchMiuixScreen
import com.box.app.ui.screen.web.material.SubStoreMaterialScreen
import com.box.app.ui.screen.web.miuix.SubStoreMiuixScreen
import com.box.app.ui.screen.web.material.WebUiMaterialScreen
import com.box.app.ui.screen.web.miuix.WebUiMiuixScreen
import com.box.app.ui.theme.LocalEnableBlur
import com.box.app.ui.theme.UiMode
import com.box.app.ui.navigation.Navigator
import com.box.app.ui.navigation.miuixFollowSwipeEdgeTransition
import com.box.app.ui.util.miuixBlurSource
import com.box.app.ui.util.rememberMiuixBlurBackdrop
import com.box.app.ui.util.rememberContentReady
import kotlinx.coroutines.Dispatchers
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.nav.core.NavCornerClipMode
import top.yukonga.miuix.kmp.nav.core.NavDisplay
import top.yukonga.miuix.kmp.nav.core.NavDisplayEffects
import top.yukonga.miuix.kmp.nav.core.rememberNavBackStack
import top.yukonga.miuix.kmp.nav.core.rememberNavSystemCornerRadius
import top.yukonga.miuix.kmp.nav.transition.NavTransitions
import top.yukonga.miuix.kmp.basic.Scaffold as MiuixScaffold
import top.yukonga.miuix.kmp.icon.extended.Settings
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@SuppressLint("UnusedMaterial3ScaffoldPaddingParameter")
@Composable
fun BoxAppRoot(
    settings: AppSettings,
    repository: AppSettingsRepository,
    notificationTarget: String? = null,
    onNotificationTargetConsumed: () -> Unit = {}
) {
    val initialNotificationTarget = remember {
        notificationTarget
    }
    LaunchedEffect(Unit) {
        if (initialNotificationTarget != null) {
            onNotificationTargetConsumed()
        }
    }
    val bottomBarDestinations = remember(settings.showProxySelectorBottomBarItem) {
        visibleBottomBarDestinations(settings.showProxySelectorBottomBarItem)
    }
    val initialMainPage = when {
        initialNotificationTarget == NotificationNavigation.TARGET_PANEL ||
            initialNotificationTarget == NotificationNavigation.TARGET_PROXY_SELECTOR -> {
            bottomBarDestinations.pageOf(BottomBarDestination.ProxySelector)
        }
        settings.openPanelOnLaunch &&
            settings.homePanelEntryMode == HomePanelEntryMode.ProxySelector &&
            settings.showProxySelectorBottomBarItem -> {
            bottomBarDestinations.pageOf(BottomBarDestination.ProxySelector)
        }
        else -> bottomBarDestinations.pageOf(BottomBarDestination.Home)
    }
    val pagerState = rememberPagerState(
        initialPage = initialMainPage,
        pageCount = { bottomBarDestinations.size }
    )
    val mainPagerState = rememberMainPagerState(pagerState)
    var pendingMainPageAfterDestinationChange by remember { mutableStateOf<Int?>(null) }
    val startRoutes = remember(
        initialNotificationTarget,
        settings.openPanelOnLaunch,
        settings.homePanelEntryMode,
        settings.showProxySelectorBottomBarItem
    ) {
        when {
            initialNotificationTarget == NotificationNavigation.TARGET_WEB_UI -> {
                listOf(BoxAppRoute.Main, BoxAppRoute.WebUi)
            }
            initialNotificationTarget == NotificationNavigation.TARGET_LOGS -> {
                listOf(BoxAppRoute.Main, BoxAppRoute.LogViewer)
            }
            (initialNotificationTarget == NotificationNavigation.TARGET_PANEL ||
                initialNotificationTarget == NotificationNavigation.TARGET_PROXY_SELECTOR) &&
                !settings.showProxySelectorBottomBarItem -> {
                listOf(BoxAppRoute.Main, BoxAppRoute.ProxySelector)
            }
            settings.openPanelOnLaunch && settings.homePanelEntryMode == HomePanelEntryMode.WebUi -> {
                listOf(BoxAppRoute.Main, BoxAppRoute.WebUi)
            }
            settings.openPanelOnLaunch &&
                settings.homePanelEntryMode == HomePanelEntryMode.ProxySelector &&
                !settings.showProxySelectorBottomBarItem -> {
                listOf(BoxAppRoute.Main, BoxAppRoute.ProxySelector)
            }
            else -> listOf(BoxAppRoute.Main)
        }
    }
    val backStack = rememberNavBackStack<BoxAppRoute>(*startRoutes.toTypedArray())
    val navigator = remember(backStack) { Navigator<BoxAppRoute>(backStack) }
    val isLandscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
    val enableBlur = LocalEnableBlur.current
    val uiMode = settings.uiMode
    val useNavigationRail = isLandscape && !settings.enableFloatingBottomBar
    val context = LocalContext.current
    val activity = LocalActivity.current
    val scope = rememberCoroutineScope()
    var showWelcomeOnboarding by rememberSaveable {
        mutableStateOf(!settings.welcomeOnboardingShown)
    }
    val serviceState by HomeServiceRepository.state.collectAsState()
    var serviceAutoStartEnabled by remember { mutableStateOf(settings.autoStartEnabled) }
    var serviceAcceleratedDownloadEnabled by remember {
        mutableStateOf(settings.acceleratedDownloadEnabled)
    }
    var serviceAcceleratedDownloadPrefix by remember {
        mutableStateOf(settings.acceleratedDownloadPrefix)
    }
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            repository.setNotificationsEnabled(true)
        } else {
            repository.setNotificationsEnabled(false)
            Toast.makeText(
                context,
                context.getString(R.string.notification_permission_denied),
                Toast.LENGTH_SHORT
            ).show()
        }
    }
    val backupSettingsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/zip")
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openOutputStream(uri)?.use { output ->
                        AppBackupRepository.exportTo(context, output).getOrThrow()
                    } ?: error("Unable to open output stream")
                }
            }
            Toast.makeText(
                context,
                if (result.isSuccess) {
                    context.getString(R.string.settings_backup_success)
                } else {
                    result.exceptionOrNull()?.message?.takeIf { it.isNotBlank() }?.let { message ->
                        context.getString(R.string.settings_backup_failed_with_reason, message)
                    } ?: context.getString(R.string.settings_backup_failed)
                },
                if (result.isSuccess) Toast.LENGTH_SHORT else Toast.LENGTH_LONG
            ).show()
        }
    }
    val restoreSettingsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openInputStream(uri)?.use { input ->
                        AppBackupRepository.importFrom(context, input).getOrThrow()
                    } ?: error("Unable to open input stream")
                }
            }
            if (result.isSuccess) {
                repository.reload()
                val restoredSettings = repository.settings.value
                serviceAutoStartEnabled = restoredSettings.autoStartEnabled
                serviceAcceleratedDownloadEnabled = restoredSettings.acceleratedDownloadEnabled
                serviceAcceleratedDownloadPrefix = restoredSettings.acceleratedDownloadPrefix
                Toast.makeText(
                    context,
                    context.getString(R.string.settings_restore_success),
                    Toast.LENGTH_SHORT
                ).show()
            } else {
                Toast.makeText(
                    context,
                    result.exceptionOrNull()?.message?.takeIf { it.isNotBlank() }?.let { message ->
                        context.getString(R.string.settings_restore_failed_with_reason, message)
                    } ?: context.getString(R.string.settings_restore_failed),
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }
    LaunchedEffect(Unit) {
        LatencyTargetsRepository.init(context.applicationContext)
        HomeServiceRepository.start()
        HomeNetSpeedRepository.start(settings.useNetSpeedClashApi)
        SubStoreRepository.start()
    }
    LaunchedEffect(settings.useNetSpeedClashApi) {
        HomeNetSpeedRepository.setUseClashApi(settings.useNetSpeedClashApi)
    }
    LaunchedEffect(
        settings.notificationsEnabled,
        settings.useNetSpeedClashApi,
        settings.autoStartEnabled,
        serviceState.loading,
        serviceState.info.isRunning
    ) {
        if (!serviceState.loading) {
            BoxNotificationController.syncToCurrentState(context)
        }
    }

    val supportsFloatingBottomBarEffects = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
    val surfaceColor = when (uiMode) {
        UiMode.Material -> materialMonetPageContainerColor()
        UiMode.Miuix -> MiuixTheme.colorScheme.surface
    }
    val backdrop = if (supportsFloatingBottomBarEffects) {
        rememberLayerBackdrop {
            drawRect(surfaceColor)
            drawContent()
        }
    } else {
        null
    }
    val miuixBlurBackdrop = rememberMiuixBlurBackdrop(
        enabled = enableBlur,
        backgroundColor = surfaceColor
    )
    val actions = ThemeLabActions(
        onUiModeChange = repository::setUiMode,
        onThemeModeChange = repository::setThemeMode,
        onPureBlackDarkThemeChange = repository::setPureBlackDarkTheme,
        onMiuixMonetEnabledChange = repository::setMiuixMonetEnabled,
        onAccentColorChange = repository::setAccentColor,
        onAccentUseDefaultChange = repository::setAccentUseDefault,
        onThemePaletteStyleChange = repository::setThemePaletteStyle,
        onThemeColorSpecChange = repository::setThemeColorSpec,
        onEnableBlurChange = repository::setEnableBlur,
        onEnableFloatingBottomBarChange = repository::setEnableFloatingBottomBar,
        onEnableFloatingBottomBarBlurChange = repository::setEnableFloatingBottomBarBlur,
        onEnablePredictiveBackAnimationChange = { enabled ->
            repository.setEnablePredictiveBackAnimation(enabled)
            applyEnableOnBackInvokedCallback(context.applicationInfo, enabled)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                activity?.recreate()
            }
        },
        onPredictiveBackAnimationFollowEdgeChange = repository::setPredictiveBackAnimationFollowEdge,
        onPageScaleChange = repository::setPageScale
    )

    LaunchedEffect(mainPagerState.pagerState.currentPage) {
        mainPagerState.syncPage()
    }
    LaunchedEffect(bottomBarDestinations) {
        val pendingPage = pendingMainPageAfterDestinationChange
        if (pendingPage != null) {
            mainPagerState.snapToPage(pendingPage.coerceIn(0, bottomBarDestinations.lastIndex))
            pendingMainPageAfterDestinationChange = null
        } else if (mainPagerState.selectedPage !in bottomBarDestinations.indices) {
            mainPagerState.snapToPage(bottomBarDestinations.lastIndex)
        }
    }

    LaunchedEffect(Unit) {
        ProxySettingsRepository.loadServiceSettings().data?.let { data ->
            serviceAutoStartEnabled = data.bootAutoStartEnabled
            repository.setAutoStartEnabled(data.bootAutoStartEnabled)
        }
    }

    val onAutoStartSettingChange: (Boolean) -> Unit = { enabled ->
        val previous = serviceAutoStartEnabled
        serviceAutoStartEnabled = enabled
        scope.launch {
            val result = ProxySettingsRepository.updateBootAutoStartEnabled(enabled)
            if (result.error.isNullOrBlank()) {
                repository.setAutoStartEnabled(enabled)
            } else {
                serviceAutoStartEnabled = previous
                Toast.makeText(
                    context,
                    result.error.ifBlank { context.getString(R.string.proxy_backend_save_failed) },
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    val onAcceleratedDownloadSettingChange: (Boolean) -> Unit = { enabled ->
        serviceAcceleratedDownloadEnabled = enabled
        repository.setAcceleratedDownloadEnabled(enabled)
    }

    val onAcceleratedDownloadPrefixChange: (String) -> Unit = { prefix ->
        serviceAcceleratedDownloadPrefix = prefix
        repository.setAcceleratedDownloadPrefix(prefix)
    }
    val onNotificationsEnabledChange: (Boolean) -> Unit = { enabled ->
        if (!enabled) {
            repository.setNotificationsEnabled(false)
            BoxNotificationController.stop(context)
        } else if (NotificationPermissionHelper.hasNotificationPermission(context)) {
            repository.setNotificationsEnabled(true)
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            repository.setNotificationsEnabled(true)
        }
    }
    val onShowProxySelectorBottomBarItemChange: (Boolean) -> Unit = { enabled ->
        val currentDestination = bottomBarDestinations.destinationAt(mainPagerState.selectedPage)
        val newDestinations = visibleBottomBarDestinations(enabled)
        val targetPage = newDestinations.pageOf(currentDestination)
        if (enabled) {
            pendingMainPageAfterDestinationChange = targetPage
        } else {
            mainPagerState.snapToPage(targetPage)
        }
        repository.setShowProxySelectorBottomBarItem(enabled)
    }
    val onBackupSettings: () -> Unit = {
        val timestamp = SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(Date())
        backupSettingsLauncher.launch(
            "box-backup-$timestamp.zip"
        )
    }
    val onRestoreSettings: () -> Unit = {
        restoreSettingsLauncher.launch(arrayOf("application/zip", "application/x-zip-compressed", "*/*"))
    }

    fun openProxySelectorTab() {
        repository.setHomePanelEntryMode(HomePanelEntryMode.ProxySelector)
        while (navigator.backStackSize() > 1) {
            navigator.pop()
        }
        if (settings.showProxySelectorBottomBarItem) {
            mainPagerState.animateToPage(bottomBarDestinations.pageOf(BottomBarDestination.ProxySelector))
        } else {
            navigator.push(BoxAppRoute.ProxySelector)
        }
    }

    fun replaceCurrentPanelRoute(
        route: BoxAppRoute,
        mode: HomePanelEntryMode
    ) {
        if (route == BoxAppRoute.ProxySelector) {
            openProxySelectorTab()
            return
        }
        repository.setHomePanelEntryMode(mode)
        navigator.pop()
        navigator.push(route)
    }

    fun replaceCurrentRoute(route: BoxAppRoute) {
        navigator.pop()
        navigator.push(route)
    }

    fun openPanelRoute(route: BoxAppRoute, mode: HomePanelEntryMode) {
        repository.setHomePanelEntryMode(mode)
        while (navigator.backStackSize() > 1) {
            navigator.pop()
        }
        navigator.push(route)
    }

    fun openLogsRoute() {
        while (navigator.backStackSize() > 1) {
            navigator.pop()
        }
        navigator.push(BoxAppRoute.LogViewer)
    }

    LaunchedEffect(notificationTarget) {
        if (notificationTarget == initialNotificationTarget) {
            return@LaunchedEffect
        }
        when (notificationTarget) {
            NotificationNavigation.TARGET_PANEL,
            NotificationNavigation.TARGET_PROXY_SELECTOR -> openProxySelectorTab()
            NotificationNavigation.TARGET_WEB_UI -> openPanelRoute(
                route = BoxAppRoute.WebUi,
                mode = HomePanelEntryMode.WebUi
            )
            NotificationNavigation.TARGET_LOGS -> openLogsRoute()
        }
        if (notificationTarget != null) {
            onNotificationTargetConsumed()
        }
    }

    val materialRouteContent: @Composable (@Composable () -> Unit) -> Unit = { content ->
        MaterialMonetBlurProvider {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
            ) {
                content()
            }
        }
    }
    val materialWebRouteContent: @Composable (@Composable () -> Unit) -> Unit = { content ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
        ) {
            content()
        }
    }

    CompositionLocalProvider(
        LocalMainPagerState provides mainPagerState,
        LocalBoxAppRouteNavigator provides navigator::push
    ) {
        val followSwipeEdge = settings.enablePredictiveBackAnimation &&
            settings.predictiveBackAnimationFollowEdge
        val navTransition = remember(settings.enablePredictiveBackAnimation, followSwipeEdge) {
            when {
                !settings.enablePredictiveBackAnimation -> NavTransitions.None
                followSwipeEdge -> miuixFollowSwipeEdgeTransition
                else -> NavTransitions.MiuixDefault
            }
        }
        val navCornerRadius = rememberNavSystemCornerRadius()
        val navDisplayEffects = remember(surfaceColor, navCornerRadius, followSwipeEdge) {
            NavDisplayEffects(
                enableCornerClip = true,
                cornerClipRadius = navCornerRadius,
                cornerClipMode = if (followSwipeEdge) NavCornerClipMode.All else NavCornerClipMode.Leading,
                dimAmount = 0.5f,
                backdropColor = surfaceColor,
                blockInputDuringTransition = false
            )
        }

        Box(modifier = Modifier.fillMaxSize()) {
            NavDisplay(
                backStack = navigator.backStack,
                onBack = navigator::pop,
                transition = navTransition,
                effects = navDisplayEffects,
                modifier = Modifier
                    .fillMaxSize()
                    .background(surfaceColor)
            ) {
                entry<BoxAppRoute.Main> {
                    MainPagerBackHandler(
                        mainPagerState = mainPagerState,
                        destinations = bottomBarDestinations,
                        isBackEnabled = navigator.current() == BoxAppRoute.Main,
                        enablePredictiveBackAnimation = settings.enablePredictiveBackAnimation
                    )
                    val contentReady = rememberContentReady()

                    val isMainRouteActive = navigator.current() == BoxAppRoute.Main

                    val pageContent = @Composable { page: Int, bottomPadding: Dp, isPageActive: Boolean ->
                        when (bottomBarDestinations.destinationAt(page)) {
                            BottomBarDestination.Home -> when (uiMode) {
                                UiMode.Material -> MaterialMonetBlurProvider {
                                    HomeMaterialScreen(
                                        bottomPadding = bottomPadding,
                                        sideRailActive = useNavigationRail,
                                        isPageActive = isPageActive,
                                        useNetSpeedClashApi = settings.useNetSpeedClashApi,
                                        useSubscriptionClashApi = settings.useSubscriptionClashApi,
                                        onOpenProxyConfig = { navigator.push(BoxAppRoute.ProxyConfig) },
                                        onOpenWebUi = { navigator.push(BoxAppRoute.WebUi) },
                                        onOpenSubStore = { navigator.push(BoxAppRoute.SubStore) },
                                        onOpenLatencyTargets = { navigator.push(BoxAppRoute.LatencyTargets) },
                                        onOpenLogViewer = { navigator.push(BoxAppRoute.LogViewer) },
                                        onOpenNetSpeedDetails = {
                                            navigator.push(
                                                if (settings.useNetSpeedClashApi) {
                                                    BoxAppRoute.NetSpeedDetails
                                                } else {
                                                    BoxAppRoute.NetSpeedLocalDetails
                                                }
                                            )
                                        },
                                        onOpenSubscriptionDetails = {
                                            navigator.push(
                                                if (settings.useSubscriptionClashApi) {
                                                    BoxAppRoute.SubscriptionDetails
                                                } else {
                                                    BoxAppRoute.SubscriptionLocalDetails
                                                }
                                            )
                                        }
                                    )
                                }
                                UiMode.Miuix -> HomeMiuixScreen(
                                    bottomPadding = bottomPadding,
                                    isPageActive = isPageActive,
                                    useNetSpeedClashApi = settings.useNetSpeedClashApi,
                                    useSubscriptionClashApi = settings.useSubscriptionClashApi,
                                    onOpenProxyConfig = { navigator.push(BoxAppRoute.ProxyConfig) },
                                    onOpenWebUi = { navigator.push(BoxAppRoute.WebUi) },
                                    onOpenSubStore = { navigator.push(BoxAppRoute.SubStore) },
                                    onOpenLatencyTargets = { navigator.push(BoxAppRoute.LatencyTargets) },
                                    onOpenLogViewer = { navigator.push(BoxAppRoute.LogViewer) },
                                    onOpenNetSpeedDetails = {
                                        navigator.push(
                                            if (settings.useNetSpeedClashApi) {
                                                BoxAppRoute.NetSpeedDetails
                                            } else {
                                                BoxAppRoute.NetSpeedLocalDetails
                                            }
                                        )
                                    },
                                    onOpenSubscriptionDetails = {
                                        navigator.push(
                                            if (settings.useSubscriptionClashApi) {
                                                BoxAppRoute.SubscriptionDetails
                                            } else {
                                                BoxAppRoute.SubscriptionLocalDetails
                                            }
                                        )
                                    }
                                )
                            }

                            BottomBarDestination.ProxySelector -> when (uiMode) {
                                UiMode.Material -> MaterialMonetBlurProvider {
                                    ApiLinkedPanelRouteContent(
                                        initialPage = ApiLinkedPage.ProxySelector,
                                        settings = settings,
                                        repository = repository,
                                        uiMode = uiMode,
                                        onBack = {
                                            mainPagerState.animateToPage(bottomBarDestinations.pageOf(BottomBarDestination.Home))
                                        },
                                        showBackButton = false,
                                        showHomeModeToggle = false,
                                        bottomPadding = bottomPadding,
                                        onOpenProxySelector = {},
                                        onOpenSubscriptionManagement = {
                                            navigator.push(BoxAppRoute.SubscriptionManagement)
                                        },
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                                UiMode.Miuix -> ApiLinkedPanelRouteContent(
                                    initialPage = ApiLinkedPage.ProxySelector,
                                    settings = settings,
                                    repository = repository,
                                    uiMode = uiMode,
                                    onBack = {
                                        mainPagerState.animateToPage(bottomBarDestinations.pageOf(BottomBarDestination.Home))
                                    },
                                    showBackButton = false,
                                    showHomeModeToggle = false,
                                    bottomPadding = bottomPadding,
                                    onOpenProxySelector = {},
                                    onOpenSubscriptionManagement = {
                                        navigator.push(BoxAppRoute.SubscriptionManagement)
                                    },
                                    modifier = Modifier.fillMaxSize()
                                )
                            }

                            BottomBarDestination.Tools -> when (uiMode) {
                                UiMode.Material -> MaterialMonetBlurProvider {
                                    ToolsMaterialScreen(
                                        onOpenSubscriptionManagement = {
                                            navigator.push(BoxAppRoute.SubscriptionManagement)
                                        },
                                        onOpenCnipSettings = { navigator.push(BoxAppRoute.CnipSettings) },
                                        onOpenModuleFiles = { navigator.push(BoxAppRoute.ModuleFiles) },
                                        onOpenShellScripts = { navigator.push(BoxAppRoute.ShellScripts) },
                                        onOpenLogViewer = { navigator.push(BoxAppRoute.LogViewer) },
                                        onOpenAppManagement = { navigator.push(BoxAppRoute.AppManagement) },
                                        onOpenWifiMatch = { navigator.push(BoxAppRoute.WifiMatch) },
                                        onOpenHotspotConfig = { navigator.push(BoxAppRoute.HotspotConfig) },
                                        onOpenBypassRules = { navigator.push(BoxAppRoute.BypassRules) },
                                        bottomPadding = bottomPadding,
                                        sideRailActive = useNavigationRail
                                    )
                                }
                                UiMode.Miuix -> ToolsMiuixScreen(
                                    onOpenSubscriptionManagement = {
                                        navigator.push(BoxAppRoute.SubscriptionManagement)
                                    },
                                    onOpenCnipSettings = { navigator.push(BoxAppRoute.CnipSettings) },
                                    onOpenModuleFiles = { navigator.push(BoxAppRoute.ModuleFiles) },
                                    onOpenShellScripts = { navigator.push(BoxAppRoute.ShellScripts) },
                                    onOpenLogViewer = { navigator.push(BoxAppRoute.LogViewer) },
                                    onOpenAppManagement = { navigator.push(BoxAppRoute.AppManagement) },
                                    onOpenWifiMatch = { navigator.push(BoxAppRoute.WifiMatch) },
                                    onOpenHotspotConfig = { navigator.push(BoxAppRoute.HotspotConfig) },
                                    onOpenBypassRules = { navigator.push(BoxAppRoute.BypassRules) },
                                    bottomPadding = bottomPadding
                                )
                            }

                            BottomBarDestination.Settings -> when (uiMode) {
                                UiMode.Material -> MaterialMonetBlurProvider {
                                    SettingsMaterialScreen(
                                        appLanguage = settings.appLanguage,
                                        homePanelEntryMode = settings.homePanelEntryMode,
                                        autoStartEnabled = serviceAutoStartEnabled,
                                        acceleratedDownloadEnabled = serviceAcceleratedDownloadEnabled,
                                        acceleratedDownloadPrefix = serviceAcceleratedDownloadPrefix,
                                        notificationsEnabled = settings.notificationsEnabled,
                                        openPanelOnLaunch = settings.openPanelOnLaunch,
                                        showProxySelectorBottomBarItem = settings.showProxySelectorBottomBarItem,
                                        onAppLanguageChange = repository::setAppLanguage,
                                        onHomePanelEntryModeChange = repository::setHomePanelEntryMode,
                                        onAutoStartChange = onAutoStartSettingChange,
                                        onAcceleratedDownloadChange = onAcceleratedDownloadSettingChange,
                                        onAcceleratedDownloadPrefixChange = onAcceleratedDownloadPrefixChange,
                                        onNotificationsEnabledChange = onNotificationsEnabledChange,
                                        onOpenPanelOnLaunchChange = repository::setOpenPanelOnLaunch,
                                        onShowProxySelectorBottomBarItemChange = onShowProxySelectorBottomBarItemChange,
                                        onOpenThemeSettings = { navigator.push(BoxAppRoute.ThemeSettings) },
                                        onOpenNotificationSettings = {
                                            navigator.push(BoxAppRoute.NotificationSettings)
                                        },
                                        onBackupSettings = onBackupSettings,
                                        onRestoreSettings = onRestoreSettings,
                                        onOpenProxyConfig = { navigator.push(BoxAppRoute.ProxyConfig) },
                                        onOpenOtherProxyConfig = {
                                            navigator.push(BoxAppRoute.OtherProxyConfig)
                                        },
                                        onOpenAbout = { navigator.push(BoxAppRoute.About) },
                                        bottomPadding = bottomPadding,
                                        sideRailActive = useNavigationRail
                                    )
                                }

                                UiMode.Miuix -> SettingsMiuixScreen(
                                    appLanguage = settings.appLanguage,
                                    homePanelEntryMode = settings.homePanelEntryMode,
                                    autoStartEnabled = serviceAutoStartEnabled,
                                    acceleratedDownloadEnabled = serviceAcceleratedDownloadEnabled,
                                    acceleratedDownloadPrefix = serviceAcceleratedDownloadPrefix,
                                    notificationsEnabled = settings.notificationsEnabled,
                                    openPanelOnLaunch = settings.openPanelOnLaunch,
                                    showProxySelectorBottomBarItem = settings.showProxySelectorBottomBarItem,
                                    onAppLanguageChange = repository::setAppLanguage,
                                    onHomePanelEntryModeChange = repository::setHomePanelEntryMode,
                                    onAutoStartChange = onAutoStartSettingChange,
                                    onAcceleratedDownloadChange = onAcceleratedDownloadSettingChange,
                                    onAcceleratedDownloadPrefixChange = onAcceleratedDownloadPrefixChange,
                                    onNotificationsEnabledChange = onNotificationsEnabledChange,
                                    onOpenPanelOnLaunchChange = repository::setOpenPanelOnLaunch,
                                    onShowProxySelectorBottomBarItemChange = onShowProxySelectorBottomBarItemChange,
                                    onOpenThemeSettings = { navigator.push(BoxAppRoute.ThemeSettings) },
                                    onOpenNotificationSettings = {
                                        navigator.push(BoxAppRoute.NotificationSettings)
                                    },
                                    onBackupSettings = onBackupSettings,
                                    onRestoreSettings = onRestoreSettings,
                                    onOpenProxyConfig = { navigator.push(BoxAppRoute.ProxyConfig) },
                                    onOpenOtherProxyConfig = {
                                        navigator.push(BoxAppRoute.OtherProxyConfig)
                                    },
                                    onOpenAbout = { navigator.push(BoxAppRoute.About) },
                                    bottomPadding = bottomPadding
                                )
                            }
                        }
                    }

                    val pagerContent = @Composable { bottomPadding: Dp ->
                        HorizontalPager(
                            state = mainPagerState.pagerState,
                            beyondViewportPageCount = if (contentReady) {
                                bottomBarDestinations.size
                            } else {
                                0
                            },
                            modifier = Modifier
                                .miuixBlurSource(
                                    if (uiMode == UiMode.Miuix || uiMode == UiMode.Material) {
                                        miuixBlurBackdrop
                                    } else {
                                        null
                                    }
                                )
                                .then(
                                    if (supportsFloatingBottomBarEffects &&
                                        settings.enableFloatingBottomBar &&
                                        settings.enableFloatingBottomBarBlur &&
                                        backdrop != null
                                    ) {
                                        Modifier.layerBackdrop(backdrop)
                                    } else {
                                        Modifier
                                    }
                                )
                                .fillMaxSize()
                        ) { page ->
                            val isCurrentPage = page == mainPagerState.pagerState.settledPage
                            if (isCurrentPage || contentReady) {
                                pageContent(
                                    page,
                                    bottomPadding,
                                    isMainRouteActive && isCurrentPage
                                )
                            }
                        }
                    }

                    if (useNavigationRail) {
                        val startInsets = WindowInsets.systemBars.union(WindowInsets.displayCutout)
                            .only(WindowInsetsSides.Start)
                        val bottomPadding = WindowInsets.systemBars.asPaddingValues().calculateBottomPadding()

                        when (uiMode) {
                            UiMode.Material -> {
                                Scaffold(containerColor = surfaceColor) {
                                    Row(modifier = Modifier.fillMaxSize()) {
                                        SideRail(destinations = bottomBarDestinations)
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .fillMaxSize()
                                                .consumeWindowInsets(startInsets)
                                        ) {
                                            pagerContent(bottomPadding)
                                        }
                                    }
                                }
                            }

                            UiMode.Miuix -> MiuixScaffold { _ ->
                                Row(modifier = Modifier.fillMaxSize()) {
                                    SideRail(destinations = bottomBarDestinations)
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxSize()
                                            .consumeWindowInsets(startInsets)
                                    ) {
                                        pagerContent(bottomPadding)
                                    }
                                }
                            }
                        }
                    } else {
                        when (uiMode) {
                            UiMode.Material -> {
                                Scaffold(
                                    containerColor = surfaceColor,
                                    bottomBar = {
                                        Box(modifier = Modifier.fillMaxWidth()) {
                                            BottomBar(
                                                destinations = bottomBarDestinations,
                                                blurBackdrop = miuixBlurBackdrop,
                                                backdrop = backdrop,
                                                modifier = Modifier.align(Alignment.BottomCenter)
                                            )
                                        }
                                    }
                                ) { innerPadding ->
                                    pagerContent(innerPadding.calculateBottomPadding())
                                }
                            }

                            UiMode.Miuix -> MiuixScaffold(
                                bottomBar = {
                                    Box(modifier = Modifier.fillMaxWidth()) {
                                        BottomBar(
                                            destinations = bottomBarDestinations,
                                            blurBackdrop = miuixBlurBackdrop,
                                            backdrop = backdrop,
                                            modifier = Modifier.align(Alignment.BottomCenter)
                                        )
                                    }
                                }
                            ) { innerPadding ->
                                pagerContent(innerPadding.calculateBottomPadding())
                            }
                        }
                    }
                }

                entry<BoxAppRoute.ThemeSettings> {
                    when (uiMode) {
                        UiMode.Material -> materialRouteContent {
                            ThemeSettingsMaterialScreen(
                                settings = settings,
                                actions = actions,
                                onBack = navigator::pop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }

                        UiMode.Miuix -> ThemeSettingsMiuixScreen(
                            settings = settings,
                            actions = actions,
                            onBack = navigator::pop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }

                entry<BoxAppRoute.NotificationSettings> {
                    when (uiMode) {
                        UiMode.Material -> materialRouteContent {
                            NotificationSettingsMaterialScreen(
                                settings = settings,
                                onRefreshIntervalChange = repository::setNotificationRefreshIntervalSeconds,
                                onTitleChange = repository::setNotificationTitle,
                                onContentChange = repository::setNotificationContent,
                                onClickTargetChange = repository::setNotificationClickTarget,
                                onActionReloadChange = repository::setNotificationActionReload,
                                onActionReloadTitleChange = repository::setNotificationActionReloadTitle,
                                onActionReloadTargetChange = repository::setNotificationActionReloadTarget,
                                onActionStopChange = repository::setNotificationActionStop,
                                onActionStopTitleChange = repository::setNotificationActionStopTitle,
                                onActionStopTargetChange = repository::setNotificationActionStopTarget,
                                onActionRestartChange = repository::setNotificationActionRestart,
                                onActionRestartTitleChange = repository::setNotificationActionRestartTitle,
                                onActionRestartTargetChange = repository::setNotificationActionRestartTarget,
                                onBack = navigator::pop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }

                        UiMode.Miuix -> NotificationSettingsMiuixScreen(
                            settings = settings,
                            onRefreshIntervalChange = repository::setNotificationRefreshIntervalSeconds,
                            onTitleChange = repository::setNotificationTitle,
                            onContentChange = repository::setNotificationContent,
                            onClickTargetChange = repository::setNotificationClickTarget,
                            onActionReloadChange = repository::setNotificationActionReload,
                            onActionReloadTitleChange = repository::setNotificationActionReloadTitle,
                            onActionReloadTargetChange = repository::setNotificationActionReloadTarget,
                            onActionStopChange = repository::setNotificationActionStop,
                            onActionStopTitleChange = repository::setNotificationActionStopTitle,
                            onActionStopTargetChange = repository::setNotificationActionStopTarget,
                            onActionRestartChange = repository::setNotificationActionRestart,
                            onActionRestartTitleChange = repository::setNotificationActionRestartTitle,
                            onActionRestartTargetChange = repository::setNotificationActionRestartTarget,
                            onBack = navigator::pop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }

                entry<BoxAppRoute.WebUi> {
                    when (uiMode) {
                        UiMode.Material -> materialWebRouteContent {
                            WebUiMaterialScreen(
                                onBack = navigator::pop,
                                enablePredictiveBackAnimation = settings.enablePredictiveBackAnimation,
                                modifier = Modifier.fillMaxSize()
                            )
                        }

                        UiMode.Miuix -> WebUiMiuixScreen(
                            onBack = navigator::pop,
                            enablePredictiveBackAnimation = settings.enablePredictiveBackAnimation,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }

                entry<BoxAppRoute.ProxySelector> {
                    ApiLinkedPanelRouteContent(
                        initialPage = ApiLinkedPage.ProxySelector,
                        settings = settings,
                        repository = repository,
                        uiMode = uiMode,
                        onBack = navigator::pop,
                        onOpenProxySelector = {},
                        onOpenSubscriptionManagement = {
                            navigator.push(BoxAppRoute.SubscriptionManagement)
                        },
                        onOpenNetSpeedLocalDetails = {
                            replaceCurrentRoute(BoxAppRoute.NetSpeedLocalDetails)
                        },
                        onOpenSubscriptionLocalDetails = {
                            replaceCurrentRoute(BoxAppRoute.SubscriptionLocalDetails)
                        },
                        showHomeModeToggle = false,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                entry<BoxAppRoute.SubStore> {
                    when (uiMode) {
                        UiMode.Material -> materialWebRouteContent {
                            SubStoreMaterialScreen(
                                onBack = navigator::pop,
                                enablePredictiveBackAnimation = settings.enablePredictiveBackAnimation,
                                modifier = Modifier.fillMaxSize()
                            )
                        }

                        UiMode.Miuix -> SubStoreMiuixScreen(
                            onBack = navigator::pop,
                            enablePredictiveBackAnimation = settings.enablePredictiveBackAnimation,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }

                entry<BoxAppRoute.LatencyTargets> {
                    when (uiMode) {
                        UiMode.Material -> materialRouteContent {
                            LatencyTargetsMaterialScreen(
                                onBack = navigator::pop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }

                        UiMode.Miuix -> LatencyTargetsMiuixScreen(
                            onBack = navigator::pop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }

                entry<BoxAppRoute.CustomPolicyIcons> {
                    when (uiMode) {
                        UiMode.Material -> materialRouteContent {
                            CustomPolicyIconsMaterialScreen(
                                onBack = navigator::pop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }

                        UiMode.Miuix -> CustomPolicyIconsMiuixScreen(
                            onBack = navigator::pop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }

                entry<BoxAppRoute.About> {
                    when (uiMode) {
                        UiMode.Material -> materialRouteContent {
                            AboutMaterialScreen(
                                onBack = navigator::pop,
                                onOpenLibraries = { navigator.push(BoxAppRoute.AboutLibraries) },
                                onOpenSponsorship = { navigator.push(BoxAppRoute.AboutSponsorship) },
                                modifier = Modifier.fillMaxSize()
                            )
                        }

                        UiMode.Miuix -> AboutMiuixScreen(
                            onBack = navigator::pop,
                            onOpenLibraries = { navigator.push(BoxAppRoute.AboutLibraries) },
                            onOpenSponsorship = { navigator.push(BoxAppRoute.AboutSponsorship) },
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }

                entry<BoxAppRoute.ProxyConfig> {
                    when (uiMode) {
                        UiMode.Material -> materialRouteContent {
                            ProxyConfigMaterialScreen(
                                onBack = navigator::pop,
                                onOpenConfigFile = { relativePath ->
                                    navigator.push(BoxAppRoute.ModuleFileEditor(relativePath))
                                },
                                onOpenStartupConfig = {
                                    navigator.push(
                                        BoxAppRoute.ModuleFileEditor(
                                            ModuleFilesRepository.STARTUP_CONFIG_RELATIVE_PATH
                                        )
                                    )
                                },
                                modifier = Modifier.fillMaxSize()
                            )
                        }

                        UiMode.Miuix -> ProxyConfigMiuixScreen(
                            onBack = navigator::pop,
                            onOpenConfigFile = { relativePath ->
                                navigator.push(BoxAppRoute.ModuleFileEditor(relativePath))
                            },
                            onOpenStartupConfig = {
                                navigator.push(
                                    BoxAppRoute.ModuleFileEditor(
                                        ModuleFilesRepository.STARTUP_CONFIG_RELATIVE_PATH
                                    )
                                )
                            },
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }

                entry<BoxAppRoute.OtherProxyConfig> {
                    when (uiMode) {
                        UiMode.Material -> materialRouteContent {
                            OtherProxyConfigMaterialScreen(
                                onBack = navigator::pop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }

                        UiMode.Miuix -> OtherProxyConfigMiuixScreen(
                            onBack = navigator::pop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }

                entry<BoxAppRoute.SubscriptionManagement> {
                    when (uiMode) {
                        UiMode.Material -> materialRouteContent {
                            SubscriptionManagementMaterialScreen(
                                onBack = navigator::pop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }

                        UiMode.Miuix -> SubscriptionManagementMiuixScreen(
                            onBack = navigator::pop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }

                entry<BoxAppRoute.CnipSettings> {
                    when (uiMode) {
                        UiMode.Material -> materialRouteContent {
                            CnipSettingsMaterialScreen(
                                onBack = navigator::pop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }

                        UiMode.Miuix -> CnipSettingsMiuixScreen(
                            onBack = navigator::pop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }

                entry<BoxAppRoute.ModuleFiles> {
                    when (uiMode) {
                        UiMode.Material -> materialRouteContent {
                            ModuleFilesMaterialScreen(
                                onBack = navigator::pop,
                                onOpenFile = { relativePath ->
                                    navigator.push(BoxAppRoute.ModuleFileEditor(relativePath))
                                },
                                modifier = Modifier.fillMaxSize()
                            )
                        }

                        UiMode.Miuix -> ModuleFilesMiuixScreen(
                            onBack = navigator::pop,
                            onOpenFile = { relativePath ->
                                navigator.push(BoxAppRoute.ModuleFileEditor(relativePath))
                            },
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }

                entry<BoxAppRoute.ShellScripts> {
                    when (uiMode) {
                        UiMode.Material -> materialRouteContent {
                            ShellScriptsMaterialScreen(
                                onBack = navigator::pop,
                                onOpenScript = { relativePath ->
                                    navigator.push(BoxAppRoute.ModuleFileEditor(relativePath))
                                },
                                modifier = Modifier.fillMaxSize()
                            )
                        }

                        UiMode.Miuix -> ShellScriptsMiuixScreen(
                            onBack = navigator::pop,
                            onOpenScript = { relativePath ->
                                navigator.push(BoxAppRoute.ModuleFileEditor(relativePath))
                            },
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }

                entry<BoxAppRoute.ModuleFileEditor> { route ->
                    when (uiMode) {
                        UiMode.Material -> materialRouteContent {
                            ModuleFileEditorMaterialScreen(
                                relativePath = route.relativePath,
                                onBack = navigator::pop,
                                enablePredictiveBackAnimation = settings.enablePredictiveBackAnimation,
                                modifier = Modifier.fillMaxSize()
                            )
                        }

                        UiMode.Miuix -> ModuleFileEditorMiuixScreen(
                            relativePath = route.relativePath,
                            onBack = navigator::pop,
                            enablePredictiveBackAnimation = settings.enablePredictiveBackAnimation,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }

                entry<BoxAppRoute.LogViewer> {
                    when (uiMode) {
                        UiMode.Material -> materialRouteContent {
                            LogViewerMaterialScreen(
                                onBack = navigator::pop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }

                        UiMode.Miuix -> LogViewerMiuixScreen(
                            onBack = navigator::pop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }

                entry<BoxAppRoute.NetSpeedLocalDetails> {
                    when (uiMode) {
                        UiMode.Material -> materialRouteContent {
                            NetSpeedDetailsMaterialScreen(
                                onBack = navigator::pop,
                                useSubscriptionClashApi = false,
                                onUseSubscriptionClashApiChange = { enabled ->
                                    repository.setUseNetSpeedClashApi(enabled)
                                    if (enabled) {
                                        replaceCurrentRoute(BoxAppRoute.NetSpeedDetails)
                                    }
                                },
                                showProxySelectorEntry = settings.showProxySelectorBottomBarItem,
                                showApiLinkedTabs = false,
                                onOpenProxySelector = {
                                    replaceCurrentPanelRoute(
                                        BoxAppRoute.ProxySelector,
                                        HomePanelEntryMode.ProxySelector
                                    )
                                },
                                onOpenSubscription = {
                                    replaceCurrentRoute(BoxAppRoute.SubscriptionDetails)
                                },
                                onOpenRules = {
                                    replaceCurrentRoute(BoxAppRoute.Rules)
                                },
                                modifier = Modifier.fillMaxSize()
                            )
                        }

                        UiMode.Miuix -> NetSpeedDetailsMiuixScreen(
                            onBack = navigator::pop,
                            useSubscriptionClashApi = false,
                            onUseSubscriptionClashApiChange = { enabled ->
                                repository.setUseNetSpeedClashApi(enabled)
                                if (enabled) {
                                    replaceCurrentRoute(BoxAppRoute.NetSpeedDetails)
                                }
                            },
                            showProxySelectorEntry = settings.showProxySelectorBottomBarItem,
                            showApiLinkedTabs = false,
                            onOpenProxySelector = {
                                replaceCurrentPanelRoute(
                                    BoxAppRoute.ProxySelector,
                                    HomePanelEntryMode.ProxySelector
                                )
                            },
                            onOpenSubscription = {
                                replaceCurrentRoute(BoxAppRoute.SubscriptionDetails)
                            },
                            onOpenRules = {
                                replaceCurrentRoute(BoxAppRoute.Rules)
                            },
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }

                entry<BoxAppRoute.SubscriptionLocalDetails> {
                    when (uiMode) {
                        UiMode.Material -> materialRouteContent {
                            SubscriptionDetailsMaterialScreen(
                                onBack = navigator::pop,
                                useSubscriptionClashApi = false,
                                onUseSubscriptionClashApiChange = { enabled ->
                                    repository.setUseSubscriptionClashApi(enabled)
                                    if (enabled) {
                                        replaceCurrentRoute(BoxAppRoute.SubscriptionDetails)
                                    }
                                },
                                onOpenSubscriptionManagement = {
                                    navigator.push(BoxAppRoute.SubscriptionManagement)
                                },
                                showProxySelectorEntry = settings.showProxySelectorBottomBarItem,
                                showApiLinkedTabs = false,
                                onOpenProxySelector = {
                                    replaceCurrentPanelRoute(
                                        BoxAppRoute.ProxySelector,
                                        HomePanelEntryMode.ProxySelector
                                    )
                                },
                                onOpenNetSpeed = {
                                    replaceCurrentRoute(BoxAppRoute.NetSpeedDetails)
                                },
                                onOpenRules = {
                                    replaceCurrentRoute(BoxAppRoute.Rules)
                                },
                                modifier = Modifier.fillMaxSize()
                            )
                        }

                        UiMode.Miuix -> SubscriptionDetailsMiuixScreen(
                            onBack = navigator::pop,
                            useSubscriptionClashApi = false,
                            onUseSubscriptionClashApiChange = { enabled ->
                                repository.setUseSubscriptionClashApi(enabled)
                                if (enabled) {
                                    replaceCurrentRoute(BoxAppRoute.SubscriptionDetails)
                                }
                            },
                            onOpenSubscriptionManagement = {
                                navigator.push(BoxAppRoute.SubscriptionManagement)
                            },
                            showProxySelectorEntry = settings.showProxySelectorBottomBarItem,
                            showApiLinkedTabs = false,
                            onOpenProxySelector = {
                                replaceCurrentPanelRoute(
                                    BoxAppRoute.ProxySelector,
                                    HomePanelEntryMode.ProxySelector
                                )
                            },
                            onOpenNetSpeed = {
                                replaceCurrentRoute(BoxAppRoute.NetSpeedDetails)
                            },
                            onOpenRules = {
                                replaceCurrentRoute(BoxAppRoute.Rules)
                            },
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }

                entry<BoxAppRoute.NetSpeedDetails> {
                    ApiLinkedPanelRouteContent(
                        initialPage = ApiLinkedPage.NetSpeed,
                        settings = settings,
                        repository = repository,
                        uiMode = uiMode,
                        onBack = navigator::pop,
                        onOpenProxySelector = {
                            replaceCurrentPanelRoute(
                                BoxAppRoute.ProxySelector,
                                HomePanelEntryMode.ProxySelector
                            )
                        },
                        onOpenSubscriptionManagement = {
                            navigator.push(BoxAppRoute.SubscriptionManagement)
                        },
                        onOpenNetSpeedLocalDetails = {
                            replaceCurrentRoute(BoxAppRoute.NetSpeedLocalDetails)
                        },
                        onOpenSubscriptionLocalDetails = {
                            replaceCurrentRoute(BoxAppRoute.SubscriptionLocalDetails)
                        },
                        showHomeModeToggle = true,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                entry<BoxAppRoute.SubscriptionDetails> {
                    ApiLinkedPanelRouteContent(
                        initialPage = ApiLinkedPage.Subscription,
                        settings = settings,
                        repository = repository,
                        uiMode = uiMode,
                        onBack = navigator::pop,
                        onOpenProxySelector = {
                            replaceCurrentPanelRoute(
                                BoxAppRoute.ProxySelector,
                                HomePanelEntryMode.ProxySelector
                            )
                        },
                        onOpenSubscriptionManagement = {
                            navigator.push(BoxAppRoute.SubscriptionManagement)
                        },
                        onOpenNetSpeedLocalDetails = {
                            replaceCurrentRoute(BoxAppRoute.NetSpeedLocalDetails)
                        },
                        onOpenSubscriptionLocalDetails = {
                            replaceCurrentRoute(BoxAppRoute.SubscriptionLocalDetails)
                        },
                        showHomeModeToggle = true,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                entry<BoxAppRoute.Rules> {
                    ApiLinkedPanelRouteContent(
                        initialPage = ApiLinkedPage.Rules,
                        settings = settings,
                        repository = repository,
                        uiMode = uiMode,
                        onBack = navigator::pop,
                        onOpenProxySelector = {
                            replaceCurrentPanelRoute(
                                BoxAppRoute.ProxySelector,
                                HomePanelEntryMode.ProxySelector
                            )
                        },
                        onOpenSubscriptionManagement = {
                            navigator.push(BoxAppRoute.SubscriptionManagement)
                        },
                        onOpenNetSpeedLocalDetails = {
                            replaceCurrentRoute(BoxAppRoute.NetSpeedLocalDetails)
                        },
                        onOpenSubscriptionLocalDetails = {
                            replaceCurrentRoute(BoxAppRoute.SubscriptionLocalDetails)
                        },
                        showHomeModeToggle = false,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                entry<BoxAppRoute.AppManagement> {
                    when (uiMode) {
                        UiMode.Material -> materialRouteContent {
                            AppManagementMaterialScreen(
                                onBack = navigator::pop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }

                        UiMode.Miuix -> AppManagementMiuixScreen(
                            onBack = navigator::pop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }

                entry<BoxAppRoute.WifiMatch> {
                    when (uiMode) {
                        UiMode.Material -> materialRouteContent {
                            WifiMatchMaterialScreen(
                                onBack = navigator::pop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }

                        UiMode.Miuix -> WifiMatchMiuixScreen(
                            onBack = navigator::pop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }

                entry<BoxAppRoute.HotspotConfig> {
                    when (uiMode) {
                        UiMode.Material -> materialRouteContent {
                            HotspotConfigMaterialScreen(
                                onBack = navigator::pop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }

                        UiMode.Miuix -> HotspotConfigMiuixScreen(
                            onBack = navigator::pop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }

                entry<BoxAppRoute.BypassRules> {
                    when (uiMode) {
                        UiMode.Material -> materialRouteContent {
                            BypassRulesMaterialScreen(
                                onBack = navigator::pop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }

                        UiMode.Miuix -> BypassRulesMiuixScreen(
                            onBack = navigator::pop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }

                entry<BoxAppRoute.AboutLibraries> {
                    when (uiMode) {
                        UiMode.Material -> materialRouteContent {
                            AboutLibraryMaterialScreen(
                                onBack = navigator::pop,
                                onOpenLibrary = { libraryId ->
                                    navigator.push(BoxAppRoute.AboutLibraryDetail(libraryId))
                                },
                                modifier = Modifier.fillMaxSize()
                            )
                        }

                        UiMode.Miuix -> AboutLibraryMiuixScreen(
                            onBack = navigator::pop,
                            onOpenLibrary = { libraryId ->
                                navigator.push(BoxAppRoute.AboutLibraryDetail(libraryId))
                            },
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }

                entry<BoxAppRoute.AboutSponsorship> {
                    when (uiMode) {
                        UiMode.Material -> materialRouteContent {
                            AboutSponsorshipMaterialScreen(
                                onBack = navigator::pop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }

                        UiMode.Miuix -> AboutSponsorshipMiuixScreen(
                            onBack = navigator::pop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }

                entry<BoxAppRoute.AboutLibraryDetail> { route ->
                    when (uiMode) {
                        UiMode.Material -> materialRouteContent {
                            AboutLibraryMaterialDetailScreen(
                                libraryId = route.libraryId,
                                onBack = navigator::pop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }

                        UiMode.Miuix -> AboutLibraryMiuixDetailScreen(
                            libraryId = route.libraryId,
                            onBack = navigator::pop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
            }

            if (showWelcomeOnboarding) {
                BackHandler(enabled = true) {}
                OnboardingFlowScreen(
                    onComplete = {
                        showWelcomeOnboarding = false
                        repository.setWelcomeOnboardingShown(true)
                    },
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

    }
}

@Composable
private fun MainPagerBackHandler(
    mainPagerState: MainPagerState,
    destinations: List<BottomBarDestination>,
    isBackEnabled: Boolean,
    enablePredictiveBackAnimation: Boolean
) {
    val canGoHome by remember(mainPagerState, destinations, isBackEnabled) {
        derivedStateOf {
            val destination = destinations.destinationAt(mainPagerState.selectedPage)
            isBackEnabled && when (destination) {
                BottomBarDestination.Home -> false
                BottomBarDestination.ProxySelector -> true
                BottomBarDestination.Settings -> true
                BottomBarDestination.Tools -> true
            }
        }
    }
    if (enablePredictiveBackAnimation) {
        val navEventState = rememberNavigationEventState(NavigationEventInfo.None)

        NavigationBackHandler(
            state = navEventState,
            isBackEnabled = canGoHome,
            onBackCompleted = {
                mainPagerState.animateToPage(0)
            }
        )
    } else {
        BackHandler(
            enabled = canGoHome
        ) {
            mainPagerState.animateToPage(0)
        }
    }
}

private fun HomePanelEntryMode.toPanelRoute(): BoxAppRoute {
    return when (this) {
        HomePanelEntryMode.ProxySelector -> BoxAppRoute.ProxySelector
        HomePanelEntryMode.WebUi -> BoxAppRoute.WebUi
    }
}

private fun applyEnableOnBackInvokedCallback(
    appInfo: ApplicationInfo,
    enabled: Boolean
) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE) return

    runCatching {
        val method = ApplicationInfo::class.java.getDeclaredMethod(
            "setEnableOnBackInvokedCallback",
            Boolean::class.javaPrimitiveType
        )
        method.isAccessible = true
        method.invoke(appInfo, enabled)
    }
}


