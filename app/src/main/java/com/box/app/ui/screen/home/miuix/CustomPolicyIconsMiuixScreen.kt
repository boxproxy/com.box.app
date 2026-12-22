package com.box.app.ui.screen.home.miuix

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.add
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.box.app.R
import com.box.app.data.PolicyIconOverride
import com.box.app.data.PolicyIconSource
import com.box.app.data.ProxySelectorPreferences
import com.box.app.data.backend.ClashApiClient
import com.box.app.data.backend.HomeServiceRepository
import com.box.app.data.backend.PolicyIconRepository
import com.box.app.data.backend.ProxySelectorRepository
import com.box.app.ui.component.miuix.MiuixEmptyStateCard
import com.box.app.ui.component.miuix.MiuixDialogScrollableContent
import com.box.app.ui.component.miuix.PanelMiuixTabRow
import com.box.app.ui.component.miuix.miuixCardBackground
import com.box.app.ui.component.miuix.miuixCardClick
import com.box.app.ui.component.miuix.rememberMiuixDialogContentMaxHeight
import com.box.app.ui.component.proxyIconUriOrNull
import com.box.app.ui.screen.home.ProxySelectorMiuixCardCornerRadius
import com.box.app.ui.screen.home.ProxySelectorUiState
import com.box.app.ui.screen.home.apiPanelUnavailableHint
import com.box.app.ui.screen.home.apiPanelUnavailableTitle
import com.box.app.ui.screen.home.apiUnavailable
import com.box.app.ui.screen.home.proxySelectorGroupColumnCount
import com.box.app.ui.screen.home.toUiState
import com.box.app.ui.theme.LocalEnableBlur
import com.box.app.ui.util.miuixTopBarProgressiveBlur
import com.box.app.ui.util.miuixBlurSource
import com.box.app.ui.util.rememberMiuixBlurBackdrop
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.ButtonDefaults as MiuixButtonDefaults
import top.yukonga.miuix.kmp.basic.DropdownImpl
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.InfiniteProgressIndicator
import top.yukonga.miuix.kmp.basic.ListPopupColumn
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.PopupPositionProvider
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton as MiuixTextButton
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.basic.TopAppBar
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.basic.SearchCleanup
import top.yukonga.miuix.kmp.icon.extended.AddCircle
import top.yukonga.miuix.kmp.icon.extended.Back
import top.yukonga.miuix.kmp.icon.extended.Delete
import top.yukonga.miuix.kmp.icon.extended.Link
import top.yukonga.miuix.kmp.icon.extended.Search
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.window.WindowDialog
import top.yukonga.miuix.kmp.window.WindowBottomSheet
import top.yukonga.miuix.kmp.overlay.OverlayListPopup
import top.yukonga.miuix.kmp.utils.overScrollVertical

