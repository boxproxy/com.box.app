package com.box.app.ui.screen.home

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.add
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeFlexibleTopAppBar
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.box.app.R
import com.box.app.data.backend.AppManagementRepository
import com.box.app.data.backend.HomeNetSpeedRepository
import com.box.app.data.backend.HomeSubscriptionRepository
import com.box.app.data.backend.ProxySelectorRepository
import com.box.app.ui.component.ApiLinkedPage
import com.box.app.ui.component.ApiConfigRevealKeys
import com.box.app.ui.component.material.ApiConfigMaterialValueRow
import com.box.app.ui.component.miuix.ApiConfigMiuixValueRow
import com.box.app.ui.theme.LocalEnableBlur
import com.box.app.ui.util.miuixTopBarProgressiveBlur
import com.box.app.ui.util.miuixBlurSource
import com.box.app.ui.util.rememberMiuixBlurBackdrop
import com.patrykandpatrick.vico.compose.cartesian.CartesianChartHost
import com.patrykandpatrick.vico.compose.cartesian.CartesianDrawingContext
import com.patrykandpatrick.vico.compose.cartesian.AutoScrollCondition
import com.patrykandpatrick.vico.compose.cartesian.Scroll
import com.patrykandpatrick.vico.compose.cartesian.data.CartesianChartModelProducer
import com.patrykandpatrick.vico.compose.cartesian.data.CartesianLayerRangeProvider
import com.patrykandpatrick.vico.compose.cartesian.data.lineModel
import com.patrykandpatrick.vico.compose.cartesian.marker.DefaultCartesianMarker
import com.patrykandpatrick.vico.compose.cartesian.marker.LineCartesianLayerMarkerTarget
import com.patrykandpatrick.vico.compose.cartesian.axis.rememberAxisGuidelineComponent
import com.patrykandpatrick.vico.compose.cartesian.layer.LineCartesianLayer
import com.patrykandpatrick.vico.compose.cartesian.layer.rememberLine
import com.patrykandpatrick.vico.compose.cartesian.layer.rememberLineCartesianLayer
import com.patrykandpatrick.vico.compose.cartesian.rememberCartesianChart
import com.patrykandpatrick.vico.compose.cartesian.rememberVicoScrollState
import com.patrykandpatrick.vico.compose.common.Fill
import com.patrykandpatrick.vico.compose.common.Insets
import com.patrykandpatrick.vico.compose.common.LayeredComponent
import com.patrykandpatrick.vico.compose.common.Position
import com.patrykandpatrick.vico.compose.common.ProvideVicoTheme
import com.patrykandpatrick.vico.compose.common.component.Component
import com.patrykandpatrick.vico.compose.common.component.LineComponent
import com.patrykandpatrick.vico.compose.common.component.ShapeComponent
import com.patrykandpatrick.vico.compose.common.component.TextComponent
import com.patrykandpatrick.vico.compose.common.component.rememberShapeComponent
import com.patrykandpatrick.vico.compose.common.component.rememberTextComponent
import com.patrykandpatrick.vico.compose.common.VicoTheme
import kotlin.math.ceil
import kotlin.math.abs
import kotlin.math.min
import kotlinx.coroutines.launch
import java.util.Locale
import com.box.app.ui.component.miuix.MiuixCard
import top.yukonga.miuix.kmp.basic.InputField
import top.yukonga.miuix.kmp.basic.Icon as MiuixIcon
import top.yukonga.miuix.kmp.basic.IconButton as MiuixIconButton
import top.yukonga.miuix.kmp.basic.InfiniteProgressIndicator
import top.yukonga.miuix.kmp.basic.LinearProgressIndicator as MiuixLinearProgressIndicator
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.ProgressIndicatorDefaults as MiuixProgressIndicatorDefaults
import top.yukonga.miuix.kmp.basic.Scaffold as MiuixScaffold
import top.yukonga.miuix.kmp.basic.Text as MiuixText
import top.yukonga.miuix.kmp.basic.TopAppBar as MiuixTopAppBar
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Link
import top.yukonga.miuix.kmp.icon.extended.Refresh
import top.yukonga.miuix.kmp.icon.extended.Search
import top.yukonga.miuix.kmp.icon.extended.Settings
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.overScrollVertical
import top.yukonga.miuix.kmp.utils.scrollEndHaptic


@Composable
internal fun buildModeDetailTitle(
    baseTitleResId: Int,
    useApiMode: Boolean
): String {
    val mode = if (useApiMode) {
        stringResource(R.string.subscription_detail_mode_api)
    } else {
        stringResource(R.string.subscription_detail_mode_local)
    }
    return stringResource(
        R.string.subscription_detail_title_format,
        stringResource(baseTitleResId),
        mode
    )
}

@Composable
internal fun apiStatusErrorText(
    apiStatus: HomeApiConfigDisplayState
): String = when (apiStatus.error) {
    "settings" -> stringResource(R.string.home_api_config_error_settings)
    "service-stopped" -> stringResource(R.string.home_api_config_error_service_stopped)
    "external-controller" -> stringResource(R.string.home_api_config_error_external_controller)
    "connections", "traffic", "providers" -> stringResource(R.string.home_api_config_error_connections)
    else -> stringResource(R.string.home_api_config_error_generic)
}

internal data class HomeApiConfigDisplayState(
    val loading: Boolean,
    val available: Boolean,
    val endpointText: String,
    val secret: String?,
    val error: String?
)

internal fun HomeNetSpeedRepository.ApiStatus.toDisplayState(): HomeApiConfigDisplayState {
    return HomeApiConfigDisplayState(
        loading = loading,
        available = available,
        endpointText = endpointText,
        secret = secret,
        error = error
    )
}

internal fun HomeSubscriptionRepository.ApiStatus.toDisplayState(): HomeApiConfigDisplayState {
    return HomeApiConfigDisplayState(
        loading = loading,
        available = available,
        endpointText = endpointText,
        secret = secret,
        error = error
    )
}

