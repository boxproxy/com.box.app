package com.box.app.data.backend

import android.content.Context
import com.box.app.AppApplication

object HomeUiPreferencesRepository {
    private const val PREFS_NAME = "home_ui_preferences"
    private const val KEY_IP_MODE = "home_ip_mode"
    private const val VALUE_LAN = "lan"
    private const val VALUE_WAN = "wan"

    fun getSavedIpMode(): String {
        return AppApplication.appContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_IP_MODE, VALUE_WAN)
            ?.lowercase()
            ?: VALUE_WAN
    }

    fun setSavedIpMode(isLan: Boolean) {
        AppApplication.appContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_IP_MODE, if (isLan) VALUE_LAN else VALUE_WAN)
            .apply()
    }

    fun isLanMode(): Boolean = getSavedIpMode() == VALUE_LAN
}
