package com.box.app.ui.screen.tools

import com.box.app.data.backend.AppManagementRepository

data class AppManagementUidGroup(
    val uidKey: String,
    val apps: List<AppManagementRepository.AppEntry>,
    val primary: AppManagementRepository.AppEntry
) {
    val uid: Int
        get() = uidKey.toIntOrNull() ?: primary.uid

    val title: String
        get() = if (apps.size > 1) {
            primary.sharedUserId?.takeIf { it.isNotBlank() } ?: primary.label
        } else {
            primary.label
        }
}

fun applyAppManagementFilters(
    apps: List<AppManagementRepository.AppEntry>,
    searchQuery: String,
    appType: AppManagementAppType,
    userFilter: AppManagementUserFilter,
    sortOrder: AppManagementSortOrder
): List<AppManagementRepository.AppEntry> {
    val trimmedQuery = searchQuery.trim()
    val filtered = apps.asSequence()
        .filter { app ->
            when (appType) {
                AppManagementAppType.All -> true
                AppManagementAppType.User -> !app.isSystem
                AppManagementAppType.System -> app.isSystem
            }
        }
        .filter { app ->
            when (userFilter) {
                AppManagementUserFilter.All -> true
                AppManagementUserFilter.MainOnly -> app.userId == 0
                AppManagementUserFilter.WorkClone -> app.userId == 10
                AppManagementUserFilter.OtherUsers -> app.userId != 0 && app.userId != 10
            }
        }
        .filter { app ->
            if (trimmedQuery.isBlank()) {
                true
            } else {
                app.label.contains(trimmedQuery, ignoreCase = true) ||
                    app.packageName.contains(trimmedQuery, ignoreCase = true)
            }
        }
        .toList()

    return when (sortOrder) {
        AppManagementSortOrder.NameAscending -> filtered.sortedBy { it.label.lowercase() }
        AppManagementSortOrder.NameDescending -> filtered.sortedByDescending { it.label.lowercase() }
        AppManagementSortOrder.InstallAscending -> filtered.sortedBy { it.installTime }
        AppManagementSortOrder.InstallDescending -> filtered.sortedByDescending { it.installTime }
    }
}

fun buildAppManagementUidGroups(
    apps: List<AppManagementRepository.AppEntry>
): List<AppManagementUidGroup> {
    val grouped = linkedMapOf<String, MutableList<AppManagementRepository.AppEntry>>()
    apps.forEach { app ->
        val uidKey = appUidKey(app)
        if (uidKey.isBlank()) return@forEach
        grouped.getOrPut(uidKey) { mutableListOf() } += app
    }

    return grouped.map { (uidKey, entries) ->
        val distinctEntries = entries.distinctBy(::appEntryKey)
        val primary = pickPrimaryApp(distinctEntries)
        val ordered = listOf(primary) + distinctEntries.filterNot { appEntryKey(it) == appEntryKey(primary) }
        val group = AppManagementUidGroup(
            uidKey = uidKey,
            apps = ordered,
            primary = primary
        )
        group
    }
}

fun appManagementGroupPackageSummary(group: AppManagementUidGroup): String {
    return if (group.apps.size > 1) {
        group.apps.joinToString(" / ") { it.packageName }
    } else {
        "${group.primary.userId}:${group.primary.packageName}"
    }
}

fun appManagementSelectedFirstGroups(
    groups: List<AppManagementUidGroup>,
    selectedUidKeys: Set<String>
): List<AppManagementUidGroup> {
    if (groups.isEmpty() || selectedUidKeys.isEmpty()) return groups

    val (selected, unselected) = groups.partition { it.uidKey in selectedUidKeys }
    return if (selected.isEmpty()) groups else selected + unselected
}

fun appEntryKey(app: AppManagementRepository.AppEntry): String {
    return "${app.userId}:${app.packageName}"
}

fun appUidKey(app: AppManagementRepository.AppEntry): String {
    return app.uid.takeIf { it > 0 }?.toString().orEmpty()
}

fun selectedAppUidsFromStoredValues(
    storedValues: Set<String>,
    apps: List<AppManagementRepository.AppEntry>
): Set<String> {
    if (storedValues.isEmpty()) return emptySet()

    val byAppKey = apps.associateBy(::appEntryKey)
    val byPackage = apps.groupBy { it.packageName }
    val availableUids = apps.map(::appUidKey).filter { it.isNotBlank() }.toSet()

    return storedValues
        .flatMap { raw ->
            val value = raw.trim()
            when {
                value.isBlank() -> emptyList()
                value.all(Char::isDigit) -> listOf(value)
                value.contains(":") -> listOfNotNull(byAppKey[value]?.let(::appUidKey))
                else -> byPackage[value].orEmpty().map(::appUidKey)
            }
        }
        .filter { it.isNotBlank() }
        .toSet()
        .intersect(availableUids)
}

private val preferredPackageBySharedUserId = mapOf(
    "android.uid.system" to "android",
    "android.uid.phone" to "com.android.phone",
    "android.uid.bluetooth" to "com.android.bluetooth",
    "android.uid.nfc" to "com.android.nfc"
)

private fun pickPrimaryApp(
    apps: List<AppManagementRepository.AppEntry>
): AppManagementRepository.AppEntry {
    require(apps.isNotEmpty()) { "apps must not be empty" }

    val labeled = apps.filter { it.sharedUserLabel != 0 }
    if (labeled.isNotEmpty()) {
        return labeled.minWith(compareBy({ it.packageName.length }, { it.packageName }))
    }

    val sharedUserGroups = apps
        .groupBy { it.sharedUserId.orEmpty() }
        .filterKeys { it.startsWith("android.uid.") }
    if (sharedUserGroups.isNotEmpty()) {
        val sharedUserId = sharedUserGroups.keys.minOf { it }
        val group = sharedUserGroups[sharedUserId].orEmpty()
        preferredPackageBySharedUserId[sharedUserId]?.let { preferredPackage ->
            group.firstOrNull { it.packageName == preferredPackage }?.let { return it }
        }
        return group.minWith(compareBy({ it.packageName.length }, { it.packageName }))
    }

    return apps.minWith(compareBy({ it.packageName.length }, { it.packageName }))
}
