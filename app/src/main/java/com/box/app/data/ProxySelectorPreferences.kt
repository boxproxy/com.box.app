package com.box.app.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject

enum class ProxySelectorLayoutMode(
    val value: String
) {
    Grid("grid"),
    List("list");

    companion object {
        fun fromValue(value: String?): ProxySelectorLayoutMode {
            return entries.firstOrNull { it.value == value } ?: Grid
        }
    }
}

enum class ProxySelectorNodeSortMode(
    val value: String
) {
    Config("defaultsort"),
    NameAscending("nameasc"),
    NameDescending("namedesc"),
    LatencyAscending("latencyasc"),
    LatencyDescending("latencydesc");

    companion object {
        fun fromValue(value: String?): ProxySelectorNodeSortMode {
            return entries.firstOrNull { it.value == value } ?: Config
        }
    }
}

enum class PolicyIconSource(
    val value: String
) {
    Local("local"),
    Url("url"),
    IconPack("icon_pack");

    companion object {
        fun fromValue(value: String?): PolicyIconSource? {
            return entries.firstOrNull { it.value == value }
        }
    }
}

data class PolicyIconOverride(
    val source: PolicyIconSource,
    val uri: String
)

object ProxySelectorPreferences {
    const val DEFAULT_LATENCY_TEST_URL = "https://connectivitycheck.platform.hicloud.com/generate_204"

    private const val PREFS_NAME = "proxy_selector_preferences"
    private const val KEY_LAYOUT_MODE = "layout_mode"
    private const val KEY_NODE_SORT_MODE = "node_sort_mode"
    private const val KEY_GROUP_MULTI_COLUMN = "group_multi_column"
    private const val KEY_SHOW_HIDDEN_GROUPS = "show_hidden_groups"
    private const val KEY_GROUP_BY_PROVIDER = "group_by_provider"
    private const val KEY_DETECT_IPV6_ON_LATENCY_TEST = "detect_ipv6_on_latency_test"
    private const val KEY_SCROLL_OVERFLOWING_NODE_NAMES = "scroll_overflowing_node_names"
    private const val KEY_CUSTOM_LATENCY_TEST_URL_ENABLED = "custom_latency_test_url_enabled"
    private const val KEY_CUSTOM_LATENCY_TEST_URL = "custom_latency_test_url"
    private const val KEY_DISPLAY_GLOBAL_BY_MODE = "display_global_by_mode"
    private const val KEY_DISCONNECT_ON_SELECT = "disconnect_on_select"
    private const val KEY_COLLAPSE_PREVIOUS_GROUP_ON_EXPAND = "collapse_previous_group_on_expand"
    private const val KEY_API_CONFIG_ENDPOINT_REVEALED = "api_config_endpoint_revealed"
    private const val KEY_API_CONFIG_SECRET_REVEALED = "api_config_secret_revealed"
    private const val KEY_POLICY_ICON_PACK_URL = "policy_icon_pack_url"
    private const val KEY_POLICY_ICON_PACK_URLS = "policy_icon_pack_urls"
    private const val KEY_POLICY_ICON_OVERRIDES = "policy_icon_overrides"
    private val _policyIconOverridesVersion = MutableStateFlow(0L)
    val policyIconOverridesVersion: StateFlow<Long> = _policyIconOverridesVersion.asStateFlow()

    fun loadLayoutMode(context: Context): ProxySelectorLayoutMode {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return ProxySelectorLayoutMode.fromValue(
            prefs.getString(KEY_LAYOUT_MODE, ProxySelectorLayoutMode.Grid.value)
        )
    }

