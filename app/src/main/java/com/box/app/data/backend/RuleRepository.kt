package com.box.app.data.backend

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.math.BigInteger
import java.net.InetAddress
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit

object RuleRepository {
    private const val RULE_PROVIDER_SOURCE_LIMIT_BYTES = 2 * 1024 * 1024
    private const val RULE_PROVIDER_MRS_CONVERT_TIMEOUT_MS = 30_000L
    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(4, TimeUnit.SECONDS)
        .readTimeout(8, TimeUnit.SECONDS)
        .callTimeout(12, TimeUnit.SECONDS)
        .build()
    private val providerSourceCacheLock = Any()
    private val providerSourceCache = mutableMapOf<String, ProviderSourceResult>()
    private val providerRuleCountCacheLock = Any()
    private val providerRuleCountCache = mutableMapOf<String, Int>()
    private val loadCacheLock = Any()
    private var cachedLoadResult: LoadResult? = null

    data class LoadResult(
        val status: ClashApiClient.ApiStatus = ClashApiClient.ApiStatus(),
        val rules: List<RuleItem> = emptyList(),
        val providers: List<RuleProviderItem> = emptyList(),
        val error: String? = null
    )

    data class ActionResult(
        val isSuccess: Boolean,
        val error: String? = null
    )

    data class RuleItem(
        val index: Int,
        val type: String,
        val payload: String,
        val proxy: String,
        val size: Int?,
        val uuid: String?,
        val disabled: Boolean,
        val extra: RuleExtra?
    )

    data class RuleExtra(
        val disabled: Boolean?,
        val hitAt: String?,
        val hitCount: Long?,
        val missAt: String?,
        val missCount: Long?
    )

    data class RuleProviderItem(
        val name: String,
        val behavior: String,
        val format: String,
        val ruleCount: Int?,
        val type: String,
        val updatedAt: String?,
        val updatedAtMs: Long,
        val vehicleType: String,
        val sourceUrl: String?,
        val sourcePath: String?
    ) {
        val updatable: Boolean
            get() = !vehicleType.equals("Inline", ignoreCase = true)
    }

    data class LookupResult(
        val query: String,
        val directRuleMatches: List<DirectRuleMatch> = emptyList(),
        val providerMatches: List<RuleProviderMatch> = emptyList(),
        val unsupportedProviders: List<UnsupportedProvider> = emptyList(),
        val fallbackRule: RuleItem? = null
    ) {
        val hasAnyMatch: Boolean
            get() = directRuleMatches.isNotEmpty() ||
                providerMatches.isNotEmpty()
    }

    data class DirectRuleMatch(
        val rule: RuleItem,
        val matches: List<RuleLineMatch>
    )

    data class RuleProviderMatch(
        val provider: RuleProviderItem,
        val linkedRules: List<RuleItem>,
        val matches: List<RuleLineMatch>
    )

    data class RuleLineMatch(
        val line: Int,
        val mode: String,
        val value: String,
        val raw: String
    )

    data class UnsupportedProvider(
        val provider: RuleProviderItem,
        val reason: String
    )

    private data class ProviderSource(
        val name: String,
        val url: String?,
        val path: String?
    )

    private data class ProviderConfigContext(
        val sources: Map<String, ProviderSource>,
        val binPath: String?
    )

    private sealed interface ProviderSourceResult {
        data class Text(val content: String) : ProviderSourceResult
        data class Unsupported(val reason: String) : ProviderSourceResult
    }

    fun cachedLoad(): LoadResult? = synchronized(loadCacheLock) { cachedLoadResult }

    fun invalidateLoadCache() {
        synchronized(loadCacheLock) { cachedLoadResult = null }
    }

    suspend fun load(): LoadResult = withContext(Dispatchers.IO) {
        val configResult = ClashApiClient.loadConfig()
        if (configResult.data == null) {
            return@withContext LoadResult(status = configResult.status, error = configResult.error)
        }

        val rulesResult = ClashApiClient.getJson("/rules")
        val providersResult = ClashApiClient.getJson("/providers/rules")
        val providerContext = loadRuleProviderContext()
        val providers = parseProviders(
            providersResult.data?.optJSONObject("providers"),
            providerContext.sources
        ).map { provider ->
            if (provider.ruleCount != null) {
                provider
            } else {
                provider.copy(ruleCount = estimateProviderRuleCount(provider, providerContext.binPath))
            }
        }
        val status = rulesResult.status.copy(
            available = rulesResult.error.isNullOrBlank(),
            error = rulesResult.error ?: providersResult.error
        )

        val result = LoadResult(
            status = status,
            rules = parseRules(rulesResult.data?.optJSONArray("rules")),
            providers = providers,
            error = rulesResult.error
        )
        if (result.error.isNullOrBlank() && (result.rules.isNotEmpty() || result.providers.isNotEmpty())) {
            synchronized(loadCacheLock) { cachedLoadResult = result }
        }
        result
    }

