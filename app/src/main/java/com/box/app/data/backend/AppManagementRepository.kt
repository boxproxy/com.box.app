package com.box.app.data.backend

import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import com.box.app.AppApplication
import com.box.app.R
import com.box.app.data.appText
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

object AppManagementRepository {
    private const val CACHE_TTL_MS: Long = 2 * 60 * 1000L
    @Volatile private var cachedAtMs: Long = 0L
    @Volatile private var cachedApps: List<AppEntry> = emptyList()
    private val cacheMutex = Mutex()

    data class Result<T>(
        val data: T? = null,
        val error: String? = null
    )

    data class AppEntry(
        val packageName: String,
        val label: String,
        val isSystem: Boolean,
        val userId: Int,
        val uid: Int,
        val installTime: Long,
        val hasNetworkPermission: Boolean,
        val apkPath: String?,
        val sharedUserId: String? = null,
        val sharedUserLabel: Int = 0
    )

    suspend fun loadInstalledApps(
        context: Context,
        forceRefresh: Boolean = false
    ): Result<List<AppEntry>> = withContext(Dispatchers.IO) {
        cacheMutex.withLock {
            val now = System.currentTimeMillis()
            val cacheValid = cachedApps.isNotEmpty() && (now - cachedAtMs) < CACHE_TTL_MS
            if (!forceRefresh && cacheValid) {
                return@withLock Result(data = cachedApps)
            }

            val pm = context.packageManager
            val apps = runCatching {
                pm.getInstalledApplications(PackageManager.GET_META_DATA)
            }.getOrElse { error ->
                return@withLock Result(error = error.message ?: appText(R.string.app_management_load_apps_failed))
            }

            val entries = mutableListOf<AppEntry>()
            entries += getCurrentUserApps(pm)
            if (RootShellExecutor.isRootAvailable()) {
                entries += getOtherUserApps(pm)
            }

            val uniqueApps = entries
                .distinctBy { "${it.userId}:${it.packageName}" }
                .sortedWith(compareBy<AppEntry>({ it.userId }, { it.isSystem }, { it.label.lowercase() }))

            cachedApps = uniqueApps
            cachedAtMs = now
            Result(data = uniqueApps)
        }
    }

    suspend fun readProxyMode(): Result<String?> = withContext(Dispatchers.IO) {
        Result(data = BoxRuntimeRepository.loadProfile().proxyMode)
    }

    suspend fun writeProxyMode(mode: String): Result<Unit> = withContext(Dispatchers.IO) {
        val result = BoxRuntimeRepository.updateProfile { it.copy(proxyMode = mode.trim().lowercase()) }
        if (result.data != null) {
            Result(data = Unit)
        } else {
            Result(error = result.error ?: appText(R.string.app_management_proxy_mode_update_failed))
        }
    }

    suspend fun saveAppManagement(
        proxyMode: String,
        selected: Set<String>
    ): Result<Unit> = withContext(Dispatchers.IO) {
        val modeResult = writeProxyMode(proxyMode)
        if (modeResult.error != null) {
            return@withContext Result(error = modeResult.error)
        }

        val listResult = writeSelectedUids(selected)
        if (listResult.error != null) {
            return@withContext Result(error = listResult.error)
        }

        Result(data = Unit)
    }

