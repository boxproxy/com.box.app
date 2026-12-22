package com.box.app.ui.screen.settings.material
import com.box.app.ui.screen.settings.*

import android.content.Context
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.RadioButtonChecked
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeFlexibleTopAppBar
import androidx.compose.material3.ListItemColors
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.box.app.BuildVariantConfig
import com.box.app.ui.component.material.MaterialExpressiveDropdownMenu as DropdownMenu
import com.box.app.R
import com.box.app.data.backend.ModuleFilesRepository
import com.box.app.data.backend.ProxySettingsRepository
import com.box.app.data.backend.ProxySettingsRepository.BasicProxyConfig
import com.box.app.data.backend.ProxySettingsRepository.RootIpv6Mode
import com.box.app.data.backend.ProxySettingsRepository.RootProxyCore
import com.box.app.data.backend.ProxySettingsRepository.RootProxyRunMode
import com.box.app.ui.component.material.MaterialExpressiveActionDropdownMenuItem
import com.box.app.ui.component.material.MaterialExpressiveDropdownMenuGroup
import com.box.app.ui.component.material.MaterialExpressiveSelectableDropdownMenuItem
import com.box.app.ui.component.material.MaterialSegmentedDropdownItem
import com.box.app.ui.component.material.MaterialSegmentedGroup
import com.box.app.ui.component.material.MaterialSegmentedItem
import com.box.app.ui.component.material.MaterialSegmentedSurface
import com.box.app.ui.component.material.MaterialSegmentedSwitchItem
import com.box.app.ui.component.material.materialMonetCardContainerColor
import com.box.app.ui.component.material.materialMonetPageContainerColor
import com.box.app.ui.component.material.materialMonetTopAppBarBlur
import com.box.app.ui.component.material.materialMonetBlurSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ProxyConfigMaterialScreen(
    onBack: () -> Unit,
    onOpenConfigFile: (String) -> Unit,
    onOpenStartupConfig: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(rememberTopAppBarState())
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
    var showCoreMenu by remember { mutableStateOf(false) }
    var showModeMenu by remember { mutableStateOf(false) }
    var showIpv6Menu by remember { mutableStateOf(false) }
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
            .background(materialMonetPageContainerColor()),
        containerColor = materialMonetPageContainerColor(),
        topBar = {
            LargeFlexibleTopAppBar(
                modifier = Modifier.materialMonetTopAppBarBlur(),
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.back)
                        )
                    }
                },
                title = { Text(stringResource(R.string.proxy_config_title)) },
                colors = com.box.app.ui.component.material.materialMonetTopAppBarColors(),
                windowInsets = WindowInsets.safeDrawing.only(
                    WindowInsetsSides.Top + WindowInsetsSides.Horizontal
                ),
                scrollBehavior = scrollBehavior
            )
        },
        contentWindowInsets = WindowInsets.safeDrawing.only(
            WindowInsetsSides.Top + WindowInsetsSides.Horizontal
        )
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .materialMonetBlurSource()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .nestedScroll(scrollBehavior.nestedScrollConnection)
                    .verticalScroll(rememberScrollState())
                    .padding(
                        PaddingValues(
                            start = 16.dp,
                            top = paddingValues.calculateTopPadding() + 12.dp,
                            end = 16.dp,
                            bottom = paddingValues.calculateBottomPadding() + 12.dp
                        )
                    ),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
            when {
                loadResult == null -> {
                    ProxyConfigMaterialStatusCard(
                        text = stringResource(R.string.proxy_backend_loading)
                    )
                }

                loadResult?.data != null -> {
                    MaterialSegmentedGroup(
                        modifier = Modifier.fillMaxWidth(),
                        content = buildList<@Composable () -> Unit> {
                            add {
                                ProxyDropdownSettingItem(
                                    title = stringResource(R.string.proxy_core_title),
                                    selectedText = selectedCore.label(),
                                    expanded = showCoreMenu,
                                    onExpandedChange = { showCoreMenu = it }
                                ) {
                                    MaterialExpressiveDropdownMenuGroup {
                                        availableCores.forEachIndexed { index, core ->
                                            MaterialExpressiveSelectableDropdownMenuItem(
                                                selected = selectedCore == core,
                                                itemIndex = index,
                                                itemCount = availableCores.size,
                                                text = { Text(core.label()) },
                                                onClick = {
                                                    showCoreMenu = false
                                                    val previousCore = selectedCore
                                                    if (core != previousCore) {
                                                        selectedCore = core
                                                        scope.launch {
                                                            val result = ProxySettingsRepository.updateCurrentCore(core)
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
                                        }
                                    }
                                }
                            }
                            add {
                                ProxyDropdownSettingItem(
                                    title = stringResource(R.string.proxy_mode_title),
                                    selectedText = selectedMode.label(),
                                    expanded = showModeMenu,
                                    onExpandedChange = { showModeMenu = it }
                                ) {
                                    MaterialExpressiveDropdownMenuGroup {
                                        RootProxyRunMode.entries.forEachIndexed { index, mode ->
                                            MaterialExpressiveSelectableDropdownMenuItem(
                                                selected = selectedMode == mode,
                                                itemIndex = index,
                                                itemCount = RootProxyRunMode.entries.size,
                                                text = { Text(mode.label()) },
                                                onClick = {
                                                    showModeMenu = false
                                                    val previousMode = selectedMode
                                                    if (mode != previousMode) {
                                                        selectedMode = mode
                                                        scope.launch {
                                                            val result = ProxySettingsRepository.updateRunMode(mode)
                                                            if (!result.error.isNullOrBlank()) {
                                                                selectedMode = previousMode
                                                                showSaveFailed()
                                                            }
                                                        }
                                                    }
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                            add {
                                ProxyDropdownSettingItem(
                                    title = stringResource(R.string.proxy_ipv6_title),
                                    selectedText = selectedIpv6Mode.label(),
                                    expanded = showIpv6Menu,
                                    onExpandedChange = { showIpv6Menu = it }
                                ) {
                                    MaterialExpressiveDropdownMenuGroup {
                                        RootIpv6Mode.entries.forEachIndexed { index, mode ->
                                            MaterialExpressiveSelectableDropdownMenuItem(
                                                selected = selectedIpv6Mode == mode,
                                                itemIndex = index,
                                                itemCount = RootIpv6Mode.entries.size,
                                                text = { Text(mode.label()) },
                                                onClick = {
                                                    showIpv6Menu = false
                                                    val previousMode = selectedIpv6Mode
                                                    if (mode != previousMode) {
                                                        selectedIpv6Mode = mode
                                                        scope.launch {
                                                            val result = ProxySettingsRepository.updateIpv6Mode(mode)
                                                            if (!result.error.isNullOrBlank()) {
                                                                selectedIpv6Mode = previousMode
                                                                showSaveFailed()
                                                            }
                                                        }
                                                    }
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                            if (BuildVariantConfig.supportsAutoModifyConfig) {
                                add {
                                    MaterialSegmentedSwitchItem(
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
                        }
                    )

                    MaterialSegmentedGroup(
                        modifier = Modifier.fillMaxWidth(),
                        content = listOf {
                            MaterialSegmentedItem(
                                onClick = onOpenStartupConfig,
                                headlineContent = {
                                    Text(stringResource(R.string.startup_config_title))
                                },
                                trailingContent = {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                        contentDescription = null
                                    )
                                }
                            )
                        }
                    )

                    MaterialSegmentedGroup(
                        modifier = Modifier.fillMaxWidth(),
                        title = stringResource(R.string.proxy_config_selection_title),
                        titleTrailingContent = {
                            Box {
                                ProxyConfigMaterialTitleAddButton(
                                    onClick = { showAddConfigMenu = true },
                                    contentDescription = stringResource(R.string.proxy_config_add)
                                )
                                ProxyConfigMaterialAddMenu(
                                    expanded = showAddConfigMenu,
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
                        },
                        content = when {
                            configEntries.isNotEmpty() -> {
                                configEntries.map { entry ->
                                    {
                                        ProxyConfigEntryItem(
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
                            }

                            !configEntriesError.isNullOrBlank() -> {
                                listOf {
                                    ProxyConfigMaterialStatusCard(
                                        text = configEntriesError.orEmpty(),
                                        isError = true
                                    )
                                }
                            }

                            else -> {
                                listOf {
                                    ProxyConfigMaterialStatusCard(
                                        text = stringResource(R.string.proxy_config_selection_empty)
                                    )
                                }
                            }
                        }
                    )
                }

                else -> {
                    ProxyConfigMaterialStatusCard(
                        text = loadResult?.error ?: stringResource(R.string.proxy_backend_load_failed),
                        isError = true
                    )
                }
            }
            }
        }
    }

    ProxyConfigMaterialNameDialog(
        visible = createConfigDialogVisible,
        title = stringResource(R.string.proxy_config_create),
        hint = selectedCore.defaultConfigFileNameHint(),
        onDismiss = { createConfigDialogVisible = false },
        onConfirm = ::createConfigFile
    )

    ProxyConfigMaterialDownloadDialog(
        visible = downloadDialogVisible,
        isDownloading = isDownloading,
        selectedCore = selectedCore,
        onDismiss = { downloadDialogVisible = false },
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
        ProxyConfigMaterialNameDialog(
            visible = true,
            title = stringResource(R.string.module_files_rename_title),
            hint = stringResource(R.string.module_files_rename_hint),
            initialValue = entry.name,
            onDismiss = { renameEntry = null },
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
        AlertDialog(
            onDismissRequest = { deleteConfirmEntry = null },
            title = { Text(stringResource(R.string.module_files_delete_confirm_title)) },
            text = { Text(stringResource(R.string.module_files_delete_confirm_message, entry.name)) },
            confirmButton = {
                TextButton(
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
                    }
                ) {
                    Text(stringResource(R.string.module_files_delete))
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteConfirmEntry = null }) {
                    Text(stringResource(android.R.string.cancel))
                }
            }
        )
    }

    if (isUpdating) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.24f)),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator(
                modifier = Modifier.size(36.dp),
                strokeWidth = 3.dp
            )
        }
    }
}

@Composable
private fun ProxyConfigMaterialAddMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    onCreate: () -> Unit,
    onImport: () -> Unit,
    onDownload: () -> Unit
) {
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismissRequest,
        modifier = Modifier
    ) {
        val actions = listOf(
            stringResource(R.string.proxy_config_create) to onCreate,
            stringResource(R.string.proxy_config_import) to onImport,
            stringResource(R.string.module_files_download) to onDownload
        )
        MaterialExpressiveDropdownMenuGroup {
            actions.forEachIndexed { index, (label, action) ->
                MaterialExpressiveActionDropdownMenuItem(
                    itemIndex = index,
                    itemCount = actions.size,
                    text = { Text(label) },
                    onClick = action
                )
            }
        }
    }
}

@Composable
private fun ProxyConfigMaterialTitleAddButton(
    onClick: () -> Unit,
    contentDescription: String
) {
    Box(
        modifier = Modifier
            .size(28.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Rounded.Add,
            contentDescription = contentDescription,
            modifier = Modifier.size(20.dp),
            tint = MaterialTheme.colorScheme.primary
        )
    }
}

@Composable
private fun ProxyDropdownSettingItem(
    title: String,
    selectedText: String,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    MaterialSegmentedDropdownItem(
        title = title,
        selectedText = selectedText,
        expanded = expanded,
        onExpandedChange = onExpandedChange,
        content = content
    )
}

@Composable
private fun ProxyConfigEntryItem(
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
    Box(modifier = Modifier.fillMaxWidth()) {
        MaterialSegmentedItem(
            onClick = onClick,
            onLongClick = onLongClick,
            colors = proxyConfigEntryItemColors(selected),
            headlineContent = { Text(text = title) },
            trailingContent = {
                Icon(
                    imageVector = if (selected) {
                        Icons.Rounded.RadioButtonChecked
                    } else {
                        Icons.Rounded.RadioButtonUnchecked
                    },
                    contentDescription = null,
                    tint = if (selected) {
                        MaterialTheme.colorScheme.onTertiaryContainer
                    } else {
                        MaterialTheme.colorScheme.outline
                    }
                )
            }
        )
        DropdownMenu(
            expanded = contextMenuVisible,
            onDismissRequest = onDismissContextMenu,
            modifier = Modifier.align(Alignment.TopEnd)
        ) {
            val editLabel = stringResource(R.string.proxy_config_edit)
            val updateLabel = stringResource(R.string.module_files_update)
            val exportLabel = stringResource(R.string.module_files_export)
            val renameLabel = stringResource(R.string.module_files_rename)
            val deleteLabel = stringResource(R.string.module_files_delete)
            val actions = buildList<Pair<String, () -> Unit>> {
                add(editLabel to onEdit)
                if (showUpdate) {
                    add(updateLabel to onUpdate)
                }
                add(exportLabel to onExport)
                add(renameLabel to onRename)
                add(deleteLabel to onDelete)
            }
            MaterialExpressiveDropdownMenuGroup {
                actions.forEachIndexed { index, (label, action) ->
                    MaterialExpressiveActionDropdownMenuItem(
                        itemIndex = index,
                        itemCount = actions.size,
                        text = { Text(label) },
                        onClick = action
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun proxyConfigEntryItemColors(selected: Boolean): ListItemColors {
    val colorScheme = MaterialTheme.colorScheme
    return ListItemDefaults.segmentedColors().
    copy(
        containerColor = if (selected) {
            colorScheme.tertiaryContainer
        } else {
            materialMonetCardContainerColor()
        },
        disabledContainerColor = materialMonetCardContainerColor(),
        contentColor = if (selected) colorScheme.onTertiaryContainer else colorScheme.onSurface,
        trailingContentColor = if (selected) colorScheme.onTertiaryContainer else colorScheme.outline,
        supportingContentColor = if (selected) {
            colorScheme.onTertiaryContainer.copy(alpha = 0.7f)
        } else {
            colorScheme.onSurface.copy(alpha = 0.7f)
        }
    )
}

@Composable
private fun ProxyConfigMaterialStatusCard(
    text: String,
    isError: Boolean = false
) {
    MaterialSegmentedSurface(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 18.dp),
            style = MaterialTheme.typography.bodyMedium,
            color = if (isError) {
                MaterialTheme.colorScheme.error
            } else {
                MaterialTheme.colorScheme.outline
            }
        )
    }
}

@Composable
private fun ProxyConfigMaterialDownloadDialog(
    visible: Boolean,
    isDownloading: Boolean,
    selectedCore: RootProxyCore,
    onDismiss: () -> Unit,
    onConfirm: (String, String, String) -> Unit
) {
    if (!visible) return

    val context = LocalContext.current
    var url by remember { mutableStateOf("") }
    var fileName by remember { mutableStateOf("") }
    var userAgent by remember { mutableStateOf(ModuleFilesRepository.DownloadUserAgentCache.get(context)) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.proxy_config_download_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = userAgent,
                    onValueChange = { userAgent = it },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    label = { Text(stringResource(R.string.module_files_download_user_agent)) }
                )
                OutlinedTextField(
                    value = url,
                    onValueChange = { url = it },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    label = { Text(stringResource(R.string.module_files_download_url)) },
                    placeholder = { Text(stringResource(R.string.module_files_download_url_hint)) }
                )
                OutlinedTextField(
                    value = fileName,
                    onValueChange = { fileName = it },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    label = { Text(stringResource(R.string.proxy_config_download_config_name)) },
                    placeholder = { Text(selectedCore.defaultConfigFileNameHint()) }
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val trimmedUrl = url.trim()
                    val trimmedName = fileName.trim()
                    if (trimmedUrl.isNotBlank() && trimmedName.isNotBlank()) {
                        ModuleFilesRepository.DownloadUserAgentCache.save(context, userAgent)
                        onConfirm(trimmedUrl, trimmedName, userAgent)
                    }
                },
                enabled = !isDownloading
            ) {
                Text(if (isDownloading) stringResource(R.string.module_files_download) else stringResource(android.R.string.ok))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isDownloading) {
                Text(stringResource(android.R.string.cancel))
            }
        }
    )
}

@Composable
private fun ProxyConfigMaterialNameDialog(
    visible: Boolean,
    title: String,
    hint: String,
    initialValue: String = "",
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    if (!visible) return

    var value by remember(title, initialValue) { mutableStateOf(initialValue) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            OutlinedTextField(
                value = value,
                onValueChange = { value = it },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                placeholder = { Text(hint) }
            )
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val trimmed = value.trim()
                    if (trimmed.isNotEmpty()) {
                        onConfirm(trimmed)
                    }
                }
            ) {
                Text(stringResource(android.R.string.ok))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(android.R.string.cancel))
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
