package com.box.app.ui.screen.web.material
import com.box.app.ui.screen.web.WebPanelBackHandler
import com.box.app.ui.screen.web.WebViewContent
import com.box.app.ui.screen.web.isSupportedPanelUrl
import com.box.app.ui.screen.web.normalizePanelUrl
import com.box.app.ui.screen.web.rememberWebPanelSheetListMaxHeight

import android.webkit.URLUtil
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.box.app.R
import com.box.app.data.SavedWebPanel
import com.box.app.data.WebPanelPreferences
import com.box.app.data.backend.WebUiPanelRepository
import com.box.app.ui.component.material.materialMonetActionIconColor
import com.box.app.ui.component.material.materialMonetCardContainerColor
import com.box.app.ui.component.material.materialMonetPageContainerColor
import com.box.app.ui.component.material.MaterialSegmentedGroup
import com.box.app.ui.component.material.MaterialSegmentedItem
import com.box.app.ui.theme.LocalIsDarkTheme
import com.box.app.ui.screen.web.zashboardMonetStylesheet
import kotlinx.coroutines.launch

@Composable
fun WebUiMaterialScreen(
    onBack: () -> Unit,
    enablePredictiveBackAnimation: Boolean,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var localPanelUrl by rememberSaveable { mutableStateOf<String?>(null) }
    var localPanelLoading by rememberSaveable { mutableStateOf(true) }
    val builtInPanels = remember(context, localPanelUrl) {
        listOf(
            MaterialWebPanelItem(
                id = MaterialWebPanelId.Local,
                title = context.getString(R.string.web_ui_panel_local_name),
                url = localPanelUrl,
                icon = Icons.Rounded.Home
            ),
            MaterialWebPanelItem(
                id = MaterialWebPanelId.Zashboard,
                title = "Zashboard",
                url = "http://board.zash.run.place",
                icon = Icons.Rounded.Public
            ),
            MaterialWebPanelItem(
                id = MaterialWebPanelId.MetaCubeXd,
                title = "MetaCubeXD",
                url = "http://metacubex.github.io/metacubexd",
                icon = Icons.Rounded.Public
            ),
            MaterialWebPanelItem(
                id = MaterialWebPanelId.SingBox,
                title = "Sing-Box",
                url = "http://sing-box-dashboard.sagernet.org",
                icon = Icons.Rounded.Public
            )
        )
    }
    val initialCustomPanels = remember(context) {
        WebPanelPreferences.loadWebUiCustomPanels(context).map {
            MaterialWebCustomPanelItem(id = it.id, title = it.title, url = it.url)
        }
    }
    val initialSelectedPanelId = remember(context) {
        WebPanelPreferences.loadWebUiSelectedPanel(context, MaterialWebPanelId.Local)
    }
    LaunchedEffect(Unit) {
        val result = WebUiPanelRepository.loadLocalPanelUrl()
        localPanelUrl = result.data
        localPanelLoading = false
    }

    MaterialWebScreen(
        onBack = onBack,
        enablePredictiveBackAnimation = enablePredictiveBackAnimation,
        modifier = modifier,
        builtInPanels = builtInPanels,
        defaultPanelId = MaterialWebPanelId.Local,
        initialCustomPanels = initialCustomPanels,
        initialSelectedPanelId = initialSelectedPanelId,
        localPanelLoading = localPanelLoading,
        onPersistCustomPanels = { panels ->
            WebPanelPreferences.saveWebUiCustomPanels(
                context,
                panels.map { SavedWebPanel(id = it.id, title = it.title, url = it.url) }
            )
        },
        onPersistSelectedPanelId = { panelId ->
            WebPanelPreferences.saveWebUiSelectedPanel(context, panelId)
        },
        onRefreshLocalPanel = {
            localPanelLoading = true
            scope.launch {
                val result = WebUiPanelRepository.loadLocalPanelUrl()
                localPanelUrl = result.data
                localPanelLoading = false
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun webMaterialTopAppBarColors() = TopAppBarDefaults.topAppBarColors(
    containerColor = materialMonetPageContainerColor(),
    scrolledContainerColor = materialMonetPageContainerColor(),
    navigationIconContentColor = materialMonetActionIconColor(),
    actionIconContentColor = materialMonetActionIconColor(),
    titleContentColor = MaterialTheme.colorScheme.onSurface
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun MaterialWebScreen(
    onBack: () -> Unit,
    enablePredictiveBackAnimation: Boolean,
    builtInPanels: List<MaterialWebPanelItem>,
    defaultPanelId: String,
    initialCustomPanels: List<MaterialWebCustomPanelItem> = emptyList(),
    initialSelectedPanelId: String = defaultPanelId,
    localPanelLoading: Boolean = false,
    onPersistCustomPanels: (List<MaterialWebCustomPanelItem>) -> Unit = {},
    onPersistSelectedPanelId: (String) -> Unit = {},
    onRefreshLocalPanel: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val isDarkTheme = LocalIsDarkTheme.current
    val monetStylesheet = zashboardMonetStylesheet(MaterialTheme.colorScheme)
    val cacheClearedMessage = stringResource(R.string.web_action_cache_cleared)
    val addPanelNameRequiredMessage = stringResource(R.string.web_ui_add_panel_name_required)
    val addPanelUrlInvalidMessage = stringResource(R.string.web_ui_add_panel_url_invalid)
    val invalidPanelUrlMessage = stringResource(R.string.web_ui_add_panel_url_invalid)
    val localPanelUnavailableMessage = stringResource(R.string.web_ui_local_panel_unavailable)

    val customPanels = remember(initialCustomPanels) {
        mutableStateListOf<MaterialWebCustomPanelItem>().apply {
            addAll(initialCustomPanels)
        }
    }

    var pageTitle by rememberSaveable { mutableStateOf<String?>(null) }
    var pageLoading by rememberSaveable { mutableStateOf(true) }
    var refreshing by rememberSaveable { mutableStateOf(false) }
    var clearingCache by rememberSaveable { mutableStateOf(false) }
    var webError by rememberSaveable { mutableStateOf<String?>(null) }
    var showClearCacheDialog by rememberSaveable { mutableStateOf(false) }
    var showPanelSheet by rememberSaveable { mutableStateOf(false) }
    var showAddPanelDialog by rememberSaveable { mutableStateOf(false) }
    var selectedPanelId by rememberSaveable { mutableStateOf(initialSelectedPanelId) }
    var webCanGoBack by rememberSaveable { mutableStateOf(false) }
    var webSessionNonce by rememberSaveable { mutableIntStateOf(0) }
    var backRequestNonce by rememberSaveable { mutableIntStateOf(0) }
    var refreshNonce by rememberSaveable { mutableIntStateOf(0) }
    var clearCacheNonce by rememberSaveable { mutableIntStateOf(0) }
    var panelName by rememberSaveable { mutableStateOf("") }
    var panelUrl by rememberSaveable { mutableStateOf("") }

    fun resetPageState(startLoading: Boolean = true) {
        webCanGoBack = false
        pageTitle = null
        webError = null
        pageLoading = startLoading
        refreshing = startLoading
        clearingCache = false
    }

    fun switchPanel(panelId: String) {
        if (selectedPanelId == panelId) return
        selectedPanelId = panelId
        onPersistSelectedPanelId(panelId)
        webSessionNonce += 1
        resetPageState()
    }

    fun requestBack() {
        when {
            showAddPanelDialog -> showAddPanelDialog = false
            showPanelSheet -> showPanelSheet = false
            showClearCacheDialog -> showClearCacheDialog = false
            webCanGoBack -> backRequestNonce += 1
            else -> onBack()
        }
    }
    val shouldHandleBackLocally = showAddPanelDialog || showPanelSheet || showClearCacheDialog || webCanGoBack

    val allPanels = builtInPanels + customPanels.map { it.toPanelItem() }
    val selectedPanel = allPanels.firstOrNull { it.id == selectedPanelId } ?: builtInPanels.first()
    val selectedUrl = selectedPanel.url
    val selectedUrlSupported = selectedUrl?.let(::isSupportedPanelUrl) == true
    val contentError = when {
        selectedPanel.id == MaterialWebPanelId.Local && !localPanelLoading && selectedUrl.isNullOrBlank() ->
            localPanelUnavailableMessage
        selectedUrl != null && !selectedUrlSupported -> invalidPanelUrlMessage
        else -> webError
    }
    val currentTitle = pageTitle?.takeIf { it.isNotBlank() } ?: selectedPanel.title
    LaunchedEffect(selectedPanel.id, localPanelLoading, selectedUrl) {
        if (selectedPanel.id == MaterialWebPanelId.Local && !localPanelLoading && selectedUrl.isNullOrBlank()) {
            pageLoading = false
            refreshing = false
            clearingCache = false
        }
    }
    LaunchedEffect(allPanels.map { it.id }, selectedPanelId) {
        if (allPanels.none { it.id == selectedPanelId }) {
            switchPanel(defaultPanelId)
        }
    }

    WebPanelBackHandler(
        enablePredictiveBackAnimation = enablePredictiveBackAnimation,
        isBackEnabled = shouldHandleBackLocally,
        onBackRequested = ::requestBack
    )

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .background(materialMonetPageContainerColor()),
        containerColor = materialMonetPageContainerColor(),
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = currentTitle,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.back)
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = {
                            if (!clearingCache) {
                                webError = null
                                if (selectedPanelId == MaterialWebPanelId.Local) {
                                    refreshing = true
                                    pageLoading = true
                                    onRefreshLocalPanel()
                                    refreshNonce += 1
                                } else {
                                    refreshing = true
                                    refreshNonce += 1
                                }
                            }
                        },
                        enabled = !refreshing && !clearingCache
                    ) {
                        if (refreshing) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = stringResource(R.string.module_files_refresh)
                            )
                        }
                    }
                    IconButton(onClick = { showPanelSheet = true }) {
                        Icon(
                            imageVector = Icons.Rounded.Tune,
                            contentDescription = stringResource(R.string.web_ui_manage_panels)
                        )
                    }
                    IconButton(
                        onClick = { showClearCacheDialog = true },
                        enabled = !clearingCache
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = stringResource(R.string.web_action_clear_cache)
                        )
                    }
                },
                colors = webMaterialTopAppBarColors(),
                windowInsets = WindowInsets.safeDrawing.only(
                    WindowInsetsSides.Top + WindowInsetsSides.Horizontal
                )
            )
        },
        contentWindowInsets = WindowInsets.safeDrawing.only(
            WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom
        )
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            selectedUrl?.let { url ->
                if (selectedUrlSupported) {
                    WebViewContent(
                        url = url,
                        refreshNonce = refreshNonce,
                        clearCacheNonce = clearCacheNonce,
                        sessionNonce = webSessionNonce,
                        backRequestNonce = backRequestNonce,
                        isDark = isDarkTheme,
                        monetStylesheet = monetStylesheet,
                        modifier = Modifier.fillMaxSize(),
                        onTitleChange = { pageTitle = it },
                        onLoadingChange = { loading ->
                            pageLoading = loading
                            if (!loading) {
                                refreshing = false
                                clearingCache = false
                            }
                        },
                        onErrorChange = { error ->
                            webError = error
                            if (error != null) {
                                pageLoading = false
                                refreshing = false
                                clearingCache = false
                            }
                        },
                        onCanGoBackChange = { webCanGoBack = it }
                    )
                }
            }

            if (localPanelLoading || (pageLoading && selectedUrlSupported)) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(strokeWidth = 2.5.dp)
                }
            }

            if (!contentError.isNullOrBlank()) {
                ElevatedCard(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(horizontal = 24.dp)
                ) {
                    Text(
                        text = contentError,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }

    if (showClearCacheDialog) {
        AlertDialog(
            onDismissRequest = { showClearCacheDialog = false },
            title = { Text(text = stringResource(R.string.web_action_clear_cache)) },
            text = { Text(text = stringResource(R.string.web_action_clear_cache_confirm_message)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showClearCacheDialog = false
                        webCanGoBack = false
                        pageTitle = null
                        webError = null
                        pageLoading = true
                        refreshing = true
                        clearingCache = true
                        clearCacheNonce += 1
                        Toast.makeText(context, cacheClearedMessage, Toast.LENGTH_SHORT).show()
                    },
                    colors = androidx.compose.material3.ButtonDefaults.textButtonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    )
                ) {
                    Text(text = stringResource(R.string.web_action_clear_cache_confirm))
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearCacheDialog = false }) {
                    Text(text = stringResource(android.R.string.cancel))
                }
            }
        )
    }

    if (showPanelSheet) {
        MaterialWebPanelSheet(
            builtInPanels = builtInPanels,
            customPanels = customPanels,
            selectedPanelId = selectedPanelId,
            onDismissRequest = { showPanelSheet = false },
            onSelectPanel = { panelId ->
                switchPanel(panelId)
                showPanelSheet = false
            },
            onDeletePanel = { panelId ->
                customPanels.removeAll { it.id == panelId }
                onPersistCustomPanels(customPanels.toList())
                if (selectedPanelId == panelId) {
                    switchPanel(defaultPanelId)
                }
            },
            onOpenAddPanel = {
                showPanelSheet = false
                showAddPanelDialog = true
            }
        )
    }

    if (showAddPanelDialog) {
        MaterialAddPanelDialog(
            name = panelName,
            url = panelUrl,
            onNameChange = { panelName = it },
            onUrlChange = { panelUrl = it },
            onDismissRequest = { showAddPanelDialog = false },
            onConfirm = {
                val name = panelName.trim()
                val url = panelUrl.trim()
                when {
                    name.isBlank() -> {
                        Toast.makeText(
                            context,
                            addPanelNameRequiredMessage,
                            Toast.LENGTH_SHORT
                        ).show()
                    }

                    !isSupportedPanelUrl(url) ||
                        (!URLUtil.isNetworkUrl(normalizePanelUrl(url)) &&
                            !URLUtil.isValidUrl(normalizePanelUrl(url))) -> {
                        Toast.makeText(
                            context,
                            addPanelUrlInvalidMessage,
                            Toast.LENGTH_SHORT
                        ).show()
                    }

                    else -> {
                        val panel = MaterialWebCustomPanelItem(
                            id = "custom_${System.currentTimeMillis()}",
                            title = name,
                            url = url
                        )
                        customPanels.add(panel)
                        onPersistCustomPanels(customPanels.toList())
                        switchPanel(panel.id)
                        panelName = ""
                        panelUrl = ""
                        showAddPanelDialog = false
                    }
                }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Suppress("DEPRECATION")
@Composable
private fun MaterialWebPanelSheet(
    builtInPanels: List<MaterialWebPanelItem>,
    customPanels: List<MaterialWebCustomPanelItem>,
    selectedPanelId: String,
    onDismissRequest: () -> Unit,
    onSelectPanel: (String) -> Unit,
    onDeletePanel: (String) -> Unit,
    onOpenAddPanel: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val maxListHeight = rememberWebPanelSheetListMaxHeight()

    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
        containerColor = materialMonetPageContainerColor()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 24.dp, end = 16.dp, top = 4.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.web_ui_panel_sheet_title),
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = maxListHeight),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                MaterialSegmentedGroup(
                    modifier = Modifier.fillMaxWidth(),
                    content = builtInPanels.map { panel ->
                        {
                            MaterialWebPanelRow(
                                panel = panel,
                                selected = panel.id == selectedPanelId,
                                onClick = { onSelectPanel(panel.id) }
                            )
                        }
                    }
                )
            }

            item {
                MaterialSegmentedGroup(
                    modifier = Modifier.fillMaxWidth(),
                    title = stringResource(R.string.web_ui_custom_panels_title),
                    content = buildList {
                        customPanels.forEach { panel ->
                            add {
                                MaterialWebPanelRow(
                                    panel = panel.toPanelItem(),
                                    selected = panel.id == selectedPanelId,
                                    onClick = { onSelectPanel(panel.id) },
                                    onDelete = { onDeletePanel(panel.id) }
                                )
                            }
                        }
                        add {
                            MaterialWebAddPanelRow(onClick = onOpenAddPanel)
                        }
                    }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun MaterialWebAddPanelRow(
    onClick: () -> Unit
) {
    MaterialSegmentedItem(
        onClick = onClick,
        headlineContent = {
            Text(
                text = stringResource(R.string.web_ui_add_panel),
                color = MaterialTheme.colorScheme.primary
            )
        },
        leadingContent = {
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        }
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun MaterialWebPanelRow(
    panel: MaterialWebPanelItem,
    selected: Boolean,
    onClick: () -> Unit,
    onDelete: (() -> Unit)? = null
) {
    val colorScheme = MaterialTheme.colorScheme
    val selectedContentColor = colorScheme.onTertiaryContainer
    MaterialSegmentedItem(
        onClick = onClick,
        colors = ListItemDefaults.segmentedColors().copy(
            containerColor = if (selected) colorScheme.tertiaryContainer else materialMonetCardContainerColor(),
            disabledContainerColor = materialMonetCardContainerColor(),
            leadingContentColor = if (selected) selectedContentColor else colorScheme.onSurfaceVariant,
            trailingContentColor = if (selected) selectedContentColor else colorScheme.outline,
            contentColor = if (selected) selectedContentColor else colorScheme.onSurface,
            supportingContentColor = if (selected) {
                selectedContentColor.copy(alpha = 0.76f)
            } else {
                colorScheme.onSurfaceVariant
            }
        ),
        headlineContent = {
            Text(
                text = panel.title,
                style = MaterialTheme.typography.titleMedium
            )
        },
        supportingContent = {
            Text(
                text = panel.url.orEmpty(),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.bodyMedium
            )
        },
        leadingContent = {
            Icon(
                imageVector = panel.icon,
                contentDescription = null
            )
        },
        trailingContent = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                if (selected) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null
                    )
                }
                if (onDelete != null) {
                    if (selected) {
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                    IconButton(onClick = onDelete) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = stringResource(R.string.module_files_delete),
                            tint = colorScheme.error
                        )
                    }
                }
            }
        }
    )
}