@Composable
internal fun apiPanelUnavailableTitle(): String {
    return stringResource(R.string.api_panel_unavailable_title)
}

@Composable
internal fun apiPanelUnavailableHint(): String {
    return stringResource(R.string.api_panel_unavailable_hint)
}

@Composable
internal fun rememberNetSpeedDetailSearchState(
    query: String,
    apiStatus: HomeNetSpeedRepository.ApiStatus
): NetSpeedDetailSearchState {
    val normalizedQuery = query.trim()
    if (normalizedQuery.isBlank()) {
        return NetSpeedDetailSearchState(
            showApiConfig = true,
            showTotalTraffic = true,
            showUploadMetric = true,
            showDownloadMetric = true,
            showTrend = true
        )
    }

    val apiConfigTitle = stringResource(R.string.home_api_config_title)
    val endpointLabel = stringResource(R.string.home_api_config_endpoint)
    val secretLabel = stringResource(R.string.home_api_config_secret)
    val totalTrafficTitle = stringResource(R.string.home_net_speed_total_traffic)
    val uploadLabel = stringResource(R.string.home_net_speed_upload)
    val downloadLabel = stringResource(R.string.home_net_speed_download)
    val currentLabel = stringResource(R.string.net_speed_metric_current)
    val trendTitle = stringResource(R.string.net_speed_chart_title)
    val trendSubtitle = stringResource(R.string.net_speed_chart_subtitle)

    fun matches(vararg candidates: String): Boolean {
        return candidates.any { it.contains(normalizedQuery, ignoreCase = true) }
    }

    return NetSpeedDetailSearchState(
        showApiConfig = matches(
            apiConfigTitle,
            endpointLabel,
            secretLabel,
            apiStatus.endpointText,
            apiStatus.secretText
        ),
        showTotalTraffic = matches(totalTrafficTitle, uploadLabel, downloadLabel),
        showUploadMetric = matches(uploadLabel, currentLabel),
        showDownloadMetric = matches(downloadLabel, currentLabel),
        showTrend = matches(trendTitle, trendSubtitle, uploadLabel, downloadLabel)
    )
}

internal data class NetSpeedDetailSearchState(
    val showApiConfig: Boolean,
    val showTotalTraffic: Boolean,
    val showUploadMetric: Boolean,
    val showDownloadMetric: Boolean,
    val showTrend: Boolean
) {
    val hasResults: Boolean
        get() = showApiConfig || showTotalTraffic || showUploadMetric || showDownloadMetric || showTrend
}

internal enum class NetSpeedConnectionSortMode {
    Host,
    Rule,
    Type,
    ConnectedAt,
    Download,
    Upload,
    DownloadSpeed,
    UploadSpeed,
    SourceIp
}

internal fun loadNetSpeedConnectionSortMode(context: Context): NetSpeedConnectionSortMode {
    val value = context.getSharedPreferences(NET_SPEED_CONNECTION_PREFS_NAME, Context.MODE_PRIVATE)
        .getString(NET_SPEED_CONNECTION_SORT_MODE_KEY, NetSpeedConnectionSortMode.Host.name)
    return NetSpeedConnectionSortMode.entries.firstOrNull { it.name == value } ?: NetSpeedConnectionSortMode.Host
}

internal fun saveNetSpeedConnectionSortMode(
    context: Context,
    mode: NetSpeedConnectionSortMode
) {
    context.getSharedPreferences(NET_SPEED_CONNECTION_PREFS_NAME, Context.MODE_PRIVATE)
        .edit()
        .putString(NET_SPEED_CONNECTION_SORT_MODE_KEY, mode.name)
        .apply()
}

internal fun loadNetSpeedConnectionReverseSort(context: Context): Boolean {
    return context.getSharedPreferences(NET_SPEED_CONNECTION_PREFS_NAME, Context.MODE_PRIVATE)
        .getBoolean(NET_SPEED_CONNECTION_REVERSE_SORT_KEY, false)
}

internal fun saveNetSpeedConnectionReverseSort(
    context: Context,
    enabled: Boolean
) {
    context.getSharedPreferences(NET_SPEED_CONNECTION_PREFS_NAME, Context.MODE_PRIVATE)
        .edit()
        .putBoolean(NET_SPEED_CONNECTION_REVERSE_SORT_KEY, enabled)
        .apply()
}

internal fun loadNetSpeedConnectionSourceIpFilter(context: Context): String? {
    return context.getSharedPreferences(NET_SPEED_CONNECTION_PREFS_NAME, Context.MODE_PRIVATE)
        .getString(NET_SPEED_CONNECTION_SOURCE_IP_FILTER_KEY, null)
        ?.takeIf { it.isNotBlank() }
}

internal fun saveNetSpeedConnectionSourceIpFilter(
    context: Context,
    sourceIp: String?
) {
    val editor = context.getSharedPreferences(NET_SPEED_CONNECTION_PREFS_NAME, Context.MODE_PRIVATE).edit()
    if (sourceIp.isNullOrBlank()) {
        editor.remove(NET_SPEED_CONNECTION_SOURCE_IP_FILTER_KEY)
    } else {
        editor.putString(NET_SPEED_CONNECTION_SOURCE_IP_FILTER_KEY, sourceIp)
    }
    editor.apply()
}

