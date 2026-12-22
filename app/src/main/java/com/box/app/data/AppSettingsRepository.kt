package com.box.app.data

import android.content.Context
import androidx.compose.ui.graphics.Color
import com.box.app.data.backend.BoxDatabaseStore
import com.box.app.ui.theme.UiMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

enum class AppLanguage(
    val value: String,
    val languageTag: String?
) {
    System("system", null),
    SimplifiedChinese("zh-CN", "zh-CN"),
    English("en", "en");

    companion object {
        fun fromValue(value: String?): AppLanguage {
            return entries.firstOrNull { it.value == value } ?: System
        }
    }
}

enum class ThemeMode {
    System,
    Light,
    Dark
}

enum class ThemePaletteStyleSetting {
    TonalSpot,
    Neutral,
    Vibrant,
    Expressive,
    Rainbow,
    FruitSalad,
    Monochrome,
    Fidelity,
    Content;

    companion object {
        fun fromValue(value: String?): ThemePaletteStyleSetting {
            return entries.firstOrNull { it.name == value } ?: TonalSpot
        }
    }
}

enum class ThemeColorSpecSetting {
    Spec2021,
    Spec2025;

    companion object {
        fun fromValue(value: String?): ThemeColorSpecSetting {
            return entries.firstOrNull { it.name == value } ?: Spec2021
        }
    }
}

fun ThemePaletteStyleSetting.supportsThemeColorSpec2025(): Boolean {
    return when (this) {
        ThemePaletteStyleSetting.TonalSpot,
        ThemePaletteStyleSetting.Neutral,
        ThemePaletteStyleSetting.Vibrant,
        ThemePaletteStyleSetting.Expressive -> true
        ThemePaletteStyleSetting.Rainbow,
        ThemePaletteStyleSetting.FruitSalad,
        ThemePaletteStyleSetting.Monochrome,
        ThemePaletteStyleSetting.Fidelity,
        ThemePaletteStyleSetting.Content -> false
    }
}

fun ThemePaletteStyleSetting.supportedThemeColorSpecs(): List<ThemeColorSpecSetting> {
    return if (supportsThemeColorSpec2025()) {
        ThemeColorSpecSetting.entries
    } else {
        listOf(ThemeColorSpecSetting.Spec2021)
    }
}

fun ThemeColorSpecSetting.effectiveForPaletteStyle(
    paletteStyle: ThemePaletteStyleSetting
): ThemeColorSpecSetting {
    return if (this == ThemeColorSpecSetting.Spec2025 && !paletteStyle.supportsThemeColorSpec2025()) {
        ThemeColorSpecSetting.Spec2021
    } else {
        this
    }
}

enum class HomePanelEntryMode(
    val value: String
) {
    ProxySelector("proxy_selector"),
    WebUi("web_ui");

    companion object {
        fun fromValue(value: String?): HomePanelEntryMode {
            return entries.firstOrNull { it.value == value } ?: ProxySelector
        }
    }
}

enum class NotificationClickTarget(
    val value: String
) {
    App("app"),
    Panel("panel"),
    ProxySelector("proxy_selector"),
    WebUi("web_ui"),
    Logs("logs");

    companion object {
        fun fromValue(value: String?): NotificationClickTarget {
            return entries.firstOrNull { it.value == value } ?: App
        }
    }
}

enum class NotificationButtonAction(
    val value: String
) {
    OpenApp("open_app"),
    OpenPanel("open_panel"),
    OpenProxySelector("open_proxy_selector"),
    OpenWebUi("open_web_ui"),
    OpenLogs("open_logs"),
    Reload("reload"),
    Stop("stop"),
    Restart("restart");

    companion object {
        fun fromValue(value: String?): NotificationButtonAction {
            return entries.firstOrNull { it.value == value } ?: OpenApp
        }
    }
}

