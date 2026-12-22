@file:OptIn(ExperimentalFoundationApi::class)

package com.box.app.ui.screen.home

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.add
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.box.app.R
import com.box.app.data.ProxySelectorLayoutMode
import com.box.app.data.ProxySelectorNodeSortMode
import com.box.app.data.backend.ClashApiClient
import com.box.app.data.backend.ProxySelectorRepository
import com.box.app.ui.component.proxyIconUriOrNull
import kotlinx.coroutines.flow.distinctUntilChanged
import java.text.Collator
import java.util.Locale
import kotlin.math.abs

internal data class ProxySelectorUiState(
    val loading: Boolean = true,
    val refreshing: Boolean = false,
    val status: ClashApiClient.ApiStatus = ClashApiClient.ApiStatus(loading = true),
    val trafficMode: ProxySelectorRepository.TrafficMode? = null,
    val trafficModeBusy: Boolean = false,
    val groups: List<ProxySelectorRepository.ProxyGroup> = emptyList(),
    val proxyMap: Map<String, ProxySelectorRepository.ProxyNode> = emptyMap(),
    val error: String? = null
)

internal data class SelectedProxyTarget(
    val groupName: String,
    val label: String,
    val itemIndex: Int,
    val itemKey: Any,
    val expectedTotalItems: Int
)

internal data class ProxySelectorGroupJumpTarget(
    val groupName: String,
    val title: String,
    val type: String,
    val now: String?,
    val nodeCount: Int,
    val summary: String,
    val expanded: Boolean,
    val itemIndex: Int,
    val itemKey: Any,
    val expectedTotalItems: Int
)

private data class ProxySelectorNodeSection(
    val providerName: String?,
    val nodes: List<ProxySelectorRepository.ProxyNode>
)

internal data class ProxySelectorNodeListItem(
    val key: String,
    val providerName: String? = null,
    val nodes: List<ProxySelectorRepository.ProxyNode> = emptyList(),
    val rowIndex: Int = 0,
    val rowCount: Int = 0
) {
    val isProviderHeader: Boolean
        get() = providerName != null && nodes.isEmpty()
}

internal data class ProxySelectorGroupMetrics(
    val selectedName: String?,
    val selectedLatencyMs: Int?,
    val measuredCount: Int,
    val totalCount: Int
)

internal enum class ProxySelectorNodeSortCriterion {
    Config,
    Name,
    Latency
}

enum class ProxySelectorPanelActionsMode {
    Full,
    SearchOnly
}

internal data class ProxySelectorLatencyOverrideKey(
    val proxyName: String,
    val testUrl: String?
)

internal val ProxySelectorTrailingButtonSize = 34.dp
internal val ProxySelectorTrailingButtonSpacing = 12.dp
internal val ProxySelectorTrafficModeChipWidth = 60.dp
internal val ProxySelectorMiuixCardCornerRadius = 18.dp
internal val ProxySelectorMiuixNodeTileCornerRadius = 16.dp
internal const val ProxySelectorTextSeparator = " \u00B7 "

internal fun ProxySelectorNodeSortCriterion.proxySelectorLabelRes(): Int {
    return when (this) {
        ProxySelectorNodeSortCriterion.Config -> R.string.proxy_selector_node_sort_config
        ProxySelectorNodeSortCriterion.Name -> R.string.proxy_selector_node_sort_name
        ProxySelectorNodeSortCriterion.Latency -> R.string.proxy_selector_node_sort_latency
    }
}

internal fun ProxySelectorNodeSortMode.proxySelectorSortCriterion(): ProxySelectorNodeSortCriterion {
    return when (this) {
        ProxySelectorNodeSortMode.Config -> ProxySelectorNodeSortCriterion.Config
        ProxySelectorNodeSortMode.NameAscending,
        ProxySelectorNodeSortMode.NameDescending -> ProxySelectorNodeSortCriterion.Name
        ProxySelectorNodeSortMode.LatencyAscending,
        ProxySelectorNodeSortMode.LatencyDescending -> ProxySelectorNodeSortCriterion.Latency
    }
}

internal fun ProxySelectorNodeSortMode.proxySelectorSortDescending(): Boolean {
    return when (this) {
        ProxySelectorNodeSortMode.NameDescending,
        ProxySelectorNodeSortMode.LatencyDescending -> true
        ProxySelectorNodeSortMode.Config,
        ProxySelectorNodeSortMode.NameAscending,
        ProxySelectorNodeSortMode.LatencyAscending -> false
    }
}

internal fun proxySelectorNodeSortMode(
    criterion: ProxySelectorNodeSortCriterion,
    descending: Boolean
): ProxySelectorNodeSortMode {
    return when (criterion) {
        ProxySelectorNodeSortCriterion.Config -> ProxySelectorNodeSortMode.Config
        ProxySelectorNodeSortCriterion.Name -> if (descending) {
            ProxySelectorNodeSortMode.NameDescending
        } else {
            ProxySelectorNodeSortMode.NameAscending
        }
        ProxySelectorNodeSortCriterion.Latency -> if (descending) {
            ProxySelectorNodeSortMode.LatencyDescending
        } else {
            ProxySelectorNodeSortMode.LatencyAscending
        }
    }
}

internal fun ProxySelectorUiState.withSelectedProxy(
    groupName: String,
    proxyName: String
): ProxySelectorUiState {
    return copy(
        error = null,
        groups = groups.map { group ->
            group.copy(
                now = if (group.name == groupName) proxyName else group.now,
                proxies = group.proxies.map { node ->
                    if (node.apiName == groupName) node.copy(now = proxyName) else node
                }
            )
        },
        proxyMap = proxyMap.mapValues { (_, node) ->
            if (node.apiName == groupName) node.copy(now = proxyName) else node
        }
    )
}

internal fun ProxySelectorRepository.LoadResult.toUiState(
    loading: Boolean = false,
    refreshing: Boolean = false
): ProxySelectorUiState {
    return ProxySelectorUiState(
        loading = loading,
        refreshing = refreshing,
        status = status,
        trafficMode = trafficMode,
        groups = groups,
        proxyMap = proxyMap,
        error = error
    )
}

internal fun Map<ProxySelectorLatencyOverrideKey, Int>.retainProxySelectorKnownLatencyNames(
    groups: List<ProxySelectorRepository.ProxyGroup>,
    proxyMap: Map<String, ProxySelectorRepository.ProxyNode>
): Map<ProxySelectorLatencyOverrideKey, Int> {
    val knownNames = proxySelectorKnownNames(groups, proxyMap)
    if (knownNames.isEmpty()) return emptyMap()
    return filterKeys { key -> key.proxyName in knownNames }
}

internal fun <T> Map<String, T>.retainProxySelectorKnownProxyNames(
    groups: List<ProxySelectorRepository.ProxyGroup>,
    proxyMap: Map<String, ProxySelectorRepository.ProxyNode>
): Map<String, T> {
    val knownNames = proxySelectorKnownNames(groups, proxyMap)
    if (knownNames.isEmpty()) return emptyMap()
    return filterKeys { name -> name in knownNames }
}

private fun proxySelectorKnownNames(
    groups: List<ProxySelectorRepository.ProxyGroup>,
    proxyMap: Map<String, ProxySelectorRepository.ProxyNode>
): Set<String> {
    return buildSet {
        addAll(proxyMap.keys)
        groups.forEach { group ->
            add(group.name)
            group.now?.takeIf { it.isNotBlank() }?.let(::add)
            group.proxies.forEach { node ->
                add(node.apiName)
                add(node.name)
            }
        }
    }
}

internal fun ProxySelectorUiState.apiUnavailable(): Boolean {
    return !loading && groups.isEmpty() && !status.available &&
        (!error.isNullOrBlank() || !status.error.isNullOrBlank())
}

internal fun List<ProxySelectorRepository.ProxyGroup>.filteredGroups(
    query: String,
    showHiddenGroups: Boolean,
    displayGlobalByMode: Boolean,
    trafficMode: ProxySelectorRepository.TrafficMode?
): List<ProxySelectorRepository.ProxyGroup> {
    val modeGroups = if (displayGlobalByMode) {
        if (trafficMode?.isGlobal == true) {
            filterGlobalProxySelectorModeGroups()
        } else {
            filterNot { it.isGlobalProxySelectorGroup() }
        }
    } else {
        this
    }
    val visibleGroups = if (showHiddenGroups) {
        modeGroups
    } else {
        modeGroups.filterNot { it.hidden }
    }
    val normalized = query.trim()
    if (normalized.isBlank()) return visibleGroups
    return visibleGroups.mapNotNull { group ->
        val groupMatches = group.name.contains(normalized, ignoreCase = true) ||
            group.type.contains(normalized, ignoreCase = true)
        val nodes = group.proxies.filter { node ->
            node.name.contains(normalized, ignoreCase = true) ||
                node.type.contains(normalized, ignoreCase = true)
        }
        when {
            groupMatches -> group
            nodes.isNotEmpty() -> group.copy(proxies = nodes)
            else -> null
        }
    }
}

