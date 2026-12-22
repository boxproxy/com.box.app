@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)

package com.box.app.ui.screen.home.material

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeFlexibleTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.box.app.R
import com.box.app.data.PolicyIconOverride
import com.box.app.data.PolicyIconSource
import com.box.app.data.ProxySelectorPreferences
import com.box.app.data.backend.ClashApiClient
import com.box.app.data.backend.HomeServiceRepository
import com.box.app.data.backend.PolicyIconRepository
import com.box.app.data.backend.ProxySelectorRepository
import com.box.app.ui.component.material.MaterialEmptyStateCard
import com.box.app.ui.component.material.MaterialExpressiveActionDropdownMenuItem
import com.box.app.ui.component.material.MaterialExpressiveDropdownMenu
import com.box.app.ui.component.material.MaterialExpressiveDropdownMenuGroup
import com.box.app.ui.component.material.PanelMaterialTabRow
import com.box.app.ui.component.material.materialMonetBlurSource
import com.box.app.ui.component.material.materialMonetCardContainerColor
import com.box.app.ui.component.material.materialMonetPageContainerColor
import com.box.app.ui.component.material.materialMonetTopAppBarBlur
import com.box.app.ui.component.material.materialMonetTopAppBarColors
import com.box.app.ui.component.material.materialMonetTopAppBarContainerColor
import com.box.app.ui.component.proxyIconUriOrNull
import com.box.app.ui.screen.home.ProxySelectorUiState
import com.box.app.ui.screen.home.apiPanelUnavailableHint
import com.box.app.ui.screen.home.apiPanelUnavailableTitle
import com.box.app.ui.screen.home.apiUnavailable
import com.box.app.ui.screen.home.proxySelectorGroupColumnCount
import com.box.app.ui.screen.home.toUiState
import kotlinx.coroutines.launch

