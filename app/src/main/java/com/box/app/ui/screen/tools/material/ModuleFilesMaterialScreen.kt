package com.box.app.ui.screen.tools.material
import com.box.app.ui.screen.tools.*

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.InsertDriveFile
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeFlexibleTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.box.app.ui.component.material.MaterialExpressiveDropdownMenu as DropdownMenu
import com.box.app.R
import com.box.app.data.backend.ModuleFilesRepository
import com.box.app.ui.component.material.MaterialExpressiveActionDropdownMenuItem
import com.box.app.ui.component.material.MaterialExpressiveDropdownMenuGroup
import com.box.app.ui.component.material.MaterialMonetActionIconButton
import com.box.app.ui.component.material.MaterialSegmentedGroup
import com.box.app.ui.component.material.MaterialSegmentedItem
import com.box.app.ui.component.material.MaterialSegmentedSurface
import com.box.app.ui.component.material.materialMonetPageContainerColor
import com.box.app.ui.component.material.materialMonetTopAppBarBlur
import com.box.app.ui.component.material.materialMonetBlurSource
import com.box.app.ui.component.material.materialMonetTopAppBarContainerColor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)@Composable
fun ModuleFilesMaterialScreen(
    onBack: () -> Unit,
    onOpenFile: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(rememberTopAppBarState())
    val browserState = rememberModuleFilesBrowserState()
    val listState = rememberLazyListState(
        initialFirstVisibleItemIndex = browserState.savedScrollIndex,
        initialFirstVisibleItemScrollOffset = browserState.savedScrollOffset
    )
    val haptic = LocalHapticFeedback.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val pullToRefreshState = rememberPullToRefreshState()
    var isSearching by rememberSaveable { mutableStateOf(false) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var showMenu by rememberSaveable { mutableStateOf(false) }
    var createFileDialogVisible by rememberSaveable { mutableStateOf(false) }
    var createFolderDialogVisible by rememberSaveable { mutableStateOf(false) }
    var downloadDialogVisible by rememberSaveable { mutableStateOf(false) }
    var isDownloading by rememberSaveable { mutableStateOf(false) }
    var contextMenuEntry by remember { mutableStateOf<com.box.app.data.backend.ModuleFilesRepository.Entry?>(null) }
    var deleteConfirmEntry by remember { mutableStateOf<com.box.app.data.backend.ModuleFilesRepository.Entry?>(null) }
    var renameEntry by remember { mutableStateOf<com.box.app.data.backend.ModuleFilesRepository.Entry?>(null) }
    var isUpdating by rememberSaveable { mutableStateOf(false) }
    var exportEntry by remember { mutableStateOf<com.box.app.data.backend.ModuleFilesRepository.Entry?>(null) }

    val filteredEntries = browserState.entries.filter { entry ->
        searchQuery.isBlank() || entry.name.contains(searchQuery, ignoreCase = true)
    }
    val showRefreshIndicator = browserState.isRefreshing ||
        (browserState.isLoading && browserState.entries.isEmpty())

    val closeSearch = {
        isSearching = false
        searchQuery = ""
    }

    fun showToast(message: String) {
        Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
    }

    fun openEntry(entry: ModuleFilesRepository.Entry) {
        if (entry.isDirectory) {
            browserState.openDirectory(entry)
            searchQuery = ""
            return
        }
        if (!moduleFileCanOpen(entry.name)) {
            showToast(context.getString(R.string.module_file_editor_not_supported_type))
            return
        }
        browserState.saveScrollForReturn(
            index = listState.firstVisibleItemIndex,
            offset = listState.firstVisibleItemScrollOffset
        )
        searchQuery = ""
        onOpenFile(entry.relativePath)
    }

    val importFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            isUpdating = true
            val fileName = moduleFileNameFromUri(context, uri)
            val bytesResult = withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openInputStream(uri)?.use { input ->
                        input.readBytes()
                    } ?: error("Unable to open input stream")
                }
            }
            if (fileName.isNullOrBlank()) {
                isUpdating = false
                showToast(context.getString(R.string.module_files_import_failed))
                return@launch
            }
            bytesResult.fold(
                onSuccess = { content ->
                    browserState.importFile(fileName, content) { result ->
                        isUpdating = false
                        showToast(
                            if (result.data != null) {
                                context.getString(R.string.module_files_import_success)
                            } else {
                                result.error ?: context.getString(R.string.module_files_import_failed)
                            }
                        )
                    }
                },
                onFailure = {
                    isUpdating = false
                    showToast(it.message ?: context.getString(R.string.module_files_import_failed))
                }
            )
        }
    }

    val exportFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("*/*")
    ) { uri ->
        val entry = exportEntry
        exportEntry = null
        if (uri == null || entry == null) return@rememberLauncherForActivityResult
        scope.launch {
            isUpdating = true
            val result = ModuleFilesRepository.exportFile(entry.relativePath)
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

    fun exportEntry(entry: ModuleFilesRepository.Entry) {
        if (entry.isDirectory) return
        exportEntry = entry
        exportFileLauncher.launch(entry.name)
    }

    fun launchImportPicker() {
        importFileLauncher.launch(arrayOf("*/*"))
    }

    BackHandler(enabled = isSearching) {
        closeSearch()
    }

    androidx.compose.runtime.LaunchedEffect(listState, browserState) {
        snapshotFlow {
            listState.firstVisibleItemIndex to listState.firstVisibleItemScrollOffset
        }.collect { (index, offset) ->
            browserState.updateSavedScroll(index, offset)
        }
    }

    androidx.compose.runtime.LaunchedEffect(browserState.isLoading, browserState.entries.size) {
        if (!browserState.isLoading && browserState.shouldRestoreScroll()) {
            withFrameNanos { }
            listState.scrollToItem(browserState.savedScrollIndex, browserState.savedScrollOffset)
            browserState.consumeScrollRestore()
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = materialMonetPageContainerColor(),
        topBar = {
            Surface(
                modifier = Modifier.materialMonetTopAppBarBlur(),
                color = materialMonetTopAppBarContainerColor()
            ) {
                Column {
                    LargeFlexibleTopAppBar(
                        navigationIcon = {
                            IconButton(onClick = onBack) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = stringResource(R.string.back)
                                )
                            }
                        },
                        title = { Text(stringResource(R.string.tools_module_files_title)) },
                        actions = {
                            MaterialMonetActionIconButton(
                                onClick = {
                                    if (isSearching) {
                                        closeSearch()
                                    } else {
                                        isSearching = true
                                    }
                                },
                                active = isSearching
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Search,
                                    contentDescription = stringResource(R.string.module_files_search)
                                )
                            }
                            Box {
                                IconButton(onClick = { showMenu = true }) {
                                    Icon(
                                        imageVector = Icons.Filled.MoreVert,
                                        contentDescription = stringResource(R.string.module_files_more)
                                    )
                                }
                                DropdownMenu(
                                    expanded = showMenu,
                                    onDismissRequest = { showMenu = false }
                                ) {
                                    MaterialExpressiveDropdownMenuGroup {
                                        val actions = listOf(
                                            stringResource(R.string.module_files_import) to {
                                                showMenu = false
                                                launchImportPicker()
                                            },
                                            stringResource(R.string.module_files_download) to {
                                                showMenu = false
                                                downloadDialogVisible = true
                                            },
                                            stringResource(R.string.module_files_new_file) to {
                                                showMenu = false
                                                createFileDialogVisible = true
                                            },
                                            stringResource(R.string.module_files_new_folder) to {
                                                showMenu = false
                                                createFolderDialogVisible = true
                                            }
                                        )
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
                            }                        },
                        colors = com.box.app.ui.component.material.materialMonetTopAppBarColors(),
                        windowInsets = WindowInsets.safeDrawing.only(
                            WindowInsetsSides.Top + WindowInsetsSides.Horizontal
                        ),
                        scrollBehavior = scrollBehavior
                    )

                    AnimatedVisibility(
                        visible = isSearching,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut()
                    ) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            modifier = Modifier
                                .fillMaxWidth()
                                .windowInsetsPadding(
                                    WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)
                                )
                                .padding(start = 16.dp, end = 16.dp, bottom = 8.dp),
                            singleLine = true,
                            shape = RoundedCornerShape(28.dp),
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.Search,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            },
                            trailingIcon = {
                                if (searchQuery.isNotEmpty()) {
                                    IconButton(onClick = { searchQuery = "" }) {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                        )
                    }
                }
            }
        },
        contentWindowInsets = WindowInsets.safeDrawing.only(
            WindowInsetsSides.Top + WindowInsetsSides.Horizontal
        )
    ) { innerPadding ->
        PullToRefreshBox(
            modifier = Modifier
                .fillMaxSize()
                .materialMonetBlurSource(),
            isRefreshing = showRefreshIndicator,
            onRefresh = {
                haptic.performHapticFeedback(HapticFeedbackType.VirtualKey)
                browserState.refresh()
            },
            state = pullToRefreshState,
            indicator = {
                PullToRefreshDefaults.LoadingIndicator(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = innerPadding.calculateTopPadding()),
                    isRefreshing = showRefreshIndicator,
                    state = pullToRefreshState,
                )
            }
        ) {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .nestedScroll(scrollBehavior.nestedScrollConnection),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    top = innerPadding.calculateTopPadding() + 12.dp,
                    end = 16.dp,
                    bottom = innerPadding.calculateBottomPadding() + 12.dp
                )
            ) {
                item {
                    MaterialSegmentedGroup(
                        modifier = Modifier.fillMaxWidth(),
                        content = buildList {
                            if (browserState.canNavigateUp) {
                                add {
                                    ModuleFilesMaterialItem(
                                        icon = Icons.Rounded.FolderOpen,
                                        title = stringResource(R.string.module_files_parent_directory),
                                        onClick = {
                                            browserState.navigateUp()
                                            closeSearch()
                                        }
                                    )
                                }
                            }

                            if (browserState.errorMessage != null && filteredEntries.isEmpty()) {
                                add {
                                    MaterialSegmentedSurface(modifier = Modifier.fillMaxWidth()) {
                                        Text(
                                            text = browserState.errorMessage.orEmpty(),
                                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 18.dp),
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.error
                                        )
                                    }
                                }
                            } else if (browserState.isLoading && filteredEntries.isEmpty()) {
                                add {
                                    MaterialSegmentedSurface(modifier = Modifier.fillMaxWidth()) {
                                        Text(
                                            text = stringResource(R.string.module_files_loading),
                                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 18.dp),
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.outline
                                        )
                                    }
                                }
                            } else if (filteredEntries.isEmpty()) {
                                add {
                                    MaterialSegmentedSurface(modifier = Modifier.fillMaxWidth()) {
                                        Text(
                                            text = if (searchQuery.isNotBlank()) {
                                                stringResource(R.string.module_files_no_results)
                                            } else {
                                                stringResource(R.string.module_files_empty)
                                            },
                                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 18.dp),
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.outline
                                        )
                                    }
                                }
                            } else {
                                filteredEntries.forEach { entry ->
                                    add {
                                        Box(modifier = Modifier.fillMaxWidth()) {
                                            MaterialSegmentedItem(
                                                onClick = { openEntry(entry) },
                                                onLongClick = {
                                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                    contextMenuEntry = entry
                                                },
                                                enabled = true,
                                                leadingContent = {
                                                    Icon(
                                                        imageVector = if (entry.isDirectory) Icons.Rounded.Folder
                                                        else Icons.AutoMirrored.Rounded.InsertDriveFile,
                                                        contentDescription = null
                                                    )
                                                },
                                                headlineContent = { Text(text = entry.name) },
                                                trailingContent = {
                                                    if (entry.isDirectory) {
                                                        Icon(
                                                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                                            contentDescription = null,
                                                            tint = MaterialTheme.colorScheme.outline
                                                        )
                                                    } else {
                                                        Box(
                                                            contentAlignment = Alignment.CenterEnd
                                                        ) {
                                                            androidx.compose.foundation.layout.Row(
                                                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                                                verticalAlignment = Alignment.CenterVertically
                                                            ) {
                                                                moduleFileTrailingLabel(entry.name)?.let { label ->
                                                                    ModuleFilesMaterialTypeChip(text = label)
                                                                }
                                                                if (moduleFileCanOpen(entry.name)) {
                                                                    Icon(
                                                                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                                                        contentDescription = null,
                                                                        tint = MaterialTheme.colorScheme.outline
                                                                    )
                                                                }
                                                            }
                                                        }
                                                    }
                                                }
                                            )
                                            DropdownMenu(
                                                expanded = contextMenuEntry == entry,
                                                onDismissRequest = { contextMenuEntry = null }
                                            ) {
                                                val updateLabel = stringResource(R.string.module_files_update)
                                                val exportLabel = stringResource(R.string.module_files_export)
                                                val renameLabel = stringResource(R.string.module_files_rename)
                                                val deleteLabel = stringResource(R.string.module_files_delete)
                                                val actions = buildList<Pair<String, () -> Unit>> {
                                                    if (!entry.isDirectory && browserState.hasCachedUrl(entry, context)) {
                                                        add(
                                                            updateLabel to {
                                                                contextMenuEntry = null
                                                                isUpdating = true
                                                                browserState.updateFile(entry, context) { result ->
                                                                    isUpdating = false
                                                                    showToast(
                                                                        if (result.data != null) {
                                                                            context.getString(R.string.module_files_update_success)
                                                                        } else {
                                                                            result.error
                                                                                ?: context.getString(R.string.module_files_update_failed)
                                                                        }
                                                                    )
                                                                }
                                                            }
                                                        )
                                                    }
                                                    if (!entry.isDirectory) {
                                                        add(exportLabel to {
                                                            contextMenuEntry = null
                                                            exportEntry(entry)
                                                        })
                                                    }
                                                    add(renameLabel to {
                                                        contextMenuEntry = null
                                                        renameEntry = entry
                                                    })
                                                    add(deleteLabel to {
                                                        contextMenuEntry = null
                                                        deleteConfirmEntry = entry
                                                    })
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
                                }
                            }
                        }
                    )
                }
            }
        }
    }

    ModuleFilesMaterialNameDialog(
        visible = createFileDialogVisible,
        title = stringResource(R.string.module_files_new_file),
        hint = stringResource(R.string.module_files_name_hint),
        onDismiss = { createFileDialogVisible = false },
        onConfirm = { name ->
            browserState.createFile(name) { createFileDialogVisible = false }
        }
    )

    ModuleFilesMaterialNameDialog(
        visible = createFolderDialogVisible,
        title = stringResource(R.string.module_files_new_folder),
        hint = stringResource(R.string.module_files_name_hint),
        onDismiss = { createFolderDialogVisible = false },
        onConfirm = { name ->
            browserState.createFolder(name) { createFolderDialogVisible = false }
        }
    )

    ModuleFilesMaterialDownloadDialog(
        visible = downloadDialogVisible,
        isDownloading = isDownloading,
        onDismiss = { downloadDialogVisible = false },
        onConfirm = { url, fileName, userAgent ->
            isDownloading = true
            browserState.downloadFile(url, fileName, userAgent, context) { result ->
                isDownloading = false
                if (result.data != null) {
                    downloadDialogVisible = false
                } else {
                    showToast(result.error ?: context.getString(R.string.module_files_download_failed))
                }
            }
        }
    )

    // Delete confirmation dialog
    if (deleteConfirmEntry != null) {
        val entry = deleteConfirmEntry!!
        AlertDialog(
            onDismissRequest = { deleteConfirmEntry = null },
            title = { Text(stringResource(R.string.module_files_delete_confirm_title)) },
            text = { Text(stringResource(R.string.module_files_delete_confirm_message, entry.name)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        deleteConfirmEntry = null
                        browserState.deleteItem(entry, context)
                    },
                    colors = androidx.compose.material3.ButtonDefaults.textButtonColors(
                        contentColor = MaterialTheme.colorScheme.error
                    )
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

    // Rename dialog
    if (renameEntry != null) {
        val entry = renameEntry!!
        ModuleFilesMaterialNameDialog(
            visible = true,
            title = stringResource(R.string.module_files_rename_title),
            hint = stringResource(R.string.module_files_rename_hint),
            initialValue = entry.name,
            onDismiss = { renameEntry = null },
            onConfirm = { newName ->
                renameEntry = null
                browserState.renameItem(entry, newName, context) { result ->
                    if (result.data == null) {
                        showToast(result.error ?: context.getString(R.string.module_files_update_failed))
                    }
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
private fun ModuleFilesMaterialItem(
    icon: ImageVector,
    title: String,
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
    trailing: @Composable (() -> Unit)? = {
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.outline
        )
    }
) {
    MaterialSegmentedItem(
        onClick = onClick ?: {},
        onLongClick = onLongClick,
        enabled = onClick != null,
        leadingContent = {
            Icon(
                imageVector = icon,
                contentDescription = null
            )
        },
        headlineContent = { Text(text = title) },
        trailingContent = trailing
    )
}

@Composable
private fun ModuleFilesMaterialTypeChip(text: String) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.72f)
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSecondaryContainer
        )
    }
}

@Composable
private fun ModuleFilesMaterialNameDialog(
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
private fun ModuleFilesMaterialDownloadDialog(
    visible: Boolean,
    isDownloading: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (String, String, String) -> Unit
) {
    if (!visible) return

    var url by remember { mutableStateOf("") }
    var fileName by remember { mutableStateOf("") }
    val context = LocalContext.current
    var userAgent by remember { mutableStateOf(ModuleFilesRepository.DownloadUserAgentCache.get(context)) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.module_files_download_title)) },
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
                    label = { Text(stringResource(R.string.module_files_download_file_name)) },
                    placeholder = { Text(stringResource(R.string.module_files_download_file_name_hint)) }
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