internal fun List<ProxySelectorRepository.ProxyNode>.proxySelectorNodeListItems(
    groupName: String,
    groupByProvider: Boolean,
    collapsedProviderSections: Set<String> = emptySet(),
    columns: Int,
    nodeSortMode: ProxySelectorNodeSortMode,
    proxyGroupMap: Map<String, ProxySelectorRepository.ProxyGroup>,
    proxyNodeMap: Map<String, ProxySelectorRepository.ProxyNode> = emptyMap(),
    latencyOverrides: Map<ProxySelectorLatencyOverrideKey, Int>,
    groupTestUrl: String?,
    preferGroupTestUrlForNestedGroups: Boolean
): List<ProxySelectorNodeListItem> {
    val safeColumns = columns.coerceAtLeast(1)
    val sections = proxySelectorNodeSections(
        groupByProvider = groupByProvider,
        nodeSortMode = nodeSortMode,
        proxyGroupMap = proxyGroupMap,
        proxyNodeMap = proxyNodeMap,
        latencyOverrides = latencyOverrides,
        groupTestUrl = groupTestUrl,
        preferGroupTestUrlForNestedGroups = preferGroupTestUrlForNestedGroups
    ).mergeProxySelectorUntitledSections(groupByProvider)
    val singleSectionNodes = sections.singleOrNull()
        ?.takeIf { !groupByProvider || it.providerName.isNullOrBlank() }
        ?.nodes
    if (singleSectionNodes?.size == 2 && safeColumns >= 2) {
        return listOf(
            ProxySelectorNodeListItem(
                key = proxySelectorNodeRowItemKey(groupName, 0, 0),
                providerName = null,
                nodes = singleSectionNodes,
                rowIndex = 0,
                rowCount = 1
            )
        )
    }
    val totalRows = sections.sumOf { proxySelectorRowCount(it.nodes.size, safeColumns) }
    var globalRowIndex = 0
    return buildList {
        sections.forEachIndexed { sectionIndex, section ->
            val providerSectionCollapsed = groupByProvider &&
                !section.providerName.isNullOrBlank() &&
                proxySelectorProviderSectionCollapseKey(groupName, section.providerName) in collapsedProviderSections
            if (groupByProvider && !section.providerName.isNullOrBlank()) {
                add(
                    ProxySelectorNodeListItem(
                        key = proxySelectorProviderHeaderItemKey(groupName, sectionIndex, section.providerName),
                        providerName = section.providerName
                    )
                )
            }
            val rowCount = proxySelectorRowCount(section.nodes.size, safeColumns)
            repeat(rowCount) { rowIndex ->
                if (!providerSectionCollapsed) {
                    val rowStart = rowIndex * safeColumns
                    val rowEnd = minOf(rowStart + safeColumns, section.nodes.size)
                    add(
                        ProxySelectorNodeListItem(
                            key = proxySelectorNodeRowItemKey(groupName, sectionIndex, rowIndex),
                            providerName = section.providerName,
                            nodes = section.nodes.subList(rowStart, rowEnd),
                            rowIndex = globalRowIndex,
                            rowCount = totalRows
                        )
                    )
                }
                globalRowIndex += 1
            }
        }
    }
}

private fun List<ProxySelectorNodeSection>.mergeProxySelectorUntitledSections(
    groupByProvider: Boolean
): List<ProxySelectorNodeSection> {
    if (size < 2) return this
    val merged = mutableListOf<ProxySelectorNodeSection>()
    forEach { section ->
        val hasVisibleHeader = groupByProvider && !section.providerName.isNullOrBlank()
        val previous = merged.lastOrNull()
        val previousHasVisibleHeader = groupByProvider && !previous?.providerName.isNullOrBlank()
        if (!hasVisibleHeader && previous != null && !previousHasVisibleHeader) {
            merged[merged.lastIndex] = previous.copy(
                providerName = null,
                nodes = previous.nodes + section.nodes
            )
        } else {
            merged += section
        }
    }
    return merged
}

private fun List<ProxySelectorRepository.ProxyNode>.proxySelectorNodeSections(
    groupByProvider: Boolean,
    nodeSortMode: ProxySelectorNodeSortMode,
    proxyGroupMap: Map<String, ProxySelectorRepository.ProxyGroup>,
    proxyNodeMap: Map<String, ProxySelectorRepository.ProxyNode>,
    latencyOverrides: Map<ProxySelectorLatencyOverrideKey, Int>,
    groupTestUrl: String?,
    preferGroupTestUrlForNestedGroups: Boolean
): List<ProxySelectorNodeSection> {
    if (nodeSortMode == ProxySelectorNodeSortMode.Config || groupByProvider) {
        return proxySelectorRegularNodeSections(
            groupByProvider = groupByProvider,
            nodeSortMode = nodeSortMode,
            proxyGroupMap = proxyGroupMap,
            proxyNodeMap = proxyNodeMap,
            latencyOverrides = latencyOverrides,
            groupTestUrl = groupTestUrl,
            preferGroupTestUrlForNestedGroups = preferGroupTestUrlForNestedGroups
        )
    }
    val nestedGroupNodes = filter { proxyGroupMap[it.apiName] != null }
    val regularNodes = filterNot { proxyGroupMap[it.apiName] != null }
    return buildList {
        if (nestedGroupNodes.isNotEmpty()) {
            add(
                ProxySelectorNodeSection(
                    providerName = null,
                    nodes = nestedGroupNodes
                )
            )
        }
        addAll(
            regularNodes.proxySelectorRegularNodeSections(
                groupByProvider = groupByProvider,
                nodeSortMode = nodeSortMode,
                proxyGroupMap = proxyGroupMap,
                proxyNodeMap = proxyNodeMap,
                latencyOverrides = latencyOverrides,
                groupTestUrl = groupTestUrl,
                preferGroupTestUrlForNestedGroups = preferGroupTestUrlForNestedGroups
            )
        )
    }
}

private fun List<ProxySelectorRepository.ProxyNode>.proxySelectorRegularNodeSections(
    groupByProvider: Boolean,
    nodeSortMode: ProxySelectorNodeSortMode,
    proxyGroupMap: Map<String, ProxySelectorRepository.ProxyGroup>,
    proxyNodeMap: Map<String, ProxySelectorRepository.ProxyNode>,
    latencyOverrides: Map<ProxySelectorLatencyOverrideKey, Int>,
    groupTestUrl: String?,
    preferGroupTestUrlForNestedGroups: Boolean
): List<ProxySelectorNodeSection> {
    if (!groupByProvider) {
        return if (isEmpty()) {
            emptyList()
        } else {
            listOf(
                ProxySelectorNodeSection(
                    providerName = null,
                    nodes = proxySelectorSortNodeSection(
                        nodeSortMode = nodeSortMode,
                        proxyGroupMap = proxyGroupMap,
                        proxyNodeMap = proxyNodeMap,
                        latencyOverrides = latencyOverrides,
                        groupTestUrl = groupTestUrl,
                        preferGroupTestUrlForNestedGroups = preferGroupTestUrlForNestedGroups
                    )
                )
            )
        }
    }
    val grouped = linkedMapOf<String?, MutableList<ProxySelectorRepository.ProxyNode>>()
    forEach { node ->
        val providerName = node.providerName?.trim()?.takeIf { it.isNotEmpty() }
        grouped.getOrPut(providerName) { mutableListOf() }.add(node)
    }
    return grouped.map { (providerName, nodes) ->
        ProxySelectorNodeSection(
            providerName = providerName,
            nodes = nodes.proxySelectorSortNodeSection(
                nodeSortMode = nodeSortMode,
                proxyGroupMap = proxyGroupMap,
                proxyNodeMap = proxyNodeMap,
                latencyOverrides = latencyOverrides,
                groupTestUrl = groupTestUrl,
                preferGroupTestUrlForNestedGroups = preferGroupTestUrlForNestedGroups
            )
        )
    }
}

private fun List<ProxySelectorRepository.ProxyNode>.proxySelectorSortNodeSection(
    nodeSortMode: ProxySelectorNodeSortMode,
    proxyGroupMap: Map<String, ProxySelectorRepository.ProxyGroup>,
    proxyNodeMap: Map<String, ProxySelectorRepository.ProxyNode>,
    latencyOverrides: Map<ProxySelectorLatencyOverrideKey, Int>,
    groupTestUrl: String?,
    preferGroupTestUrlForNestedGroups: Boolean
): List<ProxySelectorRepository.ProxyNode> {
    if (nodeSortMode == ProxySelectorNodeSortMode.Config) return this
    val nameCollator = proxySelectorNodeNameCollator()
    val nameComparator = Comparator<ProxySelectorRepository.ProxyNode> { previous, next ->
        nameCollator.compare(
            previous.name.proxySelectorNodeNameSortKey(),
            next.name.proxySelectorNodeNameSortKey()
        )
    }
    return when (nodeSortMode) {
        ProxySelectorNodeSortMode.Config -> this
        ProxySelectorNodeSortMode.NameAscending -> sortedWith(nameComparator)
        ProxySelectorNodeSortMode.NameDescending -> sortedWith(nameComparator.reversed())
        ProxySelectorNodeSortMode.LatencyAscending -> sortedBy {
            it.proxySelectorSortLatency(
                proxyGroupMap = proxyGroupMap,
                proxyNodeMap = proxyNodeMap,
                latencyOverrides = latencyOverrides,
                groupTestUrl = groupTestUrl,
                preferGroupTestUrlForNestedGroups = preferGroupTestUrlForNestedGroups
            )
        }
        ProxySelectorNodeSortMode.LatencyDescending -> sortedByDescending {
            it.proxySelectorSortLatency(
                proxyGroupMap = proxyGroupMap,
                proxyNodeMap = proxyNodeMap,
                latencyOverrides = latencyOverrides,
                groupTestUrl = groupTestUrl,
                preferGroupTestUrlForNestedGroups = preferGroupTestUrlForNestedGroups
            )
        }
    }
}

private fun proxySelectorNodeNameCollator(): Collator {
    return Collator.getInstance(Locale.getDefault()).apply {
        strength = Collator.TERTIARY
        decomposition = Collator.CANONICAL_DECOMPOSITION
    }
}