    fun saveLayoutMode(context: Context, mode: ProxySelectorLayoutMode) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_LAYOUT_MODE, mode.value)
            .apply()
    }

    fun loadNodeSortMode(context: Context): ProxySelectorNodeSortMode {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return ProxySelectorNodeSortMode.fromValue(
            prefs.getString(KEY_NODE_SORT_MODE, ProxySelectorNodeSortMode.Config.value)
        )
    }

    fun saveNodeSortMode(context: Context, mode: ProxySelectorNodeSortMode) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_NODE_SORT_MODE, mode.value)
            .apply()
    }

    fun loadGroupMultiColumn(context: Context): Boolean {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getBoolean(KEY_GROUP_MULTI_COLUMN, false)
    }

    fun saveGroupMultiColumn(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_GROUP_MULTI_COLUMN, enabled)
            .apply()
    }

    fun loadShowHiddenGroups(context: Context): Boolean {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getBoolean(KEY_SHOW_HIDDEN_GROUPS, true)
    }

    fun saveShowHiddenGroups(context: Context, show: Boolean) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_SHOW_HIDDEN_GROUPS, show)
            .apply()
    }

    fun loadGroupByProvider(context: Context): Boolean {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getBoolean(KEY_GROUP_BY_PROVIDER, false)
    }

    fun saveGroupByProvider(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_GROUP_BY_PROVIDER, enabled)
            .apply()
    }

    fun loadDetectIpv6OnLatencyTest(context: Context): Boolean {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getBoolean(KEY_DETECT_IPV6_ON_LATENCY_TEST, false)
    }

    fun saveDetectIpv6OnLatencyTest(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_DETECT_IPV6_ON_LATENCY_TEST, enabled)
            .apply()
    }

    fun loadScrollOverflowingNodeNames(context: Context): Boolean {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getBoolean(KEY_SCROLL_OVERFLOWING_NODE_NAMES, false)
    }

    fun saveScrollOverflowingNodeNames(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_SCROLL_OVERFLOWING_NODE_NAMES, enabled)
            .apply()
    }

    fun loadCustomLatencyTestUrlEnabled(context: Context): Boolean {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getBoolean(KEY_CUSTOM_LATENCY_TEST_URL_ENABLED, false)
    }

    fun saveCustomLatencyTestUrlEnabled(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_CUSTOM_LATENCY_TEST_URL_ENABLED, enabled)
            .apply()
    }

    fun loadCustomLatencyTestUrl(context: Context): String {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getString(KEY_CUSTOM_LATENCY_TEST_URL, DEFAULT_LATENCY_TEST_URL)
            ?.takeIf { it.isNotBlank() }
            ?: DEFAULT_LATENCY_TEST_URL
    }

    fun saveCustomLatencyTestUrl(context: Context, url: String) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_CUSTOM_LATENCY_TEST_URL, url)
            .apply()
    }

    fun loadLatencyTestUrl(context: Context): String {
        return if (loadCustomLatencyTestUrlEnabled(context)) {
            loadCustomLatencyTestUrl(context).trim().ifBlank { DEFAULT_LATENCY_TEST_URL }
        } else {
            DEFAULT_LATENCY_TEST_URL
        }
    }

    fun loadDisplayGlobalByMode(context: Context): Boolean {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getBoolean(KEY_DISPLAY_GLOBAL_BY_MODE, false)
    }

    fun saveDisplayGlobalByMode(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_DISPLAY_GLOBAL_BY_MODE, enabled)
            .apply()
    }

    fun loadDisconnectOnSelect(context: Context): Boolean {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getBoolean(KEY_DISCONNECT_ON_SELECT, false)
    }

    fun saveDisconnectOnSelect(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_DISCONNECT_ON_SELECT, enabled)
            .apply()
    }

    fun loadCollapsePreviousGroupOnExpand(context: Context): Boolean {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getBoolean(KEY_COLLAPSE_PREVIOUS_GROUP_ON_EXPAND, false)
    }

    fun saveCollapsePreviousGroupOnExpand(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_COLLAPSE_PREVIOUS_GROUP_ON_EXPAND, enabled)
            .apply()
    }

    fun loadApiConfigEndpointRevealed(context: Context): Boolean {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_API_CONFIG_ENDPOINT_REVEALED, false)
    }

    fun saveApiConfigEndpointRevealed(context: Context, revealed: Boolean) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_API_CONFIG_ENDPOINT_REVEALED, revealed)
            .apply()
    }

    fun loadApiConfigSecretRevealed(context: Context): Boolean {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_API_CONFIG_SECRET_REVEALED, false)
    }

    fun saveApiConfigSecretRevealed(context: Context, revealed: Boolean) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_API_CONFIG_SECRET_REVEALED, revealed)
            .apply()
    }

    fun loadPolicyIconPackUrls(context: Context): List<String> {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val savedUrls = prefs.getString(KEY_POLICY_ICON_PACK_URLS, null)
        if (savedUrls != null) {
            runCatching {
                JSONArray(savedUrls).let { array ->
                    buildList {
                        for (index in 0 until array.length()) {
                            array.optString(index).trim().takeIf { it.isNotEmpty() }?.let(::add)
                        }
                    }
                }
            }.getOrNull()?.let { return it }
        }
        return prefs.getString(KEY_POLICY_ICON_PACK_URL, "")
            .orEmpty()
            .trim()
            .takeIf { it.isNotEmpty() }
            ?.let(::listOf)
            ?: emptyList()
    }

    fun savePolicyIconPackUrls(context: Context, urls: List<String>) {
        val normalizedUrls = urls.map(String::trim).filter(String::isNotEmpty).distinct()
        val savedUrls = JSONArray().apply {
            normalizedUrls.forEach { put(it) }
        }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_POLICY_ICON_PACK_URLS, savedUrls.toString())
            .remove(KEY_POLICY_ICON_PACK_URL)
            .apply()
    }

    fun loadPolicyIconOverrides(context: Context): Map<String, PolicyIconOverride> {
        val savedValue = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_POLICY_ICON_OVERRIDES, null)
            ?: return emptyMap()
        return runCatching {
            val json = JSONObject(savedValue)
            buildMap {
                json.keys().forEach { policyName ->
                    val item = json.optJSONObject(policyName) ?: return@forEach
                    val source = PolicyIconSource.fromValue(item.optString("source"))
                        ?: return@forEach
                    val uri = item.optString("uri").trim()
                    if (policyName.isNotBlank() && uri.isNotBlank()) {
                        put(policyName, PolicyIconOverride(source = source, uri = uri))
                    }
                }
            }
        }.getOrDefault(emptyMap())
    }

    fun savePolicyIconOverrides(
        context: Context,
        overrides: Map<String, PolicyIconOverride>
    ) {
        val serialized = JSONObject().apply {
            overrides.forEach { (policyName, override) ->
                val normalizedName = policyName.trim()
                val normalizedUri = override.uri.trim()
                if (normalizedName.isNotBlank() && normalizedUri.isNotBlank()) {
                    put(
                        normalizedName,
                        JSONObject()
                            .put("source", override.source.value)
                            .put("uri", normalizedUri)
                    )
                }
            }
        }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_POLICY_ICON_OVERRIDES, serialized.toString())
            .apply()
        _policyIconOverridesVersion.value += 1
    }
}
