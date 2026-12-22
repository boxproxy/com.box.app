package com.box.app.ui.screen.settings.miuix
import com.box.app.ui.screen.settings.*

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.add
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.box.app.BuildVariantConfig
import com.box.app.R
import com.box.app.ui.component.BoxListPopupDefaults
import com.box.app.data.backend.ModuleFilesRepository
import com.box.app.data.backend.ProxySettingsRepository
import com.box.app.data.backend.ProxySettingsRepository.BasicProxyConfig
import com.box.app.data.backend.ProxySettingsRepository.RootIpv6Mode
import com.box.app.data.backend.ProxySettingsRepository.RootProxyCore
import com.box.app.data.backend.ProxySettingsRepository.RootProxyRunMode
import com.box.app.ui.theme.LocalEnableBlur
import com.box.app.ui.util.miuixTopBarProgressiveBlur
import com.box.app.ui.util.miuixBlurSource
import com.box.app.ui.util.rememberMiuixBlurBackdrop
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import com.box.app.ui.component.miuix.MiuixCard as Card
import top.yukonga.miuix.kmp.basic.DropdownImpl
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.InfiniteProgressIndicator
import top.yukonga.miuix.kmp.basic.ListPopupColumn
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.PopupPositionProvider
import top.yukonga.miuix.kmp.basic.RadioButton
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.basic.TopAppBar
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Back
import top.yukonga.miuix.kmp.icon.extended.AddCircle
import top.yukonga.miuix.kmp.preference.OverlayDropdownPreference
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.preference.SwitchPreference
import top.yukonga.miuix.kmp.overlay.OverlayDialog
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.overScrollVertical
import top.yukonga.miuix.kmp.utils.scrollEndHaptic
import top.yukonga.miuix.kmp.window.WindowListPopup
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun ProxyConfigMiuixScreen(
    onBack: () -> Unit,
    onOpenConfigFile: (String) -> Unit,
    onOpenStartupConfig: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scrollBehavior = MiuixScrollBehavior()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val loadResult by produceState<ProxySettingsRepository.Result<BasicProxyConfig>?>(initialValue = null) {
        value = ProxySettingsRepository.loadBasicProxyConfig()
    }
    var selectedCore by remember { mutableStateOf(RootProxyCore.Mihomo) }
    var selectedMode by remember { mutableStateOf(RootProxyRunMode.Tun) }
    var selectedIpv6Mode by remember { mutableStateOf(RootIpv6Mode.Enable) }
    var autoModifyConfigEnabled by remember { mutableStateOf(false) }
    var selectedConfigName by remember { mutableStateOf<String?>(null) }
    var configEntries by remember {
        mutableStateOf(emptyList<ProxySettingsRepository.ProxyConfigFile>())
    }
    var configEntriesError by remember { mutableStateOf<String?>(null) }
    var showAddConfigMenu by remember { mutableStateOf(false) }
    var createConfigDialogVisible by remember { mutableStateOf(false) }
    var downloadDialogVisible by remember { mutableStateOf(false) }
    var isDownloading by remember { mutableStateOf(false) }
    var contextMenuEntry by remember { mutableStateOf<ProxySettingsRepository.ProxyConfigFile?>(null) }
    var renameEntry by remember { mutableStateOf<ProxySettingsRepository.ProxyConfigFile?>(null) }
    var deleteConfirmEntry by remember { mutableStateOf<ProxySettingsRepository.ProxyConfigFile?>(null) }
    var isUpdating by remember { mutableStateOf(false) }
    var exportEntry by remember { mutableStateOf<ProxySettingsRepository.ProxyConfigFile?>(null) }
    val availableCores = remember { RootProxyCore.available() }
    val enableBlur = LocalEnableBlur.current
    val blurBackdrop = rememberMiuixBlurBackdrop(
        enabled = enableBlur,
        backgroundColor = MiuixTheme.colorScheme.surface
    )
    val blurActive = blurBackdrop != null

    fun applyLoaded(data: BasicProxyConfig) {
        selectedCore = data.core
        selectedMode = data.runMode
        selectedIpv6Mode = data.ipv6Mode
        autoModifyConfigEnabled = data.autoModifyConfigEnabled
        selectedConfigName = data.activeConfigName
        configEntries = data.configFiles
        configEntriesError = data.configFilesError
    }

    fun showSaveFailed() {
        Toast.makeText(
            context,
            context.getString(R.string.proxy_backend_save_failed),
            Toast.LENGTH_SHORT
        ).show()
    }

    fun relativeConfigPath(entry: ProxySettingsRepository.ProxyConfigFile): String {
        return "${selectedCore.directoryName}/${entry.name}"
    }

    fun refreshBasicConfig() {
        scope.launch {
            ProxySettingsRepository.loadBasicProxyConfig().data?.let(::applyLoaded)
        }
    }

    fun showOperationFailed(message: String?) {
        Toast.makeText(
            context,
            message ?: context.getString(R.string.module_files_update_failed),
            Toast.LENGTH_SHORT
        ).show()
    }

    fun showToast(message: String) {
        Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
    }

    fun createConfigFile(fileName: String) {
        scope.launch {
            val result = ProxySettingsRepository.createConfigFile(
                core = selectedCore,
                fileName = fileName
            )
            if (result.data != null) {
                createConfigDialogVisible = false
                refreshBasicConfig()
            } else {
                showOperationFailed(result.error ?: context.getString(R.string.proxy_config_create_failed))
            }
        }
    }

    val importConfigLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val fileName = proxyConfigFileNameFromUri(context, uri)
            val bytesResult = withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openInputStream(uri)?.use { input ->
                        input.readBytes()
                    } ?: error("Unable to open input stream")
                }
            }
            val result = bytesResult.fold(
                onSuccess = { content ->
                    ProxySettingsRepository.importConfigFile(
                        core = selectedCore,
                        fileName = fileName,
                        content = content
                    )
                },
                onFailure = {
                    ProxySettingsRepository.Result<Unit>(
                        error = it.message ?: context.getString(R.string.proxy_config_import_failed)
                    )
                }
            )
            if (result.data != null) {
                refreshBasicConfig()
            } else {
                showOperationFailed(result.error ?: context.getString(R.string.proxy_config_import_failed))
            }
        }
    }

    val exportConfigLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("*/*")
    ) { uri ->
        val entry = exportEntry
        exportEntry = null
        if (uri == null || entry == null) return@rememberLauncherForActivityResult
        scope.launch {
            isUpdating = true
            val result = ModuleFilesRepository.exportFile(relativeConfigPath(entry))
            val writeResult = result.data?.let { bytes ->
                withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openOutputStream(uri)?.use { output ->
                            output.write(bytes)
                        } ?: error("Unable to open output stream")
                    }
                }
            }
            isUpdating = false
            showToast(
                when {
                    result.error != null -> result.error
                    writeResult?.isFailure == true -> {
                        writeResult.exceptionOrNull()?.message ?: context.getString(R.string.module_files_export_failed)
                    }
                    else -> context.getString(R.string.module_files_export_success)
                }
            )
        }
    }

    fun exportConfig(entry: ProxySettingsRepository.ProxyConfigFile) {
        exportEntry = entry
        exportConfigLauncher.launch(entry.name)
    }

    LaunchedEffect(loadResult?.data) {
        loadResult?.data?.let { data ->
            applyLoaded(data)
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
                    title = stringResource(R.string.proxy_config_title),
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
                                ProxyConfigMiuixStatusCard(
                                    text = stringResource(R.string.proxy_backend_loading)
                                )
                            }

                            loadResult?.data != null -> {
                                Card(
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    OverlayDropdownPreference(
                                        title = stringResource(R.string.proxy_core_title),
                                        items = availableCores.map { it.label() },
                                        selectedIndex = availableCores.indexOf(selectedCore).coerceAtLeast(0),
                                        onSelectedIndexChange = {
                                            val nextCore = availableCores[it]
                                            val previousCore = selectedCore
                                            if (nextCore != previousCore) {
                                                selectedCore = nextCore
                                                scope.launch {
                                                    val result = ProxySettingsRepository.updateCurrentCore(nextCore)
                                                    if (!result.error.isNullOrBlank()) {
                                                        selectedCore = previousCore
                                                        showSaveFailed()
                                                        return@launch
                                                    }
                                                    ProxySettingsRepository.loadBasicProxyConfig().data?.let(::applyLoaded)
                                                }
                                            }
                                        }
                                    )
                                    OverlayDropdownPreference(
                                        title = stringResource(R.string.proxy_mode_title),
                                        items = RootProxyRunMode.entries.map { it.label() },
                                        selectedIndex = RootProxyRunMode.entries.indexOf(selectedMode),
                                        onSelectedIndexChange = {
                                            val nextMode = RootProxyRunMode.entries[it]
                                            val previousMode = selectedMode
                                            if (nextMode != previousMode) {
                                                selectedMode = nextMode
                                                scope.launch {
                                                    val result = ProxySettingsRepository.updateRunMode(nextMode)
                                                    if (!result.error.isNullOrBlank()) {
                                                        selectedMode = previousMode
                                                        showSaveFailed()
                                                    }
                                                }
                                            }
                                        }
                                    )
                                    OverlayDropdownPreference(
                                        title = stringResource(R.string.proxy_ipv6_title),
                                        items = RootIpv6Mode.entries.map { it.label() },
                                        selectedIndex = RootIpv6Mode.entries.indexOf(selectedIpv6Mode),
                                        onSelectedIndexChange = {
                                            val nextMode = RootIpv6Mode.entries[it]
                                            val previousMode = selectedIpv6Mode
                                            if (nextMode != previousMode) {
                                                selectedIpv6Mode = nextMode
                                                scope.launch {
                                                    val result = ProxySettingsRepository.updateIpv6Mode(nextMode)
                                                    if (!result.error.isNullOrBlank()) {
                                                        selectedIpv6Mode = previousMode
                                                        showSaveFailed()
                                                    }
                                                }
                                            }
                                        }
                                    )
                                    if (BuildVariantConfig.supportsAutoModifyConfig) {
                                        SwitchPreference(
                                            title = stringResource(R.string.proxy_auto_modify_config_title),
                                            checked = autoModifyConfigEnabled,
                                            onCheckedChange = { nextChecked ->
                                                val previousChecked = autoModifyConfigEnabled
                                                autoModifyConfigEnabled = nextChecked
                                                scope.launch {
                                                    val result = ProxySettingsRepository.updateAutoModifyConfig(nextChecked)
                                                    if (!result.error.isNullOrBlank()) {
                                                        autoModifyConfigEnabled = previousChecked
                                                        showSaveFailed()
                                                    }
                                                }
                                            }
                                        )
                                    }
                                }

                                Card(
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    ArrowPreference(
                                        title = stringResource(R.string.startup_config_title),
                                        onClick = onOpenStartupConfig
                                    )
                                }

                                Card(
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(start = 18.dp, end = 10.dp, top = 8.dp, bottom = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = stringResource(R.string.proxy_config_selection_title),
                                            modifier = Modifier.weight(1f),
                                            color = MiuixTheme.colorScheme.onSurface
                                        )
                                        Box {
                                            IconButton(onClick = { showAddConfigMenu = true }) {
                                                Icon(
                                                    imageVector = MiuixIcons.AddCircle,
                                                    contentDescription = stringResource(R.string.proxy_config_add),
                                                    tint = MiuixTheme.colorScheme.onSurface
                                                )
                                            }
                                            ProxyConfigMiuixAddMenu(
                                                show = showAddConfigMenu,
                                                onDismissRequest = { showAddConfigMenu = false },
                                                onCreate = {
                                                    showAddConfigMenu = false
                                                    createConfigDialogVisible = true
                                                },
                                                onImport = {
                                                    showAddConfigMenu = false
                                                    importConfigLauncher.launch(selectedCore.configMimeTypes())
                                                },
                                                onDownload = {
                                                    showAddConfigMenu = false
                                                    downloadDialogVisible = true
                                                }
                                            )
                                        }
                                    }

                                    when {
                                        configEntries.isNotEmpty() -> {
                                            configEntries.forEach { entry ->
                                                ProxyConfigMiuixEntryItem(
                                                    title = entry.name,
                                                    selected = selectedConfigName == entry.name,
                                                    onClick = {
                                                        val previousConfigName = selectedConfigName
                                                        selectedConfigName = entry.name
                                                        scope.launch {
                                                            val result = ProxySettingsRepository.updateActiveConfigFile(
                                                                core = selectedCore,
                                                                fileName = entry.name
                                                            )
                                                            if (!result.error.isNullOrBlank()) {
                                                                selectedConfigName = previousConfigName
                                                                showSaveFailed()
                                                            }
                                                        }
                                                    },
                                                    onLongClick = {
                                                        contextMenuEntry = entry
                                                    },
                                                    contextMenuVisible = contextMenuEntry == entry,
                                                    showUpdate = ModuleFilesRepository.DownloadUrlCache.has(
                                                        context,
                                                        relativeConfigPath(entry)
                                                    ),
                                                    onDismissContextMenu = {
                                                        contextMenuEntry = null
                                                    },
                                                    onEdit = {
                                                        contextMenuEntry = null
                                                        onOpenConfigFile(relativeConfigPath(entry))
                                                    },
                                                    onUpdate = {
                                                        contextMenuEntry = null
                                                        isUpdating = true
                                                        scope.launch {
                                                            val result = ModuleFilesRepository.DownloadUrlCache
                                                                .get(context, relativeConfigPath(entry))
                                                                ?.let { url ->
                                                                    ModuleFilesRepository.updateFile(relativeConfigPath(entry), url)
                                                                } ?: ModuleFilesRepository.Result(
                                                                    error = context.getString(R.string.module_files_update_no_url)
                                                                )
                                                            Toast.makeText(
                                                                context,
                                                                if (result.data != null) {
                                                                    context.getString(R.string.module_files_update_success)
                                                                } else {
                                                                    result.error ?: context.getString(R.string.module_files_update_failed)
                                                                },
                                                                Toast.LENGTH_SHORT
                                                            ).show()
                                                            isUpdating = false
                                                            refreshBasicConfig()
                                                        }
                                                    },
                                                    onExport = {
                                                        contextMenuEntry = null
                                                        exportConfig(entry)
                                                    },
                                                    onRename = {
                                                        contextMenuEntry = null
                                                        renameEntry = entry
                                                    },
                                                    onDelete = {
                                                        contextMenuEntry = null
                                                        deleteConfirmEntry = entry
                                                    }
                                                )
                                            }
                                        }

                                        !configEntriesError.isNullOrBlank() -> {
                                            Text(
                                                text = configEntriesError.orEmpty(),
                                                modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp),
                                                color = MiuixTheme.colorScheme.error
                                            )
                                        }

                                        else -> {
                                            Text(
                                                text = stringResource(R.string.proxy_config_selection_empty),
                                                modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp),
                                                color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                                            )
                                        }
                                    }
                                }
                            }

                            else -> {
                                ProxyConfigMiuixStatusCard(
                                    text = loadResult?.error ?: stringResource(R.string.proxy_backend_load_failed),
                                    isError = true
                                )
                            }
                        }
                    }
                }
            }

            ProxyConfigMiuixNameDialog(
                show = createConfigDialogVisible,
                title = stringResource(R.string.proxy_config_create),
                hint = selectedCore.defaultConfigFileNameHint(),
                onDismissRequest = { createConfigDialogVisible = false },
                onConfirm = ::createConfigFile
            )

            ProxyConfigMiuixDownloadDialog(
                show = downloadDialogVisible,
                isDownloading = isDownloading,
                selectedCore = selectedCore,
                onDismissRequest = { downloadDialogVisible = false },
                onConfirm = { url, fileName, userAgent ->
                    isDownloading = true
                    scope.launch {
                        val result = ProxySettingsRepository.downloadConfigFile(
                            core = selectedCore,
                            url = url,
                            fileName = fileName,
                            userAgent = userAgent
                        )
                        if (result.data != null) {
                            ModuleFilesRepository.DownloadUrlCache.save(
                                context = context,
                                relativePath = "${selectedCore.directoryName}/${fileName.trim()}",
                                url = url
                            )
                            ProxySettingsRepository.loadBasicProxyConfig().data?.let(::applyLoaded)
                            downloadDialogVisible = false
                        } else {
                            Toast.makeText(
                                context,
                                result.error ?: context.getString(R.string.proxy_config_download_failed),
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                        isDownloading = false
                    }
                }
            )

            renameEntry?.let { entry ->
                ProxyConfigMiuixNameDialog(
                    show = true,
                    title = stringResource(R.string.module_files_rename_title),
                    hint = stringResource(R.string.module_files_rename_hint),
                    initialValue = entry.name,
                    onDismissRequest = { renameEntry = null },
                    onConfirm = { newName ->
                        renameEntry = null
                        val oldRelativePath = relativeConfigPath(entry)
                        val newRelativePath = "${selectedCore.directoryName}/${newName.trim()}"
                        scope.launch {
                            val result = ModuleFilesRepository.renameItem(oldRelativePath, newName)
                            if (result.data != null) {
                                ModuleFilesRepository.DownloadUrlCache.move(context, oldRelativePath, newRelativePath)
                                if (selectedConfigName == entry.name) {
                                    val updateResult = ProxySettingsRepository.updateActiveConfigFile(selectedCore, newName)
                                    if (!updateResult.error.isNullOrBlank()) {
                                        Toast.makeText(
                                            context,
                                            updateResult.error.ifBlank { context.getString(R.string.proxy_backend_save_failed) },
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                }
                                refreshBasicConfig()
                            } else {
                                Toast.makeText(
                                    context,
                                    result.error ?: context.getString(R.string.module_files_update_failed),
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        }
                    }
                )
            }

            deleteConfirmEntry?.let { entry ->
                OverlayDialog(
                    show = true,
                    title = stringResource(R.string.module_files_delete_confirm_title),
                    summary = stringResource(R.string.module_files_delete_confirm_message, entry.name),
                    renderInRootScaffold = false,
                    onDismissRequest = { deleteConfirmEntry = null },
                    content = {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            TextButton(
                                text = stringResource(android.R.string.cancel),
                                onClick = { deleteConfirmEntry = null },
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(modifier = Modifier.width(20.dp))
                            TextButton(
                                text = stringResource(R.string.module_files_delete),
                                onClick = {
                                    deleteConfirmEntry = null
                                    val relativePath = relativeConfigPath(entry)
                                    scope.launch {
                                        val result = ModuleFilesRepository.deleteItem(relativePath)
                                        if (result.data != null) {
                                            ModuleFilesRepository.DownloadUrlCache.remove(context, relativePath)
                                            if (selectedConfigName == entry.name) {
                                                val updateResult = ProxySettingsRepository.updateActiveConfigFile(selectedCore, "")
                                                if (!updateResult.error.isNullOrBlank()) {
                                                    Toast.makeText(
                                                        context,
                                                        updateResult.error.ifBlank { context.getString(R.string.proxy_backend_save_failed) },
                                                        Toast.LENGTH_SHORT
                                                    ).show()
                                                }
                                            }
                                            refreshBasicConfig()
                                        } else {
                                            Toast.makeText(
                                                context,
                                                result.error ?: context.getString(R.string.module_files_update_failed),
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        }
                                    }
                                },
                                modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.textButtonColors(
                                    color = MiuixTheme.colorScheme.error,
                                    textColor = MiuixTheme.colorScheme.onError
                                )
                            )
                        }
                    }
                )
            }

            if (isUpdating) {
                OverlayDialog(
                    show = true,
                    title = stringResource(R.string.module_files_updating),
                    summary = "",
                    renderInRootScaffold = false,
                    onDismissRequest = { },
                    content = {
                        Box(
                            modifier = Modifier.fillMaxWidth(),
                            contentAlignment = Alignment.Center
                        ) {
                            InfiniteProgressIndicator(
                                color = MiuixTheme.colorScheme.primary,
                                size = 20.dp,
                                strokeWidth = 2.dp,
                                orbitingDotSize = 2.dp
                            )
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun ProxyConfigMiuixAddMenu(
    show: Boolean,
    onDismissRequest: () -> Unit,
    onCreate: () -> Unit,
    onImport: () -> Unit,
    onDownload: () -> Unit
) {
    WindowListPopup(
        show = show,
        popupPositionProvider = BoxListPopupDefaults.MenuPositionProvider,
        alignment = PopupPositionProvider.Align.TopEnd,
        onDismissRequest = onDismissRequest
    ) {
        ListPopupColumn {
            val actions = listOf(
                stringResource(R.string.proxy_config_create) to onCreate,
                stringResource(R.string.proxy_config_import) to onImport,
                stringResource(R.string.module_files_download) to onDownload
            )
            actions.forEachIndexed { index, (label, action) ->
                DropdownImpl(
                    text = label,
                    optionSize = actions.size,
                    isSelected = false,
                    index = index,
                    onSelectedIndexChange = { action() }
                )
            }
        }
    }
}

@Composable
private fun ProxyConfigMiuixStatusCard(
    text: String,
    isError: Boolean = false
) {
    Card(
        modifier = Modifier.fillMaxWidth()
    ) {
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
private fun ProxyConfigMiuixEntryItem(
    title: String,
    selected: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    contextMenuVisible: Boolean,
    showUpdate: Boolean,
    onDismissContextMenu: () -> Unit,
    onEdit: () -> Unit,
    onUpdate: () -> Unit,
    onExport: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit
) {
    Box(
        modifier = Modifier.combinedClickable(
            onClick = onClick,
            onLongClick = onLongClick
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                modifier = Modifier.weight(1f),
                color = MiuixTheme.colorScheme.onSurface
            )
            RadioButton(
                selected = selected,
                onClick = null
            )
        }

        WindowListPopup(
            show = contextMenuVisible,
            popupPositionProvider = BoxListPopupDefaults.MenuPositionProvider,
            alignment = PopupPositionProvider.Align.TopEnd,
            onDismissRequest = onDismissContextMenu
        ) {
            ListPopupColumn {
                val optionCount = if (showUpdate) 5 else 4
                var index = 0
                DropdownImpl(
                    text = stringResource(R.string.proxy_config_edit),
                    optionSize = optionCount,
                    isSelected = false,
                    index = index++,
                    onSelectedIndexChange = { onEdit() }
                )
                if (showUpdate) {
                    DropdownImpl(
                        text = stringResource(R.string.module_files_update),
                        optionSize = optionCount,
                        isSelected = false,
                        index = index++,
                        onSelectedIndexChange = { onUpdate() }
                    )
                }
                DropdownImpl(
                    text = stringResource(R.string.module_files_export),
                    optionSize = optionCount,
                    isSelected = false,
                    index = index++,
                    onSelectedIndexChange = { onExport() }
                )
                DropdownImpl(
                    text = stringResource(R.string.module_files_rename),
                    optionSize = optionCount,
                    isSelected = false,
                    index = index++,
                    onSelectedIndexChange = { onRename() }
                )
                DropdownImpl(
                    text = stringResource(R.string.module_files_delete),
                    optionSize = optionCount,
                    isSelected = false,
                    index = index,
                    onSelectedIndexChange = { onDelete() }
                )
            }
        }
    }
}

@Composable
private fun ProxyConfigMiuixDownloadDialog(
    show: Boolean,
    isDownloading: Boolean,
    selectedCore: RootProxyCore,
    onDismissRequest: () -> Unit,
    onConfirm: (String, String, String) -> Unit
) {
    val context = LocalContext.current
    OverlayDialog(
        show = show,
        title = stringResource(R.string.proxy_config_download_title),
        renderInRootScaffold = false,
        onDismissRequest = onDismissRequest,
        content = {
            var url by remember { mutableStateOf("") }
            var fileName by remember { mutableStateOf("") }
            var userAgent by remember { mutableStateOf(ModuleFilesRepository.DownloadUserAgentCache.get(context)) }
            TextField(
                value = userAgent,
                onValueChange = { userAgent = it },
                modifier = Modifier.padding(bottom = 12.dp),
                label = stringResource(R.string.module_files_download_user_agent),
                useLabelAsPlaceholder = false,
                singleLine = true
            )
            TextField(
                value = url,
                onValueChange = { url = it },
                modifier = Modifier.padding(bottom = 12.dp),
                label = stringResource(R.string.module_files_download_url),
                useLabelAsPlaceholder = false,
                singleLine = true
            )
            TextField(
                value = fileName,
                onValueChange = { fileName = it },
                modifier = Modifier.padding(bottom = 16.dp),
                label = stringResource(R.string.proxy_config_download_config_name),
                useLabelAsPlaceholder = false,
                singleLine = true
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                TextButton(
                    text = stringResource(android.R.string.cancel),
                    onClick = onDismissRequest,
                    enabled = !isDownloading,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(20.dp))
                TextButton(
                    text = if (isDownloading) stringResource(R.string.module_files_download) else stringResource(android.R.string.ok),
                    onClick = {
                        val trimmedUrl = url.trim()
                        val trimmedName = fileName.trim()
                        if (trimmedUrl.isNotBlank() && trimmedName.isNotBlank()) {
                            ModuleFilesRepository.DownloadUserAgentCache.save(context, userAgent)
                            onConfirm(trimmedUrl, trimmedName, userAgent)
                        }
                    },
                    enabled = !isDownloading,
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.textButtonColorsPrimary()
                )
            }
        }
    )
}

@Composable
private fun ProxyConfigMiuixNameDialog(
    show: Boolean,
    title: String,
    hint: String,
    initialValue: String = "",
    onDismissRequest: () -> Unit,
    onConfirm: (String) -> Unit
) {
    OverlayDialog(
        show = show,
        title = title,
        renderInRootScaffold = false,
        onDismissRequest = onDismissRequest,
        content = {
            var value by remember(show, initialValue) { mutableStateOf(initialValue) }
            TextField(
                value = value,
                onValueChange = { value = it },
                modifier = Modifier.padding(bottom = 20.dp),
                label = hint,
                maxLines = 1
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                TextButton(
                    text = stringResource(android.R.string.cancel),
                    onClick = onDismissRequest,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(20.dp))
                TextButton(
                    text = stringResource(android.R.string.ok),
                    onClick = {
                        val trimmed = value.trim()
                        if (trimmed.isNotEmpty()) {
                            onConfirm(trimmed)
                        }
                    },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.textButtonColorsPrimary()
                )
            }
        }
    )
}

@Composable
private fun RootProxyCore.label(): String = when (this) {
    RootProxyCore.Mihomo -> stringResource(R.string.proxy_core_mihomo)
    RootProxyCore.SingBox -> stringResource(R.string.proxy_core_sing_box)
    RootProxyCore.Xray -> stringResource(R.string.proxy_core_xray)
    RootProxyCore.V2fly -> stringResource(R.string.proxy_core_v2fly)
    RootProxyCore.Hysteria -> stringResource(R.string.proxy_core_hysteria)
}

@Composable
private fun RootProxyRunMode.label(): String = when (this) {
    RootProxyRunMode.Tun -> stringResource(R.string.proxy_mode_tun)
    RootProxyRunMode.TProxy -> stringResource(R.string.proxy_mode_tproxy)
    RootProxyRunMode.Redirect -> stringResource(R.string.proxy_mode_redirect)
    RootProxyRunMode.Mixed -> stringResource(R.string.proxy_mode_mixed)
    RootProxyRunMode.Enhance -> stringResource(R.string.proxy_mode_enhance)
}

@Composable
private fun RootIpv6Mode.label(): String = when (this) {
    RootIpv6Mode.Enable -> stringResource(R.string.proxy_ipv6_mode_enable)
    RootIpv6Mode.Bypass -> stringResource(R.string.proxy_ipv6_mode_bypass)
    RootIpv6Mode.Disable -> stringResource(R.string.proxy_ipv6_mode_disable)
}