private fun String.proxySelectorNodeNameSortKey(): String {
    if (isBlank()) return this
    var index = 0
    var strippedIconPrefix = false
    while (index < length) {
        val codePoint = codePointAt(index)
        val codePointLength = Character.charCount(codePoint)
        when {
            codePoint.isProxySelectorLeadingIconCodePoint() -> {
                strippedIconPrefix = true
                index += codePointLength
            }
            strippedIconPrefix && codePoint.isProxySelectorEmojiConnectorCodePoint() -> {
                index += codePointLength
            }
            strippedIconPrefix && codePoint.isProxySelectorIconNameSeparatorCodePoint() -> {
                index += codePointLength
            }
            else -> break
        }
    }
    return substring(index).trim().ifBlank { trim() }
}

private fun Int.isProxySelectorLeadingIconCodePoint(): Boolean {
    return this in 0x1F1E6..0x1F1FF ||
        this in 0x1F300..0x1FAFF ||
        this in 0x2600..0x27BF ||
        this in 0x2300..0x23FF
}

private fun Int.isProxySelectorEmojiConnectorCodePoint(): Boolean {
    return this == 0x200D ||
        this == 0x20E3 ||
        this in 0xFE00..0xFE0F ||
        this in 0x1F3FB..0x1F3FF ||
        this in 0xE0020..0xE007F
}

private fun Int.isProxySelectorIconNameSeparatorCodePoint(): Boolean {
    return Character.isWhitespace(this) ||
        this == '-'.code ||
        this == '_'.code ||
        this == '|'.code ||
        this == '/'.code ||
        this == '\\'.code ||
        this == ':'.code ||
        this == ','.code ||
        this == 0x2013 ||
        this == 0x2014 ||
        this == 0x00B7 ||
        this == 0x2022 ||
        this == 0xFF1A ||
        this == 0xFF0C
}

@Composable
internal fun rememberSelectedProxyTarget(
    groups: List<ProxySelectorRepository.ProxyGroup>,
    expandedGroups: List<String>,
    columns: Int,
    groupColumns: Int,
    groupByProvider: Boolean,
    collapsedProviderSections: Set<String>,
    nodeSortMode: ProxySelectorNodeSortMode,
    latencyOverrides: Map<ProxySelectorLatencyOverrideKey, Int>,
    proxyGroupMap: Map<String, ProxySelectorRepository.ProxyGroup>,
    proxyNodeMap: Map<String, ProxySelectorRepository.ProxyNode> = emptyMap(),
    listState: LazyListState,
    leadingItemCount: Int,
    extraTrailingItemCount: Int
): SelectedProxyTarget? {
    var target by remember { mutableStateOf<SelectedProxyTarget?>(null) }
    LaunchedEffect(
        groups,
        expandedGroups,
        columns,
        groupColumns,
        groupByProvider,
        collapsedProviderSections,
        nodeSortMode,
        latencyOverrides,
        proxyGroupMap,
        proxyNodeMap,
        leadingItemCount,
        extraTrailingItemCount,
        listState
    ) {
        target = null
        snapshotFlow {
            val selectedTarget = findSelectedProxyItem(
                groups = groups,
                expandedGroups = expandedGroups,
                columns = columns,
                groupColumns = groupColumns,
                groupByProvider = groupByProvider,
                collapsedProviderSections = collapsedProviderSections,
                nodeSortMode = nodeSortMode,
                latencyOverrides = latencyOverrides,
                proxyGroupMap = proxyGroupMap,
                proxyNodeMap = proxyNodeMap,
                leadingItemCount = leadingItemCount,
                extraTrailingItemCount = extraTrailingItemCount
            ) ?: return@snapshotFlow null
            val visibleItemIndexes = listState.layoutInfo.visibleItemsInfo.map { it.index }
            selectedTarget.takeUnless {
                isProxySelectorItemVisible(it.itemIndex, visibleItemIndexes)
            }
        }
            .distinctUntilChanged()
            .collect { target = it }
    }
    return target
}

private fun findSelectedProxyItem(
    groups: List<ProxySelectorRepository.ProxyGroup>,
    expandedGroups: List<String>,
    columns: Int,
    groupColumns: Int,
    groupByProvider: Boolean,
    collapsedProviderSections: Set<String>,
    nodeSortMode: ProxySelectorNodeSortMode,
    latencyOverrides: Map<ProxySelectorLatencyOverrideKey, Int>,
    proxyGroupMap: Map<String, ProxySelectorRepository.ProxyGroup>,
    proxyNodeMap: Map<String, ProxySelectorRepository.ProxyNode>,
    leadingItemCount: Int,
    extraTrailingItemCount: Int
): SelectedProxyTarget? {
    val selectedTargets = findSelectedProxyItems(
        groups = groups,
        expandedGroups = expandedGroups,
        columns = columns,
        groupColumns = groupColumns,
        groupByProvider = groupByProvider,
        collapsedProviderSections = collapsedProviderSections,
        nodeSortMode = nodeSortMode,
        latencyOverrides = latencyOverrides,
        proxyGroupMap = proxyGroupMap,
        proxyNodeMap = proxyNodeMap,
        leadingItemCount = leadingItemCount,
        extraTrailingItemCount = extraTrailingItemCount
    )
    return expandedGroups.asReversed().firstNotNullOfOrNull { selectedTargets[it] }
}

private fun findSelectedProxyItems(
    groups: List<ProxySelectorRepository.ProxyGroup>,
    expandedGroups: List<String>,
    columns: Int,
    groupColumns: Int,
    groupByProvider: Boolean,
    collapsedProviderSections: Set<String>,
    nodeSortMode: ProxySelectorNodeSortMode,
    latencyOverrides: Map<ProxySelectorLatencyOverrideKey, Int>,
    proxyGroupMap: Map<String, ProxySelectorRepository.ProxyGroup>,
    proxyNodeMap: Map<String, ProxySelectorRepository.ProxyNode>,
    leadingItemCount: Int,
    extraTrailingItemCount: Int
): Map<String, SelectedProxyTarget> {
    val selectedTargets = linkedMapOf<String, SelectedProxyTarget>()
    var itemIndex = leadingItemCount
    groups.chunked(groupColumns.coerceAtLeast(1)).forEach { groupRow ->
        val expandedGroup = groupRow.lastOpenedExpandedGroup(expandedGroups)
        if (expandedGroup != null) {
            val selectedName = expandedGroup.now?.takeIf { it.isNotBlank() }
            val nodeItems = expandedGroup.proxies.proxySelectorNodeListItems(
                groupName = expandedGroup.name,
                groupByProvider = groupByProvider,
                collapsedProviderSections = collapsedProviderSections,
                columns = columns,
                nodeSortMode = nodeSortMode,
                proxyGroupMap = proxyGroupMap,
                proxyNodeMap = proxyNodeMap,
                latencyOverrides = latencyOverrides,
                groupTestUrl = null,
                preferGroupTestUrlForNestedGroups = false
            )
            val topSpacerCount = proxySelectorExpandedNodeTopSpacerCount(
                groupColumns = groupColumns,
                nodeItems = nodeItems
            )
            val selectedNodeItemIndex = selectedName?.let { name ->
                nodeItems.indexOfFirst { item ->
                    item.nodes.any { it.apiName == name }
                }.takeIf { it >= 0 }
            }
            if (selectedName != null && selectedNodeItemIndex != null) {
                val selectedItemIndex = itemIndex + 1 + topSpacerCount + selectedNodeItemIndex
                val selectedItemKey = nodeItems[selectedNodeItemIndex].key
                selectedTargets[expandedGroup.name] = SelectedProxyTarget(
                    groupName = expandedGroup.name,
                    label = selectedName,
                    itemIndex = selectedItemIndex,
                    itemKey = selectedItemKey,
                    expectedTotalItems = groups.proxySelectorItemCount(
                        expandedGroups = expandedGroups,
                        columns = columns,
                        groupColumns = groupColumns,
                        groupByProvider = groupByProvider,
                        collapsedProviderSections = collapsedProviderSections,
                        nodeSortMode = nodeSortMode,
                        latencyOverrides = latencyOverrides,
                        proxyGroupMap = proxyGroupMap,
                        proxyNodeMap = proxyNodeMap,
                        leadingItemCount = leadingItemCount,
                        extraTrailingItemCount = extraTrailingItemCount
                    )
                )
            }
            itemIndex += 2 + topSpacerCount + nodeItems.size
        } else {
            itemIndex += 2
        }
    }
    return selectedTargets
}

