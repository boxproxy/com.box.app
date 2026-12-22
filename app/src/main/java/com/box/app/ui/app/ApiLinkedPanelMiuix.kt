package com.box.app.ui.app

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.add
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.box.app.R
import com.box.app.data.backend.ClashApiClient
import com.box.app.data.backend.ProxySelectorRepository
import com.box.app.ui.component.ApiLinkedPage
import com.box.app.ui.component.miuix.ApiLinkedPagesMiuixTabs
import com.box.app.ui.component.miuix.MiuixDialogScrollableContent
import com.box.app.ui.component.miuix.MiuixPopupDefaults
import com.box.app.ui.component.miuix.rememberMiuixDialogContentMaxHeight
import com.box.app.ui.theme.LocalEnableBlur
import com.box.app.ui.util.miuixTopBarProgressiveBlur
import com.box.app.ui.util.miuixBlurSource
import com.box.app.ui.util.rememberMiuixBlurBackdrop
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.BasicComponentDefaults
import top.yukonga.miuix.kmp.basic.ButtonDefaults as MiuixButtonDefaults
import top.yukonga.miuix.kmp.basic.Icon as MiuixIcon
import top.yukonga.miuix.kmp.basic.IconButton as MiuixIconButton
import top.yukonga.miuix.kmp.basic.Switch
import com.box.app.ui.component.miuix.MiuixCard
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Scaffold as MiuixScaffold
import top.yukonga.miuix.kmp.basic.Text as MiuixText
import top.yukonga.miuix.kmp.basic.TextButton as MiuixTextButton
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.basic.TopAppBar as MiuixTopAppBar
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Back
import top.yukonga.miuix.kmp.icon.extended.Hide
import top.yukonga.miuix.kmp.icon.extended.Settings
import top.yukonga.miuix.kmp.icon.extended.Show
import top.yukonga.miuix.kmp.preference.WindowDropdownPreference
import top.yukonga.miuix.kmp.window.WindowDialog

@Composable
internal fun ApiLinkedPanelMiuixFrame(
    currentPage: ApiLinkedPage,
    showBackButton: Boolean,
    onBack: () -> Unit,
    onOpenPage: (ApiLinkedPage) -> Unit,
    onOpenApiConfig: () -> Unit,
    panelNavigation: (@Composable () -> Unit)?,
    panelActions: (@Composable RowScope.() -> Unit)?,
    panelTopExtra: (@Composable () -> Unit)?,
    modifier: Modifier = Modifier,
    content: @Composable (Dp, Dp, Modifier) -> Unit
) {
    val scrollBehavior = MiuixScrollBehavior()
    val enableBlur = LocalEnableBlur.current
    val blurBackdrop = rememberMiuixBlurBackdrop(
        enabled = enableBlur,
        backgroundColor = MiuixTheme.colorScheme.surface
    )
    val blurActive = blurBackdrop != null
    val layoutDirection = LocalLayoutDirection.current

    MiuixScaffold(
        modifier = modifier
            .fillMaxSize()
            .background(MiuixTheme.colorScheme.surface),
        topBar = {
            Box(
                modifier = Modifier.miuixTopBarProgressiveBlur(
                    backdrop = blurBackdrop
                )
            ) {
                Column {
                    MiuixTopAppBar(
                        color = if (blurActive) Color.Transparent else MiuixTheme.colorScheme.surface,
                        title = stringResource(R.string.nav_panel),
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

                                panelNavigation != null -> {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        panelNavigation()
                                    }
                                }
                            }
                        },
                        actions = {
                            panelActions?.invoke(this)
                            MiuixIconButton(onClick = onOpenApiConfig) {
                                MiuixIcon(
                                    imageVector = MiuixIcons.Settings,
                                    contentDescription = stringResource(R.string.home_api_config_title),
                                    tint = MiuixTheme.colorScheme.onSurface
                                )
                            }
                        },
                        scrollBehavior = scrollBehavior
                    )
                    panelTopExtra?.invoke()
                    ApiLinkedPagesMiuixTabs(
                        currentPage = currentPage,
                        showProxySelector = true,
                        onOpenProxySelector = { onOpenPage(ApiLinkedPage.ProxySelector) },
                        onOpenNetSpeed = { onOpenPage(ApiLinkedPage.NetSpeed) },
                        onOpenSubscription = { onOpenPage(ApiLinkedPage.Subscription) },
                        onOpenRules = { onOpenPage(ApiLinkedPage.Rules) },
                        onOpenRuleProviders = { onOpenPage(ApiLinkedPage.RuleProviders) },
                        showRuleProviders = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .windowInsetsPadding(
                                WindowInsets.systemBars.add(WindowInsets.displayCutout)
                                    .only(WindowInsetsSides.Horizontal)
                            )
                            .padding(bottom = 8.dp),
                        horizontalPadding = 12.dp
                    )
                }
            }
        },
        contentWindowInsets = WindowInsets.systemBars.add(WindowInsets.displayCutout)
            .only(WindowInsetsSides.Horizontal)
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .miuixBlurSource(blurBackdrop)
                .padding(
                    start = paddingValues.calculateStartPadding(layoutDirection),
                    end = paddingValues.calculateEndPadding(layoutDirection)
                )
        ) {
            content(
                paddingValues.calculateTopPadding(),
                paddingValues.calculateTopPadding(),
                Modifier.nestedScroll(scrollBehavior.nestedScrollConnection)
            )
        }
    }
}