@Composable
fun CustomPolicyIconsMaterialScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val layoutDirection = LocalLayoutDirection.current
    val scope = rememberCoroutineScope()
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(rememberTopAppBarState())
    val serviceState by HomeServiceRepository.state.collectAsState()
    var state by remember {
        mutableStateOf(ProxySelectorRepository.cachedLoad()?.toUiState() ?: ProxySelectorUiState())
    }
    var iconPackUrls by remember {
        mutableStateOf(ProxySelectorPreferences.loadPolicyIconPackUrls(context))
    }
    var customIcons by remember {
        mutableStateOf(ProxySelectorPreferences.loadPolicyIconOverrides(context))
    }
    var actionTarget by remember { mutableStateOf<ProxySelectorRepository.ProxyGroup?>(null) }
    var localImportTarget by remember { mutableStateOf<String?>(null) }
    var urlTarget by remember { mutableStateOf<ProxySelectorRepository.ProxyGroup?>(null) }
    var iconPackTarget by remember { mutableStateOf<ProxySelectorRepository.ProxyGroup?>(null) }
    var removeTargetName by remember { mutableStateOf<String?>(null) }
    var showClearAllCustomIcons by remember { mutableStateOf(false) }
    var showIconPackDialog by remember { mutableStateOf(false) }
    val groupColumns = remember(
        ProxySelectorPreferences.loadGroupMultiColumn(context),
        configuration.screenWidthDp
    ) {
        proxySelectorGroupColumnCount(
            enabled = ProxySelectorPreferences.loadGroupMultiColumn(context),
            screenWidth = configuration.screenWidthDp.dp,
            horizontalPadding = 32.dp
        )
    }

    fun setCustomIcon(policyName: String, override: PolicyIconOverride) {
        PolicyIconRepository.saveCustomIcon(context, policyName, override)
        customIcons = ProxySelectorPreferences.loadPolicyIconOverrides(context)
    }

    fun refreshPolicies() {
        scope.launch {
            state = state.copy(loading = state.groups.isEmpty(), error = null)
            val result = runCatching { ProxySelectorRepository.load() }
            state = result.fold(
                onSuccess = { it.toUiState() },
                onFailure = { throwable ->
                    val message = throwable.message ?: "unknown"
                    ProxySelectorUiState(
                        loading = false,
                        status = ClashApiClient.ApiStatus(available = false, error = message),
                        error = message
                    )
                }
            )
        }
    }

    LaunchedEffect(serviceState.loading, serviceState.info.isRunning) {
        if (serviceState.loading) return@LaunchedEffect
        if (serviceState.info.isRunning) {
            ProxySelectorRepository.invalidateLoadCache()
            refreshPolicies()
        } else {
            val message = context.getString(R.string.home_api_config_error_service_stopped)
            state = ProxySelectorUiState(
                loading = false,
                status = ClashApiClient.ApiStatus(available = false, error = message),
                error = message
            )
        }
    }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        val policyName = localImportTarget
        localImportTarget = null
        if (uri != null && policyName != null) {
            scope.launch {
                PolicyIconRepository.importLocalIcon(context, policyName, uri)
                    .onSuccess { customIcons = ProxySelectorPreferences.loadPolicyIconOverrides(context) }
                    .onFailure { throwable ->
                        Toast.makeText(
                            context,
                            context.getString(
                                R.string.proxy_selector_policy_icon_import_failed,
                                throwable.message ?: "unknown"
                            ),
                            Toast.LENGTH_SHORT
                        ).show()
                    }
            }
        }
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
                LargeFlexibleTopAppBar(
                    title = { Text(stringResource(R.string.proxy_selector_policy_icons)) },
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = stringResource(R.string.back)
                            )
                        }
                    },
                    actions = {
                        IconButton(onClick = { showIconPackDialog = true }) {
                            Icon(
                                imageVector = Icons.Rounded.Link,
                                contentDescription = stringResource(R.string.proxy_selector_icon_pack)
                            )
                        }
                        IconButton(
                            onClick = { showClearAllCustomIcons = true },
                            enabled = customIcons.isNotEmpty()
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = stringResource(R.string.proxy_selector_policy_icon_clear_all)
                            )
                        }
                    },
                    colors = materialMonetTopAppBarColors(),
                    windowInsets = WindowInsets.safeDrawing.only(
                        WindowInsetsSides.Top + WindowInsetsSides.Horizontal
                    ),
                    scrollBehavior = scrollBehavior
                )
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
                .nestedScroll(scrollBehavior.nestedScrollConnection),
            contentPadding = PaddingValues(
                start = paddingValues.calculateStartPadding(layoutDirection) + 16.dp,
                end = paddingValues.calculateEndPadding(layoutDirection) + 16.dp,
                top = paddingValues.calculateTopPadding(),
                bottom = paddingValues.calculateBottomPadding() + 16.dp
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when {
                state.loading -> item {
                    MaterialEmptyStateCard(
                        title = stringResource(R.string.proxy_backend_loading),
                        leadingContent = {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        }
                    )
                }

                state.groups.isEmpty() -> item {
                    if (state.apiUnavailable()) {
                        MaterialEmptyStateCard(
                            title = apiPanelUnavailableTitle(),
                            subtitle = apiPanelUnavailableHint()
                        )
                    } else {
                        MaterialEmptyStateCard(
                            title = stringResource(R.string.proxy_selector_empty_groups)
                        )
                    }
                }

                else -> state.groups.chunked(groupColumns).forEach { groupRow ->
                    item(key = groupRow.joinToString(separator = "|") { it.name }) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            groupRow.forEach { group ->
                                Box(modifier = Modifier.weight(1f)) {
                                    PolicyIconMaterialCard(
                                        group = group,
                                        override = customIcons[group.name],
                                        compact = groupColumns > 1,
                                        onClick = { actionTarget = group }
                                    )
                                    PolicyIconMaterialActionsMenu(
                                        expanded = actionTarget?.name == group.name,
                                        customIcon = customIcons[group.name] != null,
                                        modifier = Modifier.align(Alignment.TopEnd),
                                        onDismiss = { actionTarget = null },
                                        onImportLocal = {
                                            actionTarget = null
                                            localImportTarget = group.name
                                            photoPicker.launch(
                                                PickVisualMediaRequest(
                                                    ActivityResultContracts.PickVisualMedia.ImageOnly
                                                )
                                            )
                                        },
                                        onImportUrl = {
                                            actionTarget = null
                                            urlTarget = group
                                        },
                                        onImportFromPack = {
                                            actionTarget = null
                                            iconPackTarget = group
                                        },
                                        onRemoveCustom = {
                                            actionTarget = null
                                            removeTargetName = group.name
                                        }
                                    )
                                }
                            }
                            repeat(groupColumns - groupRow.size) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }
    }

    if (showIconPackDialog) {
        PolicyIconPackConfigMaterialDialog(
            iconPackUrls = iconPackUrls,
            onDismiss = { showIconPackDialog = false },
            onSave = { urls ->
                iconPackUrls = urls
                ProxySelectorPreferences.savePolicyIconPackUrls(context, urls)
                showIconPackDialog = false
            }
        )
    }
    urlTarget?.let { group ->
        PolicyIconUrlMaterialDialog(
            onDismiss = { urlTarget = null },
            onApply = { url ->
                setCustomIcon(
                    group.name,
                    PolicyIconOverride(source = PolicyIconSource.Url, uri = url)
                )
                urlTarget = null
            }
        )
    }
    iconPackTarget?.let { group ->
        PolicyIconPackPickerMaterialDialog(
            iconPackUrls = iconPackUrls,
            onDismiss = { iconPackTarget = null },
            onSelect = { url ->
                setCustomIcon(
                    group.name,
                    PolicyIconOverride(source = PolicyIconSource.IconPack, uri = url)
                )
                iconPackTarget = null
            }
        )
    }
    removeTargetName?.let { policyName ->
        AlertDialog(
            onDismissRequest = { removeTargetName = null },
            title = { Text(stringResource(R.string.proxy_selector_policy_icon_remove_title)) },
            text = {
                Text(
                    text = stringResource(R.string.proxy_selector_policy_icon_remove_message, policyName)
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        PolicyIconRepository.removeCustomIcon(context, policyName)
                        customIcons = ProxySelectorPreferences.loadPolicyIconOverrides(context)
                        removeTargetName = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    )
                ) {
                    Text(text = stringResource(R.string.proxy_selector_policy_icon_remove_confirm))
                }
            },
            dismissButton = {
                TextButton(onClick = { removeTargetName = null }) {
                    Text(stringResource(android.R.string.cancel))
                }
            }
        )
    }
    if (showClearAllCustomIcons) {
        AlertDialog(
            onDismissRequest = { showClearAllCustomIcons = false },
            title = { Text(stringResource(R.string.proxy_selector_policy_icon_clear_all_title)) },
            text = {
                Text(
                    text = stringResource(R.string.proxy_selector_policy_icon_clear_all_message)
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        PolicyIconRepository.removeAllCustomIcons(context)
                        customIcons = ProxySelectorPreferences.loadPolicyIconOverrides(context)
                        showClearAllCustomIcons = false
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    )
                ) {
                    Text(
                        text = stringResource(R.string.proxy_selector_policy_icon_clear_all_confirm)
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearAllCustomIcons = false }) {
                    Text(stringResource(android.R.string.cancel))
                }
            }
        )
    }
}