    suspend fun applyRuntimeIfRunning(): Result<Unit> = withContext(Dispatchers.IO) {
        val status = BoxServiceStatusReader.loadServiceStatus().data
        if (status?.isRunning != true) {
            return@withContext Result(data = Unit)
        }

        val boxctl = BoxRuntimeRepository.prepareBoxctl()
        if (boxctl.data == null) {
            return@withContext Result(error = boxctl.error ?: appText(R.string.runtime_boxctl_unavailable))
        }

        val syncResult = RootShellExecutor.execute(
            BoxRuntimeRepository.command("config sync"),
            timeoutMs = 15_000L
        )
        if (!syncResult.isSuccess) {
            return@withContext Result(
                error = syncResult.stderr.ifBlank { syncResult.stdout }
                    .ifBlank { appText(R.string.app_management_config_sync_failed) }
            )
        }

        val renewResult = RootShellExecutor.execute(
            BoxRuntimeRepository.command("mode renew"),
            timeoutMs = 15_000L
        )
        if (!renewResult.isSuccess) {
            return@withContext Result(
                error = renewResult.stderr.ifBlank { renewResult.stdout }
                    .ifBlank { appText(R.string.app_management_rules_apply_failed) }
            )
        }

        Result(data = Unit)
    }

    suspend fun readSelectedPackages(): Result<Set<String>> = withContext(Dispatchers.IO) {
        val selectedUids = BoxDatabaseStore.readSelectedUids()
        if (selectedUids.isEmpty()) {
            return@withContext Result(data = emptySet())
        }

        val apps = cachedApps.ifEmpty {
            loadInstalledApps(AppApplication.appContext, forceRefresh = false).data.orEmpty()
        }
        val parsed = apps
            .asSequence()
            .filter { it.uid.toString() in selectedUids }
            .map { "${it.userId}:${it.packageName}" }
            .toSet()

        Result(data = parsed)
    }

    suspend fun readSelectedUids(): Result<Set<String>> = withContext(Dispatchers.IO) {
        Result(data = BoxDatabaseStore.readSelectedUids())
    }

    suspend fun writeSelectedUids(selected: Set<String>): Result<Unit> = withContext(Dispatchers.IO) {
        BoxDatabaseStore.writeSelectedUids(
            selected
                .map { it.trim() }
                .filter { it.isNotEmpty() && it.all(Char::isDigit) }
                .toSet()
        )
        Result(data = Unit)
    }

    suspend fun writeSelectedPackages(selected: Set<String>): Result<Unit> = withContext(Dispatchers.IO) {
        val directUids = selected
            .map { it.trim() }
            .filter { it.isNotEmpty() && it.all(Char::isDigit) }
            .toSet()
        if (directUids.size == selected.size) {
            BoxDatabaseStore.writeSelectedUids(directUids)
            return@withContext Result(data = Unit)
        }

        val apps = cachedApps.ifEmpty {
            loadInstalledApps(AppApplication.appContext, forceRefresh = false).data.orEmpty()
        }
        val uidMap = apps.associateBy { "${it.userId}:${it.packageName}" }
        val lines = selected
            .mapNotNull { uidMap[it]?.uid?.takeIf { uid -> uid > 0 }?.toString() }
            .distinct()
            .sortedBy { it.toLongOrNull() ?: Long.MAX_VALUE }
        BoxDatabaseStore.writeSelectedUids(lines.toSet())
        Result(data = Unit)
    }

    suspend fun readGidList(): Result<List<String>> = withContext(Dispatchers.IO) {
        Result(data = BoxDatabaseStore.readGidList())
    }

    suspend fun writeGidList(gids: List<String>): Result<Unit> = withContext(Dispatchers.IO) {
        BoxDatabaseStore.writeGidList(gids)
        Result(data = Unit)
    }

    private fun getCurrentUserApps(pm: PackageManager): List<AppEntry> {
        val apps = pm.getInstalledApplications(PackageManager.GET_META_DATA)
        return apps.map { app ->
            val packageName = app.packageName ?: ""
            val label = runCatching { app.loadLabel(pm).toString() }.getOrDefault(packageName)
            val packageInfo = runCatching { pm.getPackageInfo(packageName, PackageManager.GET_PERMISSIONS) }.getOrNull()
            val installTime = packageInfo?.firstInstallTime ?: 0L
            val hasNetworkPermission = packageInfo?.requestedPermissions?.any {
                it == android.Manifest.permission.INTERNET ||
                    it == android.Manifest.permission.ACCESS_NETWORK_STATE ||
                    it == android.Manifest.permission.ACCESS_WIFI_STATE
            } ?: true
            AppEntry(
                packageName = packageName,
                label = label,
                isSystem = app.isSystemApp(),
                userId = uidToUserId(app.uid),
                uid = app.uid,
                installTime = installTime,
                hasNetworkPermission = hasNetworkPermission,
                apkPath = app.publicSourceDir,
                sharedUserId = packageInfo.sharedUserIdCompat(),
                sharedUserLabel = packageInfo?.sharedUserLabel ?: 0
            )
        }
    }

