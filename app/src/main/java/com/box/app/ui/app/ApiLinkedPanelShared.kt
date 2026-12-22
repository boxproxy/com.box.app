package com.box.app.ui.app

import android.widget.Toast
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.SaveableStateHolder
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.box.app.R
import com.box.app.data.AppSettings
import com.box.app.data.AppSettingsRepository
import com.box.app.data.ProxySelectorPreferences
import com.box.app.data.backend.ClashApiClient
import com.box.app.data.backend.HomeServiceRepository
import com.box.app.data.backend.ProxySelectorRepository
import com.box.app.ui.component.ApiLinkedPage
import com.box.app.ui.component.material.MaterialMonetBlurProvider
import com.box.app.ui.screen.home.material.NetSpeedDetailsMaterialScreen
import com.box.app.ui.screen.home.miuix.NetSpeedDetailsMiuixScreen
import com.box.app.ui.screen.home.material.ProxySelectorMaterialScreen
import com.box.app.ui.screen.home.miuix.ProxySelectorMiuixScreen
import com.box.app.ui.screen.home.ProxySelectorPanelActionsMode
import com.box.app.ui.screen.home.material.SubscriptionDetailsMaterialScreen
import com.box.app.ui.screen.home.miuix.SubscriptionDetailsMiuixScreen
import com.box.app.ui.screen.tools.material.RulesMaterialScreen
import com.box.app.ui.screen.tools.miuix.RulesMiuixScreen
import com.box.app.ui.screen.tools.RulesContentMode
import com.box.app.ui.screen.tools.RulesUiState
import com.box.app.ui.screen.tools.rememberRulesUiState
import com.box.app.ui.theme.UiMode
import kotlinx.coroutines.launch

internal data class ApiLinkedPanelConfigDraft(
    val trafficMode: ProxySelectorRepository.TrafficMode?,
    val customLatencyTestUrlEnabled: Boolean,
    val customLatencyTestUrl: String,
    val endpointRevealed: Boolean,
    val secretRevealed: Boolean
)

internal class ApiLinkedPanelEmbeddedFrame(
    val currentPage: ApiLinkedPage,
    val onOpenPage: (ApiLinkedPage) -> Unit,
    val onOpenApiConfig: () -> Unit,
    val panelNavigation: (@Composable () -> Unit)?,
    val panelActions: (@Composable RowScope.() -> Unit)?,
    val panelTopExtra: (@Composable () -> Unit)?,
    val content: @Composable (Dp, Dp, Modifier) -> Unit
)

