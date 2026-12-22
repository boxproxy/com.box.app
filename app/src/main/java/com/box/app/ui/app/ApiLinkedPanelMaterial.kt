@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)

package com.box.app.ui.app

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.add
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeFlexibleTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.box.app.R
import com.box.app.data.backend.ClashApiClient
import com.box.app.data.backend.ProxySelectorRepository
import com.box.app.ui.component.ApiLinkedPage
import com.box.app.ui.component.material.ApiLinkedPagesMaterialTabs
import com.box.app.ui.component.material.MaterialExpressiveDropdownMenuGroup
import com.box.app.ui.component.material.MaterialExpressiveSelectableDropdownMenuItem
import com.box.app.ui.component.material.MaterialSegmentedDropdownItem
import com.box.app.ui.component.material.MaterialSegmentedGroup
import com.box.app.ui.component.material.MaterialSegmentedItem
import com.box.app.ui.component.material.MaterialSegmentedSurface
import com.box.app.ui.component.material.MaterialSegmentedSwitchItem
import com.box.app.ui.component.material.materialMonetPageContainerColor
import com.box.app.ui.component.material.materialMonetTopAppBarBlur
import com.box.app.ui.component.material.materialMonetBlurSource
import com.box.app.ui.component.material.materialMonetTopAppBarContainerColor
import top.yukonga.miuix.kmp.icon.extended.Settings

@Composable
internal fun ApiLinkedPanelMaterialFrame(
    currentPage: ApiLinkedPage,
    showBackButton: Boolean,
    onBack: () -> Unit,
    onOpenPage: (ApiLinkedPage) -> Unit,
    onOpenApiConfig: () -> Unit,
    panelActions: (@Composable RowScope.() -> Unit)?,
    panelTopExtra: (@Composable () -> Unit)?,
    modifier: Modifier = Modifier,
    content: @Composable (Dp, Dp, Modifier) -> Unit
) {
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(rememberTopAppBarState())
    val layoutDirection = LocalLayoutDirection.current
    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .nestedScroll(scrollBehavior.nestedScrollConnection)
            .background(materialMonetPageContainerColor()),
        containerColor = materialMonetPageContainerColor(),
        topBar = {
            Surface(
                modifier = Modifier.materialMonetTopAppBarBlur(),
                color = materialMonetTopAppBarContainerColor()
            ) {
                Column {
                    LargeFlexibleTopAppBar(
                        title = { Text(stringResource(R.string.nav_panel)) },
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
                        actions = {
                            panelActions?.invoke(this)
                            IconButton(onClick = onOpenApiConfig) {
                                Icon(
                                    imageVector = Icons.Outlined.Settings,
                                    contentDescription = stringResource(R.string.home_api_config_title)
                                )
                            }
                        },
                        colors = com.box.app.ui.component.material.materialMonetTopAppBarColors(),
                        windowInsets = WindowInsets.safeDrawing.only(
                            WindowInsetsSides.Top + WindowInsetsSides.Horizontal
                        ),
                        scrollBehavior = scrollBehavior
                    )
                    panelTopExtra?.invoke()
                    ApiLinkedPagesMaterialTabs(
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
                                WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)
                            )
                    )
                }
            }
        },
        contentWindowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .materialMonetBlurSource()
                .padding(
                    start = paddingValues.calculateStartPadding(layoutDirection),
                    end = paddingValues.calculateEndPadding(layoutDirection)
                )
        ) {
            content(
                paddingValues.calculateTopPadding() + 12.dp,
                paddingValues.calculateTopPadding(),
                Modifier.nestedScroll(scrollBehavior.nestedScrollConnection)
            )
        }
    }
}

@Composable
internal fun ApiLinkedPanelMaterialConfigDialog(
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

    AlertDialog(
        onDismissRequest = onDismissRequest,
        confirmButton = {
            TextButton(onClick = { onConfirm(draft) }) {
                Text(text = stringResource(android.R.string.ok))
            }
        },
        title = {
            Text(text = stringResource(R.string.home_api_config_title))
        },
        text = {
            ApiLinkedPanelMaterialConfigRows(
                status = status,
                draft = draft,
                trafficModeChanging = trafficModeChanging,
                trafficModeEnabled = trafficModeEnabled,
                trafficModes = trafficModes,
                onDraftChange = ::updateDraft
            )
        }
    )
}