@Composable
internal fun NetSpeedConnectionSortMode.label(): String = when (this) {
    NetSpeedConnectionSortMode.Host -> stringResource(R.string.net_speed_connection_sort_host)
    NetSpeedConnectionSortMode.Rule -> stringResource(R.string.net_speed_connection_rule)
    NetSpeedConnectionSortMode.Type -> stringResource(R.string.net_speed_connection_type)
    NetSpeedConnectionSortMode.ConnectedAt -> stringResource(R.string.net_speed_connection_sort_connected_at)
    NetSpeedConnectionSortMode.Download -> stringResource(R.string.home_net_speed_download)
    NetSpeedConnectionSortMode.Upload -> stringResource(R.string.home_net_speed_upload)
    NetSpeedConnectionSortMode.DownloadSpeed -> stringResource(R.string.net_speed_connection_sort_download_speed)
    NetSpeedConnectionSortMode.UploadSpeed -> stringResource(R.string.net_speed_connection_sort_upload_speed)
    NetSpeedConnectionSortMode.SourceIp -> stringResource(R.string.net_speed_connection_source_ip)
}

@Composable
internal fun rememberFilteredNetSpeedConnections(
    query: String,
    connections: List<HomeNetSpeedRepository.ApiConnection>,
    sourceIpFilter: String? = null,
    sortMode: NetSpeedConnectionSortMode = NetSpeedConnectionSortMode.Host,
    reverseSort: Boolean = false
): List<HomeNetSpeedRepository.ApiConnection> {
    val normalizedQuery = query.trim()
    val normalizedSourceIp = sourceIpFilter?.takeIf { it.isNotBlank() }
    return remember(normalizedQuery, normalizedSourceIp, sortMode, reverseSort, connections) {
        val filtered = if (normalizedQuery.isBlank()) {
            connections
        } else {
            connections.filter { connection ->
                listOf(
                    connection.title,
                    connection.host,
                    connection.trafficType,
                    connection.inboundLabel,
                    connection.ruleLabel,
                    connection.sourceText,
                    connection.destinationText,
                    connection.chainsText
                ).any { it.contains(normalizedQuery, ignoreCase = true) }
            }
        }
            .filter { connection ->
                normalizedSourceIp == null || connection.sourceIp == normalizedSourceIp
            }
        val sorted = filtered.sortedWith(netSpeedConnectionComparator(sortMode))
        if (reverseSort) sorted.asReversed() else sorted
    }
}

@Composable
internal fun rememberNetSpeedSourceIpOptions(
    connections: List<HomeNetSpeedRepository.ApiConnection>
): List<String> {
    return remember(connections) {
        connections
            .map { it.sourceIp.trim() }
            .filter { it.isNotBlank() }
            .distinct()
            .sortedWith(compareBy<String> { it.netSpeedIpSortRank() }.thenBy { it })
    }
}

private fun netSpeedConnectionComparator(
    sortMode: NetSpeedConnectionSortMode
): Comparator<HomeNetSpeedRepository.ApiConnection> {
    val comparator = when (sortMode) {
        NetSpeedConnectionSortMode.Host -> compareBy<HomeNetSpeedRepository.ApiConnection, String>(
            String.CASE_INSENSITIVE_ORDER
        ) { it.host.ifBlank { it.title } }
        NetSpeedConnectionSortMode.Rule -> compareBy<HomeNetSpeedRepository.ApiConnection, String>(
            String.CASE_INSENSITIVE_ORDER
        ) { it.ruleLabel }
        NetSpeedConnectionSortMode.Type -> compareBy<HomeNetSpeedRepository.ApiConnection, String>(
            String.CASE_INSENSITIVE_ORDER
        ) {
            listOf(it.connectionType, it.network, it.trafficType).joinToString(" ")
        }
        NetSpeedConnectionSortMode.ConnectedAt -> compareBy { it.startTimeText }
        NetSpeedConnectionSortMode.Download -> compareBy { it.totalDownloadBytes }
        NetSpeedConnectionSortMode.Upload -> compareBy { it.totalUploadBytes }
        NetSpeedConnectionSortMode.DownloadSpeed -> compareBy { it.downloadBytesPerSec }
        NetSpeedConnectionSortMode.UploadSpeed -> compareBy { it.uploadBytesPerSec }
        NetSpeedConnectionSortMode.SourceIp -> compareBy<HomeNetSpeedRepository.ApiConnection> {
            it.sourceIp.netSpeedIpSortRank()
        }.thenBy { it.sourceIp }
    }
    return comparator.thenBy { it.id }
}

private fun String.netSpeedIpSortRank(): Int {
    if (isBlank()) return 3
    if (contains(":")) return 2
    if (count { it == '.' } == 3) return 0
    return 1
}

internal fun connectionDisplayValue(value: String): String = value.ifBlank { "-" }

internal fun compactConnectionRouteText(
    connection: HomeNetSpeedRepository.ApiConnection
): String {
    return listOf(
        connection.destinationText,
        connection.chainsText
    )
        .map(::connectionDisplayValue)
        .filter { it != "-" }
        .joinToString(NET_SPEED_CONNECTION_SUMMARY_SEPARATOR)
        .ifBlank { "-" }
}

private const val NET_SPEED_CONNECTION_PREFS_NAME = "net_speed_connection_preferences"
private const val NET_SPEED_CONNECTION_SORT_MODE_KEY = "sort_mode"
private const val NET_SPEED_CONNECTION_REVERSE_SORT_KEY = "reverse_sort"
private const val NET_SPEED_CONNECTION_SOURCE_IP_FILTER_KEY = "source_ip_filter"
private const val NET_SPEED_CONNECTION_SUMMARY_SEPARATOR = " · "
internal fun HomeNetSpeedRepository.ApiConnection.selectableChainProxyGroups(
    proxyGroups: List<ProxySelectorRepository.ProxyGroup>
): List<ProxySelectorRepository.ProxyGroup> {
    if (chains.isEmpty() || proxyGroups.isEmpty()) return emptyList()
    return netSpeedResolvedChain(proxyGroups)
        .mapNotNull { chainName -> proxyGroups.findNetSpeedProxyGroup(chainName) }
        .filter { group -> group.selectable && group.proxies.isNotEmpty() }
        .distinctBy { it.name }
}

