package com.box.app.ui.screen.tools.miuix
import com.box.app.ui.screen.tools.*

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.add
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Save
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.box.app.R
import com.box.app.data.backend.SubscriptionRepository
import com.box.app.data.backend.SubscriptionUpdateRepository
import com.box.app.ui.theme.LocalEnableBlur
import com.box.app.ui.util.miuixTopBarProgressiveBlur
import com.box.app.ui.util.miuixBlurSource
import com.box.app.ui.util.rememberMiuixBlurBackdrop
import top.yukonga.miuix.kmp.basic.BasicComponent
import com.box.app.ui.component.miuix.MiuixCard as Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.Switch
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.basic.TopAppBar
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.AddCircle
import top.yukonga.miuix.kmp.icon.extended.Back
import top.yukonga.miuix.kmp.icon.extended.Delete
import top.yukonga.miuix.kmp.icon.extended.Download
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.overScrollVertical
import top.yukonga.miuix.kmp.utils.scrollEndHaptic
import kotlinx.coroutines.launch

@Composable
fun SubscriptionManagementMiuixScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scrollBehavior = MiuixScrollBehavior()
    val context = LocalContext.current
    val enableBlur = LocalEnableBlur.current
    val blurBackdrop = rememberMiuixBlurBackdrop(
        enabled = enableBlur,
        backgroundColor = MiuixTheme.colorScheme.surface
    )
    val blurActive = blurBackdrop != null
    var updateSubscriptionEnabled by rememberSaveable { mutableStateOf(false) }
    var overrideConfigEnabled by rememberSaveable { mutableStateOf(false) }
    val pullUserAgentState = rememberTextFieldState()
    val subscriptionPathState = rememberTextFieldState()
    val mihomoProviderIntervalState = rememberTextFieldState()
    val mihomoHealthCheckUrlState = rememberTextFieldState()
    val mihomoHealthCheckIntervalState = rememberTextFieldState()
    val mihomoHealthCheckTimeoutState = rememberTextFieldState()
    val mihomoHealthCheckToleranceState = rememberTextFieldState()
    val singBoxUrlState = rememberTextFieldState()
    var mihomoItems by remember {
        mutableStateOf(emptyList<MihomoSubscriptionItem>())
    }
    var settingsLoaded by rememberSaveable { mutableStateOf(false) }
    var isSaving by rememberSaveable { mutableStateOf(false) }
    var isUpdating by rememberSaveable { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val saveSuccessText = stringResource(R.string.common_save_success)
    val saveFailedText = stringResource(R.string.subscription_management_save_failed)
    val updateWorkingText = stringResource(R.string.subscription_management_update_working)
    val updateSuccessText = stringResource(R.string.subscription_management_update_success)
    val updateFailedText = stringResource(R.string.common_update_failed_check_tool_log)
    val cardColors = CardDefaults.defaultColors(
        color = MiuixTheme.colorScheme.surfaceContainer,
        contentColor = MiuixTheme.colorScheme.onSurfaceContainer
    )

    LaunchedEffect(settingsLoaded) {
        if (settingsLoaded) return@LaunchedEffect
        val result = SubscriptionRepository.loadSubscriptionSettings()
        val data = result.data ?: run {
            if (!result.error.isNullOrBlank()) {
                Toast.makeText(context, result.error, Toast.LENGTH_SHORT).show()
            }
            settingsLoaded = true
            return@LaunchedEffect
        }
        updateSubscriptionEnabled = data.updateSubscription
        overrideConfigEnabled = data.renew
        pullUserAgentState.setTextAndPlaceCursorAtEnd(data.pullUserAgent)
        subscriptionPathState.setTextAndPlaceCursorAtEnd(data.mihomoProvidePath)
        mihomoProviderIntervalState.setTextAndPlaceCursorAtEnd(data.mihomoProviderInterval)
        mihomoHealthCheckUrlState.setTextAndPlaceCursorAtEnd(data.mihomoHealthCheckUrl)
        mihomoHealthCheckIntervalState.setTextAndPlaceCursorAtEnd(data.mihomoHealthCheckInterval)
        mihomoHealthCheckTimeoutState.setTextAndPlaceCursorAtEnd(data.mihomoHealthCheckTimeout)
        mihomoHealthCheckToleranceState.setTextAndPlaceCursorAtEnd(data.mihomoHealthCheckTolerance)
        singBoxUrlState.setTextAndPlaceCursorAtEnd(data.singBoxUrl)
        val size = maxOf(data.mihomoUrls.size, data.mihomoConfigs.size)
        val items = if (size == 0) {
            listOf(createEmptyMihomoSubscriptionItem())
        } else {
            (0 until size).map { index ->
                createMihomoSubscriptionItem(
                    name = data.mihomoConfigs.getOrNull(index).orEmpty(),
                    url = data.mihomoUrls.getOrNull(index).orEmpty()
                )
            }
        }
        mihomoItems = items
        settingsLoaded = true
    }

    Scaffold(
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
                    TopAppBar(
                        color = if (blurActive) Color.Transparent else MiuixTheme.colorScheme.surface,
                        title = stringResource(R.string.tools_subscription_management_title),
                        navigationIcon = {
                            IconButton(onClick = onBack) {
                                Icon(
                                    imageVector = MiuixIcons.Back,
                                    contentDescription = stringResource(R.string.back),
                                    tint = MiuixTheme.colorScheme.onSurface
                                )
                            }
                        },
                        actions = {
                            IconButton(
                                onClick = {
                                    if (isSaving) return@IconButton
                                    if (!settingsLoaded) {
                                        Toast.makeText(context, saveFailedText, Toast.LENGTH_SHORT).show()
                                        return@IconButton
                                    }
                                    val settings = buildCurrentSubscriptionSettings(
                                        updateSubscriptionEnabled = updateSubscriptionEnabled,
                                        overrideConfigEnabled = overrideConfigEnabled,
                                        pullUserAgentState = pullUserAgentState,
                                        subscriptionPathState = subscriptionPathState,
                                        mihomoProviderState = SubscriptionMihomoProviderFormState(
                                            intervalState = mihomoProviderIntervalState,
                                            healthCheckUrlState = mihomoHealthCheckUrlState,
                                            healthCheckIntervalState = mihomoHealthCheckIntervalState,
                                            healthCheckTimeoutState = mihomoHealthCheckTimeoutState,
                                            healthCheckToleranceState = mihomoHealthCheckToleranceState
                                        ),
                                        mihomoItems = mihomoItems,
                                        singBoxUrlState = singBoxUrlState
                                    )
                                    isSaving = true
                                    scope.launch {
                                        val result = SubscriptionRepository.saveSubscriptionSettings(settings)
                                        val error = result.error
                                        Toast.makeText(
                                            context,
                                            if (error.isNullOrBlank()) {
                                                saveSuccessText
                                            } else {
                                                error.ifBlank { saveFailedText }
                                            },
                                            Toast.LENGTH_SHORT
                                        ).show()
                                        isSaving = false
                                    }
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Save,
                                    contentDescription = stringResource(R.string.save),
                                    tint = MiuixTheme.colorScheme.onSurface
                                )
                            }
                            IconButton(
                                onClick = {
                                    if (isUpdating) return@IconButton
                                    if (!settingsLoaded) {
                                        Toast.makeText(context, updateFailedText, Toast.LENGTH_SHORT).show()
                                        return@IconButton
                                    }
                                    val settings = buildCurrentSubscriptionSettings(
                                        updateSubscriptionEnabled = updateSubscriptionEnabled,
                                        overrideConfigEnabled = overrideConfigEnabled,
                                        pullUserAgentState = pullUserAgentState,
                                        subscriptionPathState = subscriptionPathState,
                                        mihomoProviderState = SubscriptionMihomoProviderFormState(
                                            intervalState = mihomoProviderIntervalState,
                                            healthCheckUrlState = mihomoHealthCheckUrlState,
                                            healthCheckIntervalState = mihomoHealthCheckIntervalState,
                                            healthCheckTimeoutState = mihomoHealthCheckTimeoutState,
                                            healthCheckToleranceState = mihomoHealthCheckToleranceState
                                        ),
                                        mihomoItems = mihomoItems,
                                        singBoxUrlState = singBoxUrlState
                                    )
                                    isUpdating = true
                                    scope.launch {
                                        Toast.makeText(context, updateWorkingText, Toast.LENGTH_SHORT).show()
                                        val saveResult = SubscriptionRepository.saveSubscriptionSettings(settings)
                                        val saveError = saveResult.error
                                        if (!saveError.isNullOrBlank()) {
                                            Toast.makeText(
                                                context,
                                                saveError.ifBlank { saveFailedText },
                                                Toast.LENGTH_SHORT
                                            ).show()
                                            isUpdating = false
                                            return@launch
                                        }
                                        val result = SubscriptionUpdateRepository.updateSubscriptions(settings)
                                        val message = if (result.isSuccess) {
                                            result.output.ifBlank { updateSuccessText }
                                        } else {
                                            result.output.ifBlank { updateFailedText }
                                        }
                                        Toast.makeText(context, message, Toast.LENGTH_LONG).show()
                                        isUpdating = false
                                    }
                                }
                            ) {
                                Icon(
                                    imageVector = MiuixIcons.Download,
                                    contentDescription = stringResource(R.string.tools_update_action),
                                    tint = MiuixTheme.colorScheme.onSurface
                                )
                            }
                        },
                        scrollBehavior = scrollBehavior
                    )

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .windowInsetsPadding(
                                WindowInsets.systemBars.add(WindowInsets.displayCutout)
                                    .only(WindowInsetsSides.Horizontal)
                            )
                            .padding(start = 12.dp, end = 12.dp, bottom = 12.dp)
                    ) {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = cardColors
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 18.dp, vertical = 16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = stringResource(R.string.tools_subscription_update_subscription_title),
                                    modifier = Modifier.weight(1f),
                                    color = MiuixTheme.colorScheme.onSurface
                                )
                                Switch(
                                    checked = updateSubscriptionEnabled,
                                    onCheckedChange = { updateSubscriptionEnabled = it }
                                )
                            }
                        }
                    }
                }
            }
        },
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
                    .imePadding()
                    .padding(horizontal = 12.dp)
                    .alpha(1f),
                contentPadding = innerPadding,
                verticalArrangement = Arrangement.spacedBy(12.dp),
                overscrollEffect = null
            ) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = cardColors
                        ) {
                            SubscriptionManagementMiuixPullCard(
                                userAgentState = pullUserAgentState,
                                enabled = updateSubscriptionEnabled
                            )
                        }
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = cardColors
                        ) {
                            SubscriptionManagementMiuixMihomoCard(
                                items = mihomoItems,
                                overrideConfigEnabled = overrideConfigEnabled,
                                subscriptionPathState = subscriptionPathState,
                                providerState = SubscriptionMihomoProviderFormState(
                                    intervalState = mihomoProviderIntervalState,
                                    healthCheckUrlState = mihomoHealthCheckUrlState,
                                    healthCheckIntervalState = mihomoHealthCheckIntervalState,
                                    healthCheckTimeoutState = mihomoHealthCheckTimeoutState,
                                    healthCheckToleranceState = mihomoHealthCheckToleranceState
                                ),
                                enabled = updateSubscriptionEnabled,
                                onOverrideConfigChange = { overrideConfigEnabled = it },
                                onItemsChange = { mihomoItems = it }
                            )
                        }
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = cardColors
                        ) {
                            SubscriptionManagementMiuixSingBoxCard(
                                urlState = singBoxUrlState,
                                enabled = updateSubscriptionEnabled
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SubscriptionManagementMiuixPullCard(
    userAgentState: TextFieldState,
    enabled: Boolean
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (enabled) 1f else 0.5f)
    ) {
        SubscriptionManagementMiuixInputField(
            state = userAgentState,
            enabled = enabled,
            label = stringResource(R.string.tools_subscription_user_agent_hint),
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp)
        )
    }
}