@Composable
internal fun ApiLinkedPanelContent(
    initialPage: ApiLinkedPage,
    settings: AppSettings,
    repository: AppSettingsRepository,
    uiMode: UiMode,
    onBack: () -> Unit,
    onOpenSubscriptionManagement: () -> Unit,
    onOpenNetSpeedLocalDetails: () -> Unit = {},
    onOpenSubscriptionLocalDetails: () -> Unit = {},
    showHomeModeToggle: Boolean = false,
    bottomPadding: Dp = 0.dp,
    embeddedContainerColor: Color? = null,
    compactSheetActions: Boolean = false,
    panelFrameContent: @Composable (ApiLinkedPanelEmbeddedFrame) -> Unit
) {
    val panelPages = remember {
        listOf(
            ApiLinkedPage.ProxySelector,
            ApiLinkedPage.Subscription,
            ApiLinkedPage.NetSpeed,
            ApiLinkedPage.Rules,
            ApiLinkedPage.RuleProviders
        )
    }
    val initialPageIndex = remember(initialPage, panelPages) {
        panelPages.indexOf(initialPage).takeIf { it >= 0 } ?: 0
    }
    var selectedPage by rememberSaveable {
        mutableStateOf(panelPages[initialPageIndex])
    }
    var panelActions by remember {
        mutableStateOf<(@Composable RowScope.() -> Unit)?>(null)
    }
    var panelNavigation by remember {
        mutableStateOf<(@Composable () -> Unit)?>(null)
    }
    var panelTopExtra by remember {
        mutableStateOf<(@Composable () -> Unit)?>(null)
    }
    var showApiConfigDialog by rememberSaveable { mutableStateOf(false) }
    var apiConfigStatus by remember {
        mutableStateOf(ClashApiClient.ApiStatus(loading = true))
    }
    var currentTrafficMode by remember {
        mutableStateOf<ProxySelectorRepository.TrafficMode?>(null)
    }
    var trafficModes by remember {
        mutableStateOf<List<ProxySelectorRepository.TrafficMode>>(emptyList())
    }
    var trafficModeChanging by remember { mutableStateOf(false) }
    val context = LocalContext.current
    var customLatencyTestUrlEnabled by rememberSaveable {
        mutableStateOf(ProxySelectorPreferences.loadCustomLatencyTestUrlEnabled(context))
    }
    var customLatencyTestUrl by rememberSaveable {
        mutableStateOf(ProxySelectorPreferences.loadCustomLatencyTestUrl(context))
    }
    var apiConfigEndpointRevealed by rememberSaveable {
        mutableStateOf(ProxySelectorPreferences.loadApiConfigEndpointRevealed(context))
    }
    var apiConfigSecretRevealed by rememberSaveable {
        mutableStateOf(ProxySelectorPreferences.loadApiConfigSecretRevealed(context))
    }
    val scope = rememberCoroutineScope()
    val serviceState by HomeServiceRepository.state.collectAsState()
    val isServiceRunning = !serviceState.loading && serviceState.info.isRunning
    val stateHolder = rememberSaveableStateHolder()
    val rulesState = rememberRulesUiState()

    fun selectPage(page: ApiLinkedPage) {
        if (page == selectedPage) return
        panelNavigation = null
        panelActions = null
        panelTopExtra = null
        selectedPage = page
    }

    fun openPage(page: ApiLinkedPage) {
        val pageIndex = panelPages.indexOf(page)
        if (pageIndex < 0) return
        selectPage(page)
    }

    suspend fun refreshApiConfigStatus(forceRefresh: Boolean) {
        apiConfigStatus = apiConfigStatus.copy(loading = true)
        val result = ClashApiClient.loadConfig(forceRefresh = forceRefresh)
        apiConfigStatus = result.status.copy(
            loading = false,
            available = result.data != null && result.error.isNullOrBlank(),
            error = result.error ?: result.status.error
        )
    }

    LaunchedEffect(Unit) {
        refreshApiConfigStatus(forceRefresh = false)
    }
    LaunchedEffect(showApiConfigDialog, isServiceRunning) {
        if (showApiConfigDialog) {
            refreshApiConfigStatus(forceRefresh = true)
            val trafficModeConfig = if (isServiceRunning) {
                ProxySelectorRepository.getTrafficModeConfig()
            } else {
                null
            }
            currentTrafficMode = trafficModeConfig?.currentMode
            trafficModes = trafficModeConfig?.availableModes.orEmpty()
        }
    }

    fun changeTrafficMode(mode: ProxySelectorRepository.TrafficMode) {
        if (!isServiceRunning || trafficModeChanging || currentTrafficMode == mode) return
        trafficModeChanging = true
        scope.launch {
            val result = runCatching {
                ProxySelectorRepository.setTrafficMode(mode)
            }.getOrElse { error ->
                ProxySelectorRepository.ActionResult(isSuccess = false, error = error.message)
            }
            if (result.isSuccess) {
                currentTrafficMode = mode
            } else {
                Toast.makeText(
                    context,
                    result.error ?: context.getString(R.string.proxy_selector_action_failed),
                    Toast.LENGTH_SHORT
                ).show()
            }
            trafficModeChanging = false
        }
    }

    fun confirmApiConfig(draft: ApiLinkedPanelConfigDraft) {
        customLatencyTestUrlEnabled = draft.customLatencyTestUrlEnabled
        customLatencyTestUrl = draft.customLatencyTestUrl
        apiConfigEndpointRevealed = draft.endpointRevealed
        apiConfigSecretRevealed = draft.secretRevealed
        ProxySelectorPreferences.saveCustomLatencyTestUrlEnabled(
            context,
            draft.customLatencyTestUrlEnabled
        )
        ProxySelectorPreferences.saveCustomLatencyTestUrl(context, draft.customLatencyTestUrl)
        ProxySelectorPreferences.saveApiConfigEndpointRevealed(context, draft.endpointRevealed)
        ProxySelectorPreferences.saveApiConfigSecretRevealed(context, draft.secretRevealed)
        draft.trafficMode?.takeIf { it != currentTrafficMode }?.let(::changeTrafficMode)
        showApiConfigDialog = false
    }

    val content: @Composable (Dp, Dp, Modifier) -> Unit = {
            topPadding,
            refreshTopPadding,
            embeddedScrollModifier ->
        AnimatedContent(
            targetState = selectedPage,
            modifier = Modifier.fillMaxSize(),
            transitionSpec = {
                if (initialState.isRulesPanelPage() && targetState.isRulesPanelPage()) {
                    EnterTransition.None togetherWith ExitTransition.None
                } else {
                    fadeIn(animationSpec = tween(durationMillis = 160)) togetherWith
                        fadeOut(animationSpec = tween(durationMillis = 120))
                }
            },
            label = "apiPanelPageContent"
        ) { page ->
            ApiLinkedPanelPageContent(
                page = page,
                uiMode = uiMode,
                stateHolder = stateHolder,
                rulesState = rulesState,
                onBack = onBack,
                onOpenSubscriptionManagement = onOpenSubscriptionManagement,
                showHomeModeToggle = showHomeModeToggle,
                onUseNetSpeedClashApiChange = { enabled ->
                    repository.setUseNetSpeedClashApi(enabled)
                    if (!enabled) {
                        onOpenNetSpeedLocalDetails()
                    }
                },
                onUseSubscriptionClashApiChange = { enabled ->
                    repository.setUseSubscriptionClashApi(enabled)
                    if (!enabled) {
                        onOpenSubscriptionLocalDetails()
                    }
                },
                onRegisterNavigation = { targetPage, navigation ->
                    if (targetPage == selectedPage) panelNavigation = navigation
                },
                onRegisterActions = { targetPage, actions ->
                    if (targetPage == selectedPage) panelActions = actions
                },
                onRegisterTopExtra = { targetPage, topExtra ->
                    if (targetPage == selectedPage) panelTopExtra = topExtra
                },
                topPadding = topPadding,
                refreshTopPadding = refreshTopPadding,
                embeddedScrollModifier = embeddedScrollModifier,
                bottomPadding = bottomPadding,
                embeddedContainerColor = embeddedContainerColor,
                compactSheetActions = compactSheetActions
            )
        }
    }

    val panelFrame = ApiLinkedPanelEmbeddedFrame(
        currentPage = selectedPage,
        onOpenPage = ::openPage,
        onOpenApiConfig = { showApiConfigDialog = true },
        panelNavigation = panelNavigation,
        panelActions = panelActions,
        panelTopExtra = panelTopExtra,
        content = content
    )

    when (uiMode) {
        UiMode.Material -> MaterialMonetBlurProvider { panelFrameContent(panelFrame) }
        UiMode.Miuix -> panelFrameContent(panelFrame)
    }

    if (showApiConfigDialog) {
        when (uiMode) {
            UiMode.Material -> ApiLinkedPanelMaterialConfigDialog(
                status = apiConfigStatus,
                trafficModeChanging = trafficModeChanging,
                trafficModeEnabled = isServiceRunning,
                trafficModes = trafficModes,
                initialDraft = ApiLinkedPanelConfigDraft(
                    trafficMode = currentTrafficMode,
                    customLatencyTestUrlEnabled = customLatencyTestUrlEnabled,
                    customLatencyTestUrl = customLatencyTestUrl,
                    endpointRevealed = apiConfigEndpointRevealed,
                    secretRevealed = apiConfigSecretRevealed
                ),
                onConfirm = ::confirmApiConfig,
                onDismissRequest = { showApiConfigDialog = false }
            )

            UiMode.Miuix -> ApiLinkedPanelMiuixConfigDialog(
                status = apiConfigStatus,
                trafficModeChanging = trafficModeChanging,
                trafficModeEnabled = isServiceRunning,
                trafficModes = trafficModes,
                initialDraft = ApiLinkedPanelConfigDraft(
                    trafficMode = currentTrafficMode,
                    customLatencyTestUrlEnabled = customLatencyTestUrlEnabled,
                    customLatencyTestUrl = customLatencyTestUrl,
                    endpointRevealed = apiConfigEndpointRevealed,
                    secretRevealed = apiConfigSecretRevealed
                ),
                onConfirm = ::confirmApiConfig,
                onDismissRequest = { showApiConfigDialog = false }
            )
        }
    }
}