data class AppSettings(
    val uiMode: UiMode = UiMode.DEFAULT,
    val appLanguage: AppLanguage = AppLanguage.System,
    val homePanelEntryMode: HomePanelEntryMode = HomePanelEntryMode.ProxySelector,
    val autoStartEnabled: Boolean = false,
    val acceleratedDownloadEnabled: Boolean = false,
    val acceleratedDownloadPrefix: String = "",
    val notificationsEnabled: Boolean = false,
    val notificationRefreshIntervalSeconds: Int = 5,
    val notificationTitle: String = DEFAULT_NOTIFICATION_TITLE,
    val notificationContent: String = DEFAULT_NOTIFICATION_CONTENT,
    val notificationClickTarget: NotificationClickTarget = NotificationClickTarget.App,
    val notificationActionReload: Boolean = true,
    val notificationActionReloadTitle: String = DEFAULT_NOTIFICATION_ACTION_RELOAD_TITLE,
    val notificationActionReloadTarget: NotificationButtonAction = NotificationButtonAction.Reload,
    val notificationActionStop: Boolean = true,
    val notificationActionStopTitle: String = DEFAULT_NOTIFICATION_ACTION_STOP_TITLE,
    val notificationActionStopTarget: NotificationButtonAction = NotificationButtonAction.Stop,
    val notificationActionRestart: Boolean = true,
    val notificationActionRestartTitle: String = DEFAULT_NOTIFICATION_ACTION_RESTART_TITLE,
    val notificationActionRestartTarget: NotificationButtonAction = NotificationButtonAction.Restart,
    val openPanelOnLaunch: Boolean = false,
    val showProxySelectorBottomBarItem: Boolean = true,
    val themeMode: ThemeMode = ThemeMode.System,
    val pureBlackDarkTheme: Boolean = false,
    val miuixMonetEnabled: Boolean = false,
    val accentColor: Int = DEFAULT_ACCENT_COLOR,
    val accentUseDefault: Boolean = true,
    val themePaletteStyle: ThemePaletteStyleSetting = ThemePaletteStyleSetting.TonalSpot,
    val themeColorSpec: ThemeColorSpecSetting = ThemeColorSpecSetting.Spec2021,
    val enableBlur: Boolean = true,
    val enableFloatingBottomBar: Boolean = false,
    val enableFloatingBottomBarBlur: Boolean = false,
    val enablePredictiveBackAnimation: Boolean = true,
    val predictiveBackAnimationFollowEdge: Boolean = false,
    val useNetSpeedClashApi: Boolean = false,
    val useSubscriptionClashApi: Boolean = false,
    val pageScale: Float = 1f,
    val welcomeOnboardingShown: Boolean = false,
) {
    val accent = Color(accentColor)

    companion object {
        const val DEFAULT_ACCENT_COLOR: Int = 0xFF4FAF50.toInt()
        const val DEFAULT_NOTIFICATION_TITLE = "Box"
        const val DEFAULT_NOTIFICATION_CONTENT = "{status} · {uptime}\n↑ {upload} · ↓ {download}\nCPU {cpu} · RAM {memory}"
        const val DEFAULT_NOTIFICATION_ACTION_RELOAD_TITLE = "Reload"
        const val DEFAULT_NOTIFICATION_ACTION_STOP_TITLE = "Stop"
        const val DEFAULT_NOTIFICATION_ACTION_RESTART_TITLE = "Restart"
    }
}

