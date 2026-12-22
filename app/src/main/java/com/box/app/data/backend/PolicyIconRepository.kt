package com.box.app.data.backend

import android.content.Context
import android.net.Uri
import android.webkit.MimeTypeMap
import com.box.app.data.PolicyIconOverride
import com.box.app.data.PolicyIconSource
import com.box.app.data.ProxySelectorPreferences
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import java.util.concurrent.TimeUnit

object PolicyIconRepository {
    private const val LOCAL_ICON_DIRECTORY = "policy-icons"
    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(5, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .callTimeout(15, TimeUnit.SECONDS)
        .build()

    data class IconPackEntry(
        val name: String,
        val iconUrl: String
    )

    data class IconPack(
        val name: String,
        val icons: List<IconPackEntry>
    )

    data class IconPackLoadResult(
        val packs: List<IconPack> = emptyList(),
        val error: String? = null
    )

    fun normalizeRemoteIconUrl(value: String): String? {
        val normalized = value.trim().let {
            when {
                it.startsWith("//") -> "https:$it"
                it.startsWith("www.", ignoreCase = true) -> "https://$it"
                else -> it
            }
        }
        return normalized.takeIf {
            it.startsWith("https://", ignoreCase = true) ||
                it.startsWith("http://", ignoreCase = true)
        }
    }

    suspend fun importLocalIcon(
        context: Context,
        policyName: String,
        sourceUri: Uri
    ): Result<PolicyIconOverride> = withContext(Dispatchers.IO) {
        runCatching {
            val extension = MimeTypeMap.getSingleton()
                .getExtensionFromMimeType(context.contentResolver.getType(sourceUri))
                ?.lowercase()
                ?.takeIf { it.matches(Regex("[a-z0-9]{1,8}")) }
                ?: "jpg"
            val directory = File(context.filesDir, LOCAL_ICON_DIRECTORY).apply { mkdirs() }
            val target = File(directory, "${UUID.randomUUID()}.$extension")
            context.contentResolver.openInputStream(sourceUri)?.use { input ->
                FileOutputStream(target).use { output -> input.copyTo(output) }
            } ?: error("Unable to open the selected image")
            PolicyIconOverride(
                source = PolicyIconSource.Local,
                uri = Uri.fromFile(target).toString()
            ).also { override ->
                saveCustomIcon(context, policyName, override)
            }
        }
    }

    fun saveCustomIcon(
        context: Context,
        policyName: String,
        override: PolicyIconOverride
    ) {
        val overrides = ProxySelectorPreferences.loadPolicyIconOverrides(context).toMutableMap()
        val previous = overrides.put(policyName, override)
        ProxySelectorPreferences.savePolicyIconOverrides(context, overrides)
        previous?.takeIf { it.uri != override.uri }?.let {
            deleteManagedLocalIcon(context, it)
        }
    }

    fun removeCustomIcon(context: Context, policyName: String) {
        val overrides = ProxySelectorPreferences.loadPolicyIconOverrides(context).toMutableMap()
        val previous = overrides.remove(policyName)
        ProxySelectorPreferences.savePolicyIconOverrides(context, overrides)
        previous?.let { deleteManagedLocalIcon(context, it) }
    }

    fun removeAllCustomIcons(context: Context) {
        val overrides = ProxySelectorPreferences.loadPolicyIconOverrides(context)
        if (overrides.isEmpty()) return
        ProxySelectorPreferences.savePolicyIconOverrides(context, emptyMap())
        overrides.values.forEach { deleteManagedLocalIcon(context, it) }
    }

    suspend fun loadIconPackEntries(packUrls: List<String>): IconPackLoadResult =
        withContext(Dispatchers.IO) {
            val packs = mutableListOf<IconPack>()
            var firstError: String? = null
            packUrls.map(String::trim).filter(String::isNotEmpty).distinct().forEach { packUrl ->
                runCatching {
                    val request = Request.Builder().url(packUrl).get().build()
                    httpClient.newCall(request).execute().use { response ->
                        check(response.isSuccessful) { "HTTP ${response.code}" }
                        parseIconPack(response.body.string(), packUrl)
                    }
                }.onSuccess(packs::add).onFailure { throwable ->
                    if (firstError == null) firstError = throwable.message ?: "Unable to load icon pack"
                }
            }
            IconPackLoadResult(
                packs = packs.filter { it.icons.isNotEmpty() },
                error = firstError
            )
        }

    private fun parseIconPack(jsonText: String, sourceUrl: String): IconPack {
        val json = JSONObject(jsonText)
        val packName = json.optString("name").trim().ifBlank {
            Uri.parse(sourceUrl).lastPathSegment?.substringBeforeLast('.')?.ifBlank { null }
                ?: "Icon pack"
        }
        val structuredIcons = json.optJSONArray("icons")?.let { icons ->
            buildList {
                for (index in 0 until icons.length()) {
                    val item = icons.optJSONObject(index) ?: continue
                    val name = item.optString("name").trim()
                    val iconUrl = normalizeRemoteIconUrl(item.optString("url"))
                    if (name.isNotBlank() && iconUrl != null) {
                        add(IconPackEntry(name = name, iconUrl = iconUrl))
                    }
                }
            }
        }.orEmpty()
        if (structuredIcons.isNotEmpty()) {
            return IconPack(name = packName, icons = structuredIcons)
        }
        val entries = mutableListOf<IconPackEntry>()
        val keys = json.keys()
        while (keys.hasNext()) {
            val name = keys.next().trim()
            if (name == "name" || name == "icons") continue
            val value = json.opt(name)
            val rawUrl = (value as? String) ?: (value as? JSONObject)
                ?.let { item ->
                    sequenceOf("icon", "url", "image")
                        .map { key -> item.optString(key) }
                        .firstOrNull { it.isNotBlank() }
                }
            val iconUrl = rawUrl?.let(::normalizeRemoteIconUrl)
            if (name.isNotBlank() && iconUrl != null) {
                entries += IconPackEntry(name = name, iconUrl = iconUrl)
            }
        }
        return IconPack(
            name = packName,
            icons = entries.distinctBy { entry -> entry.name to entry.iconUrl }
                .sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.name })
        )
    }

    private fun deleteManagedLocalIcon(context: Context, override: PolicyIconOverride) {
        if (override.source != PolicyIconSource.Local) return
        val file = runCatching { File(Uri.parse(override.uri).path.orEmpty()) }.getOrNull() ?: return
        val directory = File(context.filesDir, LOCAL_ICON_DIRECTORY)
        val directoryPath = runCatching { directory.canonicalPath }.getOrNull() ?: return
        val filePath = runCatching { file.canonicalPath }.getOrNull() ?: return
        if (filePath.startsWith("$directoryPath${File.separator}")) {
            file.delete()
        }
    }
}