    suspend fun updateProvider(providerName: String): ActionResult {
        val path = "/providers/rules/${ClashApiClient.encodePathSegment(providerName)}"
        val result = ClashApiClient.putJson(path)
        if (result.isSuccess) {
            invalidateLoadCache()
            invalidateProviderCache(providerName)
        }
        return ActionResult(isSuccess = result.isSuccess, error = result.error)
    }

    fun invalidateProviderCache(providerName: String? = null) {
        synchronized(providerSourceCacheLock) {
            if (providerName == null) {
                providerSourceCache.clear()
            } else {
                providerSourceCache.remove(providerName)
            }
        }
        synchronized(providerRuleCountCacheLock) {
            if (providerName == null) {
                providerRuleCountCache.clear()
            } else {
                providerRuleCountCache.remove(providerName)
            }
        }
    }

    suspend fun lookup(
        query: String,
        rules: List<RuleItem>,
        providers: List<RuleProviderItem>
    ): LookupResult = withContext(Dispatchers.IO) {
        val normalizedQuery = query.trim()
        if (normalizedQuery.isBlank()) {
            return@withContext LookupResult(query = normalizedQuery)
        }

        val directRuleMatches = rules
            .asSequence()
            .filterNot { it.disabled }
            .mapNotNull { rule ->
                rule.matchQuery(normalizedQuery)?.let { matches ->
                    DirectRuleMatch(rule = rule, matches = matches)
                }
            }
            .take(20)
            .toList()

        val ruleSetRulesByProvider = buildMap<String, MutableList<RuleItem>> {
            rules.filterNot { it.disabled }.forEach { rule ->
                rule.referencedRuleSets().forEach { providerName ->
                    getOrPut(providerName.normalizedProviderLookupKey()) { mutableListOf() } += rule
                }
            }
        }

        val providerMatches = mutableListOf<RuleProviderMatch>()
        val unsupportedProviders = mutableListOf<UnsupportedProvider>()
        val providerContext = loadRuleProviderContext()

        providers.forEach { provider ->
            val linkedRules = ruleSetRulesByProvider[provider.name.normalizedProviderLookupKey()].orEmpty()
            if (linkedRules.isEmpty()) return@forEach

            when (val source = loadProviderSource(provider, providerContext.binPath)) {
                is ProviderSourceResult.Text -> {
                    val matches = matchProviderLines(
                        query = normalizedQuery,
                        provider = provider,
                        content = source.content
                    )
                    if (matches.isNotEmpty()) {
                        providerMatches += RuleProviderMatch(
                            provider = provider,
                            linkedRules = linkedRules,
                            matches = matches
                        )
                    }
                }
                is ProviderSourceResult.Unsupported -> {
                    unsupportedProviders += UnsupportedProvider(provider, source.reason)
                }
            }
        }

        LookupResult(
            query = normalizedQuery,
            directRuleMatches = directRuleMatches,
            providerMatches = providerMatches,
            unsupportedProviders = unsupportedProviders.take(20),
            fallbackRule = rules.lastOrNull {
                !it.disabled && (
                    it.type.equals("MATCH", ignoreCase = true) ||
                        it.type.equals("FINAL", ignoreCase = true)
                    )
            }
        )
    }

    private fun parseRules(array: JSONArray?): List<RuleItem> {
        if (array == null) return emptyList()
        return buildList {
            for (index in 0 until array.length()) {
                val item = array.optJSONObject(index) ?: continue
                val extra = item.optJSONObject("extra")?.let { extraJson ->
                    RuleExtra(
                        disabled = extraJson.optNullableBoolean("disabled"),
                        hitAt = extraJson.optStringOrNull("hitAt"),
                        hitCount = extraJson.optLongOrNull("hitCount"),
                        missAt = extraJson.optStringOrNull("missAt"),
                        missCount = extraJson.optLongOrNull("missCount")
                    )
                }
                val disabled = item.optNullableBoolean("disabled") == true || extra?.disabled == true
                add(
                    RuleItem(
                        index = item.optIntOrNull("index") ?: index,
                        type = item.optStringOrNull("type").orEmpty(),
                        payload = item.optStringOrNull("payload").orEmpty(),
                        proxy = normalizeProxyName(item.optStringOrNull("proxy").orEmpty()),
                        size = item.optIntOrNull("size"),
                        uuid = item.optStringOrNull("uuid"),
                        disabled = disabled,
                        extra = extra
                    )
                )
            }
        }
    }

