package com.box.app.ui.screen.settings
import android.content.Context
import android.net.Uri
import com.box.app.data.backend.ProxySettingsRepository.RootProxyCore

import java.io.File
import java.util.Locale

data class ProxyConfigEntry(
    val name: String
)

internal fun loadProxyConfigEntries(directory: File): List<ProxyConfigEntry> {
    return directory.listFiles()
        ?.filter(File::isFile)
        ?.sortedWith(
            compareBy<File> { it.name.lowercase(Locale.getDefault()) }
        )
        ?.map { file ->
            ProxyConfigEntry(
                name = file.name
            )
        }
        .orEmpty()
}

internal fun RootProxyCore.configMimeTypes(): Array<String> {
    return when (this) {
        RootProxyCore.Mihomo,
        RootProxyCore.Hysteria -> arrayOf("*/*")
        RootProxyCore.SingBox,
        RootProxyCore.Xray,
        RootProxyCore.V2fly -> arrayOf(
            "application/json",
            "text/json"
        )
    }
}

internal fun RootProxyCore.defaultConfigFileNameHint(): String = when (this) {
    RootProxyCore.Mihomo,
    RootProxyCore.Hysteria -> "config.yaml"
    RootProxyCore.SingBox,
    RootProxyCore.Xray,
    RootProxyCore.V2fly -> "config.json"
}

internal fun proxyConfigFileNameFromUri(context: Context, uri: Uri): String {
    val displayName = runCatching {
        context.contentResolver.query(
            uri,
            arrayOf(android.provider.OpenableColumns.DISPLAY_NAME),
            null,
            null,
            null
        )?.use { cursor ->
            val index = cursor.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
            if (index >= 0 && cursor.moveToFirst()) cursor.getString(index) else null
        }
    }.getOrNull()
    return displayName
        ?.substringAfterLast('/')
        ?.trim()
        ?.takeIf { it.isNotBlank() }
        ?: uri.lastPathSegment
            ?.substringAfterLast('/')
            ?.trim()
            ?.takeIf { it.isNotBlank() }
        ?: "config.yaml"
}