@Composable
internal fun rememberProxySelectorGroupJumpTargets(
    groups: List<ProxySelectorRepository.ProxyGroup>,
    expandedGroups: List<String>,
    columns: Int,
    groupColumns: Int,
    groupByProvider: Boolean,
    collapsedProviderSections: Set<String>,
    nodeSortMode: ProxySelectorNodeSortMode,
    latencyOverrides: Map<ProxySelectorLatencyOverrideKey, Int>,
    proxyGroupMap: Map<String, ProxySelectorRepository.ProxyGroup>,
    proxyNodeMap: Map<String, ProxySelectorRepository.ProxyNode> = emptyMap(),
    includeSearchResultGroups: Boolean,
    leadingItemCount: Int,
    extraTrailingItemCount: Int
): List<ProxySelectorGroupJumpTarget> {
    val context = LocalContext.current
    val expandedLabel = stringResource(R.string.proxy_selector_group_expanded)
    return remember(
        groups,
        expandedGroups,
        columns,
        groupColumns,
        groupByProvider,
        collapsedProviderSections,
        nodeSortMode,
        latencyOverrides,
        proxyGroupMap,
        proxyNodeMap,
        includeSearchResultGroups,
        leadingItemCount,
        extraTrailingItemCount,
        context,
        expandedLabel
    ) {
        calculateProxySelectorGroupJumpTargets(
            groups = groups,
            expandedGroups = expandedGroups,
            columns = columns,
            groupColumns = groupColumns,
            groupByProvider = groupByProvider,
            collapsedProviderSections = collapsedProviderSections,
            nodeSortMode = nodeSortMode,
            latencyOverrides = latencyOverrides,
            proxyGroupMap = proxyGroupMap,
            proxyNodeMap = proxyNodeMap,
            includeSearchResultGroups = includeSearchResultGroups,
            leadingItemCount = leadingItemCount,
            extraTrailingItemCount = extraTrailingItemCount,
            nodeCountText = { count -> context.getString(R.string.proxy_selector_node_count, count) },
            expandedLabel = expandedLabel
        )
    }
}

private fun ProxySelectorRepository.ProxyGroup.isGlobalProxySelectorGroup(): Boolean {
    return name == "GLOBAL"
}

private fun List<ProxySelectorRepository.ProxyGroup>.filterGlobalProxySelectorModeGroups(): List<ProxySelectorRepository.ProxyGroup> {
    val groupsByName = associateBy { it.name }
    val globalGroup = groupsByName["GLOBAL"] ?: return this
    return buildList {
        add(globalGroup)
        globalGroup.selectedProxyGroupChain(groupsByName).forEach { groupName ->
            groupsByName[groupName]?.let(::add)
        }
    }
}

private fun ProxySelectorRepository.ProxyGroup.selectedProxyGroupChain(
    proxyGroupMap: Map<String, ProxySelectorRepository.ProxyGroup>,
    visitedGroups: Set<String> = emptySet()
): List<String> {
    if (name in visitedGroups) return emptyList()
    val selectedName = now?.takeIf { it.isNotBlank() } ?: return emptyList()
    val nestedGroup = proxyGroupMap[selectedName] ?: return emptyList()
    return listOf(nestedGroup.name) + nestedGroup.selectedProxyGroupChain(
        proxyGroupMap = proxyGroupMap,
        visitedGroups = visitedGroups + name
    )
}

private fun calculateProxySelectorGroupJumpTargets(
    groups: List<ProxySelectorRepository.ProxyGroup>,
    expandedGroups: List<String>,
    columns: Int,
    groupColumns: Int,
    groupByProvider: Boolean,
    collapsedProviderSections: Set<String>,
    nodeSortMode: ProxySelectorNodeSortMode,
    latencyOverrides: Map<ProxySelectorLatencyOverrideKey, Int>,
    proxyGroupMap: Map<String, ProxySelectorRepository.ProxyGroup>,
    proxyNodeMap: Map<String, ProxySelectorRepository.ProxyNode>,
    includeSearchResultGroups: Boolean,
    leadingItemCount: Int,
    extraTrailingItemCount: Int,
    nodeCountText: (Int) -> String,
    expandedLabel: String
): List<ProxySelectorGroupJumpTarget> {
    if (groups.isEmpty()) return emptyList()
    val groupsByName = groups.associateBy { it.name }
    val orderedNames = buildList {
        expandedGroups.asReversed().forEach { groupName ->
            if (groupsByName[groupName] != null && groupName !in this) {
                add(groupName)
            }
        }
        if (includeSearchResultGroups) {
            groups.forEach { group ->
                if (group.name !in this) {
                    add(group.name)
                }
            }
        }
    }
    return orderedNames.mapNotNull { groupName ->
        val group = groupsByName[groupName] ?: return@mapNotNull null
        val expanded = groupName in expandedGroups
        val itemIndex = findProxyGroupItemIndex(
            groups = groups,
            expandedGroups = expandedGroups,
            columns = columns,
            groupColumns = groupColumns,
            groupByProvider = groupByProvider,
            collapsedProviderSections = collapsedProviderSections,
            nodeSortMode = nodeSortMode,
            latencyOverrides = latencyOverrides,
            proxyGroupMap = proxyGroupMap,
            proxyNodeMap = proxyNodeMap,
            leadingItemCount = leadingItemCount,
            groupName = groupName
        )
        if (itemIndex < 0) return@mapNotNull null
        val summaryItems = buildList {
            add(group.type)
            group.now?.takeIf { it.isNotBlank() }?.let(::add)
            add(nodeCountText(group.proxies.size))
            if (expanded) add(expandedLabel)
        }
        ProxySelectorGroupJumpTarget(
            groupName = group.name,
            title = group.name,
            type = group.type,
            now = group.now,
            nodeCount = group.proxies.size,
            summary = summaryItems.joinToString(ProxySelectorTextSeparator),
            expanded = expanded,
            itemIndex = itemIndex,
            itemKey = groups.proxySelectorGroupRowItemKey(groupName, groupColumns),
            expectedTotalItems = groups.proxySelectorItemCount(
                expandedGroups = expandedGroups,
                columns = columns,
                groupColumns = groupColumns,
                groupByProvider = groupByProvider,
                collapsedProviderSections = collapsedProviderSections,
                nodeSortMode = nodeSortMode,
                latencyOverrides = latencyOverrides,
                proxyGroupMap = proxyGroupMap,
                proxyNodeMap = proxyNodeMap,
                leadingItemCount = leadingItemCount,
                extraTrailingItemCount = extraTrailingItemCount
            )
        )
    }
}

private fun isProxySelectorItemVisible(
    itemIndex: Int,
    visibleItemIndexes: List<Int>
): Boolean {
    if (visibleItemIndexes.isEmpty()) return true
    val visibleStart = visibleItemIndexes.minOrNull() ?: return true
    val visibleEnd = visibleItemIndexes.maxOrNull() ?: return true
    return itemIndex in visibleStart..visibleEnd
}

internal suspend fun LazyListState.animateLocateProxySelectorItem(
    itemIndex: Int,
    expectedItemKey: Any? = null,
    expectedTotalItems: Int? = null
) {
    if (!awaitProxySelectorTargetItem(itemIndex, expectedTotalItems)) return
    repeat(240) {
        if (!layoutInfo.isProxySelectorTargetReady(itemIndex, expectedTotalItems)) {
            withFrameNanos { }
            return@repeat
        }

        val targetVisible = layoutInfo.visibleProxySelectorTarget(itemIndex, expectedItemKey) != null
        val distance = layoutInfo.proxySelectorEstimatedDistanceToTarget(
            itemIndex = itemIndex,
            expectedItemKey = expectedItemKey
        ) ?: run {
            withFrameNanos { }
            return@repeat
        }
        if (abs(distance) <= 2f) return

        val step = proxySelectorLocateStep(
            distance = distance,
            targetVisible = targetVisible
        )
        val scrolled = scrollBy(step)
        withFrameNanos { }
        if (abs(scrolled) < 0.5f && abs(distance) > 2f) {
            return
        }
    }
}

private suspend fun LazyListState.awaitProxySelectorTargetItem(
    itemIndex: Int,
    expectedTotalItems: Int?
): Boolean {
    repeat(90) {
        if (layoutInfo.isProxySelectorTargetReady(itemIndex, expectedTotalItems)) {
            return true
        }
        withFrameNanos { }
    }
    return false
}

private fun proxySelectorLocateStep(
    distance: Float,
    targetVisible: Boolean
): Float {
    val magnitude = abs(distance)
    val rawStep = magnitude * if (targetVisible) 0.34f else 0.22f
    val minStep = if (targetVisible) 1f else 24f
    val maxStep = if (targetVisible) 180f else 920f
    val step = rawStep
        .coerceAtLeast(if (magnitude > minStep) minStep else magnitude)
        .coerceAtMost(maxStep)
        .coerceAtMost(magnitude)
    return if (distance >= 0f) step else -step
}

private fun androidx.compose.foundation.lazy.LazyListLayoutInfo.isProxySelectorTargetReady(
    itemIndex: Int,
    expectedTotalItems: Int?
): Boolean {
    val totalItems = totalItemsCount
    return totalItems > 0 &&
        itemIndex in 0 until totalItems &&
        (expectedTotalItems == null || totalItems == expectedTotalItems)
}

private fun androidx.compose.foundation.lazy.LazyListLayoutInfo.visibleProxySelectorTarget(
    itemIndex: Int,
    expectedItemKey: Any?
): androidx.compose.foundation.lazy.LazyListItemInfo? {
    return visibleItemsInfo.firstOrNull { item ->
        item.index == itemIndex && (expectedItemKey == null || item.key == expectedItemKey)
    }
}

private fun androidx.compose.foundation.lazy.LazyListLayoutInfo.proxySelectorEstimatedDistanceToTarget(
    itemIndex: Int,
    expectedItemKey: Any?
): Float? {
    val visibleItems = visibleItemsInfo
    if (visibleItems.isEmpty()) return null
    visibleProxySelectorTarget(itemIndex, expectedItemKey)?.let { target ->
        return (target.offset - safeVisibleTopOffset()).toFloat()
    }

    val first = visibleItems.first()
    val last = visibleItems.last()
    val averageItemSize = visibleItems
        .filter { it.size > 0 }
        .takeIf { it.isNotEmpty() }
        ?.let { items -> items.sumOf { it.size }.toFloat() / items.size.toFloat() }
        ?: 96f
    val targetOffset = safeVisibleTopOffset()
    return when {
        itemIndex < first.index -> {
            val itemsBeforeFirst = first.index - itemIndex
            first.offset - averageItemSize * itemsBeforeFirst - targetOffset
        }
        itemIndex > last.index -> {
            val itemsAfterLast = itemIndex - last.index - 1
            last.offset + last.size + averageItemSize * itemsAfterLast - targetOffset
        }
        else -> {
            val visibleItem = visibleItems.firstOrNull { it.index == itemIndex } ?: return null
            if (expectedItemKey != null && visibleItem.key != expectedItemKey) {
                null
            } else {
                (visibleItem.offset - targetOffset).toFloat()
            }
        }
    }
}

