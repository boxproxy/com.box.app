package com.box.app.ui.screen.tools

import android.content.Context
import com.box.app.data.backend.AppClassifier
import com.box.app.data.backend.AppManagementRepository

enum class AppManagementSmartSelectMode {
    Blacklist,
    Whitelist,
    Core
}

fun appManagementSmartSelectMode(proxyMode: String): AppManagementSmartSelectMode {
    return when (proxyMode.trim().lowercase()) {
        "whitelist", "white" -> AppManagementSmartSelectMode.Whitelist
        "core" -> AppManagementSmartSelectMode.Core
        else -> AppManagementSmartSelectMode.Blacklist
    }
}

fun computeAppManagementSmartSelection(
    context: Context,
    groups: List<AppManagementUidGroup>,
    proxyMode: String
): Set<String> {
    val mode = appManagementSmartSelectMode(proxyMode)
    if (mode == AppManagementSmartSelectMode.Core) return emptySet()

    val selfPackage = context.packageName
    return groups
        .asSequence()
        .mapNotNull { group ->
            val region = classifyUidGroupForSmartSelect(group, selfPackage) ?: return@mapNotNull null
            when (mode) {
                AppManagementSmartSelectMode.Blacklist -> {
                    if (region == AppClassifier.AppRegion.Domestic) group.uidKey else null
                }
                AppManagementSmartSelectMode.Whitelist -> {
                    if (region == AppClassifier.AppRegion.Global) group.uidKey else null
                }
                AppManagementSmartSelectMode.Core -> null
            }
        }
        .toSet()
}

private fun classifyUidGroupForSmartSelect(
    group: AppManagementUidGroup,
    selfPackage: String
): AppClassifier.AppRegion? {
    if (!isSelectableAppUid(group)) return null

    val apps = group.apps
        .filter { it.isSmartSelectableApp(selfPackage) }
        .takeIf { it.isNotEmpty() }
        ?: return null

    val regions = apps
        .map { AppClassifier.classifyPackage(it.packageName) }
        .toSet()

    return when (regions) {
        setOf(AppClassifier.AppRegion.Domestic) -> AppClassifier.AppRegion.Domestic
        setOf(AppClassifier.AppRegion.Global) -> AppClassifier.AppRegion.Global
        else -> null
    }
}

private fun isSelectableAppUid(group: AppManagementUidGroup): Boolean {
    val appId = group.uid.floorMod(100_000)
    if (appId < 10_000) return false
    if (group.apps.any { it.sharedUserId?.startsWith("android.uid.") == true }) return false
    return true
}

private fun AppManagementRepository.AppEntry.isSmartSelectableApp(selfPackage: String): Boolean {
    return !isSystem &&
        hasNetworkPermission &&
        uid > 0 &&
        packageName != selfPackage
}

private fun Int.floorMod(modulus: Int): Int {
    val value = this % modulus
    return if (value < 0) value + modulus else value
}
