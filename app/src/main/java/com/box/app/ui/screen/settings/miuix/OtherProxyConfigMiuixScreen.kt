package com.box.app.ui.screen.settings.miuix
import com.box.app.ui.screen.settings.*

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.add
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.box.app.R
import com.box.app.data.backend.ProxySettingsRepository
import com.box.app.data.backend.ProxySettingsRepository.OtherProxyConfig
import com.box.app.data.backend.ProxySettingsRepository.RootDnsHijackMode
import com.box.app.ui.theme.LocalEnableBlur
import com.box.app.ui.util.miuixTopBarProgressiveBlur
import com.box.app.ui.util.miuixBlurSource
import com.box.app.ui.util.rememberMiuixBlurBackdrop
import kotlinx.coroutines.FlowPreview
import top.yukonga.miuix.kmp.basic.BasicComponent
import com.box.app.ui.component.miuix.MiuixCard as Card
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.basic.TopAppBar
import top.yukonga.miuix.kmp.preference.OverlayDropdownPreference
import top.yukonga.miuix.kmp.preference.SwitchPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Back
import top.yukonga.miuix.kmp.utils.overScrollVertical
import top.yukonga.miuix.kmp.utils.scrollEndHaptic
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

@OptIn(FlowPreview::class)
@Composable
fun OtherProxyConfigMiuixScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scrollBehavior = MiuixScrollBehavior()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val loadResult by produceState<ProxySettingsRepository.Result<OtherProxyConfig>?>(initialValue = null) {
        value = ProxySettingsRepository.loadOtherProxyConfig()
    }
    val enableBlur = LocalEnableBlur.current
    val blurBackdrop = rememberMiuixBlurBackdrop(
        enabled = enableBlur,
        backgroundColor = MiuixTheme.colorScheme.surface
    )
    val blurActive = blurBackdrop != null
    val tproxyPortState = rememberTextFieldState()
    val redirPortState = rememberTextFieldState()
    val mihomoDnsPortState = rememberTextFieldState()
    val tunDeviceState = rememberTextFieldState()
    val fakeIpRangeState = rememberTextFieldState()
    val fakeIp6RangeState = rememberTextFieldState()
    val memcgLimitState = rememberTextFieldState()
    val allowCpuState = rememberTextFieldState()
    val weightState = rememberTextFieldState()
    var quicEnabled by remember { mutableStateOf(false) }
    var performanceModeEnabled by remember { mutableStateOf(false) }
    var cleanVendorFirewallEnabled by remember { mutableStateOf(false) }
    var mihomoDnsForwardEnabled by remember { mutableStateOf(false) }
    var proxyTcpEnabled by remember { mutableStateOf(false) }
    var proxyUdpEnabled by remember { mutableStateOf(false) }
    var dnsHijackTcpEnabled by remember { mutableStateOf(false) }
    var dnsHijackUdpEnabled by remember { mutableStateOf(false) }
    var dnsHijackMode by remember { mutableStateOf(RootDnsHijackMode.TProxy) }
    var cgroupMemcgEnabled by remember { mutableStateOf(false) }
    var tasksetCpuEnabled by remember { mutableStateOf(false) }
    var cgroupBlkioEnabled by remember { mutableStateOf(false) }
    var savedTproxyPort by remember { mutableStateOf("") }
    var savedRedirPort by remember { mutableStateOf("") }
    var savedMihomoDnsPort by remember { mutableStateOf("") }
    var savedTunDevice by remember { mutableStateOf("") }
    var savedFakeIpRange by remember { mutableStateOf("") }
    var savedFakeIp6Range by remember { mutableStateOf("") }
    var savedMemcgLimit by remember { mutableStateOf("") }
    var savedAllowCpu by remember { mutableStateOf("") }
    var savedWeight by remember { mutableStateOf("") }
    val dnsHijackModes = listOf(
        RootDnsHijackMode.Disable,
        RootDnsHijackMode.TProxy,
        RootDnsHijackMode.Redirect
    )

    fun applyLoaded(data: OtherProxyConfig) {
        savedTproxyPort = data.tproxyPort
        savedRedirPort = data.redirPort
        savedMihomoDnsPort = data.mihomoDnsPort
        savedTunDevice = data.tunDevice
        savedFakeIpRange = data.fakeIpRange
        savedFakeIp6Range = data.fakeIp6Range
        savedMemcgLimit = data.memcgLimit
        savedAllowCpu = data.allowCpu
        savedWeight = data.weight
        tproxyPortState.setTextAndPlaceCursorAtEnd(data.tproxyPort)
        redirPortState.setTextAndPlaceCursorAtEnd(data.redirPort)
        mihomoDnsPortState.setTextAndPlaceCursorAtEnd(data.mihomoDnsPort)
        tunDeviceState.setTextAndPlaceCursorAtEnd(data.tunDevice)
        fakeIpRangeState.setTextAndPlaceCursorAtEnd(data.fakeIpRange)
        fakeIp6RangeState.setTextAndPlaceCursorAtEnd(data.fakeIp6Range)
        memcgLimitState.setTextAndPlaceCursorAtEnd(data.memcgLimit)
        allowCpuState.setTextAndPlaceCursorAtEnd(data.allowCpu)
        weightState.setTextAndPlaceCursorAtEnd(data.weight)
        quicEnabled = data.quicEnabled
        performanceModeEnabled = data.performanceModeEnabled
        cleanVendorFirewallEnabled = data.cleanVendorFirewallEnabled
        mihomoDnsForwardEnabled = data.mihomoDnsForwardEnabled
        proxyTcpEnabled = data.proxyTcpEnabled
        proxyUdpEnabled = data.proxyUdpEnabled
        dnsHijackTcpEnabled = data.dnsHijackTcpEnabled
        dnsHijackUdpEnabled = data.dnsHijackUdpEnabled
        dnsHijackMode = data.dnsHijackMode
        cgroupMemcgEnabled = data.cgroupMemcgEnabled
        tasksetCpuEnabled = data.tasksetCpuEnabled
        cgroupBlkioEnabled = data.cgroupBlkioEnabled
    }

    fun showSaveFailed() {
        Toast.makeText(
            context,
            context.getString(R.string.proxy_backend_save_failed),
            Toast.LENGTH_SHORT
        ).show()
    }

    LaunchedEffect(loadResult?.data) {
        loadResult?.data?.let { data ->
            applyLoaded(data)
        }
    }

    LaunchedEffect(tproxyPortState) {
        snapshotFlow { tproxyPortState.text.toString() }
            .distinctUntilChanged()
            .debounce(500)
            .collect { updated ->
                if (updated != savedTproxyPort) {
                    val previous = savedTproxyPort
                    val result = ProxySettingsRepository.updateTproxyPort(updated)
                    if (result.error.isNullOrBlank()) {
                        savedTproxyPort = updated
                    } else {
                        tproxyPortState.setTextAndPlaceCursorAtEnd(previous)
                        showSaveFailed()
                    }
                }
            }
    }

    LaunchedEffect(redirPortState) {
        snapshotFlow { redirPortState.text.toString() }
            .distinctUntilChanged()
            .debounce(500)
            .collect { updated ->
                if (updated != savedRedirPort) {
                    val previous = savedRedirPort
                    val result = ProxySettingsRepository.updateRedirPort(updated)
                    if (result.error.isNullOrBlank()) {
                        savedRedirPort = updated
                    } else {
                        redirPortState.setTextAndPlaceCursorAtEnd(previous)
                        showSaveFailed()
                    }
                }
            }
    }

    LaunchedEffect(mihomoDnsPortState) {
        snapshotFlow { mihomoDnsPortState.text.toString() }
            .distinctUntilChanged()
            .debounce(500)
            .collect { updated ->
                if (updated != savedMihomoDnsPort) {
                    val previous = savedMihomoDnsPort
                    val result = ProxySettingsRepository.updateMihomoDnsPort(updated)
                    if (result.error.isNullOrBlank()) {
                        savedMihomoDnsPort = updated
                    } else {
                        mihomoDnsPortState.setTextAndPlaceCursorAtEnd(previous)
                        showSaveFailed()
                    }
                }
            }
    }

    LaunchedEffect(tunDeviceState) {
        snapshotFlow { tunDeviceState.text.toString() }
            .distinctUntilChanged()
            .debounce(500)
            .collect { updated ->
                if (updated != savedTunDevice) {
                    val previous = savedTunDevice
                    val result = ProxySettingsRepository.updateTunDevice(updated)
                    if (result.error.isNullOrBlank()) {
                        savedTunDevice = updated
                    } else {
                        tunDeviceState.setTextAndPlaceCursorAtEnd(previous)
                        showSaveFailed()
                    }
                }
            }
    }

    LaunchedEffect(fakeIpRangeState) {
        snapshotFlow { fakeIpRangeState.text.toString() }
            .distinctUntilChanged()
            .debounce(500)
            .collect { updated ->
                if (updated != savedFakeIpRange) {
                    val previous = savedFakeIpRange
                    val result = ProxySettingsRepository.updateFakeIpRange(updated)
                    if (result.error.isNullOrBlank()) {
                        savedFakeIpRange = updated
                    } else {
                        fakeIpRangeState.setTextAndPlaceCursorAtEnd(previous)
                        showSaveFailed()
                    }
                }
            }
    }

    LaunchedEffect(fakeIp6RangeState) {
        snapshotFlow { fakeIp6RangeState.text.toString() }
            .distinctUntilChanged()
            .debounce(500)
            .collect { updated ->
                if (updated != savedFakeIp6Range) {
                    val previous = savedFakeIp6Range
                    val result = ProxySettingsRepository.updateFakeIp6Range(updated)
                    if (result.error.isNullOrBlank()) {
                        savedFakeIp6Range = updated
                    } else {
                        fakeIp6RangeState.setTextAndPlaceCursorAtEnd(previous)
                        showSaveFailed()
                    }
                }
            }
    }

    LaunchedEffect(memcgLimitState) {
        snapshotFlow { memcgLimitState.text.toString() }
            .distinctUntilChanged()
            .debounce(500)
            .collect { updated ->
                if (updated != savedMemcgLimit) {
                    val previous = savedMemcgLimit
                    val result = ProxySettingsRepository.updateMemcgLimit(updated)
                    if (result.error.isNullOrBlank()) {
                        savedMemcgLimit = updated
                    } else {
                        memcgLimitState.setTextAndPlaceCursorAtEnd(previous)
                        showSaveFailed()
                    }
                }
            }
    }

    LaunchedEffect(allowCpuState) {
        snapshotFlow { allowCpuState.text.toString() }
            .distinctUntilChanged()
            .debounce(500)
            .collect { updated ->
                if (updated != savedAllowCpu) {
                    val previous = savedAllowCpu
                    val result = ProxySettingsRepository.updateAllowCpu(updated)
                    if (result.error.isNullOrBlank()) {
                        savedAllowCpu = updated
                    } else {
                        allowCpuState.setTextAndPlaceCursorAtEnd(previous)
                        showSaveFailed()
                    }
                }
            }
    }

    LaunchedEffect(weightState) {
        snapshotFlow { weightState.text.toString() }
            .distinctUntilChanged()
            .debounce(500)
            .collect { updated ->
                if (updated != savedWeight) {
                    val previous = savedWeight
                    val result = ProxySettingsRepository.updateWeight(updated)
                    if (result.error.isNullOrBlank()) {
                        savedWeight = updated
                    } else {
                        weightState.setTextAndPlaceCursorAtEnd(previous)
                        showSaveFailed()
                    }
                }
            }
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .background(MiuixTheme.colorScheme.surface),
        topBar = {
            Box(
                modifier = Modifier.miuixTopBarProgressiveBlur(
                    backdrop = blurBackdrop
                )
            ) {
                TopAppBar(
                    color = if (blurActive) Color.Transparent else MiuixTheme.colorScheme.surface,
                    title = stringResource(R.string.other_proxy_config_title),
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(
                                imageVector = MiuixIcons.Back,
                                contentDescription = stringResource(R.string.back),
                                tint = MiuixTheme.colorScheme.onSurface
                            )
                        }
                    },
                    scrollBehavior = scrollBehavior
                )
            }
        },
        contentWindowInsets = WindowInsets.systemBars.add(WindowInsets.displayCutout)
            .only(WindowInsetsSides.Horizontal)
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .miuixBlurSource(blurBackdrop)
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxHeight()
                    .scrollEndHaptic()
                    .overScrollVertical()
                    .nestedScroll(scrollBehavior.nestedScrollConnection)
                    .imePadding()
                    .padding(horizontal = 12.dp),
                contentPadding = innerPadding,
                verticalArrangement = Arrangement.spacedBy(12.dp),
                overscrollEffect = null
            ) {
                item {
                    Column(
                        modifier = Modifier.padding(vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        when {
                            loadResult == null -> {
                                OtherProxyMiuixStatusCard(
                                    text = stringResource(R.string.proxy_backend_loading)
                                )
                            }

                            loadResult?.data != null -> {
                                OtherProxyMiuixFormCard(
                                    title = stringResource(R.string.proxy_other_section_ports)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Box(modifier = Modifier.weight(1f)) {
                                            OtherProxyMiuixCompactTextField(
                                                state = tproxyPortState,
                                                label = stringResource(R.string.proxy_tproxy_port_title)
                                            )
                                        }
                                        Box(modifier = Modifier.weight(1f)) {
                                            OtherProxyMiuixCompactTextField(
                                                state = redirPortState,
                                                label = stringResource(R.string.proxy_redir_port_title)
                                            )
                                        }
                                    }
                                }

                                OtherProxyMiuixFormCard(
                                    title = stringResource(R.string.proxy_other_section_tun_fake_ip)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Box(modifier = Modifier.weight(1f)) {
                                            OtherProxyMiuixCompactTextField(
                                                state = mihomoDnsPortState,
                                                label = stringResource(R.string.proxy_mihomo_dns_port_title)
                                            )
                                        }
                                        Box(modifier = Modifier.weight(1f)) {
                                            OtherProxyMiuixCompactTextField(
                                                state = tunDeviceState,
                                                label = stringResource(R.string.proxy_tun_device_title)
                                            )
                                        }
                                    }
                                    OtherProxyMiuixCompactTextField(
                                        state = fakeIpRangeState,
                                        label = stringResource(R.string.proxy_fake_ip_range_title)
                                    )
                                    OtherProxyMiuixCompactTextField(
                                        state = fakeIp6RangeState,
                                        label = stringResource(R.string.proxy_fake_ip6_range_title)
                                    )
                                }

                                OtherProxyMiuixListCard(
                                    title = stringResource(R.string.proxy_other_section_proxy_behavior)
                                ) {
                                    SwitchPreference(
                                        title = stringResource(R.string.proxy_performance_mode_title),
                                        checked = performanceModeEnabled,
                                        onCheckedChange = { nextChecked ->
                                            val previous = performanceModeEnabled
                                            performanceModeEnabled = nextChecked
                                            scope.launch {
                                                val result = ProxySettingsRepository.updatePerformanceModeEnabled(nextChecked)
                                                if (!result.error.isNullOrBlank()) {
                                                    performanceModeEnabled = previous
                                                    showSaveFailed()
                                                }
                                            }
                                        }
                                    )
                                    SwitchPreference(
                                        title = stringResource(R.string.proxy_quic_title),
                                        checked = quicEnabled,
                                        onCheckedChange = { nextChecked ->
                                            val previous = quicEnabled
                                            quicEnabled = nextChecked
                                            scope.launch {
                                                val result = ProxySettingsRepository.updateQuicEnabled(nextChecked)
                                                if (!result.error.isNullOrBlank()) {
                                                    quicEnabled = previous
                                                    showSaveFailed()
                                                }
                                            }
                                        }
                                    )
                                    SwitchPreference(
                                        title = stringResource(R.string.proxy_mihomo_dns_forward_title),
                                        checked = mihomoDnsForwardEnabled,
                                        onCheckedChange = { nextChecked ->
                                            val previous = mihomoDnsForwardEnabled
                                            mihomoDnsForwardEnabled = nextChecked
                                            scope.launch {
                                                val result = ProxySettingsRepository.updateMihomoDnsForwardEnabled(nextChecked)
                                                if (!result.error.isNullOrBlank()) {
                                                    mihomoDnsForwardEnabled = previous
                                                    showSaveFailed()
                                                }
                                            }
                                        }
                                    )
                                    SwitchPreference(
                                        title = stringResource(R.string.proxy_proxy_tcp_title),
                                        checked = proxyTcpEnabled,
                                        onCheckedChange = { nextChecked ->
                                            val previous = proxyTcpEnabled
                                            proxyTcpEnabled = nextChecked
                                            scope.launch {
                                                val result = ProxySettingsRepository.updateProxyTcpEnabled(nextChecked)
                                                if (!result.error.isNullOrBlank()) {
                                                    proxyTcpEnabled = previous
                                                    showSaveFailed()
                                                }
                                            }
                                        }
                                    )
                                    SwitchPreference(
                                        title = stringResource(R.string.proxy_proxy_udp_title),
                                        checked = proxyUdpEnabled,
                                        onCheckedChange = { nextChecked ->
                                            val previous = proxyUdpEnabled
                                            proxyUdpEnabled = nextChecked
                                            scope.launch {
                                                val result = ProxySettingsRepository.updateProxyUdpEnabled(nextChecked)
                                                if (!result.error.isNullOrBlank()) {
                                                    proxyUdpEnabled = previous
                                                    showSaveFailed()
                                                }
                                            }
                                        }
                                    )
                                }

                                OtherProxyMiuixListCard(
                                    title = stringResource(R.string.proxy_other_section_dns_hijack)
                                ) {
                                    SwitchPreference(
                                        title = stringResource(R.string.proxy_dns_hijack_tcp_title),
                                        checked = dnsHijackTcpEnabled,
                                        onCheckedChange = { nextChecked ->
                                            val previous = dnsHijackTcpEnabled
                                            dnsHijackTcpEnabled = nextChecked
                                            scope.launch {
                                                val result = ProxySettingsRepository.updateDnsHijackTcpEnabled(nextChecked)
                                                if (!result.error.isNullOrBlank()) {
                                                    dnsHijackTcpEnabled = previous
                                                    showSaveFailed()
                                                }
                                            }
                                        }
                                    )
                                    SwitchPreference(
                                        title = stringResource(R.string.proxy_dns_hijack_udp_title),
                                        checked = dnsHijackUdpEnabled,
                                        onCheckedChange = { nextChecked ->
                                            val previous = dnsHijackUdpEnabled
                                            dnsHijackUdpEnabled = nextChecked
                                            scope.launch {
                                                val result = ProxySettingsRepository.updateDnsHijackUdpEnabled(nextChecked)
                                                if (!result.error.isNullOrBlank()) {
                                                    dnsHijackUdpEnabled = previous
                                                    showSaveFailed()
                                                }
                                            }
                                        }
                                    )
                                    OverlayDropdownPreference(
                                        title = stringResource(R.string.proxy_dns_hijack_mode_title),
                                        items = dnsHijackModes.map { it.label() },
                                        selectedIndex = dnsHijackModes.indexOf(dnsHijackMode).coerceAtLeast(0),
                                        onSelectedIndexChange = {
                                            val nextMode = dnsHijackModes[it]
                                            val previousMode = dnsHijackMode
                                            if (nextMode != previousMode) {
                                                dnsHijackMode = nextMode
                                                scope.launch {
                                                    val result = ProxySettingsRepository.updateDnsHijackMode(nextMode)
                                                    if (!result.error.isNullOrBlank()) {
                                                        dnsHijackMode = previousMode
                                                        showSaveFailed()
                                                    }
                                                }
                                            }
                                        }
                                    )
                                }

                                OtherProxyMiuixListCard(
                                    title = stringResource(R.string.proxy_other_section_resource_limits)
                                ) {
                                    OtherProxyMiuixToggleInputItem(
                                        title = stringResource(R.string.proxy_taskset_cpu_title),
                                        checked = tasksetCpuEnabled,
                                        onCheckedChange = { nextChecked ->
                                            val previous = tasksetCpuEnabled
                                            tasksetCpuEnabled = nextChecked
                                            scope.launch {
                                                val result = ProxySettingsRepository.updateTasksetCpuEnabled(nextChecked)
                                                if (!result.error.isNullOrBlank()) {
                                                    tasksetCpuEnabled = previous
                                                    showSaveFailed()
                                                }
                                            }
                                        },
                                        state = allowCpuState,
                                        label = stringResource(R.string.proxy_allow_cpu_title)
                                    )
                                    OtherProxyMiuixToggleInputItem(
                                        title = stringResource(R.string.proxy_cgroup_memcg_title),
                                        checked = cgroupMemcgEnabled,
                                        onCheckedChange = { nextChecked ->
                                            val previous = cgroupMemcgEnabled
                                            cgroupMemcgEnabled = nextChecked
                                            scope.launch {
                                                val result = ProxySettingsRepository.updateCgroupMemcgEnabled(nextChecked)
                                                if (!result.error.isNullOrBlank()) {
                                                    cgroupMemcgEnabled = previous
                                                    showSaveFailed()
                                                }
                                            }
                                        },
                                        state = memcgLimitState,
                                        label = stringResource(R.string.proxy_memcg_limit_title)
                                    )
                                    OtherProxyMiuixToggleInputItem(
                                        title = stringResource(R.string.proxy_cgroup_blkio_title),
                                        checked = cgroupBlkioEnabled,
                                        onCheckedChange = { nextChecked ->
                                            val previous = cgroupBlkioEnabled
                                            cgroupBlkioEnabled = nextChecked
                                            scope.launch {
                                                val result = ProxySettingsRepository.updateCgroupBlkioEnabled(nextChecked)
                                                if (!result.error.isNullOrBlank()) {
                                                    cgroupBlkioEnabled = previous
                                                    showSaveFailed()
                                                }
                                            }
                                        },
                                        state = weightState,
                                        label = stringResource(R.string.proxy_weight_title)
                                    )
                                }

                                OtherProxyMiuixListCard(
                                    title = stringResource(R.string.proxy_other_section_vendor_firewall)
                                ) {
                                    SwitchPreference(
                                        title = stringResource(R.string.proxy_clean_vendor_firewall_title),
                                        checked = cleanVendorFirewallEnabled,
                                        onCheckedChange = { nextChecked ->
                                            val previous = cleanVendorFirewallEnabled
                                            cleanVendorFirewallEnabled = nextChecked
                                            scope.launch {
                                                val result = ProxySettingsRepository.updateCleanVendorFirewallEnabled(nextChecked)
                                                if (!result.error.isNullOrBlank()) {
                                                    cleanVendorFirewallEnabled = previous
                                                    showSaveFailed()
                                                }
                                            }
                                        }
                                    )
                                }
                            }

                            else -> {
                                OtherProxyMiuixStatusCard(
                                    text = loadResult?.error ?: stringResource(R.string.proxy_backend_load_failed),
                                    isError = true
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OtherProxyMiuixStatusCard(
    text: String,
    isError: Boolean = false
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp),
            color = if (isError) {
                MiuixTheme.colorScheme.error
            } else {
                MiuixTheme.colorScheme.onSurfaceVariantSummary
            }
        )
    }
}

@Composable
private fun OtherProxyMiuixFormCard(
    title: String,
    content: @Composable ColumnScope.() -> Unit
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        OtherProxyMiuixSectionTitle(title)
        Column(
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            content = content
        )
    }
}

@Composable
private fun OtherProxyMiuixListCard(
    title: String,
    content: @Composable ColumnScope.() -> Unit
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        OtherProxyMiuixSectionTitle(title)
        Column(content = content)
    }
}

