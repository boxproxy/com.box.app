package com.box.app.ui.screen.tools

import android.content.Context

internal object ModuleFileEditorPreferences {
    private const val PREFS_NAME = "module_file_editor_prefs"
    private const val KEY_WORD_WRAP = "word_wrap"
    private const val KEY_STICKY_SCROLL = "sticky_scroll"

    fun isWordWrapEnabled(context: Context): Boolean {
        return prefs(context).getBoolean(KEY_WORD_WRAP, true)
    }

    fun setWordWrapEnabled(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_WORD_WRAP, enabled).apply()
    }

    fun isStickyScrollEnabled(context: Context): Boolean {
        return prefs(context).getBoolean(KEY_STICKY_SCROLL, false)
    }

    fun setStickyScrollEnabled(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_STICKY_SCROLL, enabled).apply()
    }

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
}
