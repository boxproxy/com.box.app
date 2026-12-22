package com.box.app.data.backend

import android.content.Context
import com.box.app.AppApplication
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

object SubscriptionRepository {
    private const val PREFS_NAME = "home_subscription_cache"
    private const val KEY_SETTINGS_JSON = "subscription_settings_json"
    const val DEFAULT_PULL_USER_AGENT = "ClashMeta"
    const val DEFAULT_MIHOMO_PROVIDER_INTERVAL = "86400"
    const val DEFAULT_MIHOMO_HEALTH_CHECK_URL = "https://cp.cloudflare.com"
    const val DEFAULT_MIHOMO_HEALTH_CHECK_INTERVAL = "300"
    const val DEFAULT_MIHOMO_HEALTH_CHECK_TIMEOUT = "1000"
    const val DEFAULT_MIHOMO_HEALTH_CHECK_TOLERANCE = "100"

    data class Result<T>(
        val data: T? = null,
        val error: String? = null
    )

    data class SubscriptionSettings(
        val updateSubscription: Boolean,
        val renew: Boolean,
        val pullUserAgent: String,
        val mihomoProvidePath: String,
        val mihomoUrls: List<String>,
        val mihomoConfigs: List<String>,
        val mihomoProviderInterval: String,
        val mihomoHealthCheckUrl: String,
        val mihomoHealthCheckInterval: String,
        val mihomoHealthCheckTimeout: String,
        val mihomoHealthCheckTolerance: String,
        val singBoxUrl: String
    )

    suspend fun loadSubscriptionSettings(): Result<SubscriptionSettings> = withContext(Dispatchers.IO) {
        val json = readSettingsJson()
        Result(
            data = SubscriptionSettings(
                updateSubscription = json.optBoolean("update_subscription", false),
                renew = json.optBoolean("renew", false),
                pullUserAgent = json.optString("pull_user_agent").ifBlank {
                    DEFAULT_PULL_USER_AGENT
                },
                mihomoProvidePath = json.optString("mihomo_provide_path").ifBlank {
                    File(BoxRuntimeRepository.paths().mihomoDir, "proxy_provider").absolutePath
                },
                mihomoUrls = json.optJSONArray("subscription_url_mihomo").toStringList(),
                mihomoConfigs = json.optJSONArray("name_provide_mihomo_config").toStringList(),
                mihomoProviderInterval = json.stringOrDefault(
                    "mihomo_provider_interval",
                    DEFAULT_MIHOMO_PROVIDER_INTERVAL
                ),
                mihomoHealthCheckUrl = json.stringOrDefault(
                    "mihomo_health_check_url",
                    DEFAULT_MIHOMO_HEALTH_CHECK_URL
                ),
                mihomoHealthCheckInterval = json.stringOrDefault(
                    "mihomo_health_check_interval",
                    DEFAULT_MIHOMO_HEALTH_CHECK_INTERVAL
                ),
                mihomoHealthCheckTimeout = json.stringOrDefault(
                    "mihomo_health_check_timeout",
                    DEFAULT_MIHOMO_HEALTH_CHECK_TIMEOUT
                ),
                mihomoHealthCheckTolerance = json.stringOrDefault(
                    "mihomo_health_check_tolerance",
                    DEFAULT_MIHOMO_HEALTH_CHECK_TOLERANCE
                ),
                singBoxUrl = json.optString("subscription_url_singbox")
            )
        )
    }

    suspend fun saveSubscriptionSettings(settings: SubscriptionSettings): Result<Unit> = withContext(Dispatchers.IO) {
        val json = JSONObject()
            .put("update_subscription", settings.updateSubscription)
            .put("renew", settings.renew)
            .put("pull_user_agent", settings.pullUserAgent)
            .put("mihomo_provide_path", settings.mihomoProvidePath)
            .put("subscription_url_mihomo", JSONArray(settings.mihomoUrls))
            .put("name_provide_mihomo_config", JSONArray(settings.mihomoConfigs))
            .put("mihomo_provider_interval", settings.mihomoProviderInterval)
            .put("mihomo_health_check_url", settings.mihomoHealthCheckUrl)
            .put("mihomo_health_check_interval", settings.mihomoHealthCheckInterval)
            .put("mihomo_health_check_timeout", settings.mihomoHealthCheckTimeout)
            .put("mihomo_health_check_tolerance", settings.mihomoHealthCheckTolerance)
            .put("subscription_url_singbox", settings.singBoxUrl)
        prefs()
            .edit()
            .putString(KEY_SETTINGS_JSON, json.toString())
            .apply()
        Result(data = Unit)
    }

    private fun readSettingsJson(): JSONObject {
        val cached = prefs().getString(KEY_SETTINGS_JSON, null).orEmpty()
        if (cached.isNotBlank()) {
            return runCatching { JSONObject(cached) }.getOrNull() ?: JSONObject()
        }
        return JSONObject()
    }

    private fun prefs() = AppApplication.appContext
        .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private fun JSONObject.stringOrDefault(key: String, defaultValue: String): String {
        return if (has(key)) optString(key) else defaultValue
    }

    private fun JSONArray?.toStringList(): List<String> {
        if (this == null) return emptyList()
        return buildList {
            for (index in 0 until length()) {
                optString(index).trim().takeIf { it.isNotEmpty() }?.let(::add)
            }
        }
    }
}
