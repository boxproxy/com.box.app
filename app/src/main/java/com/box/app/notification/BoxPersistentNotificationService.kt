package com.box.app.notification

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.IBinder
import android.util.Log
import android.widget.Toast
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import com.box.app.MainActivity
import com.box.app.PanelSheetActivity
import com.box.app.ProxySelectorSheetActivity
import com.box.app.R
import com.box.app.data.AppIconManager
import com.box.app.data.AppIconVariant
import com.box.app.data.AppSettings
import com.box.app.data.AppSettingsRepository
import com.box.app.data.NotificationButtonAction
import com.box.app.data.NotificationClickTarget
import com.box.app.data.backend.BoxRuntimeRepository
import com.box.app.data.backend.BoxServiceStatusReader
import com.box.app.data.backend.HomeServiceControlRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

class BoxPersistentNotificationService : Service() {
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val trafficRepository = NotificationTrafficRepository()
    private lateinit var contentRenderer: NotificationContentRenderer

    private var refreshJob: Job? = null
    private var currentIconVariant: AppIconVariant = AppIconVariant.Default
    private var lastNotification: Notification? = null
    private var foregroundVisible = false
    private var consecutiveStatusFailures = 0
    private var statusSnapshot: NotificationStatusSnapshot? = null

    private data class NotificationStatusSnapshot(
        val status: BoxServiceStatusReader.ServiceStatus,
        val loadedAtMs: Long
    )

    override fun onCreate() {
        super.onCreate()
        currentIconVariant = AppIconManager.load(this)
        contentRenderer = NotificationContentRenderer(applicationContext)
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        currentIconVariant = intent?.getStringExtra(BoxNotificationController.EXTRA_ICON_VARIANT)
            ?.let(AppIconVariant::fromValue)
            ?: AppIconManager.load(this)
        promoteToForeground()
        when (intent?.action) {
            BoxNotificationController.ACTION_STOP -> handleStopAction()
            BoxNotificationController.ACTION_RESTART -> handleRestartAction()
            BoxNotificationController.ACTION_RELOAD -> handleReloadAction()
            else -> {
                val startedRefresh = ensureRefreshStarted()
                if (!startedRefresh) refreshNow()
            }
        }
        return START_STICKY
    }

