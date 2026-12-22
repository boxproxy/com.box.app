package com.box.app.ui.app

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.box.app.R
import com.box.app.data.AppSettings
import com.box.app.data.AppSettingsRepository
import com.box.app.ui.component.ApiLinkedPage
import com.box.app.ui.component.material.ApiLinkedPagesMaterialTabs
import com.box.app.ui.component.material.MaterialMonetActionIconButton
import com.box.app.ui.component.miuix.ApiLinkedPagesMiuixTabs
import com.box.app.ui.theme.LocalEnableBlur
import com.box.app.ui.theme.UiMode
import com.box.app.ui.util.WindowBlurEffect
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.Icon as MiuixIcon
import top.yukonga.miuix.kmp.basic.IconButton as MiuixIconButton
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Close as MiuixClose
import top.yukonga.miuix.kmp.icon.extended.Settings as MiuixSettings
import top.yukonga.miuix.kmp.icon.extended.Sidebar as MiuixSidebar
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.window.WindowBottomSheet

private const val PanelSheetAnimationDurationMillis = 320
private const val PanelSheetBlurRadius = 30
private const val PanelSheetContainerAlpha = 0.86f

@Composable
fun PanelNotificationSheetContent(
    settings: AppSettings,
    repository: AppSettingsRepository,
    uiMode: UiMode,
    onOpenApp: () -> Unit,
    onDismissRequest: () -> Unit
) {
    ApiLinkedPanelContent(
        initialPage = ApiLinkedPage.ProxySelector,
        settings = settings,
        repository = repository,
        uiMode = uiMode,
        onBack = onDismissRequest,
        onOpenSubscriptionManagement = {},
        bottomPadding = if (uiMode == UiMode.Material) 20.dp else 18.dp,
        embeddedContainerColor = Color.Transparent,
        compactSheetActions = true,
        panelFrameContent = { frame ->
            when (uiMode) {
                UiMode.Material -> PanelNotificationMaterialSheet(
                    frame = frame,
                    onOpenApp = onOpenApp,
                    onDismissRequest = onDismissRequest
                )

                UiMode.Miuix -> PanelNotificationMiuixSheet(
                    frame = frame,
                    onOpenApp = onOpenApp,
                    onDismissRequest = onDismissRequest
                )
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PanelNotificationMaterialSheet(
    frame: ApiLinkedPanelEmbeddedFrame,
    onOpenApp: () -> Unit,
    onDismissRequest: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val currentOnDismissRequest by rememberUpdatedState(onDismissRequest)
    val sheetState = rememberBottomSheetState(initialValue = SheetValue.Hidden)
    val enableBlur = LocalEnableBlur.current
    var blurActive by remember { mutableStateOf(false) }

    fun dismissSheet() {
        scope.launch {
            sheetState.hide()
            blurActive = false
            currentOnDismissRequest()
        }
    }

    LaunchedEffect(Unit) {
        withFrameNanos { }
        blurActive = true
        sheetState.show()
    }

    ModalBottomSheet(
        onDismissRequest = ::dismissSheet,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface.copy(alpha = PanelSheetContainerAlpha),
        tonalElevation = 0.dp,
        scrimColor = Color.Transparent,
        dragHandle = null
    ) {
        WindowBlurEffect(
            enabled = enableBlur,
            blurRadius = if (blurActive) PanelSheetBlurRadius else 0
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 720.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 24.dp, end = 8.dp, top = 12.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.nav_panel),
                    modifier = Modifier
                        .weight(1f),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    frame.panelActions?.invoke(this)
                    MaterialMonetActionIconButton(onClick = frame.onOpenApiConfig) {
                        Icon(
                            imageVector = Icons.Outlined.Settings,
                            contentDescription = stringResource(R.string.home_api_config_title)
                        )
                    }
                    MaterialMonetActionIconButton(onClick = onOpenApp) {
                        Icon(
                            imageVector = Icons.Rounded.Home,
                            contentDescription = stringResource(R.string.proxy_selector_open_app)
                        )
                    }
                    MaterialMonetActionIconButton(onClick = ::dismissSheet) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.back)
                        )
                    }
                }
            }
            frame.panelTopExtra?.invoke()
            ApiLinkedPagesMaterialTabs(
                currentPage = frame.currentPage,
                showProxySelector = true,
                onOpenProxySelector = { frame.onOpenPage(ApiLinkedPage.ProxySelector) },
                onOpenNetSpeed = { frame.onOpenPage(ApiLinkedPage.NetSpeed) },
                onOpenSubscription = { frame.onOpenPage(ApiLinkedPage.Subscription) },
                onOpenRules = { frame.onOpenPage(ApiLinkedPage.Rules) },
                onOpenRuleProviders = { frame.onOpenPage(ApiLinkedPage.RuleProviders) },
                showRuleProviders = true,
                horizontalPadding = 16.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp)
            )
            frame.content(0.dp, 0.dp, Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun PanelNotificationMiuixSheet(
    frame: ApiLinkedPanelEmbeddedFrame,
    onOpenApp: () -> Unit,
    onDismissRequest: () -> Unit
) {
    var showSheet by remember { mutableStateOf(false) }
    var dismissing by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val currentOnDismissRequest by rememberUpdatedState(onDismissRequest)

    fun dismissSheet() {
        if (dismissing) return
        dismissing = true
        showSheet = false
        scope.launch {
            delay(PanelSheetAnimationDurationMillis.toLong())
            currentOnDismissRequest()
        }
    }

    LaunchedEffect(Unit) {
        showSheet = true
    }

    WindowBottomSheet(
        show = showSheet,
        title = stringResource(R.string.nav_panel),
        startAction = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                MiuixIconButton(onClick = ::dismissSheet) {
                    MiuixIcon(
                        imageVector = MiuixIcons.MiuixClose,
                        contentDescription = stringResource(R.string.back),
                        tint = MiuixTheme.colorScheme.onSurface
                    )
                }
                MiuixIconButton(onClick = frame.onOpenApiConfig) {
                    MiuixIcon(
                        imageVector = MiuixIcons.MiuixSettings,
                        contentDescription = stringResource(R.string.home_api_config_title),
                        tint = MiuixTheme.colorScheme.onSurface
                    )
                }
            }
        },
        endAction = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                frame.panelNavigation?.invoke()
                frame.panelActions?.invoke(this)
                MiuixIconButton(onClick = onOpenApp) {
                    MiuixIcon(
                        imageVector = MiuixIcons.MiuixSidebar,
                        contentDescription = stringResource(R.string.proxy_selector_open_app),
                        tint = MiuixTheme.colorScheme.onSurface
                    )
                }
            }
        },
        onDismissRequest = ::dismissSheet,
        backgroundColor = MiuixTheme.colorScheme.surfaceContainerHigh.copy(
            alpha = PanelSheetContainerAlpha
        ),
        enableNestedScroll = false
    ) {
        WindowBlurEffect(
            enabled = LocalEnableBlur.current,
            blurRadius = if (showSheet || dismissing) PanelSheetBlurRadius else 0
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 720.dp)
        ) {
            frame.panelTopExtra?.invoke()
            ApiLinkedPagesMiuixTabs(
                currentPage = frame.currentPage,
                showProxySelector = true,
                onOpenProxySelector = { frame.onOpenPage(ApiLinkedPage.ProxySelector) },
                onOpenNetSpeed = { frame.onOpenPage(ApiLinkedPage.NetSpeed) },
                onOpenSubscription = { frame.onOpenPage(ApiLinkedPage.Subscription) },
                onOpenRules = { frame.onOpenPage(ApiLinkedPage.Rules) },
                onOpenRuleProviders = { frame.onOpenPage(ApiLinkedPage.RuleProviders) },
                showRuleProviders = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
                horizontalPadding = 0.dp,
                showItemBorders = false
            )
            frame.content(0.dp, 0.dp, Modifier.fillMaxWidth())
        }
    }
}