internal data class NetSpeedProxyChainSegment(
    val name: String,
    val icon: String?,
    val group: ProxySelectorRepository.ProxyGroup?,
    val selectableGroup: ProxySelectorRepository.ProxyGroup?,
    val latencyMs: Int?
)

internal fun HomeNetSpeedRepository.ApiConnection.netSpeedProxyChainSegments(
    proxyGroups: List<ProxySelectorRepository.ProxyGroup>,
    policyIconUris: Map<String, String> = emptyMap()
): List<NetSpeedProxyChainSegment> {
    if (chains.isEmpty()) return emptyList()
    val groupMap = proxyGroups.associateBy { it.name }
    return netSpeedResolvedChain(proxyGroups)
        .map { it.trim() }
        .filter { it.isNotBlank() }
        .map { name ->
            val group = proxyGroups.findNetSpeedProxyGroup(name)
            val node = proxyGroups.findNetSpeedProxyNode(name)
            NetSpeedProxyChainSegment(
                name = name,
                icon = group?.let { policyIconUris[it.name] ?: it.icon } ?: node?.icon,
                group = group,
                selectableGroup = group?.takeIf { it.selectable && it.proxies.isNotEmpty() },
                latencyMs = group?.netSpeedSelectedLatency(groupMap)
                    ?: node?.netSpeedEffectiveLatency(groupMap, null)
            )
        }
}

internal fun HomeNetSpeedRepository.ApiConnection.netSpeedResolvedChain(
    proxyGroups: List<ProxySelectorRepository.ProxyGroup>
): List<String> {
    val originalChain = chains
        .map { it.trim() }
        .filter { it.isNotBlank() }
    if (originalChain.isEmpty()) return emptyList()

    val resolvedChain = mutableListOf<String>()
    val visited = mutableSetOf<String>()

    fun appendUnique(name: String): Boolean {
        val normalized = name.trim()
        val visitedKey = normalized.lowercase(Locale.ROOT)
        if (normalized.isBlank() || !visited.add(visitedKey)) return false
        resolvedChain += normalized
        return true
    }

    fun appendDynamic(name: String) {
        var currentName = name.trim()
        while (currentName.isNotBlank()) {
            if (!appendUnique(currentName)) return
            val group = proxyGroups.findNetSpeedProxyGroup(currentName) ?: return
            val next = group.now?.trim().orEmpty()
            if (next.isBlank() || next.equals(currentName, ignoreCase = true)) return
            currentName = next
        }
    }

    var index = 0
    while (index < originalChain.size) {
        val current = originalChain[index]
        if (!appendUnique(current)) break

        val group = proxyGroups.findNetSpeedProxyGroup(current)
        if (group == null) {
            index += 1
            continue
        }

        val nextSelected = group.now?.trim().orEmpty()
        if (nextSelected.isBlank() || nextSelected.equals(current, ignoreCase = true)) {
            index += 1
            continue
        }

        val nextOriginal = originalChain.getOrNull(index + 1).orEmpty()
        if (nextOriginal.isNotBlank() && nextSelected.equals(nextOriginal, ignoreCase = true)) {
            index += 1
            continue
        }

        appendDynamic(nextSelected)
        return resolvedChain.ifEmpty { originalChain }
    }

    return resolvedChain.ifEmpty { originalChain }
}

internal fun List<ProxySelectorRepository.ProxyGroup>.findNetSpeedProxyGroup(
    name: String
): ProxySelectorRepository.ProxyGroup? {
    val normalized = name.trim()
    if (normalized.isBlank()) return null
    return firstOrNull { it.name == normalized }
        ?: firstOrNull { it.name.equals(normalized, ignoreCase = true) }
}

internal fun ProxySelectorRepository.ProxyGroup.netSpeedSelectedLatency(
    groupMap: Map<String, ProxySelectorRepository.ProxyGroup>
): Int? {
    return proxyChainSelectedLatency(groupMap, testUrl)
}

