package com.box.app.data

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import com.box.app.R
import com.box.app.notification.BoxNotificationController
import com.box.app.tile.BoxServiceTileSync

enum class AppIconVariant(val value: String) {
    Default("default"),
    Alternate("alternate");

    companion object {
        fun fromValue(value: String?): AppIconVariant = entries.firstOrNull { it.value == value } ?: Default
    }
}

data class AppIconSpec(
    val launcherAliasName: String,
    val tilePreferencesAliasName: String,
    val launcherIconRes: Int,
    val launcherRoundIconRes: Int,
    val previewForegroundRes: Int,
    val previewBackgroundRes: Int,
    val statusIconRes: Int
)

object AppIconManager {
    private const val PREFS_NAME = "app_icon_preferences"
    private const val KEY_VARIANT = "app_icon_variant"

    private const val DEFAULT_LAUNCHER_ALIAS_NAME = "com.box.app.MainLauncherDefault"
    private const val ALTERNATE_LAUNCHER_ALIAS_NAME = "com.box.app.MainLauncherAlternate"
    private const val DEFAULT_TILE_PREFERENCES_ALIAS_NAME = "com.box.app.tile.BoxTilePreferencesDefaultActivity"
    private const val ALTERNATE_TILE_PREFERENCES_ALIAS_NAME = "com.box.app.tile.BoxTilePreferencesAlternateActivity"

    fun load(context: Context): AppIconVariant {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return AppIconVariant.fromValue(prefs.getString(KEY_VARIANT, AppIconVariant.Default.value))
    }

    fun spec(variant: AppIconVariant): AppIconSpec = when (variant) {
        AppIconVariant.Default -> AppIconSpec(
            launcherAliasName = DEFAULT_LAUNCHER_ALIAS_NAME,
            tilePreferencesAliasName = DEFAULT_TILE_PREFERENCES_ALIAS_NAME,
            launcherIconRes = R.mipmap.ic_launcher,
            launcherRoundIconRes = R.mipmap.ic_launcher_round,
            previewForegroundRes = R.mipmap.ic_launcher_foreground,
            previewBackgroundRes = R.color.ic_launcher_background,
            statusIconRes = R.drawable.ic_qs_box
        )

        AppIconVariant.Alternate -> AppIconSpec(
            launcherAliasName = ALTERNATE_LAUNCHER_ALIAS_NAME,
            tilePreferencesAliasName = ALTERNATE_TILE_PREFERENCES_ALIAS_NAME,
            launcherIconRes = R.mipmap.ic_launcher1,
            launcherRoundIconRes = R.mipmap.ic_launcher1_round,
            previewForegroundRes = R.drawable.ic_launcher1_foreground,
            previewBackgroundRes = R.color.ic_launcher1_background,
            statusIconRes = R.drawable.ic_qs_box1
        )
    }

    fun currentSpec(context: Context): AppIconSpec = spec(load(context))

    fun syncAppliedIcon(context: Context) {
        val appContext = context.applicationContext
        applyLauncherAlias(
            context = appContext,
            variant = load(appContext),
            persistSelection = false,
            syncExternalIcons = false
        )
    }

    fun apply(context: Context, variant: AppIconVariant) {
        val appContext = context.applicationContext
        applyLauncherAlias(
            context = appContext,
            variant = variant,
            persistSelection = true,
            syncExternalIcons = true
        )
    }

    private fun applyLauncherAlias(
        context: Context,
        variant: AppIconVariant,
        persistSelection: Boolean,
        syncExternalIcons: Boolean
    ) {
        val appContext = context.applicationContext
        val pm = appContext.packageManager
        val targetSpec = spec(variant)
        val componentsForVariant = listOf(
            ComponentName(appContext.packageName, targetSpec.launcherAliasName),
            ComponentName(appContext.packageName, targetSpec.tilePreferencesAliasName)
        )
        val otherComponents = AppIconVariant.entries
            .filterNot { it == variant }
            .flatMap { otherVariant ->
                val otherSpec = spec(otherVariant)
                listOf(
                    ComponentName(appContext.packageName, otherSpec.launcherAliasName),
                    ComponentName(appContext.packageName, otherSpec.tilePreferencesAliasName)
                )
            }

        componentsForVariant.forEach { component ->
            pm.setComponentEnabledSetting(
                component,
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                PackageManager.DONT_KILL_APP
            )
        }
        otherComponents.forEach { component ->
            pm.setComponentEnabledSetting(
                component,
                PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                PackageManager.DONT_KILL_APP
            )
        }

        if (persistSelection) {
            appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_VARIANT, variant.value)
                .apply()
        }

        if (syncExternalIcons) {
            BoxNotificationController.syncToCurrentStateAsync(appContext)
            BoxServiceTileSync.requestUpdate()
        }
    }
}
