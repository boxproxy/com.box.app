package com.box.app.data.backend

import android.content.Context
import com.box.app.AppApplication
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import java.util.Locale

object DownloadUrlAccelerator {
    private const val PREFS_NAME = "boxapp_settings"
    private const val KEY_ENABLED = "accelerated_download_enabled"
    private const val KEY_PREFIX = "accelerated_download_prefix"

    private val supportedHosts = setOf(
        "github.com",
        "www.github.com",
        "raw.githubusercontent.com",
        "objects.githubusercontent.com",
        "github-releases.githubusercontent.com",
        "codeload.github.com"
    )

    fun accelerate(url: String): String {
        val original = url.trim()
        if (original.isBlank()) return original

        val prefs = AppApplication.appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (!prefs.getBoolean(KEY_ENABLED, false)) return original

        val prefix = prefs.getString(KEY_PREFIX, null)
            .orEmpty()
            .trim()
            .trimEnd('/')
        if (prefix.isBlank()) return original
        if (original.startsWith("$prefix/", ignoreCase = true)) return original

        val httpUrl = original.toHttpUrlOrNull() ?: return original
        val host = httpUrl.host.lowercase(Locale.ROOT)
        if (host !in supportedHosts) return original

        val withoutScheme = original
            .removePrefix("https://")
            .removePrefix("http://")
        return "$prefix/$withoutScheme"
    }
}