@Composable
private fun SubscriptionManagementMiuixMihomoCard(
    items: List<MihomoSubscriptionItem>,
    overrideConfigEnabled: Boolean,
    subscriptionPathState: TextFieldState,
    providerState: SubscriptionMihomoProviderFormState,
    enabled: Boolean,
    onOverrideConfigChange: (Boolean) -> Unit,
    onItemsChange: (List<MihomoSubscriptionItem>) -> Unit
) {
    val safeItems = if (items.isEmpty()) listOf(createEmptyMihomoSubscriptionItem()) else items
    val currentItems by rememberUpdatedState(safeItems)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (enabled) 1f else 0.5f)
    ) {
        Text(
            text = stringResource(R.string.proxy_core_mihomo),
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp),
            color = MiuixTheme.colorScheme.onSurface
        )
        BasicComponent(
            title = stringResource(R.string.tools_subscription_renew_title),
            onClick = {
                if (!enabled) return@BasicComponent
                onOverrideConfigChange(!overrideConfigEnabled)
            },
            enabled = enabled,
            endActions = {
                Switch(
                    checked = overrideConfigEnabled,
                    onCheckedChange = onOverrideConfigChange,
                    enabled = enabled
                )
            }
        )
        SubscriptionManagementMiuixInputField(
            state = subscriptionPathState,
            enabled = enabled,
            label = stringResource(R.string.tools_subscription_path_hint),
            modifier = Modifier.padding(start = 18.dp, end = 18.dp, bottom = 12.dp)
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 18.dp, end = 18.dp, bottom = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SubscriptionManagementMiuixInputField(
                state = providerState.intervalState,
                enabled = enabled,
                label = stringResource(R.string.tools_subscription_provider_interval_hint),
                modifier = Modifier.weight(1f)
            )
            SubscriptionManagementMiuixInputField(
                state = providerState.healthCheckIntervalState,
                enabled = enabled,
                label = stringResource(R.string.tools_subscription_health_check_interval_hint),
                modifier = Modifier.weight(1f)
            )
        }
        SubscriptionManagementMiuixInputField(
            state = providerState.healthCheckUrlState,
            enabled = enabled,
            label = stringResource(R.string.tools_subscription_health_check_url_hint),
            modifier = Modifier.padding(start = 18.dp, end = 18.dp, bottom = 12.dp)
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 18.dp, end = 18.dp, bottom = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SubscriptionManagementMiuixInputField(
                state = providerState.healthCheckTimeoutState,
                enabled = enabled,
                label = stringResource(R.string.tools_subscription_health_check_timeout_hint),
                modifier = Modifier.weight(1f)
            )
            SubscriptionManagementMiuixInputField(
                state = providerState.healthCheckToleranceState,
                enabled = enabled,
                label = stringResource(R.string.tools_subscription_health_check_tolerance_hint),
                modifier = Modifier.weight(1f)
            )
        }
        safeItems.forEachIndexed { index, item ->
            key(item.id) {
                val nameState = rememberTextFieldState(initialText = item.name)
                val urlState = rememberTextFieldState(initialText = item.url)
                val itemEnabled = enabled && (!overrideConfigEnabled || index == 0)
                val currentName by rememberUpdatedState(item.name)
                val currentUrl by rememberUpdatedState(item.url)

                LaunchedEffect(currentName) {
                    if (nameState.text.toString() != currentName) {
                        nameState.setTextAndPlaceCursorAtEnd(currentName)
                    }
                }
                LaunchedEffect(currentUrl) {
                    if (urlState.text.toString() != currentUrl) {
                        urlState.setTextAndPlaceCursorAtEnd(currentUrl)
                    }
                }
                LaunchedEffect(nameState, item.id) {
                    snapshotFlow { nameState.text.toString() }.collect { updated ->
                        if (updated != currentName) {
                            onItemsChange(currentItems.updateMihomoSubscriptionName(item.id, updated))
                        }
                    }
                }
                LaunchedEffect(urlState, item.id) {
                    snapshotFlow { urlState.text.toString() }.collect { updated ->
                        if (updated != currentUrl) {
                            onItemsChange(currentItems.updateMihomoSubscriptionUrl(item.id, updated))
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    SubscriptionManagementMiuixInputField(
                        state = nameState,
                        enabled = itemEnabled,
                        label = stringResource(R.string.tools_subscription_name_hint),
                        modifier = Modifier.padding(horizontal = 18.dp),
                        trailingIcon = {
                            IconButton(
                                onClick = {
                                    if (!itemEnabled) return@IconButton
                                    onItemsChange(
                                        currentItems.removeMihomoSubscriptionItemOrClear(item.id)
                                    )
                                }
                            ) {
                                Icon(
                                    imageVector = MiuixIcons.Delete,
                                    contentDescription = null,
                                    tint = if (itemEnabled) {
                                        MiuixTheme.colorScheme.onSurface
                                    } else {
                                        MiuixTheme.colorScheme.disabledOnSecondaryVariant
                                    }
                                )
                            }
                        }
                    )
                    SubscriptionManagementMiuixInputField(
                        state = urlState,
                        enabled = itemEnabled,
                        label = stringResource(R.string.tools_subscription_url_hint),
                        modifier = Modifier.padding(horizontal = 18.dp)
                    )
                }
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(enabled = enabled && !overrideConfigEnabled) {
                    onItemsChange(currentItems + createEmptyMihomoSubscriptionItem())
                }
                .padding(horizontal = 18.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = {
                    if (enabled && !overrideConfigEnabled) {
                        onItemsChange(currentItems + createEmptyMihomoSubscriptionItem())
                    }
                },
                enabled = enabled && !overrideConfigEnabled
            ) {
                Icon(
                    imageVector = MiuixIcons.AddCircle,
                    contentDescription = null,
                    tint = if (enabled && !overrideConfigEnabled) {
                        MiuixTheme.colorScheme.primary
                    } else {
                        MiuixTheme.colorScheme.disabledOnSecondaryVariant
                    }
                )
            }
            Text(
                text = stringResource(R.string.tools_subscription_add_item),
                color = if (enabled && !overrideConfigEnabled) {
                    MiuixTheme.colorScheme.primary
                } else {
                    MiuixTheme.colorScheme.disabledOnSecondaryVariant
                }
            )
        }
    }
}

@Composable
private fun SubscriptionManagementMiuixSingBoxCard(
    urlState: TextFieldState,
    enabled: Boolean
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (enabled) 1f else 0.5f)
    ) {
        Text(
            text = stringResource(R.string.proxy_core_sing_box),
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp),
            color = MiuixTheme.colorScheme.onSurface
        )
        SubscriptionManagementMiuixInputField(
            state = urlState,
            enabled = enabled,
            label = stringResource(R.string.tools_subscription_url_hint),
            modifier = Modifier.padding(start = 18.dp, end = 18.dp, top = 16.dp, bottom = 16.dp)
        )
    }
}

@Composable
private fun SubscriptionManagementMiuixInputField(
    state: TextFieldState,
    enabled: Boolean,
    label: String,
    modifier: Modifier = Modifier,
    trailingIcon: (@Composable () -> Unit)? = null
) {
    val scrollState = rememberScrollState()
    TextField(
        state = state,
        enabled = enabled,
        modifier = modifier.fillMaxWidth(),
        label = label,
        useLabelAsPlaceholder = false,
        lineLimits = TextFieldLineLimits.SingleLine,
        scrollState = scrollState,
        trailingIcon = trailingIcon
    )
}