@Composable
internal fun ApiLinkedPanelMiuixConfigDialog(
    status: ClashApiClient.ApiStatus,
    trafficModeChanging: Boolean,
    trafficModeEnabled: Boolean,
    trafficModes: List<ProxySelectorRepository.TrafficMode>,
    initialDraft: ApiLinkedPanelConfigDraft,
    onConfirm: (ApiLinkedPanelConfigDraft) -> Unit,
    onDismissRequest: () -> Unit
) {
    var draft by remember { mutableStateOf(initialDraft) }
    var draftEdited by remember { mutableStateOf(false) }
    LaunchedEffect(initialDraft) {
        if (!draftEdited) draft = initialDraft
    }

    fun updateDraft(updated: ApiLinkedPanelConfigDraft) {
        draft = updated
        draftEdited = true
    }

    val contentMaxHeight = rememberMiuixDialogContentMaxHeight(
        portraitFraction = 0.46f,
        landscapeFraction = 0.5f,
        maxHeight = 440.dp,
        reservedHeight = 140.dp
    )
    val scrollState = rememberScrollState()

    WindowDialog(
        show = true,
        title = stringResource(R.string.home_api_config_title),
        onDismissRequest = onDismissRequest
    ) {
        LaunchedEffect(Unit) {
            scrollState.scrollTo(0)
        }

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            MiuixDialogScrollableContent(
                maxHeight = contentMaxHeight,
                scrollState = scrollState,
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ApiLinkedPanelMiuixConfigRows(
                    status = status,
                    draft = draft,
                    trafficModeChanging = trafficModeChanging,
                    trafficModeEnabled = trafficModeEnabled,
                    trafficModes = trafficModes,
                    onDraftChange = ::updateDraft
                )
            }
            MiuixTextButton(
                text = stringResource(android.R.string.ok),
                onClick = { onConfirm(draft) },
                modifier = Modifier.fillMaxWidth(),
                colors = MiuixButtonDefaults.textButtonColorsPrimary()
            )
        }
    }
}

