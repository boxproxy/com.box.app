package com.box.app.data.backend

import android.util.Base64
import com.box.app.AppApplication
import com.box.app.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.util.concurrent.TimeUnit

object SubscriptionUpdateRepository {
    data class Result(
        val isSuccess: Boolean,
        val output: String
    )

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .followRedirects(true)
            .followSslRedirects(true)
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .callTimeout(90, TimeUnit.SECONDS)
            .build()
    }

    suspend fun updateSubscriptions(settings: SubscriptionRepository.SubscriptionSettings): Result =
        withContext(Dispatchers.IO) {
            if (!settings.updateSubscription) {
                return@withContext Result(false, text(R.string.subscription_update_disabled))
            }

            val results = buildList {
                if (settings.renew) {
                    add(updateMihomoStartupConfig(settings))
                } else {
                    addAll(updateMihomoProviders(settings))
                }
                updateSingBoxConfig(settings)?.let(::add)
            }

            if (results.isEmpty()) {
                return@withContext Result(false, text(R.string.subscription_update_url_empty))
            }

            val failed = results.filterNot { it.success }
            Result(
                isSuccess = failed.isEmpty(),
                output = if (failed.isEmpty()) {
                    results.joinToString("\n") { it.message }
                } else {
                    failed.joinToString("\n") { it.message }
                }
            )
        }

    private fun updateMihomoStartupConfig(
        settings: SubscriptionRepository.SubscriptionSettings
    ): UpdateTaskResult {
        val url = settings.mihomoUrls.firstOrNull()?.trim().orEmpty()
        if (url.isBlank()) {
            return UpdateTaskResult(false, text(R.string.subscription_update_mihomo_url_empty))
        }
        val configName = activeConfigNameFor("mihomo")
            ?: return UpdateTaskResult(false, text(R.string.subscription_update_mihomo_config_not_selected))

        return try {
            val content = downloadText(url, settings.pullUserAgent)
            val target = BoxRuntimeRepository.configFileFor(
                BoxRuntimeRepository.loadProfile().copy(
                    coreName = "mihomo",
                    configName = configName
                )
            )
            writeTextAtomic(target, content)
            UpdateTaskResult(true, text(R.string.subscription_update_mihomo_startup_updated, target.name))
        } catch (error: Exception) {
            UpdateTaskResult(false, text(R.string.subscription_update_mihomo_startup_failed, error.readableMessage()))
        }
    }

    private fun updateMihomoProviders(
        settings: SubscriptionRepository.SubscriptionSettings
    ): List<UpdateTaskResult> {
        val path = settings.mihomoProvidePath.trim().ifBlank {
            File(BoxRuntimeRepository.paths().mihomoDir, "proxy_provider").absolutePath
        }
        val providerDir = File(path)
        val pairs = settings.mihomoConfigs.zip(settings.mihomoUrls)
            .map { (name, url) -> name.trim() to url.trim() }
            .filter { (name, url) -> name.isNotBlank() || url.isNotBlank() }

        if (pairs.isEmpty()) {
            return emptyList()
        }

        providerDir.mkdirs()
        val providerEntries = mutableListOf<MihomoProviderEntry>()
        val results = pairs.mapIndexed { index, (name, url) ->
            val displayIndex = index + 1
            when {
                name.isBlank() -> UpdateTaskResult(false, text(R.string.subscription_update_mihomo_item_name_empty, displayIndex))
                url.isBlank() -> UpdateTaskResult(false, text(R.string.subscription_update_mihomo_item_url_empty, displayIndex))
                else -> {
                    val safeName = safeMihomoProviderFileName(name)
                    if (safeName.isBlank()) {
                        UpdateTaskResult(false, text(R.string.subscription_update_mihomo_item_name_empty, displayIndex))
                    } else {
                        val target = File(providerDir, safeName)
                        updateMihomoProvider(target, url, settings.pullUserAgent).also { result ->
                            if (result.success) {
                                providerEntries += MihomoProviderEntry(
                                    fileName = safeName,
                                    url = url,
                                    file = target
                                )
                            }
                        }
                    }
                }
            }
        }

        return buildList {
            addAll(results)
            if (providerEntries.isNotEmpty()) {
                syncMihomoProvidersConfig(providerEntries, settings)?.let(::add)
            }
        }
    }

    private fun updateMihomoProvider(
        target: File,
        url: String,
        userAgent: String
    ): UpdateTaskResult {
        return try {
            val raw = downloadText(url, userAgent)
            val content = normalizeMihomoProviderContent(raw)
            writeTextAtomic(target, content)
            UpdateTaskResult(true, text(R.string.subscription_update_mihomo_provider_updated, target.name))
        } catch (error: Exception) {
            UpdateTaskResult(false, text(R.string.subscription_update_mihomo_provider_failed, target.name, error.readableMessage()))
        }
    }

    private fun syncMihomoProvidersConfig(
        entries: List<MihomoProviderEntry>,
        settings: SubscriptionRepository.SubscriptionSettings
    ): UpdateTaskResult? {
        val profile = BoxRuntimeRepository.loadProfile()
        if (BoxRuntimeRepository.normalizeCoreName(profile.coreName) != "mihomo") {
            return null
        }

        val configName = profile.configName.trim()
        if (configName.isBlank()) {
            return UpdateTaskResult(false, text(R.string.subscription_update_mihomo_providers_config_not_selected))
        }

        val configFile = BoxRuntimeRepository.configFileFor(
            profile.copy(coreName = "mihomo", configName = configName)
        )
        if (!configFile.isFile) {
            return UpdateTaskResult(false, text(R.string.subscription_update_mihomo_providers_config_missing, configFile.name))
        }

        return try {
            val current = configFile.readText()
            val providersBlock = buildMihomoProvidersBlock(configFile, entries, settings)
            val updated = replaceTopLevelYamlBlock(current, "proxy-providers", providersBlock)
            writeTextAtomic(configFile, updated)
            UpdateTaskResult(true, text(R.string.subscription_update_mihomo_providers_written, configFile.name))
        } catch (error: Exception) {
            UpdateTaskResult(false, text(R.string.subscription_update_mihomo_providers_write_failed, error.readableMessage()))
        }
    }

    private fun updateSingBoxConfig(
        settings: SubscriptionRepository.SubscriptionSettings
    ): UpdateTaskResult? {
        val url = settings.singBoxUrl.trim()
        if (url.isBlank()) return null
        val configName = activeConfigNameFor("sing-box")
            ?: return UpdateTaskResult(false, text(R.string.subscription_update_singbox_config_not_selected))

        return try {
            val content = downloadText(url, settings.pullUserAgent)
            val target = BoxRuntimeRepository.configFileFor(
                BoxRuntimeRepository.loadProfile().copy(
                    coreName = "sing-box",
                    configName = configName
                )
            )
            writeTextAtomic(target, content)
            UpdateTaskResult(true, text(R.string.subscription_update_singbox_config_updated, target.name))
        } catch (error: Exception) {
            UpdateTaskResult(false, text(R.string.subscription_update_singbox_config_failed, error.readableMessage()))
        }
    }

    private fun activeConfigNameFor(coreName: String): String? {
        val profile = BoxRuntimeRepository.loadProfile()
        if (BoxRuntimeRepository.normalizeCoreName(profile.coreName) != coreName) return null
        return profile.configName.trim().takeIf { it.isNotEmpty() }
    }

    private fun downloadText(url: String, userAgent: String): String {
        val request = Request.Builder()
            .url(DownloadUrlAccelerator.accelerate(url))
            .header("User-Agent", userAgent.ifBlank { SubscriptionRepository.DEFAULT_PULL_USER_AGENT })
            .get()
            .build()

        return client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                error(text(R.string.subscription_update_http_failed, response.code))
            }
            response.body.string().ifBlank {
                error(text(R.string.subscription_update_download_empty))
            }
        }
    }

    private fun normalizeMihomoProviderContent(raw: String): String {
        decodeProxyLinks(raw)?.let { return it.trimEnd() + "\n" }
        extractProxiesBlock(raw)?.let { return it.trimEnd() + "\n" }
        if (containsProxyLink(raw)) {
            return raw.trimEnd() + "\n"
        }
        error(text(R.string.subscription_update_content_unrecognized))
    }

    private fun decodeProxyLinks(text: String): String? {
        val compact = text.lineSequence()
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .joinToString("")
        if (compact.length < 16) return null

        return runCatching {
            val decoded = String(Base64.decode(compact, Base64.DEFAULT), Charsets.UTF_8)
            decoded.takeIf(::containsProxyLink)
        }.getOrNull()
    }

    private fun extractProxiesBlock(text: String): String? {
        val lines = text.replace("\r\n", "\n").replace('\r', '\n').split('\n')
        val start = lines.indexOfFirst { it.trim() == "proxies:" }
        if (start < 0) return null

        val result = mutableListOf(lines[start])
        for (index in start + 1 until lines.size) {
            val line = lines[index]
            val trimmed = line.trim()
            val isNextTopLevel = line.isNotBlank() &&
                line.firstOrNull()?.isWhitespace() == false &&
                !trimmed.startsWith("#") &&
                TOP_LEVEL_YAML_KEY.matches(trimmed)
            if (isNextTopLevel) break
            result += line
        }

        return result
            .takeIf { block -> block.any { it.trimStart().startsWith("-") } }
            ?.joinToString("\n")
    }

    private fun containsProxyLink(text: String): Boolean {
        return PROXY_LINK_PATTERN.containsMatchIn(text)
    }

    private fun buildMihomoProvidersBlock(
        configFile: File,
        entries: List<MihomoProviderEntry>,
        settings: SubscriptionRepository.SubscriptionSettings
    ): String {
        val providerInterval = positiveIntOrNull(settings.mihomoProviderInterval)
        val healthCheckUrl = settings.mihomoHealthCheckUrl.trim()
        val healthCheckInterval = positiveIntOrNull(settings.mihomoHealthCheckInterval)
        val healthCheckTimeout = positiveIntOrNull(settings.mihomoHealthCheckTimeout)
        val healthCheckTolerance = positiveIntOrNull(settings.mihomoHealthCheckTolerance)
        val hasHealthCheck = healthCheckUrl.isNotBlank() ||
            healthCheckInterval != null ||
            healthCheckTimeout != null ||
            healthCheckTolerance != null

        return buildString {
            appendLine("proxy-providers:")
            entries.forEach { entry ->
                val providerName = mihomoProviderName(entry.fileName)
                appendLine("  ${yamlKey(providerName)}:")
                appendLine("    type: http")
                appendLine("    url: ${yamlString(entry.url)}")
                appendLine("    path: ${yamlString(providerPathForConfig(configFile, entry.file))}")
                providerInterval?.let { appendLine("    interval: $it") }
                if (hasHealthCheck) {
                    appendLine("    health-check:")
                    appendLine("      enable: true")
                    if (healthCheckUrl.isNotBlank()) {
                        appendLine("      url: ${yamlString(healthCheckUrl)}")
                    }
                    healthCheckInterval?.let { appendLine("      interval: $it") }
                    healthCheckTimeout?.let { appendLine("      timeout: $it") }
                    healthCheckTolerance?.let { appendLine("      tolerance: $it") }
                }
            }
        }.trimEnd() + "\n"
    }

    private fun replaceTopLevelYamlBlock(text: String, key: String, replacement: String): String {
        val normalized = text.replace("\r\n", "\n").replace('\r', '\n')
        val lines = normalized.split('\n')
        val start = lines.indexOfFirst { isTopLevelYamlKey(it, key) }
        if (start < 0) {
            val prefix = normalized.trimEnd()
            return if (prefix.isBlank()) {
                replacement.trimEnd() + "\n"
            } else {
                "$prefix\n\n${replacement.trimEnd()}\n"
            }
        }

        var end = start + 1
        while (end < lines.size) {
            val line = lines[end]
            val trimmed = line.trim()
            val nextTopLevel = line.isNotBlank() &&
                line.firstOrNull()?.isWhitespace() == false &&
                !trimmed.startsWith("#") &&
                TOP_LEVEL_YAML_KEY.matches(trimmed)
            if (nextTopLevel) break
            end += 1
        }

        val updated = buildList {
            addAll(lines.take(start))
            addAll(replacement.trimEnd().split('\n'))
            addAll(lines.drop(end))
        }
        return updated.joinToString("\n").trimEnd() + "\n"
    }

    private fun isTopLevelYamlKey(line: String, key: String): Boolean {
        if (line.isBlank() || line.firstOrNull()?.isWhitespace() == true) return false
        val trimmed = line.trim()
        return trimmed == "$key:" || trimmed.startsWith("$key: ")
    }

    private fun providerPathForConfig(configFile: File, providerFile: File): String {
        val configDir = configFile.parentFile ?: return providerFile.absolutePath.toUnixPath()
        val relative = runCatching {
            configDir.toPath()
                .toAbsolutePath()
                .normalize()
                .relativize(providerFile.toPath().toAbsolutePath().normalize())
                .toString()
                .toUnixPath()
        }.getOrElse {
            providerFile.absolutePath.toUnixPath()
        }
        return when {
            relative.startsWith("/") -> relative
            relative.startsWith("../") -> relative
            relative.startsWith("./") -> relative
            else -> "./$relative"
        }
    }

    private fun safeMihomoProviderFileName(value: String): String {
        return value.trim()
            .replace('\\', '/')
            .substringAfterLast('/')
            .trim()
    }

    private fun mihomoProviderName(fileName: String): String {
        return fileName
            .removeSuffix(".yaml")
            .removeSuffix(".yml")
            .ifBlank { fileName }
    }

    private fun yamlKey(value: String): String {
        return if (SIMPLE_YAML_KEY.matches(value)) value else yamlString(value)
    }

    private fun yamlString(value: String): String {
        return "\"" + value
            .replace("\\", "\\\\")
            .replace("\"", "\\\"") + "\""
    }

    private fun positiveIntOrNull(value: String): String? {
        return value.trim()
            .takeIf { it.matches(POSITIVE_INT) && it.toLongOrNull()?.let { number -> number > 0 } == true }
    }

    private fun String.toUnixPath(): String = replace(File.separatorChar, '/').replace('\\', '/')

    private fun writeTextAtomic(target: File, content: String) {
        target.parentFile?.mkdirs()
        val temp = File(target.parentFile ?: File("."), ".${target.name}.download")
        temp.writeText(content)
        if (target.exists()) {
            target.delete()
        }
        if (!temp.renameTo(target)) {
            temp.copyTo(target, overwrite = true)
            temp.delete()
        }
    }

    private fun Throwable.readableMessage(): String {
        return message?.takeIf { it.isNotBlank() } ?: text(R.string.subscription_update_failed)
    }

    private fun text(resId: Int, vararg args: Any): String {
        return AppApplication.appContext.getString(resId, *args)
    }

    private data class UpdateTaskResult(
        val success: Boolean,
        val message: String
    )

    private data class MihomoProviderEntry(
        val fileName: String,
        val url: String,
        val file: File
    )

    private val TOP_LEVEL_YAML_KEY = Regex("""^[^\s#][^:]*:.*$""")
    private val SIMPLE_YAML_KEY = Regex("""^[A-Za-z0-9_-]+$""")
    private val POSITIVE_INT = Regex("""\d+""")
    private val PROXY_LINK_PATTERN =
        Regex("""(?i)(vless|vmess|ss|ssr|trojan|hysteria|hysteria2|hy2|tuic|anytls)://""")
}
