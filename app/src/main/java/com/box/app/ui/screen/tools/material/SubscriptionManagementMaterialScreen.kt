package com.box.app.ui.screen.tools.material
import com.box.app.ui.screen.tools.*

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeFlexibleTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.box.app.R
import com.box.app.data.backend.SubscriptionRepository
import com.box.app.data.backend.SubscriptionUpdateRepository
import com.box.app.ui.component.material.MaterialSegmentedGroup
import com.box.app.ui.component.material.MaterialSegmentedSurface
import com.box.app.ui.component.material.MaterialSegmentedSwitchItem
import com.box.app.ui.component.material.materialMonetPageContainerColor
import com.box.app.ui.component.material.materialMonetTopAppBarBlur
import com.box.app.ui.component.material.materialMonetBlurSource
import com.box.app.ui.component.material.materialMonetTopAppBarContainerColor
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SubscriptionManagementMaterialScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(rememberTopAppBarState())
    val context = LocalContext.current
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
            .background(materialMonetPageContainerColor()),
        containerColor = materialMonetPageContainerColor(),
        topBar = {
            Surface(
                modifier = Modifier.materialMonetTopAppBarBlur(),
                color = materialMonetTopAppBarContainerColor()
            ) {
                Column {
                    LargeFlexibleTopAppBar(
                        navigationIcon = {
                            IconButton(onClick = onBack) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = stringResource(R.string.back)
                                )
                            }
                        },
                        title = { Text(stringResource(R.string.tools_subscription_management_title)) },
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
                                    contentDescription = stringResource(R.string.save)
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
                                    imageVector = Icons.Rounded.Download,
                                    contentDescription = stringResource(R.string.tools_update_action)
                                )
                            }
                        },
                        colors = com.box.app.ui.component.material.materialMonetTopAppBarColors(),
                        windowInsets = WindowInsets.safeDrawing.only(
                            WindowInsetsSides.Top + WindowInsetsSides.Horizontal
                        ),
                        scrollBehavior = scrollBehavior
                    )

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .windowInsetsPadding(
                                WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)
                            )
                            .padding(start = 16.dp, end = 16.dp, bottom = 12.dp)
                    ) {
                        MaterialSegmentedGroup(
                            modifier = Modifier.fillMaxWidth(),
                            content = listOf(
                                {
                                    MaterialSegmentedSwitchItem(
                                        title = stringResource(R.string.tools_subscription_update_subscription_title),
                                        checked = updateSubscriptionEnabled,
                                        onCheckedChange = { updateSubscriptionEnabled = it }
                                    )
                                }
                            )
                        )
                    }
                }
            }
        },
        contentWindowInsets = WindowInsets.safeDrawing.only(
            WindowInsetsSides.Top + WindowInsetsSides.Horizontal
        )
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .materialMonetBlurSource()
                .nestedScroll(scrollBehavior.nestedScrollConnection)
                .imePadding()
                .padding(horizontal = 16.dp),
            contentPadding = PaddingValues(
                top = paddingValues.calculateTopPadding() + 12.dp,
                bottom = paddingValues.calculateBottomPadding() + 12.dp
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                SubscriptionManagementMaterialPullCard(
                    userAgentState = pullUserAgentState,
                    enabled = updateSubscriptionEnabled
                )
            }
            item {
                SubscriptionManagementMaterialMihomoCard(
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
            item {
                SubscriptionManagementMaterialSingBoxCard(
                    urlState = singBoxUrlState,
                    enabled = updateSubscriptionEnabled
                )
            }
        }
    }
}

@Composable
private fun SubscriptionManagementMaterialPullCard(
    userAgentState: TextFieldState,
    enabled: Boolean
) {
    MaterialSegmentedGroup(
        modifier = Modifier.fillMaxWidth(),
        content = listOf(
            {
                MaterialSegmentedSurface(modifier = Modifier.fillMaxWidth()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 18.dp)
                    ) {
                        SubscriptionManagementMaterialInputField(
                            state = userAgentState,
                            enabled = enabled,
                            label = stringResource(R.string.tools_subscription_user_agent_hint)
                        )
                    }
                }
            }
        )
    )
}