@Composable
fun CustomPolicyIconsMiuixScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val layoutDirection = LocalLayoutDirection.current
    val scope = rememberCoroutineScope()
    val scrollBehavior = MiuixScrollBehavior()
    val serviceState by HomeServiceRepository.state.collectAsState()
    val blurBackdrop = rememberMiuixBlurBackdrop(
        enabled = LocalEnableBlur.current,
        backgroundColor = MiuixTheme.colorScheme.surface
    )
    val blurActive = blurBackdrop != null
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
            horizontalPadding = 24.dp
        )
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

    fun setCustomIcon(policyName: String, override: PolicyIconOverride) {
        PolicyIconRepository.saveCustomIcon(context, policyName, override)
        customIcons = ProxySelectorPreferences.loadPolicyIconOverrides(context)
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
            .background(MiuixTheme.colorScheme.surface),
        topBar = {
            Box(
                modifier = Modifier.miuixTopBarProgressiveBlur(
                    backdrop = blurBackdrop
                )
            ) {
                TopAppBar(
                    color = if (blurActive) MiuixTheme.colorScheme.surface.copy(alpha = 0f) else MiuixTheme.colorScheme.surface,
                    title = stringResource(R.string.proxy_selector_policy_icons),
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
                        IconButton(onClick = { showIconPackDialog = true }) {
                            Icon(
                                imageVector = MiuixIcons.Link,
                                contentDescription = stringResource(R.string.proxy_selector_icon_pack),
                                tint = MiuixTheme.colorScheme.onSurface
                            )
                        }
                        IconButton(
                            onClick = { showClearAllCustomIcons = true },
                            enabled = customIcons.isNotEmpty()
                        ) {
                            Icon(
                                imageVector = MiuixIcons.Delete,
                                contentDescription = stringResource(R.string.proxy_selector_policy_icon_clear_all),
                                tint = MiuixTheme.colorScheme.onSurface
                            )
                        }
                    },
                    scrollBehavior = scrollBehavior
                )
            }
        },
        contentWindowInsets = WindowInsets.systemBars.add(WindowInsets.displayCutout)
            .only(WindowInsetsSides.Horizontal)
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .miuixBlurSource(blurBackdrop)
                .overScrollVertical()
                .nestedScroll(scrollBehavior.nestedScrollConnection),
            contentPadding = PaddingValues(
                start = paddingValues.calculateStartPadding(layoutDirection) + 12.dp,
                end = paddingValues.calculateEndPadding(layoutDirection) + 12.dp,
                top = paddingValues.calculateTopPadding() + 12.dp,
                bottom = paddingValues.calculateBottomPadding() + 16.dp
            ),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            when {
                state.loading -> item {
                    MiuixEmptyStateCard(
                        title = stringResource(R.string.proxy_backend_loading),
                        leadingContent = {
                            InfiniteProgressIndicator(
                                color = MiuixTheme.colorScheme.primary,
                                size = 18.dp,
                                strokeWidth = 1.7.dp,
                                orbitingDotSize = 1.7.dp
                            )
                        }
                    )
                }

                state.groups.isEmpty() -> item {
                    if (state.apiUnavailable()) {
                        MiuixEmptyStateCard(
                            title = apiPanelUnavailableTitle(),
                            subtitle = apiPanelUnavailableHint()
                        )
                    } else {
                        MiuixEmptyStateCard(
                            title = stringResource(R.string.proxy_selector_empty_groups)
                        )
                    }
                }

                else -> state.groups.chunked(groupColumns).forEach { groupRow ->
                    item(key = groupRow.joinToString(separator = "|") { it.name }) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            groupRow.forEach { group ->
                                Box(modifier = Modifier.weight(1f)) {
                                    PolicyIconMiuixCard(
                                        group = group,
                                        override = customIcons[group.name],
                                        compact = groupColumns > 1,
                                        onClick = { actionTarget = group }
                                    )
                                    PolicyIconMiuixActionsMenu(
                                        show = actionTarget?.name == group.name,
                                        customIcon = customIcons[group.name] != null,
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
        PolicyIconPackConfigMiuixDialog(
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
        PolicyIconUrlMiuixDialog(
            onDismiss = { urlTarget = null },
            onApply = { url ->
                setCustomIcon(group.name, PolicyIconOverride(PolicyIconSource.Url, url))
                urlTarget = null
            }
        )
    }
    iconPackTarget?.let { group ->
        PolicyIconPackPickerMiuixDialog(
            iconPackUrls = iconPackUrls,
            onDismiss = { iconPackTarget = null },
            onSelect = { url ->
                setCustomIcon(group.name, PolicyIconOverride(PolicyIconSource.IconPack, url))
                iconPackTarget = null
            }
        )
    }
    removeTargetName?.let { policyName ->
        WindowDialog(
            show = true,
            title = stringResource(R.string.proxy_selector_policy_icon_remove_title),
            onDismissRequest = { removeTargetName = null }
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    text = stringResource(R.string.proxy_selector_policy_icon_remove_message, policyName),
                    modifier = Modifier.fillMaxWidth(),
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    textAlign = TextAlign.Center
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    MiuixTextButton(
                        text = stringResource(android.R.string.cancel),
                        onClick = { removeTargetName = null },
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(20.dp))
                    MiuixTextButton(
                        text = stringResource(R.string.proxy_selector_policy_icon_remove_confirm),
                        onClick = {
                            PolicyIconRepository.removeCustomIcon(context, policyName)
                            customIcons = ProxySelectorPreferences.loadPolicyIconOverrides(context)
                            removeTargetName = null
                        },
                        modifier = Modifier.weight(1f),
                        colors = MiuixButtonDefaults.textButtonColors(
                            color = MiuixTheme.colorScheme.error,
                            textColor = MiuixTheme.colorScheme.onError
                        )
                    )
                }
            }
        }
    }
    if (showClearAllCustomIcons) {
        WindowDialog(
            show = true,
            title = stringResource(R.string.proxy_selector_policy_icon_clear_all_title),
            onDismissRequest = { showClearAllCustomIcons = false }
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    text = stringResource(R.string.proxy_selector_policy_icon_clear_all_message),
                    modifier = Modifier.fillMaxWidth(),
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    textAlign = TextAlign.Center
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    MiuixTextButton(
                        text = stringResource(android.R.string.cancel),
                        onClick = { showClearAllCustomIcons = false },
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(20.dp))
                    MiuixTextButton(
                        text = stringResource(R.string.proxy_selector_policy_icon_clear_all_confirm),
                        onClick = {
                            PolicyIconRepository.removeAllCustomIcons(context)
                            customIcons = ProxySelectorPreferences.loadPolicyIconOverrides(context)
                            showClearAllCustomIcons = false
                        },
                        modifier = Modifier.weight(1f),
                        colors = MiuixButtonDefaults.textButtonColors(
                            color = MiuixTheme.colorScheme.error,
                            textColor = MiuixTheme.colorScheme.onError
                        )
                    )
                }
            }
        }
    }
}