@Composable
internal fun ApiLinkedPanelRouteContent(
    initialPage: ApiLinkedPage,
    settings: AppSettings,
    repository: AppSettingsRepository,
    uiMode: UiMode,
    onBack: () -> Unit,
    onOpenProxySelector: () -> Unit,
    onOpenSubscriptionManagement: () -> Unit,
    onOpenNetSpeedLocalDetails: () -> Unit = {},
    onOpenSubscriptionLocalDetails: () -> Unit = {},
    modifier: Modifier = Modifier,
    showBackButton: Boolean = true,
    showHomeModeToggle: Boolean = false,
    bottomPadding: Dp = 0.dp
) {
    ApiLinkedPanelContent(
        initialPage = initialPage,
        settings = settings,
        repository = repository,
        uiMode = uiMode,
        onBack = onBack,
        onOpenSubscriptionManagement = onOpenSubscriptionManagement,
        onOpenNetSpeedLocalDetails = onOpenNetSpeedLocalDetails,
        onOpenSubscriptionLocalDetails = onOpenSubscriptionLocalDetails,
        showHomeModeToggle = showHomeModeToggle,
        bottomPadding = bottomPadding
    ) { panelFrame ->
        when (uiMode) {
            UiMode.Material -> ApiLinkedPanelMaterialFrame(
                currentPage = panelFrame.currentPage,
                showBackButton = showBackButton,
                onBack = onBack,
                onOpenPage = panelFrame.onOpenPage,
                onOpenApiConfig = panelFrame.onOpenApiConfig,
                panelActions = panelFrame.panelActions,
                panelTopExtra = panelFrame.panelTopExtra,
                modifier = modifier,
                content = panelFrame.content
            )

            UiMode.Miuix -> ApiLinkedPanelMiuixFrame(
                currentPage = panelFrame.currentPage,
                showBackButton = showBackButton,
                onBack = onBack,
                onOpenPage = panelFrame.onOpenPage,
                onOpenApiConfig = panelFrame.onOpenApiConfig,
                panelNavigation = panelFrame.panelNavigation,
                panelActions = panelFrame.panelActions,
                panelTopExtra = panelFrame.panelTopExtra,
                modifier = modifier,
                content = panelFrame.content
            )
        }
    }
}

