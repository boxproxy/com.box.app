package com.box.app.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

data class SavedWebPanel(
    val id: String,
    val title: String,
    val url: String
)

object WebPanelPreferences {
    private const val PREFS_NAME = "web_panel_preferences"
    private const val KEY_WEBUI_SELECTED_PANEL = "webui_selected_panel"
    private const val KEY_WEBUI_CUSTOM_PANELS = "webui_custom_panels"
    private const val KEY_SUBSTORE_SELECTED_PANEL = "substore_selected_panel"
    private const val KEY_SUBSTORE_CUSTOM_PANELS = "substore_custom_panels"

    fun loadWebUiSelectedPanel(context: Context, defaultPanelId: String): String {
        return preferences(context).getString(KEY_WEBUI_SELECTED_PANEL, defaultPanelId) ?: defaultPanelId
    }

    fun saveWebUiSelectedPanel(context: Context, panelId: String) {
        preferences(context).edit().putString(KEY_WEBUI_SELECTED_PANEL, panelId).apply()
    }

    fun loadWebUiCustomPanels(context: Context): List<SavedWebPanel> {
        return loadPanels(context, KEY_WEBUI_CUSTOM_PANELS)
    }

    fun saveWebUiCustomPanels(context: Context, panels: List<SavedWebPanel>) {
        savePanels(context, KEY_WEBUI_CUSTOM_PANELS, panels)
    }

    fun loadSubStoreSelectedPanel(context: Context, defaultPanelId: String): String {
        return preferences(context).getString(KEY_SUBSTORE_SELECTED_PANEL, defaultPanelId) ?: defaultPanelId
    }

    fun saveSubStoreSelectedPanel(context: Context, panelId: String) {
        preferences(context).edit().putString(KEY_SUBSTORE_SELECTED_PANEL, panelId).apply()
    }

    fun loadSubStoreCustomPanels(context: Context): List<SavedWebPanel> {
        return loadPanels(context, KEY_SUBSTORE_CUSTOM_PANELS)
    }

    fun saveSubStoreCustomPanels(context: Context, panels: List<SavedWebPanel>) {
        savePanels(context, KEY_SUBSTORE_CUSTOM_PANELS, panels)
    }

    private fun preferences(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private fun loadPanels(context: Context, key: String): List<SavedWebPanel> {
        val raw = preferences(context).getString(key, null).orEmpty()
        if (raw.isBlank()) return emptyList()
        return runCatching {
            val jsonArray = JSONArray(raw)
            buildList {
                for (index in 0 until jsonArray.length()) {
                    val item = jsonArray.optJSONObject(index) ?: continue
                    val id = item.optString("id").trim()
                    val title = item.optString("title").trim()
                    val url = item.optString("url").trim()
                    if (id.isNotEmpty() && title.isNotEmpty() && url.isNotEmpty()) {
                        add(SavedWebPanel(id = id, title = title, url = url))
                    }
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun savePanels(context: Context, key: String, panels: List<SavedWebPanel>) {
        val jsonArray = JSONArray().apply {
            panels.forEach { panel ->
                put(
                    JSONObject().apply {
                        put("id", panel.id)
                        put("title", panel.title)
                        put("url", panel.url)
                    }
                )
            }
        }
        preferences(context).edit().putString(key, jsonArray.toString()).apply()
    }
}
