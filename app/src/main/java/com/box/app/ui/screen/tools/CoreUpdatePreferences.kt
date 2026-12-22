package com.box.app.ui.screen.tools

import android.content.Context

internal object CoreUpdatePreferences {
    private const val PREFS_NAME = "tools_core_update"
    private const val KEY_SELECTED_CORE_ID = "selected_core_id"

    fun selectedCoreIndex(context: Context, coreIds: List<String>): Int {
        val selectedCoreId = prefs(context).getString(KEY_SELECTED_CORE_ID, null)
        return coreIds.indexOf(selectedCoreId).takeIf { it >= 0 } ?: 0
    }

    fun setSelectedCoreId(context: Context, coreId: String) {
        prefs(context).edit().putString(KEY_SELECTED_CORE_ID, coreId).apply()
    }

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
}
