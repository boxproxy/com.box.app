package com.box.app.ui.screen.web.miuix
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
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.add
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.rounded.Check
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.box.app.R
import com.box.app.data.WebPanelPreferences
import com.box.app.data.backend.WebUiPanelRepository
import com.box.app.ui.component.miuix.MiuixPopupDefaults
import com.box.app.ui.component.miuix.MiuixPreferenceStartIcon
import com.box.app.ui.component.miuix.WebClearCacheDialog
import com.box.app.ui.component.miuix.miuixCardBackground
import com.box.app.ui.theme.LocalIsDarkTheme
import com.box.app.ui.screen.web.zashboardMonetStylesheet
import com.box.app.ui.component.miuix.MiuixCard as Card
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.InfiniteProgressIndicator
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.BasicComponentDefaults
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.AddCircle
import top.yukonga.miuix.kmp.icon.extended.Close
import top.yukonga.miuix.kmp.icon.extended.Delete
import top.yukonga.miuix.kmp.icon.extended.Ok
import top.yukonga.miuix.kmp.window.WindowBottomSheet
import top.yukonga.miuix.kmp.theme.MiuixTheme
import kotlinx.coroutines.launch

private val WebUiMiuixGroupCornerRadius = 18.dp

@Composable
fun WebUiMiuixScreen(
    onBack: () -> Unit,
    enablePredictiveBackAnimation: Boolean,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val isDarkTheme = LocalIsDarkTheme.current
    val cacheClearedMessage = stringResource(R.string.web_action_cache_cleared)
    val addPanelNameRequiredMessage = stringResource(R.string.web_ui_add_panel_name_required)
    val addPanelUrlInvalidMessage = stringResource(R.string.web_ui_add_panel_url_invalid)
    val invalidPanelUrlMessage = stringResource(R.string.web_ui_add_panel_url_invalid)
    val localPanelUnavailableMessage = stringResource(R.string.web_ui_local_panel_unavailable)
    val scope = rememberCoroutineScope()
    var localPanelUrl by rememberSaveable { mutableStateOf<String?>(null) }
    var localPanelLoading by rememberSaveable { mutableStateOf(true) }

    val builtInPanels = remember(context, localPanelUrl) {
        listOf(
            WebUiPanelItem(
                id = WebUiPanelId.Local,
                title = context.getString(R.string.web_ui_panel_local_name),
                url = localPanelUrl,
                icon = Icons.Outlined.Home
            ),
            WebUiPanelItem(
                id = WebUiPanelId.Zashboard,
                title = "Zashboard",
                url = "http://board.zash.run.place",
                icon = Icons.Outlined.Language
            ),
            WebUiPanelItem(
                id = WebUiPanelId.MetaCubeXd,
                title = "MetaCubeXD",
                url = "http://metacubex.github.io/metacubexd",
                icon = Icons.Outlined.Language
            ),
            WebUiPanelItem(
                id = WebUiPanelId.SingBox,
                title = "Sing-Box",
                url = "http://sing-box-dashboard.sagernet.org",
                icon = Icons.Outlined.Language
            )
        )
    }
    LaunchedEffect(Unit) {
        val result = WebUiPanelRepository.loadLocalPanelUrl()
        localPanelUrl = result.data
        localPanelLoading = false
    }
    val customPanels = remember(context) {
        mutableStateListOf<WebUiCustomPanelItem>().apply {
            addAll(
                WebPanelPreferences.loadWebUiCustomPanels(context).map {
                    WebUiCustomPanelItem(id = it.id, title = it.title, url = it.url)
                }
            )
        }
    }
    val panelNameState = rememberTextFieldState()
    val panelUrlState = rememberTextFieldState()
    val nameScrollState = rememberScrollState()
    val urlScrollState = rememberScrollState()

    var pageTitle by rememberSaveable { mutableStateOf<String?>(null) }
    var pageLoading by rememberSaveable { mutableStateOf(true) }
    var refreshing by rememberSaveable { mutableStateOf(false) }
    var clearingCache by rememberSaveable { mutableStateOf(false) }
    var webError by rememberSaveable { mutableStateOf<String?>(null) }
    var showClearCacheDialog by rememberSaveable { mutableStateOf(false) }
    var showPanelSheet by rememberSaveable { mutableStateOf(false) }
    var showAddPanelSheet by rememberSaveable { mutableStateOf(false) }
    var selectedPanelId by rememberSaveable {
        mutableStateOf(WebPanelPreferences.loadWebUiSelectedPanel(context, WebUiPanelId.Local))
    }
    var webCanGoBack by rememberSaveable { mutableStateOf(false) }
    var webSessionNonce by rememberSaveable { mutableIntStateOf(0) }
    var backRequestNonce by rememberSaveable { mutableIntStateOf(0) }
    var refreshNonce by rememberSaveable { mutableIntStateOf(0) }
    var clearCacheNonce by rememberSaveable { mutableIntStateOf(0) }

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
        WebPanelPreferences.saveWebUiSelectedPanel(context, panelId)
        webSessionNonce += 1
        resetPageState()
    }

    fun requestBack() {
        when {
            showAddPanelSheet -> showAddPanelSheet = false
            showPanelSheet -> showPanelSheet = false
            showClearCacheDialog -> showClearCacheDialog = false
            webCanGoBack -> backRequestNonce += 1
            else -> onBack()
        }
    }
    val shouldHandleBackLocally = showAddPanelSheet || showPanelSheet || showClearCacheDialog || webCanGoBack

    val allPanels = builtInPanels + customPanels.map { it.toPanelItem() }
    val selectedPanel = allPanels.firstOrNull { it.id == selectedPanelId } ?: builtInPanels.first()
    val selectedUrl = selectedPanel.url
    val selectedUrlSupported = selectedUrl?.let(::isSupportedPanelUrl) == true
    val contentError = when {
        selectedPanel.id == WebUiPanelId.Local && !localPanelLoading && selectedUrl.isNullOrBlank() ->
            localPanelUnavailableMessage
        selectedUrl != null && !selectedUrlSupported -> invalidPanelUrlMessage
        else -> webError
    }
    val currentTitle = pageTitle?.takeIf { it.isNotBlank() } ?: selectedPanel.title
    LaunchedEffect(selectedPanel.id, localPanelLoading, selectedUrl) {
        if (selectedPanel.id == WebUiPanelId.Local && !localPanelLoading && selectedUrl.isNullOrBlank()) {
            pageLoading = false
            refreshing = false
            clearingCache = false
        }
    }
    LaunchedEffect(allPanels.map { it.id }, selectedPanelId) {
        if (allPanels.none { it.id == selectedPanelId }) {
            switchPanel(WebUiPanelId.Local)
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
            .background(MiuixTheme.colorScheme.surface),
        topBar = {
            WebMiuixTopBar(
                title = currentTitle,
                refreshing = refreshing,
                clearingCache = clearingCache,
                holdPanelSheet = showPanelSheet,
                holdClearCache = showClearCacheDialog,
                onBack = onBack,
                onRefresh = {
                    if (!clearingCache) {
                        webError = null
                        if (selectedPanelId == WebUiPanelId.Local) {
                            refreshing = true
                            pageLoading = true
                            localPanelLoading = true
                            scope.launch {
                                val result = WebUiPanelRepository.loadLocalPanelUrl()
                                localPanelUrl = result.data
                                localPanelLoading = false
                                if (result.data == null) {
                                    pageLoading = false
                                    refreshing = false
                                    clearingCache = false
                                } else {
                                    refreshNonce += 1
                                }
                            }
                        } else {
                            refreshing = true
                            refreshNonce += 1
                        }
                    }
                },
                onOpenPanelSheet = { showPanelSheet = true },
                onOpenClearCache = { showClearCacheDialog = true }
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
                        monetStylesheet = zashboardMonetStylesheet(MaterialTheme.colorScheme),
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
                    InfiniteProgressIndicator(
                        color = MiuixTheme.colorScheme.primary,
                        size = 28.dp,
                        strokeWidth = 2.dp,
                        orbitingDotSize = 2.dp
                    )
                }
            }

            if (!contentError.isNullOrBlank()) {
                Card(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(horizontal = 20.dp)
                ) {
                    Text(
                        text = contentError,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                    )
                }
            }
        }
    }

    WebClearCacheDialog(
        show = showClearCacheDialog,
        onDismissRequest = { showClearCacheDialog = false },
        onConfirm = {
            showClearCacheDialog = false
            webCanGoBack = false
            pageTitle = null
            webError = null
            pageLoading = true
            refreshing = true
            clearingCache = true
            clearCacheNonce += 1
            Toast.makeText(context, cacheClearedMessage, Toast.LENGTH_SHORT).show()
        }
    )

    WindowBottomSheet(
        show = showPanelSheet,
        title = stringResource(R.string.web_ui_panel_sheet_title),
        onDismissRequest = { showPanelSheet = false }
    ) {
        val maxListHeight = rememberWebPanelSheetListMaxHeight()
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = maxListHeight),
            contentPadding = PaddingValues(vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                WebUiPanelSheetGroup {
                    builtInPanels.forEach { panel ->
                        WebUiPanelSheetItem(
                            panel = panel,
                            selected = panel.id == selectedPanelId,
                            onClick = {
                                switchPanel(panel.id)
                                showPanelSheet = false
                            }
                        )
                    }
                }
            }
            item {
                WebUiPanelSheetGroup(
                    title = stringResource(R.string.web_ui_custom_panels_title)
                ) {
                    customPanels.forEach { panel ->
                        WebUiPanelSheetItem(
                            panel = panel.toPanelItem(),
                            selected = panel.id == selectedPanelId,
                            onDelete = {
                                customPanels.removeAll { it.id == panel.id }
                                WebPanelPreferences.saveWebUiCustomPanels(
                                    context,
                                    customPanels.map { com.box.app.data.SavedWebPanel(it.id, it.title, it.url) }
                                )
                                if (selectedPanelId == panel.id) {
                                    switchPanel(WebUiPanelId.Local)
                                }
                            },
                            onClick = {
                                switchPanel(panel.id)
                                showPanelSheet = false
                            }
                        )
                    }
                    BasicComponent(
                        onClick = {
                            showPanelSheet = false
                            showAddPanelSheet = true
                        },
                        insideMargin = PaddingValues(horizontal = 18.dp, vertical = 14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = {
                                    showPanelSheet = false
                                    showAddPanelSheet = true
                                }
                            ) {
                                Icon(
                                    imageVector = MiuixIcons.AddCircle,
                                    contentDescription = null,
                                    tint = MiuixTheme.colorScheme.primary
                                )
                            }
                            Text(
                                text = stringResource(R.string.web_ui_add_panel),
                                color = MiuixTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }
    }

    WindowBottomSheet(
        show = showAddPanelSheet,
        title = stringResource(R.string.web_ui_add_panel),
        startAction = {
            IconButton(
                onClick = {
                    showAddPanelSheet = false
                    showPanelSheet = true
                }
            ) {
                Icon(
                    imageVector = MiuixIcons.Close,
                    contentDescription = stringResource(R.string.back),
                    tint = MiuixTheme.colorScheme.onSurface
                )
            }
        },
        endAction = {
            IconButton(
                onClick = {
                    val name = panelNameState.text.toString().trim()
                    val url = panelUrlState.text.toString().trim()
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
                            val panel = WebUiCustomPanelItem(
                                id = "custom_${System.currentTimeMillis()}",
                                title = name,
                                url = url
                            )
                            customPanels.add(panel)
                            WebPanelPreferences.saveWebUiCustomPanels(
                                context,
                                customPanels.map { com.box.app.data.SavedWebPanel(it.id, it.title, it.url) }
                            )
                            switchPanel(panel.id)
                            showAddPanelSheet = false
                            showPanelSheet = true
                        }
                    }
                }
            ) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = stringResource(R.string.save),
                    tint = MiuixTheme.colorScheme.primary
                )
            }
        },
        onDismissRequest = { showAddPanelSheet = false }
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp)
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 220.dp)
            ) {
                item {
                    TextField(
                        state = panelNameState,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 12.dp),
                        label = stringResource(R.string.web_ui_panel_name_hint),
                        textStyle = MiuixTheme.textStyles.main.copy(
                            color = MiuixTheme.colorScheme.onSurface
                        ),
                        useLabelAsPlaceholder = true,
                        lineLimits = TextFieldLineLimits.SingleLine,
                        scrollState = nameScrollState
                    )
                    TextField(
                        state = panelUrlState,
                        modifier = Modifier.fillMaxWidth(),
                        label = stringResource(R.string.web_ui_panel_url_hint),
                        textStyle = MiuixTheme.textStyles.main.copy(
                            color = MiuixTheme.colorScheme.onSurface
                        ),
                        useLabelAsPlaceholder = true,
                        lineLimits = TextFieldLineLimits.SingleLine,
                        scrollState = urlScrollState
                    )
                }
            }
        }
    }
}

