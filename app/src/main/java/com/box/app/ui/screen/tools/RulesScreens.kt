package com.box.app.ui.screen.tools

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.add
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.box.app.R
import com.box.app.data.backend.ClashApiClient
import com.box.app.data.backend.ProxySelectorRepository
import com.box.app.data.backend.RuleRepository
import com.box.app.ui.screen.home.proxyChainEffectiveLatency
import com.box.app.ui.screen.home.proxyChainSelectedLatency
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

internal const val RULES_TAB_RULES = 0
internal const val RULES_TAB_PROVIDERS = 1
internal const val RULE_PROVIDER_REFRESH_VERIFY_DELAY_MS = 600L
internal const val RULES_INLINE_SEPARATOR = " \u00B7 "

internal enum class RulesContentMode {
    FollowState,
    Rules,
    Providers
}

internal class RulesUiState {
    var selectedTabIndex by mutableIntStateOf(RULES_TAB_RULES)
    var isSearching by mutableStateOf(false)
    var searchQuery by mutableStateOf("")
    var loading by mutableStateOf(true)
    var initialLoadStarted by mutableStateOf(false)
    var loadInFlight by mutableStateOf(false)
    var loadResult by mutableStateOf(RuleRepository.LoadResult())
    var lookupInFlight by mutableStateOf(false)
    var lookupResult by mutableStateOf<RuleRepository.LookupResult?>(null)
    var lookupQueryIgnored by mutableStateOf(false)
    var updatingProviderNames by mutableStateOf(emptySet<String>())
    var updatingAll by mutableStateOf(false)
    var updateProgress by mutableStateOf<Pair<Int, Int>?>(null)
    var proxyGroupsLoading by mutableStateOf(false)
    var proxyGroupsLoadInFlight by mutableStateOf(false)
    var proxyGroups by mutableStateOf(emptyList<ProxySelectorRepository.ProxyGroup>())
    var proxyGroupsError by mutableStateOf<String?>(null)
    var selectedRuleProxy by mutableStateOf<RuleRepository.RuleItem?>(null)
    var selectingGroupName by mutableStateOf<String?>(null)
    var selectingProxyKey by mutableStateOf<String?>(null)
    var testingGroupName by mutableStateOf<String?>(null)
    var testingProxyKeys by mutableStateOf(emptySet<String>())
}

internal fun RulesUiState.clearForStoppedService(errorMessage: String) {
    loading = false
    initialLoadStarted = false
    loadInFlight = false
    loadResult = RuleRepository.LoadResult(
        status = ClashApiClient.ApiStatus(
            loading = false,
            available = false,
            error = errorMessage
        ),
        error = errorMessage
    )
    lookupInFlight = false
    lookupResult = null
    lookupQueryIgnored = false
    updatingProviderNames = emptySet()
    updatingAll = false
    updateProgress = null
    proxyGroupsLoading = false
    proxyGroupsLoadInFlight = false
    proxyGroups = emptyList()
    proxyGroupsError = errorMessage
    selectedRuleProxy = null
    selectingGroupName = null
    selectingProxyKey = null
    testingGroupName = null
    testingProxyKeys = emptySet()
}

@Composable
internal fun rememberRulesUiState(): RulesUiState {
    return remember {
        RulesUiState().apply {
            RuleRepository.cachedLoad()?.let { cached ->
                loadResult = cached
                loading = false
            }
            ProxySelectorRepository.cachedLoad()?.let { cached ->
                proxyGroups = cached.groups
                proxyGroupsError = cached.error
                proxyGroupsLoading = false
            }
        }
    }
}

@Composable
internal fun rulesTabTitles(): List<String> {
    return listOf(
        stringResource(R.string.rules_tab_rules),
        stringResource(R.string.rules_tab_providers)
    )
}