    private fun parseProviders(
        providersJson: JSONObject?,
        providerSources: Map<String, ProviderSource>
    ): List<RuleProviderItem> {
        if (providersJson == null) return emptyList()
        return providersJson.keys().asSequence()
            .mapNotNull { name ->
                val provider = providersJson.optJSONObject(name) ?: return@mapNotNull null
                val source = providerSources[name]
                RuleProviderItem(
                    name = name,
                    behavior = provider.optStringOrNull("behavior").orEmpty(),
                    format = provider.optStringOrNull("format").orEmpty(),
                    ruleCount = provider.optRuleCount(),
                    type = provider.optStringOrNull("type").orEmpty(),
                    updatedAt = provider.optStringOrNull("updatedAt"),
                    updatedAtMs = parseApiUpdatedAt(provider.optStringOrNull("updatedAt").orEmpty()),
                    vehicleType = provider.optStringOrNull("vehicleType").orEmpty(),
                    sourceUrl = provider.optStringOrNull("url") ?: source?.url,
                    sourcePath = provider.optStringOrNull("path") ?: source?.path
                )
            }
            .toList()
    }

    private suspend fun loadProviderSource(
        provider: RuleProviderItem,
        binPath: String?
    ): ProviderSourceResult {
        synchronized(providerSourceCacheLock) {
            providerSourceCache[provider.name]?.let { return it }
        }

        val result = when {
            provider.isMrsProvider() -> {
                convertMrsProviderSource(provider, binPath) ?: ProviderSourceResult.Unsupported("mrs")
            }
            !provider.sourcePath.isNullOrBlank() -> {
                readProviderPath(provider.sourcePath)
                    ?: fetchProviderUrl(provider.sourceUrl)
                    ?: ProviderSourceResult.Unsupported("source")
            }
            !provider.sourceUrl.isNullOrBlank() -> {
                fetchProviderUrl(provider.sourceUrl) ?: ProviderSourceResult.Unsupported("source")
            }
            else -> ProviderSourceResult.Unsupported("source")
        }

        synchronized(providerSourceCacheLock) {
            providerSourceCache[provider.name] = result
        }
        return result
    }

    private suspend fun convertMrsProviderSource(
        provider: RuleProviderItem,
        binPath: String?
    ): ProviderSourceResult.Text? {
        val sourcePath = provider.sourcePath?.takeIf { it.isNotBlank() } ?: return null
        val corePath = binPath?.takeIf { it.isNotBlank() } ?: return null
        val behavior = provider.mrsConvertBehavior()
        val nameHash = (provider.name.hashCode().toLong() and 0xffffffffL).toString(16)
        val tempPath = "${BoxRuntimeRepository.paths().runDir.absolutePath}/ruleset-lookup-$nameHash-${System.currentTimeMillis()}.txt"
        val command = buildString {
            append("tmp=${shQuote(tempPath)}; rm -f \"\$tmp\"; ")
            append("if [ -f ${shQuote(sourcePath)} ] && [ -x ${shQuote(corePath)} ]; then ")
            append("${shQuote(corePath)} convert-ruleset ${shQuote(behavior)} mrs ${shQuote(sourcePath)} \"\$tmp\" >/dev/null 2>&1 && cat \"\$tmp\"; ")
            append("fi; rm -f \"\$tmp\"")
        }
        val result = RootShellExecutor.execute(command, timeoutMs = RULE_PROVIDER_MRS_CONVERT_TIMEOUT_MS)
        if (!result.isSuccess || result.stdout.isBlank() || result.stdout.indexOf('\u0000') >= 0) {
            return null
        }
        return ProviderSourceResult.Text(result.stdout)
    }

    private suspend fun readProviderPath(path: String): ProviderSourceResult? {
        val command = "if [ -f ${shQuote(path)} ]; then head -c $RULE_PROVIDER_SOURCE_LIMIT_BYTES ${shQuote(path)}; fi"
        val result = RootShellExecutor.execute(command, timeoutMs = 8_000)
        if (!result.isSuccess || result.stdout.isBlank()) return null
        if (result.stdout.indexOf('\u0000') >= 0) {
            return ProviderSourceResult.Unsupported("binary")
        }
        return ProviderSourceResult.Text(result.stdout)
    }