@Composable
private fun WebUiPanelSheetGroup(
    title: String? = null,
    content: @Composable () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (!title.isNullOrBlank()) {
            Text(
                text = title,
                modifier = Modifier.padding(horizontal = 4.dp),
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary
            )
        }
        Card(
            modifier = Modifier
                .fillMaxWidth(),
            cornerRadius = WebUiMiuixGroupCornerRadius,
            colors = MiuixPopupDefaults.cardColors()
        ) {
            Column {
                content()
            }
        }
    }
}

@Composable
private fun WebUiPanelSheetItem(
    panel: WebUiPanelItem,
    selected: Boolean,
    onClick: () -> Unit,
    onDelete: (() -> Unit)? = null
) {
    BasicComponent(
        modifier = Modifier.fillMaxWidth(),
        title = panel.title,
        titleColor = BasicComponentDefaults.titleColor(
            color = MiuixTheme.colorScheme.onBackground
        ),
        summary = panel.url.orEmpty(),
        summaryColor = BasicComponentDefaults.summaryColor(
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary
        ),
        startAction = {
            MiuixPreferenceStartIcon(
                imageVector = panel.icon,
                contentDescription = null,
                tint = MiuixTheme.colorScheme.onBackground
            )
        },
        endActions = {
            Box(
                modifier = Modifier.fillMaxHeight(),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (selected) {
                        Icon(
                            imageVector = MiuixIcons.Ok,
                            contentDescription = null,
                            tint = MiuixTheme.colorScheme.primary
                        )
                    }
                    if (onDelete != null) {
                        if (selected) {
                            Spacer(modifier = Modifier.width(10.dp))
                        }
                        IconButton(onClick = onDelete) {
                            Icon(
                                imageVector = MiuixIcons.Delete,
                                contentDescription = stringResource(R.string.module_files_delete),
                                tint = MiuixTheme.colorScheme.error
                            )
                        }
                    }
                }
            }
        },
        onClick = onClick
    )
}

private data class WebUiPanelItem(
    val id: String,
    val title: String,
    val url: String?,
    val icon: ImageVector
)

private data class WebUiCustomPanelItem(
    val id: String,
    val title: String,
    val url: String
) {
    fun toPanelItem(): WebUiPanelItem = WebUiPanelItem(
        id = id,
        title = title,
        url = url,
        icon = Icons.Outlined.Language
    )
}

private object WebUiPanelId {
    const val Local = "local"
    const val Zashboard = "zashboard"
    const val MetaCubeXd = "metacubexd"
    const val SingBox = "singbox"
}