    private suspend fun getOtherUserApps(pm: PackageManager): List<AppEntry> {
        val result = mutableListOf<AppEntry>()
        val usersResult = RootShellExecutor.execute("pm list users")
        if (!usersResult.isSuccess) return result

        val userIds = usersResult.stdout.lines()
            .mapNotNull { line ->
                Regex("UserInfo\\{(\\d+):").find(line)?.groupValues?.get(1)?.toIntOrNull()
            }
            .filter { it != 0 }
            .distinct()

        userIds.forEach { userId ->
            val packagesResult = RootShellExecutor.execute("pm list packages --user $userId")
            if (!packagesResult.isSuccess) return@forEach
            packagesResult.stdout.lines().forEach { line ->
                if (!line.startsWith("package:")) return@forEach
                val packageName = line.removePrefix("package:").trim()
                if (packageName.isBlank()) return@forEach
                createAppFromShell(pm, packageName, userId)?.let { result += it }
            }
        }

        return result
    }

    private fun createAppFromShell(pm: PackageManager, packageName: String, userId: Int): AppEntry? {
        return runCatching {
            val appInfo = runCatching { pm.getApplicationInfo(packageName, 0) }.getOrNull()
            val label = appInfo?.let {
                runCatching { pm.getApplicationLabel(it).toString() }.getOrDefault(packageName)
            } ?: packageName
            val isSystem = appInfo?.isSystemApp() ?: false
            val packageInfo = runCatching { pm.getPackageInfo(packageName, PackageManager.GET_PERMISSIONS) }.getOrNull()
            val installTime = packageInfo?.firstInstallTime ?: 0L
            val hasNetworkPermission = packageInfo?.requestedPermissions?.any {
                it == android.Manifest.permission.INTERNET ||
                    it == android.Manifest.permission.ACCESS_NETWORK_STATE ||
                    it == android.Manifest.permission.ACCESS_WIFI_STATE
            } ?: true

            AppEntry(
                packageName = packageName,
                label = label,
                isSystem = isSystem,
                userId = userId,
                uid = resolveUidForUser(userId, appInfo?.uid),
                installTime = installTime,
                hasNetworkPermission = hasNetworkPermission,
                apkPath = appInfo?.publicSourceDir,
                sharedUserId = packageInfo.sharedUserIdCompat(),
                sharedUserLabel = packageInfo?.sharedUserLabel ?: 0
            )
        }.getOrNull()
    }

    @Suppress("DEPRECATION")
    private fun android.content.pm.PackageInfo?.sharedUserIdCompat(): String? {
        return this?.sharedUserId
    }

    private fun ApplicationInfo.isSystemApp(): Boolean {
        val isSystem = (flags and ApplicationInfo.FLAG_SYSTEM) != 0
        val isUpdatedSystem = (flags and ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) != 0
        return isSystem || isUpdatedSystem
    }

    private fun uidToUserId(uid: Int): Int {
        if (uid <= 0) return 0
        return uid / 100_000
    }

    private fun shQuote(raw: String): String {
        return "'" + raw.replace("'", "'\\''") + "'"
    }

    private fun resolveUidForUser(userId: Int, appUid: Int?): Int {
        val uid = appUid ?: return -1
        val appId = uid % 100_000
        return userId * 100_000 + appId
    }
}