@Composable
internal fun ApiLinkedPanelMiuixConfigRows(
    status: ClashApiClient.ApiStatus,
    draft: ApiLinkedPanelConfigDraft,
    trafficModeChanging: Boolean,
    trafficModeEnabled: Boolean,
    trafficModes: List<ProxySelectorRepository.TrafficMode>,
    onDraftChange: (ApiLinkedPanelConfigDraft) -> Unit
) {
    MiuixCard(
        modifier = Modifier.fillMaxWidth(),
        colors = MiuixPopupDefaults.cardColors()
    ) {
        ApiLinkedPanelMiuixTrafficModeItem(
            trafficMode = draft.trafficMode,
            changing = trafficModeChanging,
            enabled = trafficModeEnabled && !status.loading && status.available,
            trafficModes = trafficModes,
            onTrafficModeChange = { onDraftChange(draft.copy(trafficMode = it)) }
        )
        ApiLinkedPanelMiuixSwitchItem(
            title = stringResource(R.string.home_api_config_custom_latency_url),
            checked = draft.customLatencyTestUrlEnabled,
            onCheckedChange = {
                onDraftChange(draft.copy(customLatencyTestUrlEnabled = it))
            }
        )
        if (draft.customLatencyTestUrlEnabled) {
            TextField(
                value = draft.customLatencyTestUrl,
                onValueChange = { onDraftChange(draft.copy(customLatencyTestUrl = it)) },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 18.dp, end = 18.dp, bottom = 12.dp),
                label = stringResource(R.string.home_api_config_latency_url),
                singleLine = true
            )
        }
        ApiLinkedPanelMiuixInfoItem(
            label = stringResource(R.string.home_api_config_endpoint),
            value = apiLinkedPanelEndpointText(status),
            obscurable = status.available && status.endpoint.isNotBlank(),
            revealed = draft.endpointRevealed,
            onRevealedChange = { onDraftChange(draft.copy(endpointRevealed = it)) },
            valueColor = MiuixTheme.colorScheme.onSurface
        )
        ApiLinkedPanelMiuixInfoItem(
            label = stringResource(R.string.home_api_config_secret),
            value = apiLinkedPanelSecretText(status),
            obscurable = status.available && !status.secret.isNullOrBlank(),
            revealed = draft.secretRevealed,
            onRevealedChange = { onDraftChange(draft.copy(secretRevealed = it)) },
            valueColor = MiuixTheme.colorScheme.onSurface
        )
    }
}

@Composable
internal fun ApiLinkedPanelMiuixSwitchItem(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    BasicComponent(
        modifier = Modifier.fillMaxWidth(),
        title = title,
        onClick = { onCheckedChange(!checked) },
        endActions = {
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange
            )
        }
    )
}

@Composable
internal fun ApiLinkedPanelMiuixTrafficModeItem(
    trafficMode: ProxySelectorRepository.TrafficMode?,
    changing: Boolean,
    enabled: Boolean,
    trafficModes: List<ProxySelectorRepository.TrafficMode>,
    onTrafficModeChange: (ProxySelectorRepository.TrafficMode) -> Unit
) {
    val rowEnabled = enabled && !changing && trafficModes.isNotEmpty()
    val modes = trafficModes
    if (rowEnabled) {
        WindowDropdownPreference(
            title = stringResource(R.string.proxy_selector_mode),
            items = modes.map { it.apiLinkedPanelLabel() },
            selectedIndex = modes.indexOf(trafficMode).coerceAtLeast(0),
            onSelectedIndexChange = { index ->
                onTrafficModeChange(modes[index])
            }
        )
    } else {
        BasicComponent(
            modifier = Modifier.fillMaxWidth(),
            title = stringResource(R.string.proxy_selector_mode),
            endActions = {
                MiuixText(
                    text = trafficMode?.apiLinkedPanelLabel() ?: "--",
                    color = if (rowEnabled) {
                        MiuixTheme.colorScheme.primary
                    } else {
                        MiuixTheme.colorScheme.onSurfaceVariantSummary
                    },
                    fontSize = 15.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        )
    }
}

@Composable
internal fun ApiLinkedPanelMiuixInfoItem(
    label: String,
    value: String,
    obscurable: Boolean,
    revealed: Boolean,
    onRevealedChange: (Boolean) -> Unit,
    valueColor: Color
) {
    val hidden = obscurable && !revealed
    BasicComponent(
        modifier = Modifier.fillMaxWidth(),
        title = label,
        summary = if (hidden) value.asApiLinkedPanelMaskedValue() else value,
        summaryColor = BasicComponentDefaults.summaryColor(color = valueColor),
        onClick = {
            if (obscurable) onRevealedChange(!revealed)
        },
        endActions = if (obscurable) {
            {
                MiuixIconButton(onClick = { onRevealedChange(!revealed) }) {
                    MiuixIcon(
                        imageVector = if (revealed) {
                            MiuixIcons.Show
                        } else {
                            MiuixIcons.Hide
                        },
                        contentDescription = stringResource(
                            if (revealed) {
                                R.string.home_api_config_hide_value
                            } else {
                                R.string.home_api_config_show_value
                            }
                        ),
                        tint = MiuixTheme.colorScheme.onSurfaceVariantSummary
                    )
                }
            }
        } else {
            null
        }
    )
}