internal fun ProxySelectorRepository.ProxyNode.netSpeedEffectiveLatency(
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

internal fun ProxySelectorRepository.ProxyGroup.proxyChainSelectedLatency(
    groupMap: Map<String, ProxySelectorRepository.ProxyGroup>,
    testUrl: String? = this.testUrl,
    preferGroupTestUrlForNestedGroups: Boolean = false
): Int? {
    val selectedName = now?.trim().orEmpty()
    if (selectedName.isBlank()) return null
    return proxies.firstOrNull { it.apiName == selectedName }
        ?.effectiveLatency(
            proxyGroupMap = groupMap,
            latencyOverrides = emptyMap<ProxySelectorLatencyOverrideKey, Int>(),
            testUrl = testUrl,
            preferGroupTestUrlForNestedGroups = preferGroupTestUrlForNestedGroups
        )
}

internal fun ProxySelectorRepository.ProxyNode.proxyChainEffectiveLatency(
    groupMap: Map<String, ProxySelectorRepository.ProxyGroup>,
    testUrl: String?,
    preferGroupTestUrlForNestedGroups: Boolean = false,
    visitedGroups: Set<String> = emptySet()
): Int? {
    return effectiveLatency(
        proxyGroupMap = groupMap,
        latencyOverrides = emptyMap<ProxySelectorLatencyOverrideKey, Int>(),
        testUrl = testUrl,
        preferGroupTestUrlForNestedGroups = preferGroupTestUrlForNestedGroups,
        visitedGroups = visitedGroups
    )
}

internal fun List<ProxySelectorRepository.ProxyGroup>.withSelectedProxy(
    groupName: String,
    proxyName: String
): List<ProxySelectorRepository.ProxyGroup> {
    return map { group ->
        if (group.name == groupName) group.copy(now = proxyName) else group
    }
}

internal fun List<ProxySelectorRepository.ProxyGroup>.withGroupProxyLatencies(
    groupName: String,
    latencyByName: Map<String, Int>
): List<ProxySelectorRepository.ProxyGroup> {
    if (latencyByName.isEmpty()) {
        return map { group ->
            if (group.name == groupName) {
                group.copy(
                    proxies = group.proxies.map { proxy ->
                        proxy.copy(delayMs = null, delayByUrl = emptyMap())
                    }
                )
            } else {
                group
            }
        }
    }
    return map { group ->
        if (group.name == groupName) group.withProxyLatencies(latencyByName) else group
    }
}

internal fun ProxySelectorRepository.ProxyGroup.withProxyLatencies(
    latencyByName: Map<String, Int>
): ProxySelectorRepository.ProxyGroup {
    if (latencyByName.isEmpty()) return this
    return copy(
        proxies = proxies.map { proxy ->
            val latency = latencyByName[proxy.apiName]?.takeIf { it > 0 }
                ?: latencyByName[proxy.name]?.takeIf { it > 0 }
                ?: return@map proxy
            proxy.copy(delayMs = latency)
        }
    )
}

internal fun ProxySelectorRepository.ProxyNode.connectionSelectionLatencyMs(): Int? {
    return delayMs?.takeIf { it > 0 }
}

internal fun List<ProxySelectorRepository.ProxyGroup>.withProxyChainLatencyMeasurements(
    latencyByName: Map<String, Int>,
    testUrl: String?,
    proxyGroupMap: Map<String, ProxySelectorRepository.ProxyGroup> = associateBy { it.name }
): List<ProxySelectorRepository.ProxyGroup> {
    if (isEmpty() || latencyByName.isEmpty()) return this
    val normalizedTestUrl = testUrl?.trim()?.ifBlank { null }
    val expandedLatencyByName = latencyByName.withNestedSelectedProxyLatencyAliases(proxyGroupMap)
    return map { group ->
        var changed = false
        val updatedProxies = group.proxies.map { node ->
            val latency = expandedLatencyByName[node.apiName]
                ?: expandedLatencyByName[node.name]
                ?: return@map node
            val updatedNode = node.withProxyChainLatency(latency, normalizedTestUrl)
            if (updatedNode != node) {
                changed = true
            }
            updatedNode
        }
        if (changed) group.copy(proxies = updatedProxies) else group
    }
}

internal fun ProxySelectorRepository.ProxyNode.withProxyChainLatency(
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

private fun Map<String, Int>.withNestedSelectedProxyLatencyAliases(
    proxyGroupMap: Map<String, ProxySelectorRepository.ProxyGroup>
): Map<String, Int> {
    if (isEmpty() || proxyGroupMap.isEmpty()) return this
    val parentsByChild = buildMap<String, LinkedHashSet<String>> {
        proxyGroupMap.values.forEach { group ->
            group.proxies.forEach { proxy ->
                getOrPut(proxy.apiName) { linkedSetOf() }.add(group.name)
            }
        }
    }
    return buildMap {
        this@withNestedSelectedProxyLatencyAliases.forEach { (name, latencyMs) ->
            val queue = ArrayDeque<String>()
            val visited = linkedSetOf<String>()
            queue.add(name)
            while (queue.isNotEmpty()) {
                val current = queue.removeFirst()
                if (!visited.add(current)) continue
                put(current, latencyMs)
                parentsByChild[current].orEmpty().forEach { parentName ->
                    val parentAliasChain = proxyGroupMap[parentName]
                        ?.selectedProxyAliasChain(proxyGroupMap)
                        .orEmpty()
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
    if (name in visitedGroups) return emptyList()
    val selectedName = now?.takeIf { it.isNotBlank() } ?: return emptyList()
    val nestedGroup = proxyGroupMap[selectedName]
    return if (nestedGroup != null) {
        listOf(selectedName) + nestedGroup.selectedProxyAliasChain(
            proxyGroupMap = proxyGroupMap,
            visitedGroups = visitedGroups + name
        )
    } else {
        listOf(selectedName)
    }
}

private fun List<ProxySelectorRepository.ProxyGroup>.findNetSpeedProxyNode(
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

internal data class ResolvedConnectionApp(
    val packageName: String,
    val label: String,
    val userId: Int,
    val canOpenDetails: Boolean
)

private val netSpeedResolvedAppCache = mutableMapOf<String, ResolvedConnectionApp?>()

@Composable
internal fun rememberResolvedConnectionApp(
    connection: HomeNetSpeedRepository.ApiConnection
): ResolvedConnectionApp? {
    val context = LocalContext.current
    val packageName = remember(connection.processName) { connection.processPackageName() }
    val cacheKey = remember(packageName, connection.uid) {
        if (packageName.isBlank()) "" else "$packageName\n${connection.uid.trim()}"
    }
    var resolvedApp by remember(cacheKey) {
        mutableStateOf(
            if (cacheKey.isBlank()) null else netSpeedResolvedAppCache[cacheKey]
        )
    }

    LaunchedEffect(cacheKey, context) {
        if (cacheKey.isBlank()) {
            resolvedApp = null
            return@LaunchedEffect
        }
        if (netSpeedResolvedAppCache.containsKey(cacheKey)) {
            resolvedApp = netSpeedResolvedAppCache[cacheKey]
            return@LaunchedEffect
        }
        val result = AppManagementRepository.loadInstalledApps(context, forceRefresh = false)
        val apps = result.data.orEmpty()
        val expectedUserId = connection.uid.toUserIdOrNull()
        val match = (
            expectedUserId?.let { userId ->
                apps.firstOrNull { it.packageName == packageName && it.userId == userId }
            } ?: apps.firstOrNull { it.packageName == packageName }
        )
        val value = match?.let {
            ResolvedConnectionApp(
                packageName = it.packageName,
                label = it.label,
                userId = it.userId,
                canOpenDetails = true
            )
        }
        netSpeedResolvedAppCache[cacheKey] = value
        resolvedApp = value
    }

    return resolvedApp
}

internal fun HomeNetSpeedRepository.ApiConnection.processDisplayName(): String {
    return processPath.connectionPathFileName()
        .ifBlank { processName.trim() }
}

internal fun HomeNetSpeedRepository.ApiConnection.processPackageName(): String {
    return processName.trim()
}

internal fun HomeNetSpeedRepository.ApiConnection.processPackageDisplayName(): String {
    return processPackageName().ifBlank { processDisplayName() }
}

internal fun HomeNetSpeedRepository.ApiConnection.destinationTypeDisplayText(): String {
    val destination = destinationTypeTarget()
    return when {
        destination.isBlank() -> "-"
        destination.isIPv4Address() -> "IPv4"
        destination.isIPv6Address() -> "IPv6"
        else -> "FQDN"
    }
}

internal fun HomeNetSpeedRepository.ApiConnection.processPathDisplay(): String {
    val path = processPath.trim()
    if (path.isBlank()) return ""
    val fileName = path.connectionPathFileName()
    val process = processName.trim()
    return if (
        process.isBlank() ||
        path == process ||
        fileName.equals(process, ignoreCase = true)
    ) {
        ""
    } else {
        path
    }
}

private fun String.connectionPathFileName(): String {
    return trim()
        .replace('\\', '/')
        .substringAfterLast('/')
        .trim()
}

private fun HomeNetSpeedRepository.ApiConnection.destinationTypeTarget(): String {
    val directLike = chains.firstOrNull()?.equals("DIRECT", ignoreCase = true) == true
    val base = when {
        directLike && remoteDestination.isNotBlank() -> remoteDestination
        destinationIp.isNotBlank() -> destinationIp
        host.isNotBlank() -> host
        sniffHost.isNotBlank() -> sniffHost
        remoteDestination.isNotBlank() -> remoteDestination
        else -> ""
    }
    return base.extractHostCandidate()
}

private fun String.extractHostCandidate(): String {
    val trimmed = trim()
    if (trimmed.isBlank()) return ""
    if (trimmed.startsWith("[") && "]" in trimmed) {
        return trimmed.substringAfter('[').substringBefore(']')
    }
    val colonCount = trimmed.count { it == ':' }
    return when {
        colonCount == 0 -> trimmed
        colonCount == 1 && '.' in trimmed -> trimmed.substringBeforeLast(':')
        else -> trimmed
    }.trim()
}

private fun String.isIPv4Address(): Boolean {
    val parts = split('.')
    if (parts.size != 4) return false
    return parts.all { part ->
        val value = part.toIntOrNull() ?: return false
        value in 0..255 && part == value.toString()
    }
}

private fun String.isIPv6Address(): Boolean {
    val candidate = trim()
    if (candidate.isBlank() || ':' !in candidate) return false
    return runCatching {
        java.net.InetAddress.getByName(candidate) is java.net.Inet6Address
    }.getOrDefault(false)
}

internal fun canOpenApplicationDetails(
    context: Context,
    packageName: String
): Boolean {
    if (packageName.isBlank()) return false
    val intent = Intent(
        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
        Uri.fromParts("package", packageName, null)
    ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    return intent.resolveActivity(context.packageManager) != null
}

internal fun openApplicationDetails(
    context: Context,
    packageName: String
): Boolean {
    if (!canOpenApplicationDetails(context, packageName)) return false
    val intent = Intent(
        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
        Uri.fromParts("package", packageName, null)
    ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    return runCatching {
        context.startActivity(intent)
        true
    }.getOrDefault(false)
}

private fun String.toUserIdOrNull(): Int? {
    val rawUid = trim().toIntOrNull() ?: return null
    if (rawUid <= 0) return 0
    return rawUid / 100_000
}

@Composable
internal fun NetSpeedTrendChart(
    state: NetSpeedTrendState,
    downloadColor: Color,
    uploadColor: Color,
    markerContainerColor: Color,
    markerContentColor: Color,
    markerOutlineColor: Color,
    markerGuideLineColor: Color,
    downloadLabel: String,
    uploadLabel: String,
    modifier: Modifier = Modifier
) {
    val modelProducer = remember { CartesianChartModelProducer() }
    val maxHistoryValue = remember(state.downloadHistory, state.uploadHistory) {
        (state.downloadHistory.maxOfOrNull { it.y } ?: 0L)
            .coerceAtLeast(state.uploadHistory.maxOfOrNull { it.y } ?: 0L)
    }
    val maxY = remember(maxHistoryValue) {
        val base = maxHistoryValue.toDouble()
        when {
            base <= 0.0 -> 1.0
            else -> base * 1.08
        }
    }
    val vicoTheme = remember(downloadColor, uploadColor) {
        VicoTheme(
            candlestickCartesianLayerColors = VicoTheme.CandlestickCartesianLayerColors(
                bullish = downloadColor,
                neutral = downloadColor,
                bearish = uploadColor
            ),
            columnCartesianLayerColors = listOf(downloadColor, uploadColor),
            lineCartesianLayerColors = listOf(downloadColor, uploadColor),
            pieChartColors = listOf(downloadColor, uploadColor),
            lineColor = Color.Transparent,
            textColor = Color.Transparent
        )
    }
    val marker = rememberNetSpeedMarker(
        containerColor = markerContainerColor,
        contentColor = markerContentColor,
        outlineColor = markerOutlineColor,
        guidelineColor = markerGuideLineColor,
        downloadLabel = downloadLabel,
        uploadLabel = uploadLabel
    )

    LaunchedEffect(state) {
        modelProducer.runTransaction {
            lineModel {
                series(
                    x = state.downloadHistory.map { it.x },
                    y = state.downloadHistory.map { it.y }
                )
                series(
                    x = state.uploadHistory.map { it.x },
                    y = state.uploadHistory.map { it.y }
                )
            }
        }
    }

    ProvideVicoTheme(vicoTheme) {
        val scrollState = rememberVicoScrollState(
            scrollEnabled = false,
            initialScroll = Scroll.Absolute.End,
            autoScroll = Scroll.Absolute.End,
            autoScrollCondition = AutoScrollCondition.OnModelGrowth
        )
        CartesianChartHost(
            chart = rememberCartesianChart(
                rememberLineCartesianLayer(
                    lineProvider = LineCartesianLayer.LineProvider.series(
                        listOf(
                            LineCartesianLayer.rememberLine(
                                fill = LineCartesianLayer.LineFill.single(Fill(downloadColor)),
                                areaFill = LineCartesianLayer.AreaFill.single(
                                    Fill(
                                        Brush.verticalGradient(
                                            listOf(
                                                downloadColor.copy(alpha = 0.24f),
                                                Color.Transparent
                                            )
                                        )
                                    )
                                ),
                                stroke = LineCartesianLayer.LineStroke.Continuous(thickness = 3.dp),
                                interpolator = LineCartesianLayer.Interpolator.cubic()
                            ),
                            LineCartesianLayer.rememberLine(
                                fill = LineCartesianLayer.LineFill.single(Fill(uploadColor)),
                                areaFill = LineCartesianLayer.AreaFill.single(
                                    Fill(
                                        Brush.verticalGradient(
                                            listOf(
                                                uploadColor.copy(alpha = 0.18f),
                                                Color.Transparent
                                            )
                                        )
                                    )
                                ),
                                stroke = LineCartesianLayer.LineStroke.Continuous(thickness = 2.5.dp),
                                interpolator = LineCartesianLayer.Interpolator.cubic()
                            )
                        )
                    ),
                    rangeProvider = CartesianLayerRangeProvider.fixed(
                        minY = 0.0,
                        maxY = maxY
                    )
                ),
                marker = marker
            ),
            modelProducer = modelProducer,
            modifier = modifier.consumeHorizontalChartDrag(),
            scrollState = scrollState,
            animationSpec = null
        )
    }
}

private fun Modifier.consumeHorizontalChartDrag(): Modifier = pointerInput(Unit) {
    awaitEachGesture {
        awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
        var horizontalDrag = false
        var totalX = 0f
        var totalY = 0f
        while (true) {
            val event = awaitPointerEvent(pass = PointerEventPass.Initial)
            val change = event.changes.firstOrNull { it.pressed } ?: break
            val delta = change.positionChange()
            totalX += delta.x
            totalY += delta.y
            if (!horizontalDrag && abs(totalX) > viewConfiguration.touchSlop) {
                horizontalDrag = abs(totalX) > abs(totalY) * 1.2f
            }
            if (horizontalDrag) {
                change.consume()
            }
        }
    }
}

@Composable
internal fun rememberNetSpeedMarker(
    containerColor: Color,
    contentColor: Color,
    outlineColor: Color,
    guidelineColor: Color,
    downloadLabel: String,
    uploadLabel: String
): DefaultCartesianMarker {
    val labelBackground = rememberShapeComponent(
        fill = Fill(containerColor),
        shape = RoundedCornerShape(14.dp),
        strokeFill = Fill(outlineColor),
        strokeThickness = 1.dp
    )
    val label = rememberTextComponent(
        style = TextStyle(
            color = contentColor,
            textAlign = TextAlign.Start,
            fontSize = 12.sp,
            lineHeight = 16.sp
        ),
        lineCount = 2,
        padding = Insets(10.dp, 8.dp),
        background = labelBackground,
        minWidth = TextComponent.MinWidth.fixed(112.dp)
    )
    val indicatorFront = rememberShapeComponent(
        fill = Fill(containerColor),
        shape = CircleShape
    )
    val guideline = rememberAxisGuidelineComponent(
        fill = Fill(guidelineColor)
    )
    val indicator = remember(containerColor, indicatorFront) {
        { color: Color ->
            LayeredComponent(
                back = ShapeComponent(Fill(color.copy(alpha = 0.16f)), CircleShape),
                front = LayeredComponent(
                    back = ShapeComponent(fill = Fill(color), shape = CircleShape),
                    front = indicatorFront,
                    padding = Insets(4.dp)
                ),
                padding = Insets(8.dp)
            )
        }
    }
    return remember(
        label,
        guideline,
        indicator,
        uploadLabel,
        downloadLabel
    ) {
        NetSpeedTopSummaryMarker(
            label = label,
            guideline = guideline,
            indicator = indicator,
            uploadLabel = uploadLabel,
            downloadLabel = downloadLabel
        )
    }
}

internal class NetSpeedTopSummaryMarker(
    label: TextComponent,
    guideline: LineComponent,
    indicator: (Color) -> Component,
    private val uploadLabel: String,
    private val downloadLabel: String
) : DefaultCartesianMarker(
    label = label,
    labelPosition = LabelPosition.Top,
    guideline = guideline,
    indicator = indicator
) {
    override fun drawOverLayers(
        context: CartesianDrawingContext,
        targets: List<com.patrykandpatrick.vico.compose.cartesian.marker.CartesianMarker.Target>,
    ) {
        val lineTargets = targets.filterIsInstance<LineCartesianLayerMarkerTarget>()
        if (lineTargets.isEmpty()) {
            super.drawOverLayers(context, targets)
            return
        }

        with(context) {
            drawGuideline(lineTargets)
            val halfIndicatorSize = indicatorSize.pixels / 2f

            lineTargets.forEach { target ->
                val downloadPoint = target.points.getOrNull(0)
                val uploadPoint = target.points.getOrNull(1)
                target.points.forEach { point ->
                    drawIndicator(target.canvasX, point.canvasY, point.color, halfIndicatorSize)
                }

                drawTopSummaryLabel(
                    context = this,
                    pointX = target.canvasX,
                    text = buildAnnotatedString {
                        if (uploadPoint != null) {
                            withStyle(SpanStyle(color = uploadPoint.color)) {
                                append(uploadLabel)
                                append(" ")
                                append(formatRate(uploadPoint.entry.y.toLong()))
                            }
                        }
                        if (uploadPoint != null && downloadPoint != null) {
                            append("   ")
                        }
                        if (downloadPoint != null) {
                            withStyle(SpanStyle(color = downloadPoint.color)) {
                                append(downloadLabel)
                                append(" ")
                                append(formatRate(downloadPoint.entry.y.toLong()))
                            }
                        }
                    }
                )
            }
        }
    }

    private fun drawTopSummaryLabel(
        context: CartesianDrawingContext,
        pointX: Float,
        text: CharSequence
    ) = with(context) {
        val labelBounds = label.getBounds(this, text, layerBounds.width.toInt())
        val halfOfTextWidth = labelBounds.width / 2f
        val x = overrideXPositionToFit(pointX, layerBounds, halfOfTextWidth)
        val y = 2.dp.pixels

        label.draw(
            context = this,
            text = text,
            x = x,
            y = y,
            verticalPosition = Position.Vertical.Bottom,
            maxWidth = ceil(min(layerBounds.right - x, x - layerBounds.left) * 2f).toInt()
        )
    }
}

@Composable
internal fun rememberNetSpeedMetrics(
    speedState: HomeNetSpeedRepository.NetSpeedState
): List<NetSpeedMetricState> = listOf(
    NetSpeedMetricState(
        label = stringResource(R.string.home_net_speed_upload),
        value = if (speedState.loading) {
            stringResource(R.string.home_ip_loading)
        } else {
            speedState.uploadText
        },
        direction = NetSpeedDirection.Upload,
        icon = Icons.Rounded.ArrowUpward
    ),
    NetSpeedMetricState(
        label = stringResource(R.string.home_net_speed_download),
        value = if (speedState.loading) {
            stringResource(R.string.home_ip_loading)
        } else {
            speedState.downloadText
        },
        direction = NetSpeedDirection.Download,
        icon = Icons.Rounded.ArrowDownward
    )
)

internal fun formatRate(bytesPerSecond: Long): String {
    if (bytesPerSecond <= 0L) return "0 B/s"

    val units = listOf("B/s", "KB/s", "MB/s", "GB/s")
    var value = bytesPerSecond.toDouble()
    var index = 0
    while (value >= 1024.0 && index < units.lastIndex) {
        value /= 1024.0
        index++
    }
    return "${formatDecimal(value)} ${units[index]}"
}

internal fun formatDecimal(value: Double): String {
    val rounded = kotlin.math.round(value * 10.0) / 10.0
    return if (rounded % 1.0 == 0.0) {
        rounded.toInt().toString()
    } else {
        rounded.toString()
    }
}

internal data class SubscriptionDetailCardState(
    val name: String,
    val url: String,
    val expireText: String,
    val updatedText: String,
    val uploadText: String,
    val downloadText: String,
    val remainingText: String,
    val usedText: String,
    val totalText: String,
    val progress: Float,
    val nodes: List<HomeSubscriptionRepository.SubscriptionNode>
)

internal fun buildSubscriptionDetailCardState(
    item: HomeSubscriptionRepository.SubscriptionItem
): SubscriptionDetailCardState {
    return SubscriptionDetailCardState(
        name = item.name,
        url = item.url,
        expireText = item.expiryDate,
        updatedText = if (item.loading && item.lastUpdatedAtMs <= 0L) {
            "-"
        } else {
            HomeSubscriptionRepository.formatUpdatedAt(item.lastUpdatedAtMs)
        },
        uploadText = HomeSubscriptionRepository.formatBytes(item.uploadBytes),
        downloadText = HomeSubscriptionRepository.formatBytes(item.downloadBytes),
        remainingText = HomeSubscriptionRepository.formatBytes(item.remainingBytes),
        usedText = HomeSubscriptionRepository.formatBytes(item.usedBytes),
        totalText = HomeSubscriptionRepository.formatBytes(item.totalBytes),
        progress = item.progress,
        nodes = item.nodes
    )
}

internal fun buildSubscriptionNodeSummary(
    node: HomeSubscriptionRepository.SubscriptionNode
): String {
    return listOfNotNull(
        node.type.takeIf { it.isNotBlank() && it != "--" },
        node.udp?.let { if (it) "UDP" else null }
    )
        .filterNotNull()
        .joinToString(" \u00B7 ")
        .ifBlank { "--" }
}

internal data class NetSpeedMetricState(
    val label: String,
    val value: String,
    val direction: NetSpeedDirection,
    val icon: ImageVector
)

internal data class NetSpeedTrendState(
    val totalUploadText: String,
    val totalDownloadText: String,
    val downloadHistory: List<HomeNetSpeedRepository.HistoryPoint>,
    val uploadHistory: List<HomeNetSpeedRepository.HistoryPoint>
)

internal enum class NetSpeedDirection {
    Download,
    Upload
}

internal fun buildNetSpeedTrendState(
    speedState: HomeNetSpeedRepository.NetSpeedState
): NetSpeedTrendState {
    val downloadHistory = if (speedState.downloadHistory.isNotEmpty()) {
        speedState.downloadHistory
    } else {
        listOf(HomeNetSpeedRepository.HistoryPoint(x = 0L, y = 0L))
    }
    val uploadHistory = if (speedState.uploadHistory.isNotEmpty()) {
        speedState.uploadHistory
    } else {
        listOf(HomeNetSpeedRepository.HistoryPoint(x = 0L, y = 0L))
    }

    return NetSpeedTrendState(
        totalUploadText = speedState.totalUploadText,
        totalDownloadText = speedState.totalDownloadText,
        downloadHistory = downloadHistory,
        uploadHistory = uploadHistory
    )
}