@Composable
private fun OtherProxyMiuixSectionTitle(title: String) {
    BasicComponent(
        title = title,
        insideMargin = PaddingValues(horizontal = 18.dp, vertical = 16.dp)
    )
}

@Composable
private fun OtherProxyMiuixCompactTextField(
    state: TextFieldState,
    label: String,
    enabled: Boolean = true
) {
    TextField(
        state = state,
        enabled = enabled,
        modifier = Modifier.fillMaxWidth(),
        label = label,
        textStyle = MiuixTheme.textStyles.main.copy(
            color = MiuixTheme.colorScheme.onSurface
        ),
        useLabelAsPlaceholder = false,
        lineLimits = TextFieldLineLimits.SingleLine,
    )
}

@Composable
private fun OtherProxyMiuixValueTextField(
    state: TextFieldState,
    placeholder: String,
    enabled: Boolean = true
) {
    TextField(
        state = state,
        enabled = enabled,
        modifier = Modifier.fillMaxWidth(),
        label = placeholder,
        textStyle = MiuixTheme.textStyles.main.copy(
            color = MiuixTheme.colorScheme.onSurface
        ),
        useLabelAsPlaceholder = true,
        lineLimits = TextFieldLineLimits.SingleLine,
    )
}

@Composable
private fun OtherProxyMiuixToggleInputItem(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    state: TextFieldState,
    label: String
) {
    Column {
        SwitchPreference(
            title = title,
            checked = checked,
            onCheckedChange = onCheckedChange
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .alpha(if (checked) 1f else 0.72f)
                .padding(start = 18.dp, end = 18.dp, bottom = 12.dp)
        ) {
            OtherProxyMiuixValueTextField(
                state = state,
                placeholder = label,
                enabled = checked
            )
        }
    }
}

@Composable
private fun RootDnsHijackMode.label(): String = when (this) {
    RootDnsHijackMode.Disable -> stringResource(R.string.proxy_dns_hijack_mode_disable)
    RootDnsHijackMode.TProxy -> stringResource(R.string.proxy_dns_hijack_mode_tproxy)
    RootDnsHijackMode.Redirect -> stringResource(R.string.proxy_dns_hijack_mode_redirect)
}
