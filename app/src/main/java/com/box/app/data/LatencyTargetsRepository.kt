package com.box.app.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class LatencyTarget(
    val name: String,
    val url: String
)

object LatencyTargetsRepository {
    private const val PREFS_NAME = "latency_settings"
    private const val KEY_NAME_1 = "latency_name_1"
    private const val KEY_URL_1 = "latency_url_1"
    private const val KEY_NAME_2 = "latency_name_2"
    private const val KEY_URL_2 = "latency_url_2"
    private const val KEY_NAME_3 = "latency_name_3"
    private const val KEY_URL_3 = "latency_url_3"

    private val defaults = listOf(
        LatencyTarget("Baidu", "https://baidu.com"),
        LatencyTarget("Cloudflare", "https://cloudflare.com"),
        LatencyTarget("Google", "https://google.com")
    )

    private val _targets = MutableStateFlow(defaults)
    val targets: StateFlow<List<LatencyTarget>> = _targets.asStateFlow()

    fun init(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        _targets.value = listOf(
            LatencyTarget(
                prefs.getString(KEY_NAME_1, defaults[0].name).orEmpty().ifBlank { defaults[0].name },
                normalizeUrl(prefs.getString(KEY_URL_1, defaults[0].url).orEmpty(), defaults[0].url)
            ),
            LatencyTarget(
                prefs.getString(KEY_NAME_2, defaults[1].name).orEmpty().ifBlank { defaults[1].name },
                normalizeUrl(prefs.getString(KEY_URL_2, defaults[1].url).orEmpty(), defaults[1].url)
            ),
            LatencyTarget(
                prefs.getString(KEY_NAME_3, defaults[2].name).orEmpty().ifBlank { defaults[2].name },
                normalizeUrl(prefs.getString(KEY_URL_3, defaults[2].url).orEmpty(), defaults[2].url)
            )
        )
    }

    fun setTargets(context: Context, first: LatencyTarget, second: LatencyTarget, third: LatencyTarget) {
        val next = listOf(
            LatencyTarget(first.name.trim().ifBlank { defaults[0].name }, normalizeUrl(first.url, defaults[0].url)),
            LatencyTarget(second.name.trim().ifBlank { defaults[1].name }, normalizeUrl(second.url, defaults[1].url)),
            LatencyTarget(third.name.trim().ifBlank { defaults[2].name }, normalizeUrl(third.url, defaults[2].url))
        )
        _targets.value = next
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putString(KEY_NAME_1, next[0].name)
            .putString(KEY_URL_1, next[0].url)
            .putString(KEY_NAME_2, next[1].name)
            .putString(KEY_URL_2, next[1].url)
            .putString(KEY_NAME_3, next[2].name)
            .putString(KEY_URL_3, next[2].url)
            .apply()
    }

    fun resetToDefaults(context: Context) {
        setTargets(context, defaults[0], defaults[1], defaults[2])
    }

    private fun normalizeUrl(raw: String, fallback: String): String {
        val trimmed = raw.trim()
        if (trimmed.isBlank()) return fallback
        return if (
            trimmed.startsWith("http://", ignoreCase = true) ||
            trimmed.startsWith("https://", ignoreCase = true)
        ) {
            trimmed
        } else {
            "https://$trimmed"
        }
    }
}