class AppSettingsRepository(context: Context) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val _settings = MutableStateFlow(loadSettings())

    val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    init {
        syncAppLanguage(_settings.value.appLanguage)
    }

    fun setUiMode(mode: UiMode) = update {
        copy(uiMode = mode)
    }

    fun setAppLanguage(language: AppLanguage) {
        update {
            copy(appLanguage = language)
        }
    }

    fun setHomePanelEntryMode(mode: HomePanelEntryMode) = update {
        copy(homePanelEntryMode = mode)
    }

    fun setAutoStartEnabled(enabled: Boolean) = update {
        copy(autoStartEnabled = enabled)
    }

    fun setAcceleratedDownloadEnabled(enabled: Boolean) = update {
        copy(acceleratedDownloadEnabled = enabled)
    }

    fun setAcceleratedDownloadPrefix(prefix: String) = update {
        copy(acceleratedDownloadPrefix = prefix.trim())
    }

    fun setNotificationsEnabled(enabled: Boolean) = update {
        copy(notificationsEnabled = enabled)
    }

    fun setNotificationRefreshIntervalSeconds(seconds: Int) = update {
        copy(notificationRefreshIntervalSeconds = seconds.coerceIn(0, 20))
    }

    fun setNotificationTitle(title: String) = update {
        copy(notificationTitle = title)
    }

    fun setNotificationContent(content: String) = update {
        copy(notificationContent = content)
    }

    fun setNotificationClickTarget(target: NotificationClickTarget) = update {
        copy(notificationClickTarget = target)
    }

    fun setNotificationActionReload(enabled: Boolean) = update {
        copy(notificationActionReload = enabled)
    }

    fun setNotificationActionReloadTitle(title: String) = update {
        copy(notificationActionReloadTitle = title)
    }

    fun setNotificationActionReloadTarget(target: NotificationButtonAction) = update {
        copy(notificationActionReloadTarget = target)
    }

    fun setNotificationActionStop(enabled: Boolean) = update {
        copy(notificationActionStop = enabled)
    }

    fun setNotificationActionStopTitle(title: String) = update {
        copy(notificationActionStopTitle = title)
    }

    fun setNotificationActionStopTarget(target: NotificationButtonAction) = update {
        copy(notificationActionStopTarget = target)
    }

    fun setNotificationActionRestart(enabled: Boolean) = update {
        copy(notificationActionRestart = enabled)
    }

    fun setNotificationActionRestartTitle(title: String) = update {
        copy(notificationActionRestartTitle = title)
    }

    fun setNotificationActionRestartTarget(target: NotificationButtonAction) = update {
        copy(notificationActionRestartTarget = target)
    }

    fun setOpenPanelOnLaunch(enabled: Boolean) = update {
        copy(openPanelOnLaunch = enabled)
    }

    fun setShowProxySelectorBottomBarItem(enabled: Boolean) = update {
        copy(showProxySelectorBottomBarItem = enabled)
    }

    fun setThemeMode(mode: ThemeMode) = update {
        copy(themeMode = mode)
    }

    fun setPureBlackDarkTheme(enabled: Boolean) = update {
        copy(pureBlackDarkTheme = enabled)
    }

    fun setMiuixMonetEnabled(enabled: Boolean) = update {
        copy(miuixMonetEnabled = enabled)
    }

    fun setAccentColor(color: Int) = update {
        copy(
            accentColor = color,
            accentUseDefault = false
        )
    }

    fun setAccentUseDefault(useDefault: Boolean) = update {
        copy(
            accentUseDefault = useDefault
        )
    }

    fun setThemePaletteStyle(style: ThemePaletteStyleSetting) = update {
        copy(themePaletteStyle = style)
    }

    fun setThemeColorSpec(spec: ThemeColorSpecSetting) = update {
        copy(themeColorSpec = spec)
    }

    fun setEnableBlur(enabled: Boolean) = update {
        copy(enableBlur = enabled)
    }

    fun setEnableFloatingBottomBar(enabled: Boolean) = update {
        copy(enableFloatingBottomBar = enabled)
    }

    fun setEnableFloatingBottomBarBlur(enabled: Boolean) = update {
        copy(enableFloatingBottomBarBlur = enabled)
    }

    fun setEnablePredictiveBackAnimation(enabled: Boolean) = update {
        copy(enablePredictiveBackAnimation = enabled)
    }

    fun setPredictiveBackAnimationFollowEdge(enabled: Boolean) = update {
        copy(predictiveBackAnimationFollowEdge = enabled)
    }

    fun setUseNetSpeedClashApi(enabled: Boolean) = update {
        copy(useNetSpeedClashApi = enabled)
    }

    fun setUseSubscriptionClashApi(enabled: Boolean) = update {
        copy(useSubscriptionClashApi = enabled)
    }

    fun setPageScale(scale: Float) = update {
        copy(pageScale = scale.coerceIn(0.8f, 1.2f))
    }

    fun setWelcomeOnboardingShown(shown: Boolean) = update {
        copy(welcomeOnboardingShown = shown)
    }

    fun reload() {
        val loaded = loadSettings()
        _settings.value = loaded
        syncAppLanguage(loaded.appLanguage)
    }

    private fun update(transform: AppSettings.() -> AppSettings) {
        val oldValue = _settings.value
        val newValue = oldValue.transform()
        _settings.value = newValue
        saveSettings(newValue)
        if (newValue.appLanguage != oldValue.appLanguage) {
            syncAppLanguage(newValue.appLanguage)
        }
    }

    private fun loadSettings(): AppSettings {
        val accentUseDefault = prefs.getBoolean(KEY_ACCENT_USE_DEFAULT, true)
        return AppSettings(
            uiMode = UiMode.fromValue(prefs.getString(KEY_UI_MODE, UiMode.DEFAULT.value)),
            appLanguage = AppLanguage.fromValue(prefs.getString(KEY_APP_LANGUAGE, AppLanguage.System.value)),
            homePanelEntryMode = HomePanelEntryMode.fromValue(
                prefs.getString(KEY_HOME_PANEL_ENTRY_MODE, HomePanelEntryMode.ProxySelector.value)
            ),
            autoStartEnabled = prefs.getBoolean(KEY_AUTO_START_ENABLED, false),
            acceleratedDownloadEnabled = prefs.getBoolean(KEY_ACCELERATED_DOWNLOAD_ENABLED, false),
            acceleratedDownloadPrefix = prefs.getString(KEY_ACCELERATED_DOWNLOAD_PREFIX, null).orEmpty(),
            notificationsEnabled = prefs.getBoolean(KEY_NOTIFICATIONS_ENABLED, false),
            notificationRefreshIntervalSeconds = prefs.getInt(KEY_NOTIFICATION_REFRESH_INTERVAL_SECONDS, 5)
                .coerceIn(0, 20),
            notificationTitle = prefs.getString(KEY_NOTIFICATION_TITLE, AppSettings.DEFAULT_NOTIFICATION_TITLE)
                ?: AppSettings.DEFAULT_NOTIFICATION_TITLE,
            notificationContent = prefs.getString(KEY_NOTIFICATION_CONTENT, AppSettings.DEFAULT_NOTIFICATION_CONTENT)
                ?: AppSettings.DEFAULT_NOTIFICATION_CONTENT,
            notificationClickTarget = NotificationClickTarget.fromValue(
                prefs.getString(KEY_NOTIFICATION_CLICK_TARGET, NotificationClickTarget.App.value)
            ),
            notificationActionReload = prefs.getBoolean(KEY_NOTIFICATION_ACTION_RELOAD, true),
            notificationActionReloadTitle = prefs.getString(
                KEY_NOTIFICATION_ACTION_RELOAD_TITLE,
                AppSettings.DEFAULT_NOTIFICATION_ACTION_RELOAD_TITLE
            ) ?: AppSettings.DEFAULT_NOTIFICATION_ACTION_RELOAD_TITLE,
            notificationActionReloadTarget = NotificationButtonAction.fromValue(
                prefs.getString(
                    KEY_NOTIFICATION_ACTION_RELOAD_TARGET,
                    NotificationButtonAction.Reload.value
                )
            ),
            notificationActionStop = prefs.getBoolean(KEY_NOTIFICATION_ACTION_STOP, true),
            notificationActionStopTitle = prefs.getString(
                KEY_NOTIFICATION_ACTION_STOP_TITLE,
                AppSettings.DEFAULT_NOTIFICATION_ACTION_STOP_TITLE
            ) ?: AppSettings.DEFAULT_NOTIFICATION_ACTION_STOP_TITLE,
            notificationActionStopTarget = NotificationButtonAction.fromValue(
                prefs.getString(
                    KEY_NOTIFICATION_ACTION_STOP_TARGET,
                    NotificationButtonAction.Stop.value
                )
            ),
            notificationActionRestart = prefs.getBoolean(KEY_NOTIFICATION_ACTION_RESTART, true),
            notificationActionRestartTitle = prefs.getString(
                KEY_NOTIFICATION_ACTION_RESTART_TITLE,
                AppSettings.DEFAULT_NOTIFICATION_ACTION_RESTART_TITLE
            ) ?: AppSettings.DEFAULT_NOTIFICATION_ACTION_RESTART_TITLE,
            notificationActionRestartTarget = NotificationButtonAction.fromValue(
                prefs.getString(
                    KEY_NOTIFICATION_ACTION_RESTART_TARGET,
                    NotificationButtonAction.Restart.value
                )
            ),
            openPanelOnLaunch = prefs.getBoolean(KEY_OPEN_PANEL_ON_LAUNCH, false),
            showProxySelectorBottomBarItem = prefs.getBoolean(KEY_SHOW_PROXY_SELECTOR_BOTTOM_BAR_ITEM, true),
            themeMode = ThemeMode.entries.getOrElse(prefs.getInt(KEY_THEME_MODE, ThemeMode.System.ordinal)) {
                ThemeMode.System
            },
            pureBlackDarkTheme = prefs.getBoolean(KEY_PURE_BLACK_DARK_THEME, false),
            miuixMonetEnabled = prefs.getBoolean(KEY_MIUIX_MONET_ENABLED, false),
            accentColor = prefs.getInt(KEY_ACCENT_COLOR, AppSettings.DEFAULT_ACCENT_COLOR),
            accentUseDefault = accentUseDefault,
            themePaletteStyle = ThemePaletteStyleSetting.fromValue(prefs.getString(KEY_THEME_PALETTE_STYLE, null)),
            themeColorSpec = ThemeColorSpecSetting.fromValue(prefs.getString(KEY_THEME_COLOR_SPEC, null)),
            enableBlur = prefs.getBoolean(KEY_ENABLE_BLUR, true),
            enableFloatingBottomBar = prefs.getBoolean(KEY_FLOATING_BOTTOM_BAR, false),
            enableFloatingBottomBarBlur = prefs.getBoolean(KEY_FLOATING_BOTTOM_BAR_BLUR, false),
            enablePredictiveBackAnimation = prefs.getBoolean(KEY_ENABLE_PREDICTIVE_BACK_ANIMATION, true),
            predictiveBackAnimationFollowEdge = prefs.getBoolean(KEY_PREDICTIVE_BACK_ANIMATION_FOLLOW_EDGE, false),
            useNetSpeedClashApi = prefs.getBoolean(KEY_USE_NET_SPEED_CLASH_API, false),
            useSubscriptionClashApi = prefs.getBoolean(KEY_USE_SUBSCRIPTION_CLASH_API, false),
            pageScale = prefs.getFloat(KEY_PAGE_SCALE, 1f).coerceIn(0.8f, 1.2f),
            welcomeOnboardingShown = prefs.getBoolean(KEY_WELCOME_ONBOARDING_SHOWN, false)
        )
    }

    private fun saveSettings(settings: AppSettings) {
        prefs.edit()
            .putString(KEY_UI_MODE, settings.uiMode.value)
            .putString(KEY_APP_LANGUAGE, settings.appLanguage.value)
            .putString(KEY_HOME_PANEL_ENTRY_MODE, settings.homePanelEntryMode.value)
            .putBoolean(KEY_AUTO_START_ENABLED, settings.autoStartEnabled)
            .putBoolean(KEY_ACCELERATED_DOWNLOAD_ENABLED, settings.acceleratedDownloadEnabled)
            .putString(KEY_ACCELERATED_DOWNLOAD_PREFIX, settings.acceleratedDownloadPrefix)
            .putBoolean(KEY_NOTIFICATIONS_ENABLED, settings.notificationsEnabled)
            .putInt(KEY_NOTIFICATION_REFRESH_INTERVAL_SECONDS, settings.notificationRefreshIntervalSeconds)
            .putString(KEY_NOTIFICATION_TITLE, settings.notificationTitle)
            .putString(KEY_NOTIFICATION_CONTENT, settings.notificationContent)
            .putString(KEY_NOTIFICATION_CLICK_TARGET, settings.notificationClickTarget.value)
            .putBoolean(KEY_NOTIFICATION_ACTION_RELOAD, settings.notificationActionReload)
            .putString(KEY_NOTIFICATION_ACTION_RELOAD_TITLE, settings.notificationActionReloadTitle)
            .putString(KEY_NOTIFICATION_ACTION_RELOAD_TARGET, settings.notificationActionReloadTarget.value)
            .putBoolean(KEY_NOTIFICATION_ACTION_STOP, settings.notificationActionStop)
            .putString(KEY_NOTIFICATION_ACTION_STOP_TITLE, settings.notificationActionStopTitle)
            .putString(KEY_NOTIFICATION_ACTION_STOP_TARGET, settings.notificationActionStopTarget.value)
            .putBoolean(KEY_NOTIFICATION_ACTION_RESTART, settings.notificationActionRestart)
            .putString(KEY_NOTIFICATION_ACTION_RESTART_TITLE, settings.notificationActionRestartTitle)
            .putString(KEY_NOTIFICATION_ACTION_RESTART_TARGET, settings.notificationActionRestartTarget.value)
            .putBoolean(KEY_OPEN_PANEL_ON_LAUNCH, settings.openPanelOnLaunch)
            .putBoolean(KEY_SHOW_PROXY_SELECTOR_BOTTOM_BAR_ITEM, settings.showProxySelectorBottomBarItem)
            .putInt(KEY_THEME_MODE, settings.themeMode.ordinal)
            .putBoolean(KEY_PURE_BLACK_DARK_THEME, settings.pureBlackDarkTheme)
            .putBoolean(KEY_MIUIX_MONET_ENABLED, settings.miuixMonetEnabled)
            .putInt(KEY_ACCENT_COLOR, settings.accentColor)
            .putBoolean(KEY_ACCENT_USE_DEFAULT, settings.accentUseDefault)
            .putString(KEY_THEME_PALETTE_STYLE, settings.themePaletteStyle.name)
            .putString(KEY_THEME_COLOR_SPEC, settings.themeColorSpec.name)
            .putBoolean(KEY_ENABLE_BLUR, settings.enableBlur)
            .putBoolean(KEY_FLOATING_BOTTOM_BAR, settings.enableFloatingBottomBar)
            .putBoolean(KEY_FLOATING_BOTTOM_BAR_BLUR, settings.enableFloatingBottomBarBlur)
            .putBoolean(KEY_ENABLE_PREDICTIVE_BACK_ANIMATION, settings.enablePredictiveBackAnimation)
            .putBoolean(KEY_PREDICTIVE_BACK_ANIMATION_FOLLOW_EDGE, settings.predictiveBackAnimationFollowEdge)
            .putBoolean(KEY_USE_NET_SPEED_CLASH_API, settings.useNetSpeedClashApi)
            .putBoolean(KEY_USE_SUBSCRIPTION_CLASH_API, settings.useSubscriptionClashApi)
            .putFloat(KEY_PAGE_SCALE, settings.pageScale)
            .putBoolean(KEY_WELCOME_ONBOARDING_SHOWN, settings.welcomeOnboardingShown)
            .apply()
    }

    private fun syncAppLanguage(language: AppLanguage) {
        BoxDatabaseStore.saveAppLanguage(language.backendLogLanguage())
    }

    private fun AppLanguage.backendLogLanguage(): String {
        return when (this) {
            AppLanguage.English -> "en"
            AppLanguage.SimplifiedChinese -> "zh-CN"
            AppLanguage.System -> {
                if (Locale.getDefault().language.equals("zh", ignoreCase = true)) "zh-CN" else "en"
            }
        }
    }

    private companion object {
        const val PREFS_NAME = "boxapp_settings"
        const val KEY_UI_MODE = "ui_mode"
        const val KEY_APP_LANGUAGE = "app_language"
        const val KEY_HOME_PANEL_ENTRY_MODE = "home_panel_entry_mode"
        const val KEY_AUTO_START_ENABLED = "auto_start_enabled"
        const val KEY_ACCELERATED_DOWNLOAD_ENABLED = "accelerated_download_enabled"
        const val KEY_ACCELERATED_DOWNLOAD_PREFIX = "accelerated_download_prefix"
        const val KEY_NOTIFICATIONS_ENABLED = "notifications_enabled"
        const val KEY_NOTIFICATION_REFRESH_INTERVAL_SECONDS = "notification_refresh_interval_seconds"
        const val KEY_NOTIFICATION_TITLE = "notification_title"
        const val KEY_NOTIFICATION_CONTENT = "notification_content"
        const val KEY_NOTIFICATION_CLICK_TARGET = "notification_click_target"
        const val KEY_NOTIFICATION_ACTION_RELOAD = "notification_action_reload"
        const val KEY_NOTIFICATION_ACTION_RELOAD_TITLE = "notification_action_reload_title"
        const val KEY_NOTIFICATION_ACTION_RELOAD_TARGET = "notification_action_reload_target"
        const val KEY_NOTIFICATION_ACTION_STOP = "notification_action_stop"
        const val KEY_NOTIFICATION_ACTION_STOP_TITLE = "notification_action_stop_title"
        const val KEY_NOTIFICATION_ACTION_STOP_TARGET = "notification_action_stop_target"
        const val KEY_NOTIFICATION_ACTION_RESTART = "notification_action_restart"
        const val KEY_NOTIFICATION_ACTION_RESTART_TITLE = "notification_action_restart_title"
        const val KEY_NOTIFICATION_ACTION_RESTART_TARGET = "notification_action_restart_target"
        const val KEY_OPEN_PANEL_ON_LAUNCH = "open_panel_on_launch"
        const val KEY_SHOW_PROXY_SELECTOR_BOTTOM_BAR_ITEM = "show_proxy_selector_bottom_bar_item"
        const val KEY_THEME_MODE = "theme_mode"
        const val KEY_PURE_BLACK_DARK_THEME = "pure_black_dark_theme"
        const val KEY_MIUIX_MONET_ENABLED = "miuix_monet_enabled"
        const val KEY_ACCENT_COLOR = "accent_color"
        const val KEY_ACCENT_USE_DEFAULT = "accent_use_default"
        const val KEY_THEME_PALETTE_STYLE = "theme_palette_style"
        const val KEY_THEME_COLOR_SPEC = "theme_color_spec"
        const val KEY_ENABLE_BLUR = "enable_blur"
        const val KEY_FLOATING_BOTTOM_BAR = "floating_bottom_bar"
        const val KEY_FLOATING_BOTTOM_BAR_BLUR = "floating_bottom_bar_blur"
        const val KEY_ENABLE_PREDICTIVE_BACK_ANIMATION = "enable_predictive_back_animation"
        const val KEY_PREDICTIVE_BACK_ANIMATION_FOLLOW_EDGE = "predictive_back_animation_follow_edge"
        const val KEY_USE_NET_SPEED_CLASH_API = "use_net_speed_clash_api"
        const val KEY_USE_SUBSCRIPTION_CLASH_API = "use_subscription_detail_clash_api"
        const val KEY_PAGE_SCALE = "page_scale"
        const val KEY_WELCOME_ONBOARDING_SHOWN = "welcome_onboarding_shown"
    }
}