private fun androidx.compose.foundation.lazy.LazyListLayoutInfo.safeVisibleTopOffset(): Int {
    return maxOf(viewportStartOffset, 0) + 24
}

internal fun findProxyGroupItemIndex(
    groups: List<ProxySelectorRepository.ProxyGroup>,
    expandedGroups: List<String>,
    columns: Int,
    groupColumns: Int,
    groupByProvider: Boolean,
    collapsedProviderSections: Set<String>,
    nodeSortMode: ProxySelectorNodeSortMode,
    latencyOverrides: Map<ProxySelectorLatencyOverrideKey, Int>,
    proxyGroupMap: Map<String, ProxySelectorRepository.ProxyGroup>,
    proxyNodeMap: Map<String, ProxySelectorRepository.ProxyNode> = emptyMap(),
    leadingItemCount: Int,
    groupName: String
): Int {
    var itemIndex = leadingItemCount
    groups.chunked(groupColumns.coerceAtLeast(1)).forEach { groupRow ->
        if (groupRow.any { it.name == groupName }) {
            return itemIndex
        }
        val expandedGroup = groupRow.lastOpenedExpandedGroup(expandedGroups)
        itemIndex += if (expandedGroup != null) {
            val nodeItems = expandedGroup.proxies.proxySelectorNodeListItems(
                groupName = expandedGroup.name,
                groupByProvider = groupByProvider,
                collapsedProviderSections = collapsedProviderSections,
                columns = columns,
                nodeSortMode = nodeSortMode,
                proxyGroupMap = proxyGroupMap,
                proxyNodeMap = proxyNodeMap,
                latencyOverrides = latencyOverrides,
                groupTestUrl = null,
                preferGroupTestUrlForNestedGroups = false
            )
            2 + proxySelectorExpandedNodeTopSpacerCount(
                groupColumns = groupColumns,
                nodeItems = nodeItems
            ) + nodeItems.size
        } else {
            2
        }
    }
    return -1
}

internal fun List<ProxySelectorRepository.ProxyGroup>.proxySelectorItemCount(
    expandedGroups: List<String>,
    columns: Int,
    groupColumns: Int,
    groupByProvider: Boolean,
    collapsedProviderSections: Set<String>,
    nodeSortMode: ProxySelectorNodeSortMode,
    latencyOverrides: Map<ProxySelectorLatencyOverrideKey, Int>,
    proxyGroupMap: Map<String, ProxySelectorRepository.ProxyGroup>,
    proxyNodeMap: Map<String, ProxySelectorRepository.ProxyNode> = emptyMap(),
    leadingItemCount: Int,
    extraTrailingItemCount: Int
): Int {
    if (isEmpty()) return leadingItemCount
    var count = leadingItemCount
    chunked(groupColumns.coerceAtLeast(1)).forEach { groupRow ->
        count += 1
        val expandedGroup = groupRow.lastOpenedExpandedGroup(expandedGroups)
        if (expandedGroup != null) {
            val nodeItems = expandedGroup.proxies.proxySelectorNodeListItems(
                groupName = expandedGroup.name,
                groupByProvider = groupByProvider,
                collapsedProviderSections = collapsedProviderSections,
                columns = columns,
                nodeSortMode = nodeSortMode,
                proxyGroupMap = proxyGroupMap,
                proxyNodeMap = proxyNodeMap,
                latencyOverrides = latencyOverrides,
                groupTestUrl = null,
                preferGroupTestUrlForNestedGroups = false
            )
            count += proxySelectorExpandedNodeTopSpacerCount(
                groupColumns = groupColumns,
                nodeItems = nodeItems
            ) + nodeItems.size
        }
        count += 1
    }
    return count + extraTrailingItemCount
}

internal fun proxySelectorColumnCount(
    layoutMode: ProxySelectorLayoutMode,
    screenWidth: androidx.compose.ui.unit.Dp,
    horizontalPadding: androidx.compose.ui.unit.Dp
): Int {
    if (layoutMode == ProxySelectorLayoutMode.List) return 1
    return 2
}

internal fun proxySelectorGroupColumnCount(
    enabled: Boolean,
    screenWidth: androidx.compose.ui.unit.Dp,
    horizontalPadding: androidx.compose.ui.unit.Dp
): Int {
    if (!enabled) return 1
    return ((screenWidth - horizontalPadding) / 156.dp).toInt().coerceIn(1, 2)
}

private fun proxySelectorRowCount(nodeCount: Int, columns: Int): Int {
    val safeColumns = columns.coerceAtLeast(1)
    return (nodeCount + safeColumns - 1) / safeColumns
}

internal fun proxySelectorNodeRowColumns(
    nodesInRow: Int,
    configuredColumns: Int,
    rowCount: Int
): Int {
    val safeColumns = configuredColumns.coerceAtLeast(1)
    return if (rowCount == 1 && nodesInRow in 2 until safeColumns) {
        nodesInRow
    } else {
        safeColumns
    }
}

internal fun proxySelectorNodeCellWidth(
    maxWidth: Dp,
    horizontalPadding: Dp,
    itemSpacing: Dp,
    columns: Int
): Dp {
    val safeColumns = columns.coerceAtLeast(1)
    val availableWidth = maxWidth -
        horizontalPadding * 2f -
        itemSpacing * (safeColumns - 1).toFloat()
    return (availableWidth / safeColumns.toFloat()).coerceAtLeast(0.dp)
}

private fun proxySelectorExpandedNodeTopSpacerCount(
    groupColumns: Int,
    nodeItems: List<ProxySelectorNodeListItem>
): Int {
    return if (nodeItems.isNotEmpty()) 1 else 0
}

internal fun ProxySelectorUiState.withProxySelectorLatencyMeasurement(
    requestedName: String,
    resolvedName: String?,
    latencyMs: Int,
    testUrl: String?,
    proxyGroupMap: Map<String, ProxySelectorRepository.ProxyGroup> = emptyMap(),
    includeFailureMarker: Boolean = false
): ProxySelectorUiState {
    val latencyByName = buildMap {
        put(requestedName, latencyMs)
        resolvedName?.takeIf { it.isNotBlank() }?.let { put(it, latencyMs) }
    }
    return withProxySelectorLatencyMeasurements(
        latencyByName = latencyByName,
        testUrl = testUrl,
        proxyGroupMap = proxyGroupMap,
        includeFailureMarker = includeFailureMarker
    )
}

internal fun ProxySelectorUiState.withProxySelectorLatencyMeasurements(
    latencyByName: Map<String, Int>,
    testUrl: String?,
    proxyGroupMap: Map<String, ProxySelectorRepository.ProxyGroup> = emptyMap(),
    includeFailureMarker: Boolean = false
): ProxySelectorUiState {
    val validLatencyByName = latencyByName.filterValues { if (includeFailureMarker) it >= 0 else it > 0 }
    if (validLatencyByName.isEmpty()) return this
    return copy(
        error = null,
        groups = groups.withProxySelectorLatencyMeasurements(
            latencyByName = validLatencyByName,
            testUrl = testUrl,
            proxyGroupMap = proxyGroupMap,
            includeFailureMarker = includeFailureMarker
        ),
        proxyMap = proxyMap.withProxySelectorNodeLatencyMeasurements(
            latencyByName = validLatencyByName,
            testUrl = testUrl,
            proxyGroupMap = proxyGroupMap,
            includeFailureMarker = includeFailureMarker
        )
    )
}

internal fun List<ProxySelectorRepository.ProxyGroup>.withProxySelectorLatencyMeasurements(
    latencyByName: Map<String, Int>,
    testUrl: String?,
    proxyGroupMap: Map<String, ProxySelectorRepository.ProxyGroup> = emptyMap(),
    includeFailureMarker: Boolean = false
): List<ProxySelectorRepository.ProxyGroup> {
    val validLatencyByName = latencyByName.filterValues { if (includeFailureMarker) it >= 0 else it > 0 }
    if (isEmpty() || validLatencyByName.isEmpty()) return this
    val normalizedTestUrl = testUrl.normalizeProxySelectorTestUrl()
    val expandedLatencyByName = validLatencyByName.withNestedSelectedProxyLatencyAliases(proxyGroupMap)
    return map { group ->
        var changed = false
        val updatedProxies = group.proxies.map { node ->
            val latency = expandedLatencyByName[node.apiName]
                ?: expandedLatencyByName[node.name]
                ?: return@map node
            val updatedNode = node.withProxySelectorLatency(latency, normalizedTestUrl)
            if (updatedNode != node) {
                changed = true
            }
            updatedNode
        }
        if (changed) {
            group.copy(proxies = updatedProxies)
        } else {
            group
        }
    }
}