@Composable
private fun SubscriptionManagementMaterialMihomoCard(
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
    val sectionContent = buildList<@Composable () -> Unit> {
        add {
            MaterialSegmentedSwitchItem(
                title = stringResource(R.string.tools_subscription_renew_title),
                checked = overrideConfigEnabled,
                enabled = enabled,
                onCheckedChange = onOverrideConfigChange
            )
        }
        add {
            MaterialSegmentedSurface(modifier = Modifier.fillMaxWidth()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 18.dp)
                ) {
                    SubscriptionManagementMaterialInputField(
                        state = subscriptionPathState,
                        enabled = enabled,
                        label = stringResource(R.string.tools_subscription_path_hint)
                    )
                }
            }
        }
        add {
            MaterialSegmentedSurface(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        SubscriptionManagementMaterialInputField(
                            state = providerState.intervalState,
                            enabled = enabled,
                            label = stringResource(R.string.tools_subscription_provider_interval_hint),
                            modifier = Modifier.weight(1f)
                        )
                        SubscriptionManagementMaterialInputField(
                            state = providerState.healthCheckIntervalState,
                            enabled = enabled,
                            label = stringResource(R.string.tools_subscription_health_check_interval_hint),
                            modifier = Modifier.weight(1f)
                        )
                    }
                    SubscriptionManagementMaterialInputField(
                        state = providerState.healthCheckUrlState,
                        enabled = enabled,
                        label = stringResource(R.string.tools_subscription_health_check_url_hint)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        SubscriptionManagementMaterialInputField(
                            state = providerState.healthCheckTimeoutState,
                            enabled = enabled,
                            label = stringResource(R.string.tools_subscription_health_check_timeout_hint),
                            modifier = Modifier.weight(1f)
                        )
                        SubscriptionManagementMaterialInputField(
                            state = providerState.healthCheckToleranceState,
                            enabled = enabled,
                            label = stringResource(R.string.tools_subscription_health_check_tolerance_hint),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
        safeItems.forEachIndexed { index, item ->
            add {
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

                    MaterialSegmentedSurface(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            SubscriptionManagementMaterialInputField(
                                state = nameState,
                                enabled = itemEnabled,
                                label = stringResource(R.string.tools_subscription_name_hint),
                                trailingContent = {
                                    IconButton(
                                        onClick = {
                                            if (!itemEnabled) return@IconButton
                                            onItemsChange(
                                                currentItems.removeMihomoSubscriptionItemOrClear(item.id)
                                            )
                                        },
                                        enabled = itemEnabled
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.DeleteOutline,
                                            contentDescription = null
                                        )
                                    }
                                }
                            )
                            SubscriptionManagementMaterialInputField(
                                state = urlState,
                                enabled = itemEnabled,
                                label = stringResource(R.string.tools_subscription_url_hint)
                            )
                        }
                    }
                }
            }
        }
        add {
            MaterialSegmentedSurface(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(enabled = enabled && !overrideConfigEnabled) {
                            onItemsChange(currentItems + createEmptyMihomoSubscriptionItem())
                        }
                        .padding(horizontal = 20.dp, vertical = 14.dp),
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
                            imageVector = Icons.Rounded.Add,
                            contentDescription = null,
                            tint = if (enabled && !overrideConfigEnabled) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                            }
                        )
                    }
                    Text(
                        text = stringResource(R.string.tools_subscription_add_item),
                        color = if (enabled && !overrideConfigEnabled) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                        }
                    )
                }
            }
        }
    }

    MaterialSegmentedGroup(
        modifier = Modifier.fillMaxWidth(),
        title = stringResource(R.string.proxy_core_mihomo),
        content = sectionContent
    )
}

@Composable
private fun SubscriptionManagementMaterialSingBoxCard(
    urlState: TextFieldState,
    enabled: Boolean
) {
    MaterialSegmentedGroup(
        modifier = Modifier.fillMaxWidth(),
        title = stringResource(R.string.proxy_core_sing_box),
        content = listOf(
            {
                MaterialSegmentedSurface(modifier = Modifier.fillMaxWidth()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 18.dp)
                    ) {
                        SubscriptionManagementMaterialInputField(
                            state = urlState,
                            enabled = enabled,
                            label = stringResource(R.string.tools_subscription_url_hint)
                        )
                    }
                }
            }
        )
    )
}

@Composable
private fun SubscriptionManagementMaterialInputField(
    state: TextFieldState,
    enabled: Boolean,
    label: String,
    modifier: Modifier = Modifier,
    trailingContent: @Composable (() -> Unit)? = null
) {
    val scrollState = rememberScrollState()

    OutlinedTextField(
        state = state,
        enabled = enabled,
        modifier = modifier.fillMaxWidth(),
        lineLimits = TextFieldLineLimits.SingleLine,
        scrollState = scrollState,
        shape = MaterialTheme.shapes.medium,
        label = { Text(label) },
        trailingIcon = trailingContent,
        colors = subscriptionManagementMaterialTextFieldColors()
    )
}

@Composable
private fun subscriptionManagementMaterialTextFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedContainerColor = Color.Transparent,
    unfocusedContainerColor = Color.Transparent,
    disabledContainerColor = Color.Transparent
)