@Composable
private fun PolicyIconMaterialCard(
    group: ProxySelectorRepository.ProxyGroup,
    override: PolicyIconOverride?,
    compact: Boolean,
    onClick: () -> Unit
) {
    val icon = proxyIconUriOrNull(override?.uri ?: group.icon)
    val custom = override != null
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(
            containerColor = if (custom) {
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.62f)
            } else {
                materialMonetCardContainerColor()
            }
        ),
        border = if (custom) {
            BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.7f))
        } else {
            null
        }
    ) {
        Row(
            modifier = Modifier.padding(if (compact) 12.dp else 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (icon != null) {
                AsyncImage(
                    model = icon,
                    contentDescription = null,
                    modifier = Modifier
                        .size(if (compact) 36.dp else 42.dp)
                        .clip(MaterialTheme.shapes.small),
                    contentScale = ContentScale.Crop
                )
            } else {
                Surface(
                    modifier = Modifier.size(if (compact) 36.dp else 42.dp),
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.surfaceVariant
                ) {}
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = group.name,
                        modifier = Modifier.weight(1f),
                        style = if (compact) MaterialTheme.typography.titleSmall else MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (custom) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.proxy_selector_policy_icon_custom),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1
                        )
                    }
                }
                Text(
                    text = group.type,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                group.now?.takeIf { it.isNotBlank() }?.let { selected ->
                    Text(
                        text = selected,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun PolicyIconMaterialActionsMenu(
    expanded: Boolean,
    customIcon: Boolean,
    modifier: Modifier,
    onDismiss: () -> Unit,
    onImportLocal: () -> Unit,
    onImportUrl: () -> Unit,
    onImportFromPack: () -> Unit,
    onRemoveCustom: () -> Unit
) {
    MaterialExpressiveDropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismiss,
        modifier = modifier
    ) {
        val actions = buildList<Pair<String, () -> Unit>> {
            add(stringResource(R.string.proxy_selector_policy_icon_import_local) to onImportLocal)
            add(stringResource(R.string.proxy_selector_policy_icon_from_url) to onImportUrl)
            add(stringResource(R.string.proxy_selector_policy_icon_from_pack) to onImportFromPack)
            if (customIcon) {
                add(stringResource(R.string.proxy_selector_policy_icon_remove_custom) to onRemoveCustom)
            }
        }
        MaterialExpressiveDropdownMenuGroup {
            actions.forEachIndexed { index, (label, action) ->
                MaterialExpressiveActionDropdownMenuItem(
                    itemIndex = index,
                    itemCount = actions.size,
                    text = { Text(label) },
                    onClick = action
                )
            }
        }
    }
}

@Composable
private fun PolicyIconUrlMaterialDialog(
    onDismiss: () -> Unit,
    onApply: (String) -> Unit
) {
    var value by remember { mutableStateOf("") }
    var error by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.proxy_selector_policy_icon_url_title)) },
        text = {
            OutlinedTextField(
                value = value,
                onValueChange = {
                    value = it
                    error = false
                },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                isError = error,
                textStyle = MaterialTheme.typography.bodyLarge.copy(
                    color = MaterialTheme.colorScheme.onSurface
                ),
                colors = policyIconMaterialTextFieldColors(),
                label = { Text(stringResource(R.string.proxy_selector_policy_icon_url_label)) },
                supportingText = if (error) {
                    { Text(stringResource(R.string.proxy_selector_policy_icon_invalid_url)) }
                } else {
                    null
                }
            )
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val url = PolicyIconRepository.normalizeRemoteIconUrl(value)
                    if (url == null) error = true else onApply(url)
                }
            ) {
                Text(stringResource(R.string.proxy_selector_policy_icon_apply))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(android.R.string.cancel)) }
        }
    )
}