@Composable
internal fun rememberFilteredRules(
    rules: List<RuleRepository.RuleItem>,
    query: String
): List<RuleRepository.RuleItem> {
    return remember(rules, query) {
        val terms = query.splitTerms()
        if (terms.isEmpty()) rules else rules.filter { rule ->
            terms.all { term ->
                rule.type.contains(term, ignoreCase = true) ||
                    rule.payload.contains(term, ignoreCase = true) ||
                    rule.proxy.contains(term, ignoreCase = true)
            }
        }
    }
}

@Composable
internal fun rememberFilteredProviders(
    providers: List<RuleRepository.RuleProviderItem>,
    query: String
): List<RuleRepository.RuleProviderItem> {
    return remember(providers, query) {
        val terms = query.splitTerms()
        if (terms.isEmpty()) providers else providers.filter { provider ->
            terms.all { term ->
                provider.name.contains(term, ignoreCase = true) ||
                    provider.behavior.contains(term, ignoreCase = true) ||
                    provider.format.contains(term, ignoreCase = true) ||
                    provider.vehicleType.contains(term, ignoreCase = true)
            }
        }
    }
}

internal fun String.splitTerms(): List<String> {
    return trim().split(Regex("\\s+")).filter { it.isNotBlank() }
}

internal data class RuleLookupRow(
    val key: String,
    val providerName: String?,
    val rule: RuleRepository.RuleItem,
    val matchedLine: RuleRepository.RuleLineMatch
)

internal fun RuleRepository.LookupResult.toLookupRows(): List<RuleLookupRow> {
    return buildList {
        providerMatches.forEach { providerMatch ->
            providerMatch.linkedRules.forEach { linkedRule ->
                providerMatch.matches.forEachIndexed { index, matchedLine ->
                    add(
                        RuleLookupRow(
                            key = listOf(
                                "provider",
                                providerMatch.provider.name,
                                linkedRule.index,
                                index,
                                matchedLine.line,
                                matchedLine.mode,
                                matchedLine.value
                            ).joinToString(":"),
                            providerName = providerMatch.provider.name,
                            rule = linkedRule,
                            matchedLine = matchedLine
                        )
                    )
                }
            }
        }
        directRuleMatches.forEach { directMatch ->
            directMatch.matches.forEachIndexed { index, matchedLine ->
                add(
                    RuleLookupRow(
                        key = listOf(
                            "direct",
                            directMatch.rule.index,
                            index,
                            matchedLine.line,
                            matchedLine.mode,
                            matchedLine.value
                        ).joinToString(":"),
                        providerName = null,
                        rule = directMatch.rule,
                        matchedLine = matchedLine
                    )
                )
            }
        }
    }.sortedWith(
        compareBy<RuleLookupRow> { it.rule.index }
            .thenBy { it.matchedLine.line }
            .thenBy { it.providerName.orEmpty() }
            .thenBy { it.matchedLine.mode }
            .thenBy { it.matchedLine.value }
    )
}

@Composable
internal fun RulesLookupEffect(state: RulesUiState) {
    LaunchedEffect(
        state.searchQuery,
        state.loadResult.rules,
        state.loadResult.providers
    ) {
        val query = state.searchQuery.normalizedRuleLookupQuery()
        if (query == null) {
            state.lookupInFlight = false
            state.lookupResult = null
            state.lookupQueryIgnored = state.searchQuery.isNotBlank()
            return@LaunchedEffect
        }
        delay(350)
        state.lookupQueryIgnored = false
        state.lookupInFlight = true
        try {
            state.lookupResult = RuleRepository.lookup(
                query = query,
                rules = state.loadResult.rules,
                providers = state.loadResult.providers
            )
        } finally {
            state.lookupInFlight = false
        }
    }
}

internal fun String.normalizedRuleLookupQuery(): String? {
    var value = trim()
    if (value.isBlank() || value.any { it.isWhitespace() }) return null
    value = value
        .substringAfter("://", value)
        .substringBefore('/')
        .substringBefore('?')
        .substringBefore('#')
        .removePrefix("+.")
        .removePrefix("*.")
        .trimEnd('.')
    if (value.startsWith("[") && value.contains("]")) {
        value = value.substringAfter('[').substringBefore(']')
    }
    if (value.count { it == ':' } == 1 && value.substringAfter(':').all { it.isDigit() }) {
        value = value.substringBefore(':')
    }
    value = value.trim('[', ']')
    if (value.length < 3 || value.any { it.isWhitespace() }) return null
    if (value.contains(':')) return value
    if (value.all { it.isDigit() || it == '.' }) {
        return value.takeIf { it.count { char -> char == '.' } == 3 }
    }
    return value.takeIf { it.contains('.') && it.any { char -> char.isLetter() } }
}

