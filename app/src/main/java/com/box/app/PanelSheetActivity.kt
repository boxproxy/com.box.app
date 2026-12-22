package com.box.app

import android.content.Intent
import android.content.pm.ApplicationInfo
import android.graphics.Color as AndroidColor
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.core.os.LocaleListCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.box.app.data.AppLanguage
import com.box.app.data.AppSettingsRepository
import com.box.app.data.ThemeMode
import com.box.app.data.backend.HomeServiceRepository
import com.box.app.ui.app.PanelNotificationSheetContent
import com.box.app.ui.theme.BoxAppTheme

class PanelSheetActivity : AppCompatActivity() {
    private lateinit var repository: AppSettingsRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        repository = AppSettingsRepository(this)
        applyAppLanguage(repository.settings.value.appLanguage)
        super.onCreate(savedInstanceState)
        setFinishOnTouchOutside(true)
        configurePopupWindow()
        @Suppress("DEPRECATION")
        overridePendingTransition(0, 0)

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

            LaunchedEffect(Unit) {
                HomeServiceRepository.start()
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
                    PanelNotificationSheetContent(
                        settings = settings,
                        repository = repository,
                        uiMode = settings.uiMode,
                        onOpenApp = ::openMainApp,
                        onDismissRequest = ::finishWithoutAnimation
                    )
                }
            }
        }
    }

    override fun finish() {
        super.finish()
        @Suppress("DEPRECATION")
        overridePendingTransition(0, 0)
    }

    private fun finishWithoutAnimation() {
        finish()
        @Suppress("DEPRECATION")
        overridePendingTransition(0, 0)
    }

    private fun openMainApp() {
        startActivity(
            Intent(this, MainActivity::class.java).apply {
                addFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_CLEAR_TOP or
                        Intent.FLAG_ACTIVITY_SINGLE_TOP
                )
            }
        )
        finishWithoutAnimation()
    }

    private fun configurePopupWindow() {
        window.setBackgroundDrawableResource(android.R.color.transparent)
        window.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
        window.attributes = window.attributes.apply {
            dimAmount = 0.18f
        }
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
