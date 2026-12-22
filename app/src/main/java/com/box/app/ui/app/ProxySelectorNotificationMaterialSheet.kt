package com.box.app.ui.app

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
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
import androidx.compose.ui.unit.dp
import com.box.app.R
import com.box.app.ui.component.material.MaterialMonetActionIconButton
import com.box.app.ui.screen.home.material.ProxySelectorMaterialScreen
import com.box.app.ui.screen.home.ProxySelectorPanelActionsMode
import com.box.app.ui.theme.LocalEnableBlur
import com.box.app.ui.util.WindowBlurEffect
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ProxySelectorNotificationMaterialSheet(
    onOpenApp: () -> Unit,
    onDismissRequest: () -> Unit
) {
    var actions by remember { mutableStateOf<(@Composable RowScope.() -> Unit)?>(null) }
    var topExtra by remember { mutableStateOf<(@Composable () -> Unit)?>(null) }
    val scope = rememberCoroutineScope()
    val currentOnDismissRequest by rememberUpdatedState(onDismissRequest)
    val sheetState = rememberBottomSheetState(initialValue = SheetValue.Hidden)
    val enableBlur = LocalEnableBlur.current
    var blurActive by remember { mutableStateOf(false) }
    val containerColor = MaterialTheme.colorScheme.surface.copy(alpha = ProxySelectorSheetContainerAlpha)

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
        containerColor = containerColor,
        tonalElevation = 0.dp,
        scrimColor = Color.Transparent,
        dragHandle = null
    ) {
        WindowBlurEffect(
            enabled = enableBlur,
            blurRadius = if (blurActive) ProxySelectorSheetBlurRadius else 0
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
                    text = stringResource(R.string.proxy_selector_title),
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                actions?.invoke(this)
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
            topExtra?.invoke()
            ProxySelectorMaterialScreen(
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
                onPanelActions = { actions = it },
                onPanelTopExtra = { topExtra = it },
                bottomPadding = 20.dp,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
