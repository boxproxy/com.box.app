package com.box.app

import android.content.pm.ApplicationInfo
import android.graphics.Color as AndroidColor
import android.os.Build
import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatDelegate
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.core.os.LocaleListCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.box.app.data.AppLanguage
import com.box.app.data.AppSettingsRepository
import com.box.app.data.ThemeMode
import com.box.app.notification.NotificationNavigation
import com.box.app.ui.app.BoxAppRoot
import com.box.app.ui.theme.BoxAppTheme

class MainActivity : AppCompatActivity() {
    private lateinit var repository: AppSettingsRepository
    private var notificationTarget by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        repository = AppSettingsRepository(this)
        applyAppLanguage(repository.settings.value.appLanguage)
        notificationTarget = consumeNotificationTarget()
        super.onCreate(savedInstanceState)

        setContent {
            val settings by repository.settings.collectAsStateWithLifecycle()
            val systemDarkTheme = isSystemInDarkTheme()
            val darkTheme = when (settings.themeMode) {
                ThemeMode.System -> systemDarkTheme
                ThemeMode.Light -> false
                ThemeMode.Dark -> true
            }
            val systemDensity = LocalDensity.current
            val density = remember(systemDensity, settings.pageScale) {
                Density(systemDensity.density * settings.pageScale, systemDensity.fontScale)
            }

            LaunchedEffect(settings.appLanguage) {
                applyAppLanguage(settings.appLanguage)
            }

            LaunchedEffect(settings.enablePredictiveBackAnimation) {
                applyPredictiveBackAnimation(settings.enablePredictiveBackAnimation)
            }

            DisposableEffect(darkTheme) {
                enableEdgeToEdge(
                    statusBarStyle = SystemBarStyle.auto(
                        AndroidColor.TRANSPARENT,
                        AndroidColor.TRANSPARENT
                    ) { darkTheme },
                    navigationBarStyle = SystemBarStyle.auto(
                        AndroidColor.TRANSPARENT,
                        AndroidColor.TRANSPARENT
                    ) { darkTheme }
                )
                window.isNavigationBarContrastEnforced = false
                onDispose { }
            }

            CompositionLocalProvider(LocalDensity provides density) {
                BoxAppTheme(settings = settings) {
                    BoxAppRoot(
                        settings = settings,
                        repository = repository,
                        notificationTarget = notificationTarget,
                        onNotificationTargetConsumed = { notificationTarget = null }
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        notificationTarget = consumeNotificationTarget()
    }

    private fun consumeNotificationTarget(): String? {
        val target = intent?.getStringExtra(NotificationNavigation.EXTRA_TARGET)
        intent?.removeExtra(NotificationNavigation.EXTRA_TARGET)
        return target
    }

    private fun applyAppLanguage(language: AppLanguage) {
        val targetLocales = language.languageTag?.let(LocaleListCompat::forLanguageTags)
            ?: LocaleListCompat.getEmptyLocaleList()
        val currentLocales = AppCompatDelegate.getApplicationLocales()
        if (currentLocales.toLanguageTags() != targetLocales.toLanguageTags()) {
            AppCompatDelegate.setApplicationLocales(targetLocales)
        }
    }

    private fun applyPredictiveBackAnimation(enabled: Boolean) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE) return

        runCatching {
            val method = ApplicationInfo::class.java.getDeclaredMethod(
                "setEnableOnBackInvokedCallback",
                Boolean::class.javaPrimitiveType
            )
            method.isAccessible = true
            method.invoke(applicationInfo, enabled)
        }
    }
}