@Composable
private fun PolicyIconMiuixCard(
    group: ProxySelectorRepository.ProxyGroup,
    override: PolicyIconOverride?,
    compact: Boolean,
    onClick: () -> Unit
) {
    val icon = proxyIconUriOrNull(override?.uri ?: group.icon)
    val custom = override != null
    val shape = RoundedCornerShape(ProxySelectorMiuixCardCornerRadius)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .then(
                if (custom) {
                    Modifier.border(
                        width = 1.dp,
                        color = MiuixTheme.colorScheme.primary.copy(alpha = 0.72f),
                        shape = shape
                    )
                } else {
                    Modifier
                }
            )
            .miuixCardBackground(
                color = if (custom) {
                    MiuixTheme.colorScheme.surfaceContainerHigh
                } else {
                    MiuixTheme.colorScheme.surfaceContainer
                },
                cornerRadius = ProxySelectorMiuixCardCornerRadius
            )
            .miuixCardClick(showIndication = true, onClick = onClick)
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
                        .clip(RoundedCornerShape(8.dp)),
                    contentScale = ContentScale.Crop
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(if (compact) 36.dp else 42.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(MiuixTheme.colorScheme.surfaceContainerHighest)
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = group.name,
                        modifier = Modifier.weight(1f),
                        fontWeight = FontWeight.SemiBold,
                        color = MiuixTheme.colorScheme.onSurface,
                        fontSize = if (compact) 15.sp else 16.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (custom) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.proxy_selector_policy_icon_custom),
                            color = MiuixTheme.colorScheme.primary,
                            fontSize = 12.sp,
                            maxLines = 1
                        )
                    }
                }
                Text(
                    text = group.type,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    fontSize = 13.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                group.now?.takeIf { it.isNotBlank() }?.let { selected ->
                    Text(
                        text = selected,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        fontSize = 13.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun PolicyIconMiuixActionsMenu(
    show: Boolean,
    customIcon: Boolean,
    onDismiss: () -> Unit,
    onImportLocal: () -> Unit,
    onImportUrl: () -> Unit,
    onImportFromPack: () -> Unit,
    onRemoveCustom: () -> Unit
) {
    OverlayListPopup(
        show = show,
        alignment = PopupPositionProvider.Align.End,
        onDismissRequest = onDismiss
    ) {
        ListPopupColumn {
            val actions = buildList {
                add(stringResource(R.string.proxy_selector_policy_icon_import_local) to onImportLocal)
                add(stringResource(R.string.proxy_selector_policy_icon_from_url) to onImportUrl)
                add(stringResource(R.string.proxy_selector_policy_icon_from_pack) to onImportFromPack)
                if (customIcon) {
                    add(stringResource(R.string.proxy_selector_policy_icon_remove_custom) to onRemoveCustom)
                }
            }
            actions.forEachIndexed { index, (label, action) ->
                DropdownImpl(
                    text = label,
                    optionSize = actions.size,
                    isSelected = false,
                    index = index,
                    onSelectedIndexChange = { action() }
                )
            }
        }
    }
}

@Composable
private fun PolicyIconUrlMiuixDialog(
    onDismiss: () -> Unit,
    onApply: (String) -> Unit
) {
    var value by remember { mutableStateOf("") }
    var error by remember { mutableStateOf(false) }
    WindowDialog(
        show = true,
        title = stringResource(R.string.proxy_selector_policy_icon_url_title),
        onDismissRequest = onDismiss
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            TextField(
                value = value,
                onValueChange = {
                    value = it
                    error = false
                },
                modifier = Modifier.fillMaxWidth(),
                label = stringResource(R.string.proxy_selector_policy_icon_url_label),
                textStyle = policyIconMiuixTextFieldStyle(),
                singleLine = true
            )
            if (error) {
                Text(
                    text = stringResource(R.string.proxy_selector_policy_icon_invalid_url),
                    color = MiuixTheme.colorScheme.error,
                    fontSize = 12.sp
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                MiuixTextButton(
                    text = stringResource(android.R.string.cancel),
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(20.dp))
                MiuixTextButton(
                    text = stringResource(R.string.proxy_selector_policy_icon_apply),
                    onClick = {
                        val url = PolicyIconRepository.normalizeRemoteIconUrl(value)
                        if (url == null) error = true else onApply(url)
                    },
                    modifier = Modifier.weight(1f),
                    colors = MiuixButtonDefaults.textButtonColorsPrimary()
                )
            }
        }
    }
}

@Composable
private fun PolicyIconPackPickerMiuixDialog(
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
    LaunchedEffect(iconPackUrls) {
        loading = true
        val result = PolicyIconRepository.loadIconPackEntries(iconPackUrls)
        packs = result.packs
        selectedPackIndex = selectedPackIndex.coerceIn(0, (packs.size - 1).coerceAtLeast(0))
        loadError = result.error
        loading = false
    }
    WindowBottomSheet(
        show = true,
        title = stringResource(R.string.proxy_selector_policy_icon_pack_picker_title),
        endAction = {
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
                    imageVector = MiuixIcons.Search,
                    contentDescription = stringResource(R.string.proxy_selector_policy_icon_search),
                    tint = MiuixTheme.colorScheme.onSurface
                )
            }
        },
        onDismissRequest = onDismiss
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            AnimatedVisibility(
                visible = searchVisible,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                TextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp),
                    label = stringResource(R.string.proxy_selector_policy_icon_search),
                    textStyle = policyIconMiuixTextFieldStyle(),
                    useLabelAsPlaceholder = true,
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            Box(
                                modifier = Modifier.padding(start = 6.dp, end = 8.dp),
                                contentAlignment = Alignment.CenterStart
                            ) {
                                Icon(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .clickable { searchQuery = "" },
                                    imageVector = MiuixIcons.Basic.SearchCleanup,
                                    contentDescription = null,
                                    tint = MiuixTheme.colorScheme.onSurfaceContainerHighest
                                )
                            }
                        }
                    },
                    singleLine = true
                )
            }
            Column(modifier = Modifier.fillMaxWidth()) {
                when {
                    loading -> Box(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        InfiniteProgressIndicator(
                            color = MiuixTheme.colorScheme.primary,
                            size = 20.dp,
                            strokeWidth = 1.8.dp,
                            orbitingDotSize = 1.8.dp
                        )
                    }

                    packs.isEmpty() -> Box(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = stringResource(R.string.proxy_selector_policy_icon_pack_empty),
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                        )
                    }

                    else -> {
                        val selectedPack = packs[selectedPackIndex.coerceIn(0, packs.lastIndex)]
                        val visibleIcons = remember(selectedPack, searchQuery) {
                            val query = searchQuery.trim()
                            selectedPack.icons.filter { entry ->
                                query.isEmpty() || entry.name.contains(query, ignoreCase = true)
                            }
                        }
                        PanelMiuixTabRow(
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
                                Text(
                                    text = stringResource(R.string.proxy_selector_policy_icon_search_empty),
                                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                                )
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
                                            .miuixCardClick(
                                                showIndication = true,
                                                onClick = { onSelect(entry.iconUrl) }
                                            )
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
                                                    .clip(RoundedCornerShape(7.dp)),
                                                contentScale = ContentScale.Crop
                                            )
                                            Text(
                                                text = entry.name,
                                                modifier = Modifier.fillMaxWidth().basicMarquee(),
                                                color = MiuixTheme.colorScheme.onSurface,
                                                fontSize = 12.sp,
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
                        color = MiuixTheme.colorScheme.error,
                        fontSize = 12.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun PolicyIconPackConfigMiuixDialog(
    iconPackUrls: List<String>,
    onDismiss: () -> Unit,
    onSave: (List<String>) -> Unit
) {
    var draftUrls by remember { mutableStateOf(iconPackUrls) }
    val contentMaxHeight = rememberMiuixDialogContentMaxHeight(
        portraitFraction = 0.46f,
        landscapeFraction = 0.5f,
        maxHeight = 440.dp,
        reservedHeight = 140.dp
    )
    val scrollState = rememberScrollState()
    WindowDialog(
        show = true,
        title = stringResource(R.string.proxy_selector_icon_pack),
        onDismissRequest = onDismiss
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            MiuixDialogScrollableContent(
                maxHeight = contentMaxHeight,
                scrollState = scrollState,
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                draftUrls.forEachIndexed { index, url ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextField(
                            value = url,
                            onValueChange = { value ->
                                draftUrls = draftUrls.mapIndexed { itemIndex, item ->
                                    if (itemIndex == index) value else item
                                }
                            },
                            modifier = Modifier.weight(1f),
                            label = stringResource(R.string.proxy_selector_icon_pack_url),
                            textStyle = policyIconMiuixTextFieldStyle(),
                            singleLine = true
                        )
                        IconButton(onClick = {
                            draftUrls = draftUrls.filterIndexed { itemIndex, _ -> itemIndex != index }
                        }) {
                            Icon(
                                imageVector = MiuixIcons.Delete,
                                contentDescription = stringResource(R.string.proxy_selector_remove_icon_pack),
                                tint = MiuixTheme.colorScheme.error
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
                            imageVector = MiuixIcons.AddCircle,
                            contentDescription = stringResource(R.string.proxy_selector_add_icon_pack),
                            tint = MiuixTheme.colorScheme.primary
                        )
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                MiuixTextButton(
                    text = stringResource(android.R.string.cancel),
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(20.dp))
                MiuixTextButton(
                    text = stringResource(android.R.string.ok),
                    onClick = { onSave(draftUrls) },
                    modifier = Modifier.weight(1f),
                    colors = MiuixButtonDefaults.textButtonColorsPrimary()
                )
            }
        }
    }
}

@Composable
private fun policyIconMiuixTextFieldStyle() = MiuixTheme.textStyles.main.copy(
    color = MiuixTheme.colorScheme.onSurface
)
