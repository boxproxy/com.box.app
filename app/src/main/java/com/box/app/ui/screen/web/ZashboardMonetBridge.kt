package com.box.app.ui.screen.web

import android.content.Context
import android.net.Uri
import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb

private const val ZashboardMonetPreferencesName = "zashboard_monet_panels"
private const val ZashboardMonetUrlsKey = "urls"
private const val BuiltInZashboardUrl = "http://board.zash.run.place"
private const val MaxRememberedZashboardUrls = 32

internal object ZashboardMonetPanels {
    fun isEnabled(context: Context, url: String): Boolean {
        val normalized = normalizedPanelUrl(url) ?: return false
        return normalized == normalizedPanelUrl(BuiltInZashboardUrl) ||
            preferences(context).getStringSet(ZashboardMonetUrlsKey, emptySet()).orEmpty()
                .contains(normalized)
    }

    fun remember(context: Context, url: String) {
        val normalized = normalizedPanelUrl(url) ?: return
        val remembered = preferences(context)
            .getStringSet(ZashboardMonetUrlsKey, emptySet())
            .orEmpty()
            .toMutableSet()
        if (!remembered.add(normalized)) return
        if (remembered.size > MaxRememberedZashboardUrls) {
            remembered.remove(remembered.first())
        }
        preferences(context).edit().putStringSet(ZashboardMonetUrlsKey, remembered).apply()
    }

    private fun preferences(context: Context) = context.applicationContext
        .getSharedPreferences(ZashboardMonetPreferencesName, Context.MODE_PRIVATE)

    private fun normalizedPanelUrl(value: String): String? {
        val uri = runCatching { Uri.parse(normalizePanelUrl(value)) }.getOrNull() ?: return null
        val scheme = uri.scheme?.lowercase()?.takeIf { it == "http" || it == "https" } ?: return null
        val host = uri.host?.lowercase()?.takeIf { it.isNotBlank() } ?: return null
        val port = uri.port.takeIf { it >= 0 && it != defaultPort(scheme) }
        val path = uri.encodedPath.orEmpty().trimEnd('/')
        return buildString {
            append(scheme)
            append("://")
            append(host)
            port?.let {
                append(':')
                append(it)
            }
            append(path)
        }
    }

    private fun defaultPort(scheme: String) = if (scheme == "https") 443 else 80
}

internal fun zashboardMonetStylesheet(colorScheme: ColorScheme): String = buildString {
    append(":root{")
    appendCssColor("primary", colorScheme.primary)
    appendCssColor("onPrimary", colorScheme.onPrimary)
    appendCssColor("primaryContainer", colorScheme.primaryContainer)
    appendCssColor("onPrimaryContainer", colorScheme.onPrimaryContainer)
    appendCssColor("secondary", colorScheme.secondary)
    appendCssColor("onSecondary", colorScheme.onSecondary)
    appendCssColor("secondaryContainer", colorScheme.secondaryContainer)
    appendCssColor("onSecondaryContainer", colorScheme.onSecondaryContainer)
    appendCssColor("tertiary", colorScheme.tertiary)
    appendCssColor("onTertiary", colorScheme.onTertiary)
    appendCssColor("tertiaryContainer", colorScheme.tertiaryContainer)
    appendCssColor("onTertiaryContainer", colorScheme.onTertiaryContainer)
    appendCssColor("error", colorScheme.error)
    appendCssColor("onError", colorScheme.onError)
    appendCssColor("errorContainer", colorScheme.errorContainer)
    appendCssColor("onErrorContainer", colorScheme.onErrorContainer)
    appendCssColor("background", colorScheme.background)
    appendCssColor("onBackground", colorScheme.onBackground)
    appendCssColor("surface", colorScheme.surface)
    appendCssColor("onSurface", colorScheme.onSurface)
    appendCssColor("surfaceVariant", colorScheme.surfaceVariant)
    appendCssColor("onSurfaceVariant", colorScheme.onSurfaceVariant)
    appendCssColor("surfaceTint", colorScheme.surfaceTint)
    appendCssColor("outline", colorScheme.outline)
    appendCssColor("outlineVariant", colorScheme.outlineVariant)
    appendCssColor("inverseSurface", colorScheme.inverseSurface)
    appendCssColor("inverseOnSurface", colorScheme.inverseOnSurface)
    appendCssColor("inversePrimary", colorScheme.inversePrimary)
    appendCssColor("scrim", colorScheme.scrim)
    append('}')
}

private fun StringBuilder.appendCssColor(name: String, color: Color) {
    val rgb = color.toArgb() and 0x00FF_FFFF
    append("--")
    append(name)
    append(":#")
    append(rgb.toString(16).padStart(6, '0'))
    append(';')
}
