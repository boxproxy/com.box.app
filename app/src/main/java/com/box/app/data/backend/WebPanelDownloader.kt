package com.box.app.data.backend

import android.content.Context
import android.net.Uri
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

suspend fun downloadHttpToUri(
    context: Context,
    url: String,
    userAgent: String,
    referer: String,
    cookie: String?,
    outputUri: Uri
) {
    withContext(Dispatchers.IO) {
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            instanceFollowRedirects = true
            setRequestProperty("User-Agent", userAgent)
            setRequestProperty("Referer", referer)
            cookie
                ?.takeIf { it.isNotBlank() }
                ?.let { setRequestProperty("Cookie", it) }
        }

        connection.inputStream.use { input ->
            context.contentResolver.openOutputStream(outputUri)?.use { output ->
                input.copyTo(output)
            } ?: error("openOutputStream returned null for $outputUri")
        }
        runCatching { connection.disconnect() }
    }
}