@Composable
private fun MaterialAddPanelDialog(
    name: String,
    url: String,
    onNameChange: (String) -> Unit,
    onUrlChange: (String) -> Unit,
    onDismissRequest: () -> Unit,
    onConfirm: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismissRequest,
        title = { Text(text = stringResource(R.string.web_ui_add_panel)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = onNameChange,
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(
                        color = MaterialTheme.colorScheme.onSurface
                    ),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = MaterialTheme.colorScheme.onSurface,
                        unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                        focusedLabelColor = MaterialTheme.colorScheme.primary,
                        unfocusedLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        cursorColor = MaterialTheme.colorScheme.primary
                    ),
                    label = { Text(text = stringResource(R.string.web_ui_panel_name_hint)) }
                )
                OutlinedTextField(
                    value = url,
                    onValueChange = onUrlChange,
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(
                        color = MaterialTheme.colorScheme.onSurface
                    ),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = MaterialTheme.colorScheme.onSurface,
                        unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                        focusedLabelColor = MaterialTheme.colorScheme.primary,
                        unfocusedLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        cursorColor = MaterialTheme.colorScheme.primary
                    ),
                    label = { Text(text = stringResource(R.string.web_ui_panel_url_hint)) }
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(text = stringResource(R.string.save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismissRequest) {
                Text(text = stringResource(android.R.string.cancel))
            }
        }
    )
}

internal data class MaterialWebPanelItem(
    val id: String,
    val title: String,
    val url: String?,
    val icon: ImageVector
)

internal data class MaterialWebCustomPanelItem(
    val id: String,
    val title: String,
    val url: String
) {
    fun toPanelItem(): MaterialWebPanelItem = MaterialWebPanelItem(
        id = id,
        title = title,
        url = url,
        icon = Icons.Rounded.Public
    )
}

internal object MaterialWebPanelId {
    const val Local = "local"
    const val Zashboard = "zashboard"
    const val MetaCubeXd = "metacubexd"
    const val SingBox = "singbox"
}