private fun Map<String, ProxySelectorRepository.ProxyNode>.withProxySelectorNodeLatencyMeasurements(
    latencyByName: Map<String, Int>,
    testUrl: String?,
    proxyGroupMap: Map<String, ProxySelectorRepository.ProxyGroup> = emptyMap(),
    includeFailureMarker: Boolean = false
): Map<String, ProxySelectorRepository.ProxyNode> {
    val validLatencyByName = latencyByName.filterValues { if (includeFailureMarker) it >= 0 else it > 0 }
    if (isEmpty() || validLatencyByName.isEmpty()) return this
    val normalizedTestUrl = testUrl.normalizeProxySelectorTestUrl()
    val expandedLatencyByName = validLatencyByName.withNestedSelectedProxyLatencyAliases(proxyGroupMap)
    return mapValues { (name, node) ->
        expandedLatencyByName[name]?.let { latency ->
            node.withProxySelectorLatency(latency, normalizedTestUrl)
        } ?: node
    }
}

private fun ProxySelectorRepository.ProxyNode.withProxySelectorLatency(
    latencyMs: Int,
    testUrl: String?
): ProxySelectorRepository.ProxyNode {
    return if (testUrl != null) {
        val updatedDelayByUrl = delayByUrl + (testUrl to latencyMs)
        if (updatedDelayByUrl == delayByUrl && delayMs == latencyMs) {
            this
        } else {
            copy(delayMs = latencyMs, delayByUrl = updatedDelayByUrl)
        }
    } else if (delayMs == latencyMs) {
        this
    } else {
        copy(delayMs = latencyMs)
    }
}

internal fun ProxySelectorRepository.ProxyGroup.proxySelectorMetrics(
    proxyGroupMap: Map<String, ProxySelectorRepository.ProxyGroup>,
    proxyNodeMap: Map<String, ProxySelectorRepository.ProxyNode> = emptyMap(),
    latencyOverrides: Map<ProxySelectorLatencyOverrideKey, Int>,
    testUrl: String?,
    preferGroupTestUrlForNestedGroups: Boolean = false
): ProxySelectorGroupMetrics {
    val selectedName = now?.takeIf { it.isNotBlank() }
    val selectedNode = selectedName?.let { name ->
        proxyNodeMap[name]
            ?: proxyGroupMap.findProxySelectorNode(name)
            ?: proxies.firstOrNull { it.apiName == name }
    }
    val selectedLatencyMs = selectedNode?.effectiveLatency(
        proxyGroupMap = proxyGroupMap,
        proxyNodeMap = proxyNodeMap,
        latencyOverrides = latencyOverrides,
        testUrl = testUrl,
        preferGroupTestUrlForNestedGroups = preferGroupTestUrlForNestedGroups
    )
    return ProxySelectorGroupMetrics(
        selectedName = selectedName,
        selectedLatencyMs = selectedLatencyMs,
        measuredCount = proxies.count {
            it.effectiveLatency(
                proxyGroupMap = proxyGroupMap,
                proxyNodeMap = proxyNodeMap,
                latencyOverrides = latencyOverrides,
                testUrl = testUrl,
                preferGroupTestUrlForNestedGroups = preferGroupTestUrlForNestedGroups
            )?.let { latency -> latency > 0 } == true
        },
        totalCount = proxies.size
    )
}

internal fun ProxySelectorRepository.ProxyNode.effectiveLatency(
    proxyGroupMap: Map<String, ProxySelectorRepository.ProxyGroup>,
    proxyNodeMap: Map<String, ProxySelectorRepository.ProxyNode> = emptyMap(),
    latencyOverrides: Map<ProxySelectorLatencyOverrideKey, Int>,
    testUrl: String? = null,
    preferGroupTestUrlForNestedGroups: Boolean = false,
    visitedGroups: Set<String> = emptySet()
): Int? {
    val identityName = apiName
    val normalizedTestUrl = testUrl.normalizeProxySelectorTestUrl()
    val nestedGroup = proxyGroupMap[identityName]
    if (proxyNodeMap.isNotEmpty() && identityName !in visitedGroups) {
        val target = resolveProxySelectorNowTarget(
            name = identityName,
            proxyGroupMap = proxyGroupMap,
            proxyNodeMap = proxyNodeMap,
            visitedGroups = visitedGroups
        )
        if (target != null && (target.node.apiName != identityName || nestedGroup != null)) {
            val urls = normalizedTestUrl?.let(::listOf).orEmpty()
            return target.node.proxySelectorLatencyFromSources(latencyOverrides, urls)
        }
    }
    val ownGroupTestUrl = nestedGroup?.testUrl.normalizeProxySelectorTestUrl()
    val ownLatencyUrls = proxySelectorLatencyUrlPriority(
        contextUrl = normalizedTestUrl,
        nestedGroupUrl = ownGroupTestUrl,
        automaticResolvedUrl = null,
        nestedGroupIsAutomatic = nestedGroup?.automatic == true,
        preferGroupTestUrlForNestedGroups = preferGroupTestUrlForNestedGroups
    )

    if (nestedGroup != null && identityName !in visitedGroups) {
        resolveProxySelectorNowTarget(
            name = identityName,
            proxyGroupMap = proxyGroupMap,
            proxyNodeMap = proxyNodeMap,
            visitedGroups = visitedGroups
        )?.takeIf { it.node.apiName != identityName }
            ?.let { target ->
                val urls = proxySelectorLatencyUrlPriority(
                    contextUrl = normalizedTestUrl,
                    nestedGroupUrl = ownGroupTestUrl,
                    automaticResolvedUrl = target.automaticGroupTestUrl,
                    nestedGroupIsAutomatic = nestedGroup.automatic,
                    preferGroupTestUrlForNestedGroups = preferGroupTestUrlForNestedGroups
                )
                target.node.proxySelectorLatencyFromSources(latencyOverrides, urls)
            }
            ?.let { return it }
    }

    proxySelectorLatencyFromSources(
        latencyOverrides = latencyOverrides,
        urls = ownLatencyUrls
    )?.let { return it }

    if (nestedGroup != null) {
        if (identityName !in visitedGroups) {
            val nestedSelectedNode = nestedGroup.now?.takeIf { it.isNotBlank() }?.let { selectedName ->
                nestedGroup.proxies.firstOrNull { it.apiName == selectedName }
            }
            if (nestedSelectedNode != null) {
                val nestedTestUrl = normalizedTestUrl ?: ownGroupTestUrl
                nestedSelectedNode.effectiveLatency(
                    proxyGroupMap = proxyGroupMap,
                    proxyNodeMap = proxyNodeMap,
                    latencyOverrides = latencyOverrides,
                    testUrl = nestedTestUrl,
                    preferGroupTestUrlForNestedGroups = false,
                    visitedGroups = visitedGroups + identityName
                )?.let { return it }
            }
        }
    }

    return null
}

private data class ProxySelectorResolvedNowTarget(
    val node: ProxySelectorRepository.ProxyNode,
    val automaticGroupTestUrl: String?
)

private fun ProxySelectorRepository.ProxyNode.proxySelectorLatencyFromSources(
    latencyOverrides: Map<ProxySelectorLatencyOverrideKey, Int>,
    urls: List<String>
): Int? {
    proxySelectorLatencyOverrideFromSources(latencyOverrides, urls)?.let { return it }
    urls.forEach { url ->
        delayByUrl[url]?.takeIf { it > 0 }?.let { return it }
    }
    return delayMs?.takeIf { it > 0 }
}

private fun ProxySelectorRepository.ProxyNode.proxySelectorLatencyOverrideFromSources(
    latencyOverrides: Map<ProxySelectorLatencyOverrideKey, Int>,
    urls: List<String>
): Int? {
    urls.forEach { url ->
        latencyOverrides.proxySelectorLatency(apiName, url)?.let { return it }
        latencyOverrides.proxySelectorLatency(name, url)?.let { return it }
    }
    return latencyOverrides.proxySelectorLatency(apiName, null)
        ?: latencyOverrides.proxySelectorLatency(name, null)
}

private fun proxySelectorLatencyUrlPriority(
    contextUrl: String?,
    nestedGroupUrl: String?,
    automaticResolvedUrl: String?,
    nestedGroupIsAutomatic: Boolean,
    preferGroupTestUrlForNestedGroups: Boolean
): List<String> {
    return buildList {
        fun addUrl(value: String?) {
            val normalized = value.normalizeProxySelectorTestUrl() ?: return
            if (normalized !in this) add(normalized)
        }
        addUrl(automaticResolvedUrl)
        if (nestedGroupIsAutomatic) {
            addUrl(nestedGroupUrl)
        }
        if (preferGroupTestUrlForNestedGroups) {
            addUrl(contextUrl)
        }
        addUrl(contextUrl)
        if (!nestedGroupIsAutomatic) {
            addUrl(nestedGroupUrl)
        }
    }
}

private fun resolveProxySelectorNowTarget(
    name: String,
    proxyGroupMap: Map<String, ProxySelectorRepository.ProxyGroup>,
    proxyNodeMap: Map<String, ProxySelectorRepository.ProxyNode> = emptyMap(),
    visitedGroups: Set<String> = emptySet()
): ProxySelectorResolvedNowTarget? {
    if (name.isBlank()) return null
    val visited = visitedGroups.toMutableSet()
    var currentName = name
    var currentNode = proxyNodeMap[currentName] ?: proxyGroupMap.findProxySelectorNode(currentName)
    var automaticGroupTestUrl: String? = null
    while (visited.add(currentName)) {
        val group = proxyGroupMap[currentName] ?: break
        if (group.automatic) {
            automaticGroupTestUrl = group.testUrl.normalizeProxySelectorTestUrl()
                ?: automaticGroupTestUrl
        }
        val selectedName = currentNode?.now?.takeIf { it.isNotBlank() }
            ?: group.now?.takeIf { it.isNotBlank() }
            ?: break
        if (selectedName == currentName) break
        val nextNode = proxyNodeMap[selectedName]
            ?: group.proxies.firstOrNull { it.apiName == selectedName }
            ?: proxyGroupMap.findProxySelectorNode(selectedName)
            ?: break
        currentNode = nextNode
        currentName = selectedName
    }
    val node = currentNode
        ?: proxyNodeMap[currentName]
        ?: proxyGroupMap.findProxySelectorNode(currentName)
        ?: return null
    return ProxySelectorResolvedNowTarget(
        node = node,
        automaticGroupTestUrl = automaticGroupTestUrl
    )
}

