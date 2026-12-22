package com.box.app.ui.screen.tools
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.box.app.R
import com.box.app.data.backend.CoreUpdateRepository

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.Wifi1Bar
import androidx.compose.material.icons.rounded.Wifi2Bar
import androidx.compose.ui.graphics.vector.ImageVector

internal fun List<EditableTextRow>.selectedValuesExcludingIndex(excludedIndex: Int): Set<String> {
    return asSequence()
        .mapIndexedNotNull { index, row ->
            if (index == excludedIndex) return@mapIndexedNotNull null
            row.value.trim().takeIf { it.isNotEmpty() }
        }
        .toSet()
}

internal fun <T> List<T>.filterOutSelectedValues(
    selectedValues: Set<String>,
    valueSelector: (T) -> String?
) : List<T> {
    if (selectedValues.isEmpty()) return this
    return filter { item ->
        val value = valueSelector(item)?.trim().orEmpty()
        value.isEmpty() || value !in selectedValues
    }
}

internal fun wifiSignalIconForLevel(level: Int?): ImageVector {
    return when {
        level == null -> Icons.Rounded.Wifi
        level >= -55 -> Icons.Rounded.Wifi
        level >= -70 -> Icons.Rounded.Wifi2Bar
        else -> Icons.Rounded.Wifi1Bar
    }
}

@Composable
internal fun coreLocalDescriptions(
    coreIds: List<String>,
    localStates: Map<String, CoreUpdateRepository.LocalCoreState>
): List<String> {
    val notInstalledText = stringResource(R.string.tools_update_core_status_not_installed)
    val installedText = stringResource(R.string.tools_update_core_status_installed)
    val targetLabels = mapOf(
        "mihomo" to stringResource(R.string.proxy_core_mihomo),
        "sing-box" to stringResource(R.string.proxy_core_sing_box),
        "xray" to stringResource(R.string.proxy_core_xray),
        "v2fly" to stringResource(R.string.proxy_core_v2fly),
        "hysteria" to stringResource(R.string.proxy_core_hysteria)
    )

    return coreIds.map { coreId ->
        val state = localStates[coreId]
        val targetCore = state?.targetCoreName ?: coreUpdateTargetCoreName(coreId)
        val versionText = when {
            state?.version?.isNotBlank() == true -> state.version
            state?.isInstalled == true -> installedText
            else -> notInstalledText
        }
        val targetLabel = targetLabels[targetCore] ?: targetCore

        if (coreUpdateTargetCoreName(coreId) != coreId) {
            stringResource(R.string.tools_update_core_variant_local_version, targetLabel, versionText)
        } else {
            stringResource(R.string.tools_update_core_local_version, versionText)
        }
    }
}

internal fun coreUpdateTargetCoreName(coreId: String): String {
    return when (coreId) {
        "mihomo_smart" -> "mihomo"
        "sing-box_ref1nd" -> "sing-box"
        else -> coreId
    }
}

