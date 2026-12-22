package com.box.app.ui.app

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.box.app.R
import com.box.app.ui.screen.home.miuix.ProxySelectorMiuixScreen
import com.box.app.ui.screen.home.ProxySelectorPanelActionsMode
import com.box.app.ui.theme.LocalEnableBlur
import com.box.app.ui.util.WindowBlurEffect
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.Icon as MiuixIcon
import top.yukonga.miuix.kmp.basic.IconButton as MiuixIconButton
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Close as MiuixClose
import top.yukonga.miuix.kmp.icon.extended.Sidebar
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.window.WindowBottomSheet

@Composable
internal fun ProxySelectorNotificationMiuixSheet(
    onOpenApp: () -> Unit,
    onDismissRequest: () -> Unit
) {
    var showSheet by remember { mutableStateOf(false) }
    var dismissing by remember { mutableStateOf(false) }
    var navigation by remember { mutableStateOf<(@Composable () -> Unit)?>(null) }
    var topExtra by remember { mutableStateOf<(@Composable () -> Unit)?>(null) }
    val scope = rememberCoroutineScope()
    val currentOnDismissRequest by rememberUpdatedState(onDismissRequest)

    fun dismissSheet() {
        if (dismissing) return
        dismissing = true
        showSheet = false
        scope.launch {
            delay(ProxySelectorSheetAnimationDurationMillis.toLong())
            currentOnDismissRequest()
        }
    }

    LaunchedEffect(Unit) {
        showSheet = true
    }

    WindowBottomSheet(
        show = showSheet,
        title = stringResource(R.string.proxy_selector_title),
        startAction = {
            MiuixIconButton(onClick = ::dismissSheet) {
                MiuixIcon(
                    imageVector = MiuixIcons.MiuixClose,
                    contentDescription = stringResource(R.string.back),
                    tint = MiuixTheme.colorScheme.onSurface
                )
            }
        },
        endAction = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                navigation?.invoke()
                MiuixIconButton(onClick = onOpenApp) {
                    MiuixIcon(
                        imageVector = MiuixIcons.Sidebar,
                        contentDescription = stringResource(R.string.proxy_selector_open_app),
                        tint = MiuixTheme.colorScheme.onSurface
                    )
                }
            }
        },
        onDismissRequest = ::dismissSheet,
        backgroundColor = MiuixTheme.colorScheme.surfaceContainerHigh.copy(
            alpha = ProxySelectorSheetContainerAlpha
        ),
        enableNestedScroll = false
    ) {
        WindowBlurEffect(
            enabled = LocalEnableBlur.current,
            blurRadius = if (showSheet || dismissing) ProxySelectorSheetBlurRadius else 0
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 720.dp)
        ) {
            topExtra?.invoke()
            ProxySelectorMiuixScreen(
                onBack = ::dismissSheet,
                onOpenNetSpeed = {},
                onOpenSubscription = {},
                onOpenRules = {},
                showProxySelectorEntry = true,
                showBackButton = false,
                embeddedInApiPanel = true,
                showApiConfigCard = false,
                panelActionsMode = ProxySelectorPanelActionsMode.SearchOnly,
                embeddedContainerColor = Color.Transparent,
                embeddedHorizontalPadding = 0.dp,
                onPanelNavigation = { navigation = it },
                onPanelTopExtra = { topExtra = it },
                embeddedTopPadding = 0.dp,
                bottomPadding = 18.dp,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