private fun Map<String, ProxySelectorRepository.ProxyGroup>.findProxySelectorNode(
    name: String
): ProxySelectorRepository.ProxyNode? {
    return values.asSequence()
        .flatMap { it.proxies.asSequence() }
        .firstOrNull { it.apiName == name }
}

internal fun ProxySelectorRepository.ProxyNode.effectiveIpv6Available(
    proxyGroupMap: Map<String, ProxySelectorRepository.ProxyGroup>,
    ipv6Overrides: Map<String, Boolean>
): Boolean? {
    val identityName = apiName
    val nestedGroup = proxyGroupMap[identityName]

    ipv6Overrides[identityName]?.let { return it }
    if (name != identityName) {
        ipv6Overrides[name]?.let { return it }
    }

    if (nestedGroup != null) {
        val nestedSelectedNode = nestedGroup.now?.takeIf { it.isNotBlank() }?.let { selectedName ->
            nestedGroup.proxies.firstOrNull { it.apiName == selectedName }
        }
        if (nestedSelectedNode != null) {
            nestedSelectedNode.effectiveIpv6Available(
                proxyGroupMap = proxyGroupMap,
                ipv6Overrides = ipv6Overrides
            )?.let { return it }
        }
    }

    return ipv6Available
}

private fun ProxySelectorRepository.ProxyNode.proxySelectorSortLatency(
    proxyGroupMap: Map<String, ProxySelectorRepository.ProxyGroup>,
    proxyNodeMap: Map<String, ProxySelectorRepository.ProxyNode>,
    latencyOverrides: Map<ProxySelectorLatencyOverrideKey, Int>,
    groupTestUrl: String?,
    preferGroupTestUrlForNestedGroups: Boolean
): Int {
    return effectiveLatency(
        proxyGroupMap = proxyGroupMap,
        proxyNodeMap = proxyNodeMap,
        latencyOverrides = latencyOverrides,
        testUrl = groupTestUrl,
        preferGroupTestUrlForNestedGroups = preferGroupTestUrlForNestedGroups
    )?.takeIf { it > 0 } ?: Int.MAX_VALUE
}

internal fun ProxySelectorRepository.ProxyNode.proxySelectorNodeTestUrl(
    groupTestUrl: String?,
    proxyGroupMap: Map<String, ProxySelectorRepository.ProxyGroup>
): String? {
    return groupTestUrl.normalizeProxySelectorTestUrl()
        ?: proxyGroupMap[apiName]?.testUrl.normalizeProxySelectorTestUrl()
}

private fun String?.normalizeProxySelectorTestUrl(): String? {
    return this?.trim()?.ifBlank { null }
}

internal fun Map<ProxySelectorLatencyOverrideKey, Int>.withProxySelectorLatencyMeasurement(
    requestedName: String,
    resolvedName: String?,
    latencyMs: Int,
    testUrl: String?,
    proxyGroupMap: Map<String, ProxySelectorRepository.ProxyGroup> = emptyMap(),
    includeFailureMarker: Boolean = false
): Map<ProxySelectorLatencyOverrideKey, Int> {
    val latencyByName = buildMap {
        put(requestedName, latencyMs)
        resolvedName?.takeIf { it.isNotBlank() }?.let { put(it, latencyMs) }
    }
    return withProxySelectorLatencyMeasurements(
        latencyByName = latencyByName,
        testUrl = testUrl,
        proxyGroupMap = proxyGroupMap,
        includeFailureMarker = includeFailureMarker
    )
}

internal fun Map<ProxySelectorLatencyOverrideKey, Int>.withProxySelectorLatencyMeasurements(
    latencyByName: Map<String, Int>,
    testUrl: String?,
    proxyGroupMap: Map<String, ProxySelectorRepository.ProxyGroup> = emptyMap(),
    includeFailureMarker: Boolean = false
): Map<ProxySelectorLatencyOverrideKey, Int> {
    val validLatencyByName = latencyByName.filterValues { if (includeFailureMarker) it >= 0 else it > 0 }
    if (validLatencyByName.isEmpty()) return this
    val normalizedTestUrl = testUrl.normalizeProxySelectorTestUrl()
    val expandedLatencyByName = validLatencyByName.withNestedSelectedProxyLatencyAliases(proxyGroupMap)
    return buildMap {
        putAll(this@withProxySelectorLatencyMeasurements)
        expandedLatencyByName.forEach { (name, latencyMs) ->
            val key = ProxySelectorLatencyOverrideKey(name, normalizedTestUrl)
            remove(key)
            put(key, latencyMs)
            val fallbackKey = ProxySelectorLatencyOverrideKey(name, null)
            remove(fallbackKey)
            put(fallbackKey, latencyMs)
        }
    }
}

private fun Map<String, Int>.withNestedSelectedProxyLatencyAliases(
    proxyGroupMap: Map<String, ProxySelectorRepository.ProxyGroup>
): Map<String, Int> {
    if (isEmpty() || proxyGroupMap.isEmpty()) return this
    return buildMap {
        this@withNestedSelectedProxyLatencyAliases.forEach { (name, latencyMs) ->
            proxySelectorLatencyAliasNames(name, proxyGroupMap).forEach { aliasName ->
                put(aliasName, latencyMs)
            }
        }
    }
}

private fun proxySelectorLatencyAliasNames(
    name: String,
    proxyGroupMap: Map<String, ProxySelectorRepository.ProxyGroup>
): Set<String> {
    if (name.isBlank()) return emptySet()
    if (proxyGroupMap.isEmpty()) return setOf(name)
    val aliases = linkedSetOf(name)
    var changed: Boolean
    do {
        changed = false
        proxyGroupMap.keys.forEach { groupName ->
            val selectedPath = proxySelectorSelectedPathNames(groupName, proxyGroupMap)
            if (selectedPath.any { it in aliases }) {
                selectedPath.forEach { pathName ->
                    if (aliases.add(pathName)) {
                        changed = true
                    }
                }
            }
        }
    } while (changed)
    return aliases
}

private fun proxySelectorSelectedPathNames(
    groupName: String,
    proxyGroupMap: Map<String, ProxySelectorRepository.ProxyGroup>,
    visitedGroups: Set<String> = emptySet()
): List<String> {
    if (groupName in visitedGroups) return listOf(groupName)
    val group = proxyGroupMap[groupName] ?: return listOf(groupName)
    val selectedName = group.now?.takeIf { it.isNotBlank() } ?: return listOf(groupName)
    val nestedPath = if (selectedName != groupName && selectedName in proxyGroupMap) {
        proxySelectorSelectedPathNames(
            groupName = selectedName,
            proxyGroupMap = proxyGroupMap,
            visitedGroups = visitedGroups + groupName
        )
    } else {
        listOf(selectedName)
    }
    return listOf(groupName) + nestedPath
}

internal fun Map<String, Boolean>.withNestedSelectedProxyIpv6Aliases(
    proxyGroupMap: Map<String, ProxySelectorRepository.ProxyGroup>
): Map<String, Boolean> {
    if (isEmpty() || proxyGroupMap.isEmpty()) return this
    val parentsByChild = buildMap<String, LinkedHashSet<String>> {
        proxyGroupMap.values.forEach { group ->
            group.proxies.forEach { proxy ->
                getOrPut(proxy.apiName) { linkedSetOf() }.add(group.name)
            }
        }
    }
    fun selectedAliasChain(name: String): List<String> {
        return proxyGroupMap[name]?.selectedProxyAliasChain(proxyGroupMap).orEmpty()
    }
    return buildMap {
        this@withNestedSelectedProxyIpv6Aliases.forEach { (name, available) ->
            val queue = ArrayDeque<String>()
            val visited = linkedSetOf<String>()
            queue.add(name)
            selectedAliasChain(name).forEach(queue::add)
            while (queue.isNotEmpty()) {
                val current = queue.removeFirst()
                if (!visited.add(current)) continue
                put(current, available)
                selectedAliasChain(current).forEach { aliasName ->
                    if (aliasName !in visited) {
                        queue.add(aliasName)
                    }
                }
                parentsByChild[current].orEmpty().forEach { parentName ->
                    val parentAliasChain = selectedAliasChain(parentName)
                    if (current in parentAliasChain) {
                        queue.add(parentName)
                    }
                }
            }
        }
    }
}

private fun ProxySelectorRepository.ProxyGroup.selectedProxyAliasChain(
    proxyGroupMap: Map<String, ProxySelectorRepository.ProxyGroup>,
    visitedGroups: Set<String> = emptySet()
): List<String> {
    return proxySelectorSelectedPathNames(
        groupName = name,
        proxyGroupMap = proxyGroupMap,
        visitedGroups = visitedGroups
    ).drop(1)
}

private fun Map<ProxySelectorLatencyOverrideKey, Int>.proxySelectorLatency(
    proxyName: String,
    testUrl: String?
): Int? {
    return this[ProxySelectorLatencyOverrideKey(proxyName, testUrl)]?.takeIf { it >= 0 }
}