    override fun onDestroy() {
        refreshJob?.cancel()
        refreshJob = null
        statusSnapshot = null
        lastNotification = null
        if (foregroundVisible) {
            stopForeground(STOP_FOREGROUND_REMOVE)
            foregroundVisible = false
        }
        trafficRepository.reset()
        serviceScope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun ensureRefreshStarted(): Boolean {
        if (refreshJob != null) return false
        refreshJob = serviceScope.launch {
            while (isActive) {
                val keepAlive = refreshNotification()
                if (!keepAlive) break
                val intervalSeconds = notificationRefreshIntervalSeconds()
                if (intervalSeconds <= 0) break
                delay(intervalSeconds * 1000L)
            }
            refreshJob = null
        }
        return true
    }

    private fun refreshNow(forceStatusRefresh: Boolean = false) {
        serviceScope.launch {
            refreshNotification(forceStatusRefresh = forceStatusRefresh)
        }
    }

    private fun handleStopAction() {
        serviceScope.launch {
            val result = HomeServiceControlRepository.stopService()
            if (!result.isSuccess) {
                Toast.makeText(
                    applicationContext,
                    result.output.ifBlank { getString(R.string.home_service_action_failed) },
                    Toast.LENGTH_SHORT
                ).show()
            }
            resetRuntimeSamples()
            refreshNotification(waitForRunning = false, forceStatusRefresh = true)
        }
    }

    private fun handleRestartAction() {
        serviceScope.launch {
            val result = HomeServiceControlRepository.restartService()
            if (!result.isSuccess) {
                Toast.makeText(
                    applicationContext,
                    result.output.ifBlank { getString(R.string.home_service_action_failed) },
                    Toast.LENGTH_SHORT
                ).show()
            }
            resetRuntimeSamples()
            refreshNotification(waitForRunning = result.isSuccess, forceStatusRefresh = true)
        }
    }

    private fun handleReloadAction() {
        serviceScope.launch {
            val result = HomeServiceControlRepository.reloadService()
            if (!result.isSuccess) {
                Toast.makeText(
                    applicationContext,
                    result.output.ifBlank { getString(R.string.home_service_action_failed) },
                    Toast.LENGTH_SHORT
                ).show()
            }
            resetRuntimeSamples()
            refreshNotification(forceStatusRefresh = true)
        }
    }

    private suspend fun refreshNotification(
        waitForRunning: Boolean = false,
        forceStatusRefresh: Boolean = false
    ): Boolean {
        val settings = AppSettingsRepository(applicationContext).settings.value
        if (!settings.notificationsEnabled || !NotificationPermissionHelper.hasNotificationPermission(this)) {
            tearDownNotification()
            return false
        }

        val snapshot = try {
            ensureStatusSnapshot(waitForRunning = waitForRunning, forceRefresh = forceStatusRefresh)
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (error: Exception) {
            Log.w(TAG, "Service status read failed, keeping last notification", error)
            null
        }

        return when {
            snapshot?.status?.isRunning == true -> {
                consecutiveStatusFailures = 0
                val trafficState = loadTrafficStateSafely(settings.useNetSpeedClashApi)
                val templateData = loadTemplateDataSafely(settings)
                postForeground(
                    buildNotification(
                        settings = settings,
                        snapshot = snapshot,
                        trafficState = trafficState,
                        templateData = templateData
                    ),
                    cache = true
                )
                true
            }
            snapshot != null -> {
                tearDownNotification()
                false
            }
            else -> {
                consecutiveStatusFailures++
                val cached = lastNotification
                if (cached != null && consecutiveStatusFailures < MAX_STATUS_READ_FAILURES) {
                    postForeground(cached, cache = false)
                    true
                } else {
                    tearDownNotification()
                    false
                }
            }
        }
    }

    private suspend fun ensureStatusSnapshot(
        waitForRunning: Boolean,
        forceRefresh: Boolean
    ): NotificationStatusSnapshot? {
        val cached = statusSnapshot
        if (!forceRefresh && cached != null) {
            val status = withTimeoutOrNull(statusReadTimeoutMs(waitForRunning = false)) {
                loadServiceStatus(waitForRunning = false)
            }
            if (status?.isRunning == true && status.pidText == cached.status.pidText) {
                val snapshot = NotificationStatusSnapshot(
                    status = status.copy(
                        uptimeMinutes = cached.status.uptimeMinutes,
                        startedSec = cached.status.startedSec
                    ),
                    loadedAtMs = cached.loadedAtMs
                )
                statusSnapshot = snapshot
                return snapshot
            }
            if (status == null) return cached
            val snapshot = NotificationStatusSnapshot(status = status, loadedAtMs = System.currentTimeMillis())
            statusSnapshot = snapshot.takeIf { it.status.isRunning }
            return snapshot
        }
        val status = withTimeoutOrNull(statusReadTimeoutMs(waitForRunning)) {
            loadServiceStatus(waitForRunning)
        }
        val snapshot = status?.let {
            NotificationStatusSnapshot(status = it, loadedAtMs = System.currentTimeMillis())
        }
        statusSnapshot = snapshot
        return snapshot
    }

    private suspend fun loadTrafficStateSafely(useNetSpeedApi: Boolean): NotificationTrafficRepository.State? {
        return try {
            trafficRepository.load(useNetSpeedApi)
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (error: Exception) {
            Log.w(TAG, "Traffic stats read failed", error)
            trafficRepository.reset()
            null
        }
    }

    private suspend fun loadTemplateDataSafely(
        settings: AppSettings
    ): NotificationContentRenderer.TemplateData {
        return try {
            loadTemplateData(settings)
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (error: Exception) {
            Log.w(TAG, "Notification template data read failed", error)
            NotificationContentRenderer.TemplateData()
        }
    }

    private suspend fun loadTemplateData(
        settings: AppSettings
    ): NotificationContentRenderer.TemplateData {
        if (!contentRenderer.templateRequiresProfileData(settings)) {
            return NotificationContentRenderer.TemplateData()
        }

        val profile = withContext(Dispatchers.IO) { BoxRuntimeRepository.loadProfile() }
        return NotificationContentRenderer.TemplateData(
            core = profile.coreName.trim().takeIf { it.isNotEmpty() },
            mode = profile.mode.trim().takeIf { it.isNotEmpty() },
            config = profile.configName.trim().takeIf { it.isNotEmpty() }
        )
    }

    private suspend fun loadServiceStatus(waitForRunning: Boolean): BoxServiceStatusReader.ServiceStatus? {
        var latestStatus: BoxServiceStatusReader.ServiceStatus? = null
        val attempts = if (waitForRunning) 4 else 1
        repeat(attempts) { attempt ->
            latestStatus = BoxServiceStatusReader.loadServiceStatus(
                allowRootFallback = false,
                allowRootMetricsFallback = true,
                includeMetrics = true
            ).data
            if (latestStatus?.isRunning == true) return latestStatus
            if (waitForRunning && attempt < attempts - 1) {
                delay(750L)
            }
        }
        return latestStatus
    }

    private fun buildNotification(
        settings: AppSettings,
        snapshot: NotificationStatusSnapshot,
        trafficState: NotificationTrafficRepository.State?,
        templateData: NotificationContentRenderer.TemplateData
    ): Notification {
        val rendered = contentRenderer.render(
            settings = settings,
            status = snapshot.status,
            loadedAtMs = snapshot.loadedAtMs,
            traffic = trafficState,
            templateData = templateData
        )
        val builder = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(AppIconManager.spec(currentIconVariant).statusIconRes)
            .setContentTitle(rendered.title)
            .setContentText(rendered.content)
            .setStyle(NotificationCompat.BigTextStyle().bigText(rendered.expandedText))
            .setContentIntent(createOpenPendingIntent(settings.notificationClickTarget, REQUEST_CODE_OPEN_APP))
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setShowWhen(false)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)

        addConfiguredAction(
            builder = builder,
            enabled = settings.notificationActionReload,
            title = settings.notificationActionReloadTitle,
            action = settings.notificationActionReloadTarget,
            requestCode = REQUEST_CODE_RELOAD
        )
        addConfiguredAction(
            builder = builder,
            enabled = settings.notificationActionStop,
            title = settings.notificationActionStopTitle,
            action = settings.notificationActionStopTarget,
            requestCode = REQUEST_CODE_STOP
        )
        addConfiguredAction(
            builder = builder,
            enabled = settings.notificationActionRestart,
            title = settings.notificationActionRestartTitle,
            action = settings.notificationActionRestartTarget,
            requestCode = REQUEST_CODE_RESTART
        )

        builder.extras.putBoolean("android.app.preferSmallIcon", true)
        return builder.build()
    }

    private fun addConfiguredAction(
        builder: NotificationCompat.Builder,
        enabled: Boolean,
        title: String,
        action: NotificationButtonAction,
        requestCode: Int
    ) {
        if (!enabled) return
        val label = title.ifBlank { defaultButtonTitle(action) }
        builder.addAction(
            NotificationCompat.Action.Builder(
                action.iconRes(),
                label,
                createButtonPendingIntent(action, requestCode)
            ).build()
        )
    }

    private fun createButtonPendingIntent(
        action: NotificationButtonAction,
        requestCode: Int
    ): PendingIntent {
        return when (action) {
            NotificationButtonAction.Reload -> createServicePendingIntent(
                BoxNotificationController.ACTION_RELOAD,
                requestCode
            )
            NotificationButtonAction.Stop -> createServicePendingIntent(
                BoxNotificationController.ACTION_STOP,
                requestCode
            )
            NotificationButtonAction.Restart -> createServicePendingIntent(
                BoxNotificationController.ACTION_RESTART,
                requestCode
            )
            NotificationButtonAction.OpenApp -> createOpenPendingIntent(
                NotificationClickTarget.App,
                requestCode
            )
            NotificationButtonAction.OpenPanel -> createOpenPendingIntent(
                NotificationClickTarget.Panel,
                requestCode
            )
            NotificationButtonAction.OpenProxySelector -> createOpenPendingIntent(
                NotificationClickTarget.ProxySelector,
                requestCode
            )
            NotificationButtonAction.OpenWebUi -> createOpenPendingIntent(
                NotificationClickTarget.WebUi,
                requestCode
            )
            NotificationButtonAction.OpenLogs -> createOpenPendingIntent(
                NotificationClickTarget.Logs,
                requestCode
            )
        }
    }

    private fun createNotificationChannel() {
        val manager = getSystemService(NotificationManager::class.java) ?: return
        val channel = NotificationChannel(
            CHANNEL_ID,
            getString(R.string.notification_channel_status_name),
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = getString(R.string.notification_channel_status_description)
            setSound(null, null)
            enableVibration(false)
            setShowBadge(false)
        }
        manager.createNotificationChannel(channel)
    }

    private fun promoteToForeground() {
        val notification = lastNotification ?: buildPlaceholderNotification()
        postForeground(notification, cache = false)
    }

    private fun buildPlaceholderNotification(): Notification {
        val builder = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(AppIconManager.spec(currentIconVariant).statusIconRes)
            .setContentTitle(getString(R.string.tile_service_label))
            .setContentText(getString(R.string.tile_service_working))
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setShowWhen(false)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
        builder.extras.putBoolean("android.app.preferSmallIcon", true)
        return builder.build()
    }

    private fun postForeground(notification: Notification, cache: Boolean) {
        if (cache) {
            lastNotification = notification
        }
        ServiceCompat.startForeground(
            this,
            NOTIFICATION_ID,
            notification,
            ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
        )
        foregroundVisible = true
    }

    private fun createOpenPendingIntent(
        target: NotificationClickTarget,
        requestCode: Int
    ): PendingIntent {
        val intent = when (target) {
            NotificationClickTarget.Panel -> Intent(this, PanelSheetActivity::class.java).apply {
                action = ACTION_OPEN_PANEL_SHEET
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
            }
            NotificationClickTarget.ProxySelector -> Intent(this, ProxySelectorSheetActivity::class.java).apply {
                action = ACTION_OPEN_PROXY_SELECTOR_SHEET
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
            }
            else -> Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP
                putExtra(NotificationNavigation.EXTRA_TARGET, target.toNavigationTarget())
            }
        }
        return PendingIntent.getActivity(
            this,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun createServicePendingIntent(
        action: String,
        requestCode: Int
    ): PendingIntent {
        val intent = Intent(this, javaClass).apply {
            this.action = action
            putExtra(BoxNotificationController.EXTRA_ICON_VARIANT, currentIconVariant.value)
        }
        return PendingIntent.getService(
            this,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun resetRuntimeSamples() {
        statusSnapshot = null
        trafficRepository.reset()
    }

    private fun tearDownNotification() {
        lastNotification = null
        consecutiveStatusFailures = 0
        resetRuntimeSamples()
        if (foregroundVisible) {
            stopForeground(STOP_FOREGROUND_REMOVE)
            foregroundVisible = false
        }
        stopSelf()
    }

    private fun notificationRefreshIntervalSeconds(): Int {
        return AppSettingsRepository(applicationContext)
            .settings
            .value
            .notificationRefreshIntervalSeconds
            .coerceIn(0, 20)
    }

    private fun statusReadTimeoutMs(waitForRunning: Boolean): Long =
        if (waitForRunning) STATUS_READ_TIMEOUT_WAIT_MS else STATUS_READ_TIMEOUT_MS

    private fun NotificationClickTarget.toNavigationTarget(): String {
        return when (this) {
            NotificationClickTarget.App -> NotificationNavigation.TARGET_APP
            NotificationClickTarget.Panel -> NotificationNavigation.TARGET_PANEL
            NotificationClickTarget.ProxySelector -> NotificationNavigation.TARGET_PROXY_SELECTOR
            NotificationClickTarget.WebUi -> NotificationNavigation.TARGET_WEB_UI
            NotificationClickTarget.Logs -> NotificationNavigation.TARGET_LOGS
        }
    }

    private fun NotificationButtonAction.iconRes(): Int {
        return when (this) {
            NotificationButtonAction.Stop -> android.R.drawable.ic_media_pause
            else -> android.R.drawable.ic_popup_sync
        }
    }

    private fun defaultButtonTitle(action: NotificationButtonAction): String {
        return when (action) {
            NotificationButtonAction.Reload -> getString(R.string.home_action_reload)
            NotificationButtonAction.Stop -> getString(R.string.home_action_stop)
            NotificationButtonAction.Restart -> getString(R.string.home_action_restart)
            NotificationButtonAction.OpenApp -> getString(R.string.notification_click_target_app)
            NotificationButtonAction.OpenPanel -> getString(R.string.notification_click_target_panel)
            NotificationButtonAction.OpenProxySelector -> getString(R.string.notification_click_target_proxy_selector)
            NotificationButtonAction.OpenWebUi -> getString(R.string.notification_click_target_webui)
            NotificationButtonAction.OpenLogs -> getString(R.string.notification_click_target_logs)
        }
    }

    private companion object {
        const val TAG = "BoxPersistentNotif"
        const val CHANNEL_ID = "box_persistent_status"
        const val NOTIFICATION_ID = 1001
        const val MAX_STATUS_READ_FAILURES = 3
        const val STATUS_READ_TIMEOUT_MS = 4_000L
        const val STATUS_READ_TIMEOUT_WAIT_MS = 8_000L
        const val ACTION_OPEN_PANEL_SHEET = "com.boxproxy.box.action.OPEN_PANEL_SHEET"
        const val ACTION_OPEN_PROXY_SELECTOR_SHEET =
            "com.boxproxy.box.action.OPEN_PROXY_SELECTOR_SHEET"
        const val REQUEST_CODE_OPEN_APP = 100
        const val REQUEST_CODE_RELOAD = 101
        const val REQUEST_CODE_STOP = 102
        const val REQUEST_CODE_RESTART = 103
    }
}