internal fun ApiLinkedPage.isRulesPanelPage(): Boolean {
    return this == ApiLinkedPage.Rules || this == ApiLinkedPage.RuleProviders
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun ApiLinkedPanelPageContent(
    page: ApiLinkedPage,
    uiMode: UiMode,
    stateHolder: SaveableStateHolder,
    rulesState: RulesUiState,
    onBack: () -> Unit,
    onOpenSubscriptionManagement: () -> Unit,
    showHomeModeToggle: Boolean,
    onUseNetSpeedClashApiChange: (Boolean) -> Unit,
    onUseSubscriptionClashApiChange: (Boolean) -> Unit,
    onRegisterNavigation: (ApiLinkedPage, @Composable () -> Unit) -> Unit,
    onRegisterActions: (ApiLinkedPage, @Composable RowScope.() -> Unit) -> Unit,
    onRegisterTopExtra: (ApiLinkedPage, @Composable () -> Unit) -> Unit,
    topPadding: Dp,
    refreshTopPadding: Dp,
    embeddedScrollModifier: Modifier,
    bottomPadding: Dp,
    embeddedContainerColor: Color?,
    compactSheetActions: Boolean
) {
    stateHolder.SaveableStateProvider(page) {
        when (page) {
            ApiLinkedPage.ProxySelector -> when (uiMode) {
                UiMode.Material -> ProxySelectorMaterialScreen(
                    onBack = onBack,
                    onOpenNetSpeed = {},
                    onOpenSubscription = {},
                    onOpenRules = {},
                    showProxySelectorEntry = true,
                    showBackButton = false,
                    embeddedInApiPanel = true,
                    embeddedContainerColor = embeddedContainerColor,
                    showApiConfigCard = false,
                    panelActionsMode = if (compactSheetActions) {
                        ProxySelectorPanelActionsMode.SearchOnly
                    } else {
                        ProxySelectorPanelActionsMode.Full
                    },
                    embeddedHorizontalPadding = 16.dp,
                    onPanelActions = { actions -> onRegisterActions(page, actions) },
                    onPanelTopExtra = { topExtra -> onRegisterTopExtra(page, topExtra) },
                    embeddedTopPadding = topPadding,
                    embeddedRefreshTopPadding = refreshTopPadding,
                    embeddedScrollModifier = embeddedScrollModifier,
                    bottomPadding = bottomPadding,
                    modifier = Modifier.fillMaxSize()
                )

                UiMode.Miuix -> ProxySelectorMiuixScreen(
                    onBack = onBack,
                    onOpenNetSpeed = {},
                    onOpenSubscription = {},
                    onOpenRules = {},
                    showProxySelectorEntry = true,
                    showBackButton = false,
                    embeddedInApiPanel = true,
                    embeddedContainerColor = embeddedContainerColor,
                    showApiConfigCard = false,
                    panelActionsMode = if (compactSheetActions) {
                        ProxySelectorPanelActionsMode.SearchOnly
                    } else {
                        ProxySelectorPanelActionsMode.Full
                    },
                    embeddedHorizontalPadding = if (compactSheetActions) 0.dp else 12.dp,
                    onPanelNavigation = { navigation -> onRegisterNavigation(page, navigation) },
                    onPanelActions = { actions -> onRegisterActions(page, actions) },
                    onPanelTopExtra = { topExtra -> onRegisterTopExtra(page, topExtra) },
                    embeddedTopPadding = topPadding,
                    embeddedRefreshTopPadding = refreshTopPadding,
                    embeddedScrollModifier = embeddedScrollModifier,
                    bottomPadding = bottomPadding,
                    modifier = Modifier.fillMaxSize()
                )
            }

            ApiLinkedPage.NetSpeed -> when (uiMode) {
                UiMode.Material -> NetSpeedDetailsMaterialScreen(
                    onBack = onBack,
                    useSubscriptionClashApi = true,
                    onUseSubscriptionClashApiChange = onUseNetSpeedClashApiChange,
                    showProxySelectorEntry = true,
                    showBackButton = false,
                    embeddedInApiPanel = true,
                    embeddedContainerColor = embeddedContainerColor,
                    showApiLinkedTabs = false,
                    showModeToggle = showHomeModeToggle,
                    showApiConfigAction = false,
                    showConnectionSortAction = !compactSheetActions,
                    onPanelActions = { actions -> onRegisterActions(page, actions) },
                    onPanelTopExtra = { topExtra -> onRegisterTopExtra(page, topExtra) },
                    embeddedTopPadding = topPadding,
                    embeddedRefreshTopPadding = refreshTopPadding,
                    embeddedHorizontalPadding = 16.dp,
                    embeddedScrollModifier = embeddedScrollModifier,
                    bottomPadding = bottomPadding,
                    onOpenProxySelector = {},
                    onOpenSubscription = {},
                    onOpenRules = {},
                    modifier = Modifier.fillMaxSize()
                )

                UiMode.Miuix -> NetSpeedDetailsMiuixScreen(
                    onBack = onBack,
                    useSubscriptionClashApi = true,
                    onUseSubscriptionClashApiChange = onUseNetSpeedClashApiChange,
                    showProxySelectorEntry = true,
                    showBackButton = false,
                    embeddedInApiPanel = true,
                    embeddedContainerColor = embeddedContainerColor,
                    showApiLinkedTabs = false,
                    showModeToggle = showHomeModeToggle,
                    showApiConfigAction = false,
                    showConnectionSortAction = !compactSheetActions,
                    embeddedTopPadding = topPadding,
                    embeddedRefreshTopPadding = refreshTopPadding,
                    embeddedHorizontalPadding = if (compactSheetActions) 0.dp else 12.dp,
                    embeddedScrollModifier = embeddedScrollModifier,
                    bottomPadding = bottomPadding,
                    onPanelNavigation = { navigation -> onRegisterNavigation(page, navigation) },
                    onPanelActions = { actions -> onRegisterActions(page, actions) },
                    onPanelTopExtra = { topExtra -> onRegisterTopExtra(page, topExtra) },
                    onOpenProxySelector = {},
                    onOpenSubscription = {},
                    onOpenRules = {},
                    modifier = Modifier.fillMaxSize()
                )
            }

            ApiLinkedPage.Subscription -> when (uiMode) {
                UiMode.Material -> SubscriptionDetailsMaterialScreen(
                    onBack = onBack,
                    useSubscriptionClashApi = true,
                    onUseSubscriptionClashApiChange = onUseSubscriptionClashApiChange,
                    onOpenSubscriptionManagement = onOpenSubscriptionManagement,
                    showProxySelectorEntry = true,
                    showBackButton = false,
                    embeddedInApiPanel = true,
                    embeddedContainerColor = embeddedContainerColor,
                    showApiLinkedTabs = false,
                    showModeToggle = showHomeModeToggle,
                    showApiConfigAction = false,
                    showSubscriptionManagementAction = false,
                    onPanelActions = { actions -> onRegisterActions(page, actions) },
                    onPanelTopExtra = { topExtra -> onRegisterTopExtra(page, topExtra) },
                    embeddedTopPadding = topPadding,
                    embeddedRefreshTopPadding = refreshTopPadding,
                    embeddedHorizontalPadding = 16.dp,
                    embeddedScrollModifier = embeddedScrollModifier,
                    bottomPadding = bottomPadding,
                    onOpenProxySelector = {},
                    onOpenNetSpeed = {},
                    onOpenRules = {},
                    modifier = Modifier.fillMaxSize()
                )

                UiMode.Miuix -> SubscriptionDetailsMiuixScreen(
                    onBack = onBack,
                    useSubscriptionClashApi = true,
                    onUseSubscriptionClashApiChange = onUseSubscriptionClashApiChange,
                    onOpenSubscriptionManagement = onOpenSubscriptionManagement,
                    showProxySelectorEntry = true,
                    showBackButton = false,
                    embeddedInApiPanel = true,
                    embeddedContainerColor = embeddedContainerColor,
                    showApiLinkedTabs = false,
                    showModeToggle = showHomeModeToggle,
                    showApiConfigAction = false,
                    showSubscriptionManagementAction = false,
                    embeddedTopPadding = topPadding,
                    embeddedRefreshTopPadding = refreshTopPadding,
                    embeddedHorizontalPadding = if (compactSheetActions) 0.dp else 12.dp,
                    embeddedScrollModifier = embeddedScrollModifier,
                    bottomPadding = bottomPadding,
                    onPanelActions = { actions -> onRegisterActions(page, actions) },
                    onPanelTopExtra = { topExtra -> onRegisterTopExtra(page, topExtra) },
                    onOpenProxySelector = {},
                    onOpenNetSpeed = {},
                    onOpenRules = {},
                    modifier = Modifier.fillMaxSize()
                )
            }

            ApiLinkedPage.Rules,
            ApiLinkedPage.RuleProviders -> when (uiMode) {
                UiMode.Material -> RulesMaterialScreen(
                    onBack = onBack,
                    showProxySelectorEntry = true,
                    showBackButton = false,
                    embeddedInApiPanel = true,
                    embeddedContainerColor = embeddedContainerColor,
                    state = rulesState,
                    contentMode = when (page) {
                        ApiLinkedPage.RuleProviders -> RulesContentMode.Providers
                        else -> RulesContentMode.Rules
                    },
                    bottomPadding = bottomPadding,
                    embeddedTopPadding = topPadding,
                    embeddedRefreshTopPadding = refreshTopPadding,
                    embeddedHorizontalPadding = 16.dp,
                    embeddedScrollModifier = embeddedScrollModifier,
                    onPanelActions = { actions -> onRegisterActions(page, actions) },
                    onPanelTopExtra = { topExtra -> onRegisterTopExtra(page, topExtra) },
                    onOpenProxySelector = {},
                    onOpenNetSpeed = {},
                    onOpenSubscription = {},
                    modifier = Modifier.fillMaxSize()
                )

                UiMode.Miuix -> RulesMiuixScreen(
                    onBack = onBack,
                    showProxySelectorEntry = true,
                    showBackButton = false,
                    embeddedInApiPanel = true,
                    embeddedContainerColor = embeddedContainerColor,
                    state = rulesState,
                    contentMode = when (page) {
                        ApiLinkedPage.RuleProviders -> RulesContentMode.Providers
                        else -> RulesContentMode.Rules
                    },
                    embeddedTopPadding = topPadding,
                    embeddedRefreshTopPadding = refreshTopPadding,
                    embeddedHorizontalPadding = if (compactSheetActions) 0.dp else 12.dp,
                    embeddedScrollModifier = embeddedScrollModifier,
                    bottomPadding = bottomPadding,
                    onPanelNavigation = { navigation -> onRegisterNavigation(page, navigation) },
                    onPanelActions = { actions -> onRegisterActions(page, actions) },
                    onPanelTopExtra = { topExtra -> onRegisterTopExtra(page, topExtra) },
                    onOpenProxySelector = {},
                    onOpenNetSpeed = {},
                    onOpenSubscription = {},
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }

}

@Composable
internal fun ProxySelectorRepository.TrafficMode.apiLinkedPanelLabel(): String = apiValue

internal fun String.asApiLinkedPanelMaskedValue(): String {
    return "*".repeat(length.coerceIn(6, 18))
}

@Composable
internal fun apiLinkedPanelEndpointText(
    status: ClashApiClient.ApiStatus
): String = when {
    status.available -> status.endpoint
    status.loading -> stringResource(R.string.home_ip_loading)
    else -> apiLinkedPanelErrorText(status)
}

@Composable
internal fun apiLinkedPanelSecretText(
    status: ClashApiClient.ApiStatus
): String = when {
    status.available -> status.secret?.takeIf { it.isNotBlank() }
        ?: stringResource(R.string.home_api_config_secret_missing)
    status.loading -> stringResource(R.string.home_ip_loading)
    else -> stringResource(R.string.home_api_config_unavailable)
}

@Composable
internal fun apiLinkedPanelErrorText(
    status: ClashApiClient.ApiStatus
): String = when (status.error) {
    "settings" -> stringResource(R.string.home_api_config_error_settings)
    "service-stopped" -> stringResource(R.string.home_api_config_error_service_stopped)
    "external-controller" -> stringResource(R.string.home_api_config_error_external_controller)
    "connections", "traffic", "providers" -> stringResource(R.string.home_api_config_error_connections)
    else -> stringResource(R.string.home_api_config_error_generic)
}