private fun Map<ProxySelectorLatencyOverrideKey, Int>.proxySelectorAnyLatency(
    proxyName: String
): Int? {
    return entries.lastOrNull { it.key.proxyName == proxyName && it.value > 0 }?.value
}

internal fun <T> Map<String, T>.withoutProxySelectorGroupOverrides(
    groupName: String,
    proxyGroupMap: Map<String, ProxySelectorRepository.ProxyGroup>
): Map<String, T> {
    val keysToRemove = collectProxySelectorGroupOverrideKeys(groupName, proxyGroupMap)
    if (keysToRemove.isEmpty()) return this
    return filterKeys { key -> key !in keysToRemove }
}

private fun collectProxySelectorGroupOverrideKeys(
    groupName: String,
    proxyGroupMap: Map<String, ProxySelectorRepository.ProxyGroup>,
    visitedGroups: Set<String> = emptySet()
): Set<String> {
    if (groupName in visitedGroups) return emptySet()
    val group = proxyGroupMap[groupName] ?: return setOf(groupName)
    return buildSet {
        add(groupName)
        group.proxies.forEach { node ->
            add(node.name)
            add(node.apiName)
            addAll(
                collectProxySelectorGroupOverrideKeys(
                    groupName = node.apiName,
                    proxyGroupMap = proxyGroupMap,
                    visitedGroups = visitedGroups + groupName
                )
            )
        }
    }
}

internal fun Map<ProxySelectorLatencyOverrideKey, Int>.withoutProxySelectorGroupLatencyOverrides(
    groupName: String,
    proxyGroupMap: Map<String, ProxySelectorRepository.ProxyGroup>
): Map<ProxySelectorLatencyOverrideKey, Int> {
    val keysToRemove = collectProxySelectorGroupOverrideKeys(groupName, proxyGroupMap)
    if (keysToRemove.isEmpty()) return this
    return filterKeys { key -> key.proxyName !in keysToRemove }
}

internal fun Map<ProxySelectorLatencyOverrideKey, Int>.withoutProxySelectorLatencyForNames(
    names: Set<String>
): Map<ProxySelectorLatencyOverrideKey, Int> {
    if (names.isEmpty()) return this
    return filterKeys { key -> key.proxyName !in names }
}

internal fun collectProxySelectorAncestorGroupNames(
    groupName: String,
    proxyGroupMap: Map<String, ProxySelectorRepository.ProxyGroup>,
    visitedGroups: Set<String> = emptySet()
): Set<String> {
    if (groupName in visitedGroups) return emptySet()
    val parentNames = proxyGroupMap.values.asSequence()
        .filter { group -> group.proxies.any { proxy -> proxy.apiName == groupName } }
        .map { it.name }
        .toList()
    if (parentNames.isEmpty()) return emptySet()
    return buildSet {
        parentNames.forEach { parentName ->
            add(parentName)
            addAll(
                collectProxySelectorAncestorGroupNames(
                    groupName = parentName,
                    proxyGroupMap = proxyGroupMap,
                    visitedGroups = visitedGroups + groupName
                )
            )
        }
    }
}


internal fun List<String>.toggleProxySelectorGroup(
    groupName: String,
    groups: List<ProxySelectorRepository.ProxyGroup>,
    columns: Int,
    collapsePrevious: Boolean = false
): List<String> {
    if (contains(groupName)) {
        return filterNot { it == groupName }
    }
    return openProxySelectorGroup(
        groupName = groupName,
        groups = groups,
        columns = columns,
        collapsePrevious = collapsePrevious
    )
}

internal fun List<String>.openProxySelectorGroup(
    groupName: String,
    groups: List<ProxySelectorRepository.ProxyGroup>,
    columns: Int,
    collapsePrevious: Boolean = false
): List<String> {
    if (collapsePrevious) {
        return listOf(groupName)
    }
    val rowNames = groups.proxySelectorGroupRowNames(
        groupName = groupName,
        columns = columns
    )
    return filterNot { it in rowNames } + groupName
}

internal fun List<String>.ensureSingleExpandedProxySelectorGroupPerRow(
    groups: List<ProxySelectorRepository.ProxyGroup>,
    columns: Int
): List<String> {
    val safeColumns = columns.coerceAtLeast(1)
    val groupNames = groups.map { it.name }.toSet()
    val result = filter { it in groupNames }.toMutableList()
    groups.chunked(safeColumns).forEach { row ->
        val rowNames = row.map { it.name }.toSet()
        val expandedInRow = result.filter { it in rowNames }
        if (expandedInRow.size > 1) {
            result.removeAll(expandedInRow.dropLast(1).toSet())
        }
    }
    return result
}

private fun List<ProxySelectorRepository.ProxyGroup>.proxySelectorGroupRowNames(
    groupName: String,
    columns: Int
): Set<String> {
    val safeColumns = columns.coerceAtLeast(1)
    val groupIndex = indexOfFirst { it.name == groupName }
    if (groupIndex < 0) return setOf(groupName)
    val rowStart = groupIndex / safeColumns * safeColumns
    return subList(rowStart, minOf(rowStart + safeColumns, size)).map { it.name }.toSet()
}

internal fun List<ProxySelectorRepository.ProxyGroup>.lastOpenedExpandedGroup(
    expandedGroups: List<String>
): ProxySelectorRepository.ProxyGroup? {
    if (isEmpty() || expandedGroups.isEmpty()) return null
    val groupsByName = associateBy { it.name }
    return expandedGroups.asReversed().firstNotNullOfOrNull { groupsByName[it] }
}

internal fun proxySelectorGroupRowItemKey(
    groups: List<ProxySelectorRepository.ProxyGroup>
): String {
    return "group-row:${groups.joinToString("|") { it.name }}"
}

internal fun List<ProxySelectorRepository.ProxyGroup>.proxySelectorGroupRowItemKey(
    groupName: String,
    columns: Int
): String {
    val groupIndex = indexOfFirst { it.name == groupName }
    if (groupIndex < 0) return proxySelectorGroupRowItemKey(emptyList())
    val safeColumns = columns.coerceAtLeast(1)
    val rowStart = groupIndex / safeColumns * safeColumns
    val rowEnd = minOf(rowStart + safeColumns, size)
    return proxySelectorGroupRowItemKey(subList(rowStart, rowEnd))
}

internal fun proxySelectorGroupRowSpacerItemKey(
    rowIndex: Int,
    groups: List<ProxySelectorRepository.ProxyGroup>
): String {
    return "group-row:$rowIndex:${groups.joinToString("|") { it.name }}:spacer"
}

internal fun proxySelectorExpandedGroupTopSpacerItemKey(groupName: String): String {
    return "group:$groupName:expanded-spacer"
}

private fun proxySelectorProviderHeaderItemKey(
    groupName: String,
    sectionIndex: Int,
    providerName: String
): String {
    return "group:$groupName:provider:$sectionIndex:$providerName"
}

internal fun proxySelectorProviderSectionCollapseKey(
    groupName: String,
    providerName: String
): String {
    return "${groupName.length}:$groupName$providerName"
}

private fun proxySelectorNodeRowItemKey(
    groupName: String,
    sectionIndex: Int,
    rowIndex: Int
): String {
    return "group:$groupName:section:$sectionIndex:row:$rowIndex"
}

internal fun normalizeProxyIconUri(icon: String?): String? {
    return proxyIconUriOrNull(icon)
}

internal fun String?.hasProxyIcon(): Boolean = normalizeProxyIconUri(this) != null


@Composable
internal fun proxySelectorErrorLabel(error: String): String {
    return when {
        error == "settings" -> stringResource(R.string.proxy_selector_error_settings)
        error == "bin_name" -> stringResource(R.string.proxy_selector_error_bin_name)
        error == "external-controller" -> stringResource(R.string.proxy_selector_error_external_controller)
        error == "unsupported" -> stringResource(R.string.proxy_selector_error_unsupported)
        error.startsWith("name_") -> stringResource(R.string.proxy_selector_error_active_config)
        error.startsWith("http_401") || error.startsWith("http_403") ->
            stringResource(R.string.proxy_selector_error_secret)
        error.startsWith("http_") -> stringResource(R.string.proxy_selector_error_http, error.removePrefix("http_"))
        else -> stringResource(R.string.proxy_selector_error_network)
    }
}

internal fun ProxySelectorRepository.ProxyNode.transportText(
    ipv6Available: Boolean?
): String {
    val items = buildList {
        if (udp == true) add("UDP")
        if (ipv6Available == true) add("IPv6")
    }
    return items.joinToString(ProxySelectorTextSeparator).ifBlank { " " }
}

@Composable
internal fun ProxySelectorRepository.TrafficMode.label(): String = apiValue

@Composable
private fun ProxySelectorRepository.SubscriptionInfo.summaryText(): String {
    return stringResource(
        R.string.proxy_selector_subscription_summary,
        formatBytes(upload),
        formatBytes(download),
        formatBytes(total),
        expire?.toString() ?: "--"
    )
}

private fun formatBytes(value: Long?): String {
    if (value == null || value < 0L) return "--"
    if (value < 1024L) return "$value B"
    val units = listOf("KB", "MB", "GB", "TB", "PB")
    var size = value.toDouble()
    var unitIndex = -1
    while (size >= 1024.0 && unitIndex < units.lastIndex) {
        size /= 1024.0
        unitIndex++
    }
    return String.format(Locale.US, "%.1f %s", size, units[unitIndex.coerceAtLeast(0)])
}