@Composable
internal fun ApiLinkedPanelMaterialConfigRows(
    status: ClashApiClient.ApiStatus,
    draft: ApiLinkedPanelConfigDraft,
    trafficModeChanging: Boolean,
    trafficModeEnabled: Boolean,
    trafficModes: List<ProxySelectorRepository.TrafficMode>,
    onDraftChange: (ApiLinkedPanelConfigDraft) -> Unit
) {
    MaterialSegmentedGroup(
        modifier = Modifier.fillMaxWidth(),
        content = buildList<@Composable () -> Unit> {
            add {
                ApiLinkedPanelMaterialTrafficModeItem(
                    trafficMode = draft.trafficMode,
                    changing = trafficModeChanging,
                    enabled = trafficModeEnabled && !status.loading && status.available,
                    trafficModes = trafficModes,
                    onTrafficModeChange = { onDraftChange(draft.copy(trafficMode = it)) }
                )
            }
            add {
                MaterialSegmentedSwitchItem(
                    title = stringResource(R.string.home_api_config_custom_latency_url),
                    checked = draft.customLatencyTestUrlEnabled,
                    onCheckedChange = {
                        onDraftChange(draft.copy(customLatencyTestUrlEnabled = it))
                    }
                )
            }
            if (draft.customLatencyTestUrlEnabled) {
                add {
                    MaterialSegmentedSurface(modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = draft.customLatencyTestUrl,
                            onValueChange = {
                                onDraftChange(draft.copy(customLatencyTestUrl = it))
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 14.dp),
                            singleLine = true,
                            label = { Text(stringResource(R.string.home_api_config_latency_url)) }
                        )
                    }
                }
            }
            add {
                ApiLinkedPanelMaterialInfoItem(
                    label = stringResource(R.string.home_api_config_endpoint),
                    value = apiLinkedPanelEndpointText(status),
                    obscurable = status.available && status.endpoint.isNotBlank(),
                    revealed = draft.endpointRevealed,
                    onRevealedChange = {
                        onDraftChange(draft.copy(endpointRevealed = it))
                    },
                    valueColor = MaterialTheme.colorScheme.onSurface
                )
            }
            add {
                ApiLinkedPanelMaterialInfoItem(
                    label = stringResource(R.string.home_api_config_secret),
                    value = apiLinkedPanelSecretText(status),
                    obscurable = status.available && !status.secret.isNullOrBlank(),
                    revealed = draft.secretRevealed,
                    onRevealedChange = {
                        onDraftChange(draft.copy(secretRevealed = it))
                    },
                    valueColor = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    )
}

@Composable
internal fun ApiLinkedPanelMaterialTrafficModeItem(
    trafficMode: ProxySelectorRepository.TrafficMode?,
    changing: Boolean,
    enabled: Boolean,
    trafficModes: List<ProxySelectorRepository.TrafficMode>,
    onTrafficModeChange: (ProxySelectorRepository.TrafficMode) -> Unit
) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    val rowEnabled = enabled && !changing && trafficModes.isNotEmpty()
    MaterialSegmentedDropdownItem(
        title = stringResource(R.string.proxy_selector_mode),
        selectedText = trafficMode?.apiLinkedPanelLabel() ?: "--",
        expanded = expanded,
        enabled = rowEnabled,
        onExpandedChange = { expanded = it }
    ) {
        MaterialExpressiveDropdownMenuGroup {
            trafficModes.forEachIndexed { index, mode ->
                MaterialExpressiveSelectableDropdownMenuItem(
                    selected = trafficMode == mode,
                    itemIndex = index,
                    itemCount = trafficModes.size,
                    text = { Text(mode.apiLinkedPanelLabel()) },
                    onClick = {
                        expanded = false
                        onTrafficModeChange(mode)
                    }
                )
            }
        }
    }
}

@Composable
internal fun ApiLinkedPanelMaterialInfoItem(
    label: String,
    value: String,
    obscurable: Boolean,
    revealed: Boolean,
    onRevealedChange: (Boolean) -> Unit,
    valueColor: Color
) {
    val hidden = obscurable && !revealed
    MaterialSegmentedItem(
        onClick = {
            if (obscurable) onRevealedChange(!revealed)
        },
        headlineContent = {
            Text(text = label)
        },
        supportingContent = {
            Text(
                text = if (hidden) value.asApiLinkedPanelMaskedValue() else value,
                style = MaterialTheme.typography.bodyMedium,
                color = valueColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        },
        trailingContent = if (obscurable) {
            {
                IconButton(
                    modifier = Modifier.size(32.dp),
                    onClick = { onRevealedChange(!revealed) }
                ) {
                    Icon(
                        imageVector = if (revealed) {
                            Icons.Rounded.Visibility
                        } else {
                            Icons.Rounded.VisibilityOff
                        },
                        contentDescription = stringResource(
                            if (revealed) {
                                R.string.home_api_config_hide_value
                            } else {
                                R.string.home_api_config_show_value
                            }
                        ),
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
        } else {
            null
        }
    )
}