    private fun fetchProviderUrl(url: String?): ProviderSourceResult? {
        val normalizedUrl = url?.trim()?.takeIf { it.startsWith("http://") || it.startsWith("https://") }
            ?: return null
        return runCatching {
            val request = Request.Builder().url(DownloadUrlAccelerator.accelerate(normalizedUrl)).get().build()
            httpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return null
                val body = response.body.string()
                if (body.isBlank() || body.indexOf('\u0000') >= 0) {
                    ProviderSourceResult.Unsupported("binary")
                } else {
                    ProviderSourceResult.Text(body.take(RULE_PROVIDER_SOURCE_LIMIT_BYTES))
                }
            }
        }.getOrNull()
    }

    private suspend fun estimateProviderRuleCount(
        provider: RuleProviderItem,
        binPath: String?
    ): Int? {
        synchronized(providerRuleCountCacheLock) {
            providerRuleCountCache[provider.name]?.let { return it }
        }

        val count = if (provider.isMrsProvider()) {
            estimateMrsProviderRuleCount(provider, binPath)
        } else {
            estimateTextProviderRuleCount(provider)
        } ?: return null

        synchronized(providerRuleCountCacheLock) {
            providerRuleCountCache[provider.name] = count
        }
        return count
    }

    private suspend fun estimateTextProviderRuleCount(provider: RuleProviderItem): Int? {
        val sourcePath = provider.sourcePath?.takeIf { it.isNotBlank() } ?: return null
        return when (val source = readProviderPath(sourcePath)) {
            is ProviderSourceResult.Text -> countRulesInProviderBody(source.content)
            else -> null
        }
    }

    private suspend fun estimateMrsProviderRuleCount(
        provider: RuleProviderItem,
        binPath: String?
    ): Int? {
        val sourcePath = provider.sourcePath?.takeIf { it.isNotBlank() } ?: return null
        val corePath = binPath?.takeIf { it.isNotBlank() } ?: return null
        val behavior = provider.mrsConvertBehavior()
        val nameHash = (provider.name.hashCode().toLong() and 0xffffffffL).toString(16)
        val tempPath = "${BoxRuntimeRepository.paths().runDir.absolutePath}/ruleset-$nameHash-${System.currentTimeMillis()}.txt"
        val command = buildString {
            append("tmp=${shQuote(tempPath)}; rm -f \"\$tmp\"; ")
            append("if [ -f ${shQuote(sourcePath)} ] && [ -x ${shQuote(corePath)} ]; then ")
            append("${shQuote(corePath)} convert-ruleset ${shQuote(behavior)} mrs ${shQuote(sourcePath)} \"\$tmp\" >/dev/null 2>&1 && cat \"\$tmp\"; ")
            append("fi; rm -f \"\$tmp\"")
        }
        val result = RootShellExecutor.execute(command, timeoutMs = 15_000)
        if (!result.isSuccess || result.stdout.isBlank()) return null
        return countRulesInProviderBody(result.stdout)
    }

    private fun countRulesInProviderBody(body: String): Int {
        return body.lineSequence().count { line -> normalizeProviderRuleLine(line.trim()) != null }
    }

    private fun RuleProviderItem.isMrsProvider(): Boolean {
        return format.equals("mrs", ignoreCase = true) ||
            sourcePath?.endsWith(".mrs", ignoreCase = true) == true ||
            sourceUrl?.substringBefore('?')?.endsWith(".mrs", ignoreCase = true) == true
    }

    private fun RuleProviderItem.mrsConvertBehavior(): String {
        return if (
            behavior.equals("ipcidr", ignoreCase = true) ||
            behavior.equals("ipcidr6", ignoreCase = true) ||
            sourceUrl?.contains("/geoip/", ignoreCase = true) == true
        ) {
            "ipcidr"
        } else {
            "domain"
        }
    }

    private fun matchProviderLines(
        query: String,
        provider: RuleProviderItem,
        content: String
    ): List<RuleLineMatch> {
        val matches = mutableListOf<RuleLineMatch>()
        content.lineSequence().forEachIndexed { index, rawLine ->
            val raw = rawLine.trim()
            val normalized = normalizeProviderRuleLine(raw) ?: return@forEachIndexed
            val modePayload = providerRuleModePayload(provider.behavior, normalized) ?: return@forEachIndexed
            val (mode, value) = modePayload
            if (matchesRule(mode, value, query)) {
                matches += RuleLineMatch(
                    line = index + 1,
                    mode = mode.toRuleLineDisplayMode(),
                    value = value,
                    raw = normalized
                )
            }
        }
        return matches
    }

    private fun String.toRuleLineDisplayMode(): String {
        return if (this == "DOMAIN-CLASH-WILDCARD") "DOMAIN" else this
    }

    private fun normalizeProviderRuleLine(raw: String): String? {
        val noComment = raw.substringBefore('#').trim()
        if (noComment.isBlank()) return null
        if (noComment.startsWith("//")) return null
        if (noComment == "payload:" || noComment.endsWith(":")) return null
        return noComment
            .removePrefix("-")
            .trim()
            .trim('"', '\'')
            .takeIf { it.isNotBlank() }
    }

    private fun providerRuleModePayload(
        behavior: String,
        line: String
    ): Pair<String, String>? {
        val parts = line.split(',').map { it.trim() }
        if (parts.size >= 2) {
            return parts[0].trim('"', '\'') to parts[1].trim('"', '\'')
        }

        val separator = line.indexOf(':')
        if (separator > 0 && !line.substring(0, separator).contains('/')) {
            val key = line.substring(0, separator).trim()
            val value = line.substring(separator + 1).trim().trim('"', '\'')
            if (value.isNotBlank()) {
                val mode = when (key.replace("-", "").replace("_", "").lowercase(Locale.ROOT)) {
                    "domain" -> "DOMAIN"
                    "suffix", "domainsuffix" -> "DOMAIN-SUFFIX"
                    "keyword", "domainkeyword" -> "DOMAIN-KEYWORD"
                    "wildcard", "domainwildcard" -> "DOMAIN-WILDCARD"
                    "ipcidr" -> "IP-CIDR"
                    "ipcidr6" -> "IP-CIDR6"
                    else -> null
                }
                if (mode != null) {
                    return if (mode == "DOMAIN" && value.isClashDomainWildcardPattern()) {
                        "DOMAIN-CLASH-WILDCARD" to value
                    } else {
                        mode to value
                    }
                }
            }
        }

        val value = line.trim('"', '\'')
        val mode = when {
            behavior.equals("ipcidr", ignoreCase = true) ||
                behavior.equals("ipcidr6", ignoreCase = true) ||
                value.contains('/') -> "IP-CIDR"
            behavior.equals("domain", ignoreCase = true) -> {
                if (value.isClashDomainWildcardPattern()) "DOMAIN-CLASH-WILDCARD" else "DOMAIN"
            }
            value.isClashDomainWildcardPattern() -> "DOMAIN-CLASH-WILDCARD"
            else -> "DOMAIN"
        }
        return mode to value
    }

    private fun RuleItem.matchQuery(query: String): List<RuleLineMatch>? {
        return when {
            type.equals("RuleSet", ignoreCase = true) || type.equals("RULE-SET", ignoreCase = true) -> null
            type.equals("MATCH", ignoreCase = true) || type.equals("FINAL", ignoreCase = true) -> null
            isLogicalRule() -> matchLogicalRule(query).takeIf { it.isNotEmpty() }
            matchesRule(type, payload, query) -> listOf(
                RuleLineMatch(
                    line = index + 1,
                    mode = normalizeRuleType(type),
                    value = payload.substringBefore(',').trim().trim('"', '\''),
                    raw = listOf(type, payload).filter { it.isNotBlank() }.joinToString(",")
                )
            )
            else -> null
        }
    }

    private fun RuleItem.isLogicalRule(): Boolean {
        return type.isLogicOperator() || payload.substringBefore(',').isLogicOperator()
    }

    private fun RuleItem.matchLogicalRule(query: String): List<RuleLineMatch> {
        return extractLogicalRuleConditions(payload)
            .mapNotNull { condition ->
                if (matchesRule(condition.type, condition.value, query)) {
                    RuleLineMatch(
                        line = index + 1,
                        mode = normalizeRuleType(condition.type),
                        value = condition.value,
                        raw = listOf(condition.type, condition.value).joinToString(",")
                    )
                } else {
                    null
                }
            }
            .distinctBy { "${it.mode}\u0000${it.value}" }
    }

    private fun RuleItem.referencedRuleSets(): List<String> {
        if (type.equals("RuleSet", ignoreCase = true) || type.equals("RULE-SET", ignoreCase = true)) {
            return listOf(payload.substringBefore(',').trim()).filter { it.isNotBlank() }
        }
        if (!isLogicalRule()) return emptyList()
        return extractLogicalRuleConditions(payload, includeRuleSet = true)
            .filter { normalizeRuleType(it.type) == "RULE-SET" }
            .map { it.value.substringBefore(',').trim() }
            .filter { it.isNotBlank() }
            .distinct()
    }

    private data class LogicalRuleCondition(
        val type: String,
        val value: String
    )

    private fun extractLogicalRuleConditions(
        payload: String,
        includeRuleSet: Boolean = false
    ): List<LogicalRuleCondition> {
        val tokens = payload
            .replace('(', ',')
            .replace(')', ',')
            .replace('[', ',')
            .replace(']', ',')
            .split(',')
            .map { it.trim().trim('"', '\'') }
            .filter { it.isNotBlank() }

        val conditions = mutableListOf<LogicalRuleCondition>()
        var index = 0
        while (index < tokens.lastIndex) {
            val type = tokens[index]
            val value = tokens[index + 1]
            if (type.isMatchableRuleType(includeRuleSet) && !value.looksLikeRuleType()) {
                conditions += LogicalRuleCondition(type = type, value = value)
                index += 2
            } else {
                index += 1
            }
        }
        return conditions
    }

    private fun matchesRule(type: String, payload: String, query: String): Boolean {
        val mode = normalizeRuleType(type).replace("-", "")
        val value = payload.substringBefore(',').trim().trim('"', '\'')
        val domain = query.normalizedLookupDomain()
        return when (mode) {
            "DOMAIN" -> domain == value.normalizedDomainRuleValue()
            "DOMAINCLASHWILDCARD" -> domainMatchesClashWildcard(value, domain)
            "DOMAINSUFFIX" -> domainMatchesSuffix(domain, value)
            "DOMAINKEYWORD" -> domain.contains(value.lowercase(Locale.ROOT))
            "DOMAINREGEX" -> runCatching { Regex(value).containsMatchIn(query) }.getOrDefault(false)
            "DOMAINWILDCARD" -> domainMatchesRouteWildcard(value, domain)
            "IPCIDR", "IPCIDR6", "SRCIP", "SRCIPCIDR", "SRCIPCIDR6" -> {
                query.looksLikeIpLiteral() && cidrContains(value, query)
            }
            else -> false
        }
    }

    private fun String.isClashDomainWildcardPattern(): Boolean {
        val value = normalizedDomainRuleValue()
        return value.startsWith(".") || value.startsWith("+.") || value.contains('*')
    }

    private fun String.normalizedLookupDomain(): String {
        return trim()
            .lowercase(Locale.ROOT)
            .removePrefix("+.")
            .removePrefix("*.")
            .removePrefix(".")
            .trimEnd('.')
    }

    private fun String.normalizedDomainRuleValue(): String {
        return trim()
            .trim('"', '\'')
            .lowercase(Locale.ROOT)
            .trimEnd('.')
    }

    private fun domainMatchesSuffix(domain: String, rawSuffix: String): Boolean {
        val suffix = rawSuffix.normalizedDomainRuleValue()
            .removePrefix("+.")
            .removePrefix("*.")
            .removePrefix(".")
        if (domain.isBlank() || suffix.isBlank()) return false
        return domain == suffix || domain.endsWith(".$suffix")
    }

    private fun domainMatchesClashWildcard(rawPattern: String, domain: String): Boolean {
        val pattern = rawPattern.normalizedDomainRuleValue()
        if (domain.isBlank() || pattern.isBlank()) return false
        if (pattern == "*") return !domain.contains('.')

        val domainLabels = domain.split('.')
        if (pattern.startsWith("+.")) {
            val suffixPattern = pattern.removePrefix("+.")
            return if (suffixPattern.contains('*')) {
                domainLabels.matchClashPatternSuffix(suffixPattern, includeRoot = true)
            } else {
                domainMatchesSuffix(domain, suffixPattern)
            }
        }
        if (pattern.startsWith(".") && !pattern.startsWith("*.")) {
            val suffixPattern = pattern.removePrefix(".")
            return domainLabels.matchClashPatternSuffix(suffixPattern, includeRoot = false)
        }

        return domainLabels.matchClashPatternLabels(pattern.split('.'))
    }

    private fun List<String>.matchClashPatternSuffix(
        rawPattern: String,
        includeRoot: Boolean
    ): Boolean {
        val patternLabels = rawPattern.normalizedDomainRuleValue().split('.').filter { it.isNotEmpty() }
        if (patternLabels.isEmpty() || size < patternLabels.size) return false
        if (!includeRoot && size == patternLabels.size) return false
        return takeLast(patternLabels.size).matchClashPatternLabels(patternLabels)
    }

    private fun List<String>.matchClashPatternLabels(patternLabels: List<String>): Boolean {
        if (size != patternLabels.size) return false
        return patternLabels.zip(this).all { (patternLabel, domainLabel) ->
            clashWildcardLabelMatches(patternLabel, domainLabel)
        }
    }

    private fun clashWildcardLabelMatches(pattern: String, value: String): Boolean {
        if (value.isEmpty()) return false
        if (pattern == "*") return true
        return pattern == value
    }

    private fun domainMatchesRouteWildcard(rawPattern: String, domain: String): Boolean {
        val pattern = rawPattern.normalizedDomainRuleValue()
        if (domain.isBlank() || pattern.isBlank()) return false
        val regex = buildString {
            append('^')
            pattern.forEach { char ->
                when (char) {
                    '*' -> append(".*")
                    '?' -> append('.')
                    else -> append(Regex.escape(char.toString()))
                }
            }
            append('$')
        }
        return Regex(regex).matches(domain)
    }

    private fun String.isLogicOperator(): Boolean {
        return equals("AND", ignoreCase = true) ||
            equals("OR", ignoreCase = true) ||
            equals("NOT", ignoreCase = true)
    }

    private fun String.looksLikeRuleType(): Boolean {
        return isLogicOperator() || normalizeRuleType(this) in knownRuleTypes
    }

    private fun String.isMatchableRuleType(includeRuleSet: Boolean = false): Boolean {
        val normalized = normalizeRuleType(this)
        return normalized in matchableRuleTypes || (includeRuleSet && normalized == "RULE-SET")
    }

    private fun normalizeRuleType(type: String): String {
        val normalized = type.trim().replace("_", "-").uppercase(Locale.ROOT)
        val compact = normalized.replace("-", "")
        return when (compact) {
            "DOMAINSUFFIX" -> "DOMAIN-SUFFIX"
            "DOMAINKEYWORD" -> "DOMAIN-KEYWORD"
            "DOMAINCLASHWILDCARD" -> "DOMAIN-CLASH-WILDCARD"
            "DOMAINREGEX" -> "DOMAIN-REGEX"
            "DOMAINWILDCARD" -> "DOMAIN-WILDCARD"
            "IPCIDR" -> "IP-CIDR"
            "IPCIDR6" -> "IP-CIDR6"
            "SRCIP" -> "SRC-IP"
            "SRCIPCIDR" -> "SRC-IP-CIDR"
            "SRCIPCIDR6" -> "SRC-IP-CIDR6"
            "RULESET" -> "RULE-SET"
            else -> normalized
        }
    }

    private val knownRuleTypes = setOf(
        "DOMAIN",
        "DOMAIN-SUFFIX",
        "DOMAIN-KEYWORD",
        "DOMAIN-CLASH-WILDCARD",
        "DOMAIN-REGEX",
        "DOMAIN-WILDCARD",
        "GEOSITE",
        "GEOIP",
        "IP-CIDR",
        "IP-CIDR6",
        "SRC-IP",
        "SRC-IP-CIDR",
        "SRC-IP-CIDR6",
        "DST-PORT",
        "SRC-PORT",
        "IN-PORT",
        "PROCESS-NAME",
        "PROCESS-PATH",
        "RULE-SET",
        "MATCH",
        "FINAL"
    )

    private val matchableRuleTypes = setOf(
        "DOMAIN",
        "DOMAIN-SUFFIX",
        "DOMAIN-KEYWORD",
        "DOMAIN-CLASH-WILDCARD",
        "DOMAIN-REGEX",
        "DOMAIN-WILDCARD",
        "IP-CIDR",
        "IP-CIDR6",
        "SRC-IP",
        "SRC-IP-CIDR",
        "SRC-IP-CIDR6"
    )

    private fun String.looksLikeIpLiteral(): Boolean {
        val value = trim()
        return value.contains(':') || value.all { it.isDigit() || it == '.' }
    }

    private fun cidrContains(cidr: String, query: String): Boolean {
        val split = cidr.split('/')
        if (split.size != 2) return false
        val prefix = split[1].toIntOrNull() ?: return false
        return runCatching {
            val network = InetAddress.getByName(split[0].trim()).address
            val target = InetAddress.getByName(query.trim()).address
            if (network.size != target.size || prefix < 0 || prefix > network.size * 8) return false
            val networkInt = BigInteger(1, network)
            val targetInt = BigInteger(1, target)
            val bits = network.size * 8
            val mask = BigInteger.ONE.shiftLeft(bits).subtract(BigInteger.ONE)
                .shiftRight(prefix)
                .not()
                .and(BigInteger.ONE.shiftLeft(bits).subtract(BigInteger.ONE))
            networkInt.and(mask) == targetInt.and(mask)
        }.getOrDefault(false)
    }

    private suspend fun loadRuleProviderContext(): ProviderConfigContext {
        val profile = BoxRuntimeRepository.loadProfile()
        val paths = BoxRuntimeRepository.paths()
        val binName = BoxRuntimeRepository.normalizeCoreName(profile.coreName)
        val binPath = paths.coreFile(binName).absolutePath
        val configPath = BoxRuntimeRepository.configFileFor(profile).absolutePath
        val configText = RootShellExecutor.execute(
            "cat ${shQuote(configPath)} 2>/dev/null || true",
            timeoutMs = 8_000
        ).stdout
        if (configText.isBlank()) return ProviderConfigContext(sources = emptyMap(), binPath = binPath)
        return ProviderConfigContext(
            sources = parseRuleProviderSources(
                configText = configText,
                configParent = File(configPath).parent.orEmpty()
            ),
            binPath = binPath
        )
    }

    private fun parseRuleProviderSources(
        configText: String,
        configParent: String
    ): Map<String, ProviderSource> {
        val result = linkedMapOf<String, ProviderSource>()
        var inRuleProviders = false
        var baseIndent = 0
        var currentName: String? = null
        val fields = mutableMapOf<String, String>()

        fun flush() {
            val name = currentName ?: return
            val path = fields["path"]?.let { resolveProviderPath(it, configParent) }
            result[name] = ProviderSource(
                name = name,
                url = fields["url"],
                path = path
            )
            fields.clear()
        }

        configText.lineSequence().forEach { rawLine ->
            val noComment = rawLine.substringBefore('#')
            if (noComment.isBlank()) return@forEach
            val indent = noComment.indexOfFirst { !it.isWhitespace() }.takeIf { it >= 0 } ?: 0
            val trimmed = noComment.trim()
            if (!inRuleProviders) {
                if (trimmed == "rule-providers:") {
                    inRuleProviders = true
                    baseIndent = indent
                }
                return@forEach
            }

            if (indent <= baseIndent && !trimmed.startsWith("-")) {
                flush()
                inRuleProviders = false
                currentName = null
                return@forEach
            }

            if (indent == baseIndent + 2 && trimmed.endsWith(":")) {
                flush()
                currentName = trimmed.removeSuffix(":").trim('"', '\'')
                return@forEach
            }

            val name = currentName ?: return@forEach
            val separator = trimmed.indexOf(':')
            if (name.isBlank() || separator <= 0) return@forEach
            val key = trimmed.substring(0, separator).trim()
            val value = trimmed.substring(separator + 1).trim().trim('"', '\'')
            if (key in setOf("url", "path")) {
                fields[key] = value
            }
        }
        flush()
        return result
    }

    private fun resolveProviderPath(rawPath: String, configParent: String): String {
        val normalized = rawPath.trim()
        if (normalized.startsWith("/")) return normalized
        return File(configParent, normalized.removePrefix("./")).path
    }

    private fun normalizeProxyName(proxy: String): String {
        val trimmed = proxy.trim()
        return Regex("^route\\((.*)\\)$", RegexOption.IGNORE_CASE)
            .matchEntire(trimmed)
            ?.groupValues
            ?.getOrNull(1)
            ?.trim()
            ?: trimmed
    }

    private fun String.normalizedProviderLookupKey(): String {
        return trim().trim('"', '\'').lowercase(Locale.ROOT)
    }

    private fun extractSettingValue(text: String, key: String): String? {
        val escapedKey = Regex.escape(key)
        return Regex("^$escapedKey=\"?(.*?)\"?$", setOf(RegexOption.MULTILINE))
            .find(text)
            ?.groupValues
            ?.getOrNull(1)
            ?.trim()
            ?.takeIf { it.isNotEmpty() }
    }

    private fun JSONObject.optStringOrNull(name: String): String? {
        return optString(name).trim().takeIf { it.isNotEmpty() }
    }

    private fun JSONObject.optIntOrNull(name: String): Int? {
        if (!has(name) || isNull(name)) return null
        val value = opt(name)
        return if (value is Number) {
            value.toInt()
        } else if (value is String) {
            value.trim().toIntOrNull()
        } else {
            null
        }
    }

    private fun JSONObject.optRuleCount(): Int? {
        return listOf("ruleCount", "rule_count", "rulesCount", "rules_count", "count", "size")
            .firstNotNullOfOrNull { key -> optIntOrNull(key)?.takeIf { it >= 0 } }
            ?: optJSONArray("rules")?.length()?.takeIf { it >= 0 }
            ?: optJSONArray("payload")?.length()?.takeIf { it >= 0 }
    }

    private fun parseApiUpdatedAt(raw: String): Long {
        if (raw.isBlank() || raw == "0001-01-01T00:00:00Z") return 0L
        return runCatching {
            val normalized = raw.trim().replace(Regex("\\.(\\d{3})\\d+"), ".$1")
            val patterns = listOf(
                "yyyy-MM-dd'T'HH:mm:ss.SSSXXX",
                "yyyy-MM-dd'T'HH:mm:ssXXX",
                "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
                "yyyy-MM-dd'T'HH:mm:ss'Z'",
                "yyyy-MM-dd'T'HH:mm:ss.SSS",
                "yyyy-MM-dd'T'HH:mm:ss"
            )
            patterns.firstNotNullOfOrNull { pattern ->
                runCatching {
                    SimpleDateFormat(pattern, Locale.US).apply {
                        if (pattern.endsWith("'Z'")) {
                            timeZone = TimeZone.getTimeZone("UTC")
                        }
                    }.parse(normalized)?.time
                }.getOrNull()
            } ?: 0L
        }.getOrDefault(0L)
    }

    private fun JSONObject.optLongOrNull(name: String): Long? {
        return if (has(name) && !isNull(name)) optLong(name) else null
    }

    private fun JSONObject.optNullableBoolean(name: String): Boolean? {
        return if (has(name) && !isNull(name)) optBoolean(name) else null
    }

    private fun shQuote(raw: String): String {
        return "'" + raw.replace("'", "'\\''") + "'"
    }

    suspend fun updateProvidersConcurrently(
        providers: List<RuleProviderItem>,
        onProgress: (done: Int, total: Int) -> Unit
    ): Boolean = coroutineScope {
        val total = providers.size
        var done = 0
        providers.map { provider ->
            async {
                val result = updateProvider(provider.name)
                done += 1
                onProgress(done, total)
                result
            }
        }.awaitAll().all { it.isSuccess }
    }
}
