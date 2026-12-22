package com.box.app.ui.screen.home

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import com.box.app.data.ProxySelectorPreferences

@Composable
internal fun rememberPolicyIconUris(): Map<String, String> {
    val context = LocalContext.current
    val version by ProxySelectorPreferences.policyIconOverridesVersion.collectAsState()
    return remember(context, version) {
        ProxySelectorPreferences.loadPolicyIconOverrides(context)
            .mapValues { (_, override) -> override.uri }
    }
}
