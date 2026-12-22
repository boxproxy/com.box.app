package com.box.app.ui.component

import android.content.Context

internal fun String.asMaskedApiConfigValue(): String {
    return "*".repeat(length.coerceIn(6, 18))
}

internal object ApiConfigRevealKeys {
    const val Endpoint = "api_endpoint"
    const val Secret = "api_secret"
}

internal object ApiConfigRevealPreferences {
    private const val PREFS_NAME = "api_config_reveal_preferences"

    fun isRevealed(context: Context, key: String): Boolean {
        return context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(key, false)
    }

    fun setRevealed(context: Context, key: String, revealed: Boolean) {
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(key, revealed)
            .apply()
    }
}