internal fun RuleRepository.RuleProviderItem?.isUpdatedFrom(
    previous: RuleRepository.RuleProviderItem
): Boolean {
    if (this == null) return false
    if (updatedAtMs > 0L && updatedAtMs != previous.updatedAtMs) return true
    if (!updatedAt.isNullOrBlank() && updatedAt != previous.updatedAt) return true
    if (ruleCount != null && ruleCount != previous.ruleCount) return true
    return false
}

@Composable
internal fun RuleCardContent(
    title: String,
    summary: String,
    meta: String?,
    primary: String,
    disabled: Boolean,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = summary,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            meta?.let {
                Text(
                    text = it,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.outline,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Text(
            text = primary.ifBlank { "--" },
            style = MaterialTheme.typography.labelLarge,
            color = if (disabled) MaterialTheme.colorScheme.outline else MaterialTheme.colorScheme.primary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

internal data class RuleDisplay(
    val title: String,
    val summary: String
)

internal fun buildRuleFullText(rule: RuleRepository.RuleItem): String {
    val parts = buildList {
        add(rule.type.ifBlank { "--" })
        rule.payload.takeIf { it.isNotBlank() }?.let(::add)
        rule.proxy.takeIf { it.isNotBlank() }?.let(::add)
    }
    return parts.joinToString(",")
}

internal fun buildRuleLookupText(rule: RuleRepository.RuleItem): String {
    val parts = buildList {
        add(rule.type.ifBlank { "--" })
        rule.payload.takeIf { it.isNotBlank() }?.let(::add)
    }
    return parts.joinToString(",")
}

internal fun buildRuleDisplay(rule: RuleRepository.RuleItem): RuleDisplay {
    val type = rule.type.trim().ifBlank { "--" }
    val payload = rule.payload.trim()
    val operator = when {
        type.isLogicOperator() -> type.normalizedRuleToken()
        payload.substringBefore(',').trim().isLogicOperator() -> {
            payload.substringBefore(',').trim().normalizedRuleToken()
        }
        else -> null
    }

    if (operator != null) {
        val conditions = extractLogicRuleConditions(payload)
        val firstCondition = conditions.firstOrNull()
        return RuleDisplay(
            title = listOfNotNull(operator, firstCondition).joinToString(RULES_INLINE_SEPARATOR),
            summary = conditions.take(6).joinToString(RULES_INLINE_SEPARATOR).ifBlank {
                payload.ifBlank { "--" }
            }
        )
    }

    return RuleDisplay(
        title = type,
        summary = payload.ifBlank { "--" }
    )
}

internal fun extractLogicRuleConditions(payload: String): List<String> {
    val tokens = payload
        .replace('(', ',')
        .replace(')', ',')
        .replace('[', ',')
        .replace(']', ',')
        .split(',')
        .map { it.trim().trim('"', '\'') }
        .filter { it.isNotBlank() }

    val conditions = mutableListOf<String>()
    var index = 0
    while (index < tokens.lastIndex) {
        val type = tokens[index]
        val value = tokens[index + 1]
        if (
            type.looksLikeRuleType() &&
            !type.isLogicOperator() &&
            !value.looksLikeRuleType() &&
            !value.isLogicOperator()
        ) {
            conditions += "${type.normalizedRuleToken()}: $value"
            index += 2
        } else {
            index += 1
        }
    }
    return conditions.distinct()
}

internal fun String.isLogicOperator(): Boolean {
    return equals("AND", ignoreCase = true) ||
        equals("OR", ignoreCase = true) ||
        equals("NOT", ignoreCase = true)
}

internal fun String.looksLikeRuleType(): Boolean {
    val normalized = normalizedRuleToken()
    if (normalized.isLogicOperator()) return true
    return normalized in knownRuleTypes ||
        normalized.endsWith("-CIDR") ||
        normalized.endsWith("-CIDR6")
}

internal fun String.normalizedRuleToken(): String {
    return trim().replace('_', '-').uppercase()
}

internal val knownRuleTypes = setOf(
    "DOMAIN",
    "DOMAIN-SUFFIX",
    "DOMAIN-KEYWORD",
    "DOMAIN-REGEX",
    "DOMAIN-WILDCARD",
    "GEOSITE",
    "GEOIP",
    "IP-CIDR",
    "IP-CIDR6",
    "IP-ASN",
    "SRC-IP-CIDR",
    "SRC-IP-CIDR6",
    "SRC-PORT",
    "DST-PORT",
    "IN-PORT",
    "IN-TYPE",
    "IN-USER",
    "IN-NAME",
    "PROCESS-NAME",
    "PROCESS-PATH",
    "PROCESS-PATH-REGEX",
    "UID",
    "NETWORK",
    "RULE-SET",
    "MATCH",
    "FINAL"
)

@Composable
internal fun buildRuleMeta(rule: RuleRepository.RuleItem): String? {
    return if (rule.disabled) stringResource(R.string.rules_rule_disabled) else null
}

@Composable
internal fun buildProviderUpdatedAt(provider: RuleRepository.RuleProviderItem): String? {
    val updatedAtMs = provider.updatedAtMs.takeIf { it > 0L } ?: return null
    return stringResource(R.string.rules_updated_at, formatRelativeTime(updatedAtMs))
}

@Composable
internal fun formatRelativeTime(timeMs: Long): String {
    val diffMs = (System.currentTimeMillis() - timeMs).coerceAtLeast(0L)
    val minuteMs = 60_000L
    val hourMs = 60L * minuteMs
    val dayMs = 24L * hourMs
    return when {
        diffMs < minuteMs -> stringResource(R.string.rules_updated_just_now)
        diffMs < hourMs -> stringResource(R.string.rules_updated_minutes, diffMs / minuteMs)
        diffMs < dayMs -> stringResource(R.string.rules_updated_hours, diffMs / hourMs)
        diffMs < 7L * dayMs -> stringResource(R.string.rules_updated_days, diffMs / dayMs)
        else -> SimpleDateFormat("MM-dd HH:mm", Locale.getDefault()).format(Date(timeMs))
    }
}

internal fun buildProviderMeta(provider: RuleRepository.RuleProviderItem): String {
    return listOf(
        provider.behavior,
        provider.format,
        provider.vehicleType,
        provider.type
    )
        .mapNotNull(::cleanProviderMetaToken)
        .distinctBy { it.lowercase(Locale.ROOT) }
        .ifEmpty { listOf("--") }
        .joinToString(" / ")
}

internal fun cleanProviderMetaToken(raw: String): String? {
    val trimmed = raw.trim()
    if (trimmed.isBlank()) return null
    val normalized = trimmed
        .replace("_", "")
        .replace("-", "")
        .removeSuffix("Rule")
        .removeSuffix("rule")
        .lowercase(Locale.ROOT)
    if (normalized.isBlank() || normalized == "rule") return null
    return when (normalized) {
        "domain" -> "Domain"
        "ipcidr" -> "IP-CIDR"
        "ipcidr6" -> "IP-CIDR6"
        "classical" -> "Classical"
        "mrs" -> "MRS"
        "yaml" -> "YAML"
        "text" -> "Text"
        "http" -> "HTTP"
        "file" -> "File"
        "inline" -> "Inline"
        else -> trimmed
            .removeSuffix("Rule")
            .removeSuffix("rule")
            .takeIf { it.isNotBlank() }
    }
}

internal fun List<ProxySelectorRepository.ProxyGroup>.findProxyGroup(
    name: String
): ProxySelectorRepository.ProxyGroup? {
    val normalized = name.trim()
    if (normalized.isBlank()) return null
    return firstOrNull { it.name == normalized }
        ?: firstOrNull { it.name.equals(normalized, ignoreCase = true) }
}

internal fun List<ProxySelectorRepository.ProxyGroup>.canOpenRuleProxy(
    name: String
): Boolean {
    val normalized = name.trim()
    if (normalized.isBlank()) return false
    return isEmpty() || findProxyGroup(normalized) != null
}

internal fun List<ProxySelectorRepository.ProxyGroup>.ruleProxyChain(
    proxyName: String
): List<String> {
    val groupMap = associateBy { it.name }
    val chain = mutableListOf<String>()
    val visited = mutableSetOf<String>()

    fun append(name: String) {
        val normalized = name.trim()
        val visitedKey = normalized.lowercase(Locale.ROOT)
        if (normalized.isBlank() || !visited.add(visitedKey)) return
        chain += normalized
        val group = groupMap[normalized] ?: findProxyGroup(normalized) ?: return
        val next = group.now?.trim().orEmpty()
        if (next.isNotBlank() && !next.equals(normalized, ignoreCase = true)) {
            append(next)
        }
    }

    append(proxyName)
    return chain
}

internal data class RuleProxyChainSegment(
    val name: String,
    val icon: String?,
    val group: ProxySelectorRepository.ProxyGroup?,
    val selectableGroup: ProxySelectorRepository.ProxyGroup?,
    val latencyMs: Int?
)

internal fun List<ProxySelectorRepository.ProxyGroup>.ruleProxyChainSegments(
    chain: List<String>,
    policyIconUris: Map<String, String> = emptyMap()
): List<RuleProxyChainSegment> {
    if (chain.isEmpty()) return emptyList()
    val groupMap = associateBy { it.name }
    return chain.map { name ->
        val group = findProxyGroup(name)
        val node = findProxyNode(name)
        RuleProxyChainSegment(
            name = name,
            icon = group?.let { policyIconUris[it.name] ?: it.icon } ?: node?.icon,
            group = group,
            selectableGroup = group?.takeIf { it.selectable && it.proxies.isNotEmpty() },
            latencyMs = group?.ruleProxySelectedLatency(groupMap)
                ?: node?.ruleProxyEffectiveLatency(groupMap, null)
        )
    }
}

internal fun ProxySelectorRepository.ProxyGroup.ruleProxySelectedLatency(
    groupMap: Map<String, ProxySelectorRepository.ProxyGroup>
): Int? {
    return proxyChainSelectedLatency(groupMap, testUrl)
}

internal fun ProxySelectorRepository.ProxyNode.ruleProxyEffectiveLatency(
    groupMap: Map<String, ProxySelectorRepository.ProxyGroup>,
    testUrl: String?,
    visitedGroups: Set<String> = emptySet()
): Int? {
    return proxyChainEffectiveLatency(
        groupMap = groupMap,
        testUrl = testUrl,
        visitedGroups = visitedGroups
    )
}

internal fun List<ProxySelectorRepository.ProxyGroup>.findProxyNode(
    name: String
): ProxySelectorRepository.ProxyNode? {
    val normalized = name.trim()
    if (normalized.isBlank()) return null
    return asSequence()
        .flatMap { it.proxies.asSequence() }
        .firstOrNull { it.apiName == normalized || it.name == normalized }
        ?: asSequence()
            .flatMap { it.proxies.asSequence() }
            .firstOrNull {
                it.apiName.equals(normalized, ignoreCase = true) ||
                    it.name.equals(normalized, ignoreCase = true)
            }
}

@Composable
internal fun ProxySelectorRepository.ProxyGroup.ruleProxySummary(): String {
    return listOf(
        type,
        now?.takeIf { it.isNotBlank() }
    )
        .filterNotNull()
        .filter { it.isNotBlank() }
        .joinToString(RULES_INLINE_SEPARATOR)
        .ifBlank { "--" }
}


