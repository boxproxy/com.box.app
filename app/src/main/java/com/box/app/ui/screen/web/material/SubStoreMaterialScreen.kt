package com.box.app.ui.screen.web.material

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Home
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.box.app.R
import com.box.app.data.SavedWebPanel
import com.box.app.data.WebPanelPreferences
import com.box.app.data.backend.SubStoreRepository
import kotlinx.coroutines.launch

@Composable
fun SubStoreMaterialScreen(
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
                title = context.getString(R.string.substore_panel_local_name),
                url = localPanelUrl,
                icon = Icons.Rounded.Home
            )
        )
    }
    val initialCustomPanels = remember(context) {
        WebPanelPreferences.loadSubStoreCustomPanels(context).map {
            MaterialWebCustomPanelItem(id = it.id, title = it.title, url = it.url)
        }
    }
    val initialSelectedPanelId = remember(context) {
        WebPanelPreferences.loadSubStoreSelectedPanel(context, MaterialWebPanelId.Local)
    }
    LaunchedEffect(Unit) {
        val result = SubStoreRepository.loadLocalPanelUrl()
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
            WebPanelPreferences.saveSubStoreCustomPanels(
                context,
                panels.map { SavedWebPanel(id = it.id, title = it.title, url = it.url) }
            )
        },
        onPersistSelectedPanelId = { panelId ->
            WebPanelPreferences.saveSubStoreSelectedPanel(context, panelId)
        },
        onRefreshLocalPanel = {
            localPanelLoading = true
            scope.launch {
                val result = SubStoreRepository.loadLocalPanelUrl()
                localPanelUrl = result.data
                localPanelLoading = false
            }
        }
    )
}
