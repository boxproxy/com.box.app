package com.box.app.notification

import android.app.ActivityManager
import android.app.ForegroundServiceStartNotAllowedException
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import androidx.core.content.ContextCompat
import com.box.app.data.AppIconManager
import com.box.app.data.AppIconVariant
import com.box.app.data.AppSettingsRepository
import com.box.app.data.backend.BoxServiceStatusReader
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

object BoxNotificationController {
    private const val TAG = "BoxNotificationCtrl"

    const val ACTION_SYNC = "com.boxproxy.box.notification.ACTION_SYNC"
    const val ACTION_REFRESH = "com.boxproxy.box.notification.ACTION_REFRESH"
    const val ACTION_STOP = "com.boxproxy.box.notification.ACTION_STOP"
    const val ACTION_RESTART = "com.boxproxy.box.notification.ACTION_RESTART"
    const val ACTION_RELOAD = "com.boxproxy.box.notification.ACTION_RELOAD"
    const val EXTRA_ICON_VARIANT = "com.boxproxy.box.notification.EXTRA_ICON_VARIANT"

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    fun syncToCurrentStateAsync(
        context: Context,
        waitForRunning: Boolean = false
    ) {
        scope.launch {
            syncToCurrentState(
                context = context,
                waitForRunning = waitForRunning
            )
        }
    }

    suspend fun syncToCurrentState(
        context: Context,
        waitForRunning: Boolean = false
    ) {
        val appContext = context.applicationContext
        val settings = AppSettingsRepository(appContext).settings.value
        if (!settings.notificationsEnabled) {
            stop(appContext)
            return
        }
        if (!NotificationPermissionHelper.hasNotificationPermission(appContext)) {
            stop(appContext)
            return
        }

        val status = loadServiceStatus(waitForRunning)
        if (status?.isRunning == true) {
            startOrRefresh(appContext, ACTION_SYNC)
        } else {
            stop(appContext)
        }
    }

    fun requestRefresh(context: Context) {
        startOrRefresh(context.applicationContext, ACTION_REFRESH)
    }

    fun stop(context: Context) {
        context.applicationContext.stopService(
            Intent(context.applicationContext, BoxPersistentNotificationService::class.java)
        )
    }

    private suspend fun loadServiceStatus(waitForRunning: Boolean): BoxServiceStatusReader.ServiceStatus? {
        var latestStatus: BoxServiceStatusReader.ServiceStatus? = null
        val attempts = if (waitForRunning) 4 else 1
        repeat(attempts) { attempt ->
            latestStatus = BoxServiceStatusReader.loadServiceStatus(
                allowRootFallback = false,
                includeMetrics = false
            ).data
            if (latestStatus?.isRunning == true) return latestStatus
            if (waitForRunning && attempt < attempts - 1) {
                delay(750L)
            }
        }
        return latestStatus
    }

    private fun startOrRefresh(
        context: Context,
        action: String,
        iconVariant: AppIconVariant = AppIconManager.load(context.applicationContext)
    ) {
        val appContext = context.applicationContext
        val intent = Intent(appContext, BoxPersistentNotificationService::class.java).apply {
            this.action = action
            putExtra(EXTRA_ICON_VARIANT, iconVariant.value)
        }
        if (isNotificationServiceRunning(appContext)) {
            try {
                appContext.startService(intent)
                return
            } catch (error: IllegalStateException) {
                // Fall through to foreground-service path when the existing instance cannot be nudged.
                Log.w(TAG, "startService() refresh failed, retrying as foreground service", error)
            }
        }

        try {
            ContextCompat.startForegroundService(appContext, intent)
        } catch (error: Exception) {
            if (isForegroundStartDenied(error)) {
                Log.w(TAG, "Foreground notification sync skipped because FGS start is not allowed", error)
                return
            }
            throw error
        }
    }

    private fun isNotificationServiceRunning(
        context: Context
    ): Boolean {
        val manager = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager ?: return false
        @Suppress("DEPRECATION")
        return manager.getRunningServices(Int.MAX_VALUE).any { service ->
            service.service.className == BoxPersistentNotificationService::class.java.name
        }
    }

    private fun isForegroundStartDenied(error: Exception): Boolean {
        return when {
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                error is ForegroundServiceStartNotAllowedException -> true
            error is IllegalStateException -> {
                val message = error.message.orEmpty()
                message.contains("startForegroundService", ignoreCase = true) ||
                    message.contains("not allowed to start service", ignoreCase = true)
            }
            else -> false
        }
    }

}