@Composable
private fun PolicyIconPackPickerMaterialDialog(
    iconPackUrls: List<String>,
    onDismiss: () -> Unit,
    onSelect: (String) -> Unit
) {
    var loading by remember { mutableStateOf(true) }
    var packs by remember { mutableStateOf(emptyList<PolicyIconRepository.IconPack>()) }
    var loadError by remember { mutableStateOf<String?>(null) }
    var selectedPackIndex by remember { mutableStateOf(0) }
    var searchVisible by rememberSaveable { mutableStateOf(false) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    val sheetState = rememberBottomSheetState(initialValue = SheetValue.Hidden)
    LaunchedEffect(iconPackUrls) {
        loading = true
        val result = PolicyIconRepository.loadIconPackEntries(iconPackUrls)
        packs = result.packs
        selectedPackIndex = selectedPackIndex.coerceIn(0, (packs.size - 1).coerceAtLeast(0))
        loadError = result.error
        loading = false
    }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = materialMonetPageContainerColor()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 24.dp, end = 12.dp, top = 4.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.proxy_selector_policy_icon_pack_picker_title),
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = {
                    if (searchVisible) {
                        searchQuery = ""
                    }
                    searchVisible = !searchVisible
                    if (!searchVisible) {
                        searchQuery = ""
                    }
                }) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = stringResource(R.string.proxy_selector_policy_icon_search),
                        tint = if (searchVisible) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        }
                    )
                }
            }
            AnimatedVisibility(
                visible = searchVisible,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp),
                    singleLine = true,
                    shape = RoundedCornerShape(28.dp),
                    textStyle = MaterialTheme.typography.bodyLarge.copy(
                        color = MaterialTheme.colorScheme.onSurface
                    ),
                    colors = policyIconMaterialTextFieldColors(),
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null
                        )
                    },
                    placeholder = {
                        Text(stringResource(R.string.proxy_selector_policy_icon_search))
                    }
                )
            }
            Column(modifier = Modifier.fillMaxWidth()) {
                when {
                    loading -> Box(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                    }
                    packs.isEmpty() -> Box(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(stringResource(R.string.proxy_selector_policy_icon_pack_empty))
                    }
                    else -> {
                        val selectedPack = packs[selectedPackIndex.coerceIn(0, packs.lastIndex)]
                        val visibleIcons = remember(selectedPack, searchQuery) {
                            val query = searchQuery.trim()
                            selectedPack.icons.filter { entry ->
                                query.isEmpty() || entry.name.contains(query, ignoreCase = true)
                            }
                        }
                        PanelMaterialTabRow(
                            tabs = packs.map { it.name },
                            selectedTabIndex = selectedPackIndex,
                            onTabSelected = { selectedPackIndex = it },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        if (visibleIcons.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 420.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(stringResource(R.string.proxy_selector_policy_icon_search_empty))
                            }
                        } else {
                            LazyVerticalGrid(
                                columns = GridCells.Adaptive(minSize = 80.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 420.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                itemsIndexed(
                                    items = visibleIcons,
                                    key = { index, entry -> "${entry.name}:${entry.iconUrl}:$index" }
                                ) { _, entry ->
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(12.dp))
                                            .clickable { onSelect(entry.iconUrl) }
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 6.dp, vertical = 8.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            AsyncImage(
                                                model = entry.iconUrl,
                                                contentDescription = null,
                                                modifier = Modifier
                                                    .size(42.dp)
                                                    .clip(MaterialTheme.shapes.small),
                                                contentScale = ContentScale.Crop
                                            )
                                            Text(
                                                text = entry.name,
                                                modifier = Modifier.fillMaxWidth().basicMarquee(),
                                                style = MaterialTheme.typography.labelSmall,
                                                maxLines = 1,
                                                softWrap = false,
                                                textAlign = TextAlign.Center
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                loadError?.let { error ->
                    Text(
                        text = stringResource(R.string.proxy_selector_policy_icon_pack_load_failed, error),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
    }
}

@Composable
private fun PolicyIconPackConfigMaterialDialog(
    iconPackUrls: List<String>,
    onDismiss: () -> Unit,
    onSave: (List<String>) -> Unit
) {
    var draftUrls by remember { mutableStateOf(iconPackUrls) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.proxy_selector_icon_pack)) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 280.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                draftUrls.forEachIndexed { index, url ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = url,
                            onValueChange = { value ->
                                draftUrls = draftUrls.mapIndexed { itemIndex, item ->
                                    if (itemIndex == index) value else item
                                }
                            },
                            modifier = Modifier.weight(1f),
                            singleLine = true,
                            label = { Text(stringResource(R.string.proxy_selector_icon_pack_url)) },
                            textStyle = MaterialTheme.typography.bodyLarge.copy(
                                color = MaterialTheme.colorScheme.onSurface
                            ),
                            colors = policyIconMaterialTextFieldColors()
                        )
                        IconButton(onClick = {
                            draftUrls = draftUrls.filterIndexed { itemIndex, _ -> itemIndex != index }
                        }) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = stringResource(R.string.proxy_selector_remove_icon_pack),
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    IconButton(onClick = { draftUrls = draftUrls + "" }) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = stringResource(R.string.proxy_selector_add_icon_pack),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(draftUrls) }) { Text(stringResource(android.R.string.ok)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(android.R.string.cancel)) }
        }
    )
}

@Composable
private fun policyIconMaterialTextFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedTextColor = MaterialTheme.colorScheme.onSurface,
    unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
    focusedLabelColor = MaterialTheme.colorScheme.primary,
    unfocusedLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
    cursorColor = MaterialTheme.colorScheme.primary
)
