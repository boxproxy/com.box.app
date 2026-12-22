package com.box.app.ui.screen.tools.miuix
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
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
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
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.box.app.R
import com.box.app.data.backend.ModuleFilesRepository
import com.box.app.ui.component.BoxListPopupDefaults
import com.box.app.ui.component.miuix.MiuixPreferenceStartIcon
import com.box.app.ui.theme.LocalEnableBlur
import com.box.app.ui.util.miuixTopBarProgressiveBlur
import com.box.app.ui.util.miuixBlurSource
import com.box.app.ui.util.rememberMiuixBlurBackdrop
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import com.box.app.ui.component.miuix.MiuixCard as Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.DropdownImpl
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.InfiniteProgressIndicator
import top.yukonga.miuix.kmp.basic.InputField
import top.yukonga.miuix.kmp.basic.ListPopupColumn
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.PopupPositionProvider
import top.yukonga.miuix.kmp.basic.PullToRefresh
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.basic.TopAppBar
import top.yukonga.miuix.kmp.basic.rememberPullToRefreshState
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Back
import top.yukonga.miuix.kmp.icon.extended.ChevronForward
import top.yukonga.miuix.kmp.icon.extended.File
import top.yukonga.miuix.kmp.icon.extended.Folder
import top.yukonga.miuix.kmp.icon.extended.MoreCircle
import top.yukonga.miuix.kmp.icon.extended.Search
import top.yukonga.miuix.kmp.overlay.OverlayDialog
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.overScrollVertical
import top.yukonga.miuix.kmp.utils.scrollEndHaptic
import top.yukonga.miuix.kmp.window.WindowListPopup
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun ModuleFilesMiuixScreen(
    onBack: () -> Unit,
    onOpenFile: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val scrollBehavior = MiuixScrollBehavior()
    val browserState = rememberModuleFilesBrowserState()
    val listState = rememberLazyListState(
        initialFirstVisibleItemIndex = browserState.savedScrollIndex,
        initialFirstVisibleItemScrollOffset = browserState.savedScrollOffset
    )
    val enableBlur = LocalEnableBlur.current
    val blurBackdrop = rememberMiuixBlurBackdrop(
        enabled = enableBlur,
        backgroundColor = MiuixTheme.colorScheme.surface
    )
    val blurActive = blurBackdrop != null
    val pullToRefreshState = rememberPullToRefreshState()
    val refreshTexts = listOf(
        stringResource(R.string.refresh_pulling),
        stringResource(R.string.refresh_release),
        stringResource(R.string.refresh_refresh),
        stringResource(R.string.refresh_complete),
    )
    var isSearching by rememberSaveable { mutableStateOf(false) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var showMenu by rememberSaveable { mutableStateOf(false) }
    var createFileDialogVisible by rememberSaveable { mutableStateOf(false) }
    var createFolderDialogVisible by rememberSaveable { mutableStateOf(false) }
    var downloadDialogVisible by rememberSaveable { mutableStateOf(false) }
    var isDownloading by rememberSaveable { mutableStateOf(false) }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    var contextMenuEntry by remember { mutableStateOf<com.box.app.data.backend.ModuleFilesRepository.Entry?>(null) }
    var deleteConfirmEntry by remember { mutableStateOf<com.box.app.data.backend.ModuleFilesRepository.Entry?>(null) }
    var renameEntry by remember { mutableStateOf<com.box.app.data.backend.ModuleFilesRepository.Entry?>(null) }
    var isUpdating by rememberSaveable { mutableStateOf(false) }
    var exportEntry by remember { mutableStateOf<com.box.app.data.backend.ModuleFilesRepository.Entry?>(null) }

    val filteredEntries = browserState.entries.filter { entry ->
        searchQuery.isBlank() || entry.name.contains(searchQuery, ignoreCase = true)
    }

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
        modifier = modifier
            .fillMaxSize()
            .background(MiuixTheme.colorScheme.surface),
        topBar = {
            Box(
                modifier = Modifier.miuixTopBarProgressiveBlur(
                    backdrop = blurBackdrop
                )
            ) {
                Column {
                    TopAppBar(
                        color = if (blurActive) Color.Transparent else MiuixTheme.colorScheme.surface,
                        title = stringResource(R.string.tools_module_files_title),
                        navigationIcon = {
                            IconButton(onClick = onBack) {
                                Icon(
                                    imageVector = MiuixIcons.Back,
                                    contentDescription = stringResource(R.string.back),
                                    tint = MiuixTheme.colorScheme.onSurface
                                )
                            }
                        },
                        actions = {
                            IconButton(
                                onClick = {
                                    if (isSearching) {
                                        closeSearch()
                                    } else {
                                        isSearching = true
                                    }
                                }
                            ) {
                                Icon(
                                    imageVector = MiuixIcons.Search,
                                    contentDescription = stringResource(R.string.module_files_search),
                                    tint = if (isSearching) {
                                        MiuixTheme.colorScheme.primary
                                    } else {
                                        MiuixTheme.colorScheme.onSurface
                                    }
                                )
                            }
                            Box {
                                WindowListPopup(
                                    show = showMenu,
                                    popupPositionProvider = BoxListPopupDefaults.MenuPositionProvider,
                                    alignment = PopupPositionProvider.Align.TopEnd,
                                    onDismissRequest = { showMenu = false }
                                ) {
                                    ListPopupColumn {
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
                                IconButton(
                                    onClick = { showMenu = true },
                                    holdDownState = showMenu
                                ) {
                                    Icon(
                                        imageVector = MiuixIcons.MoreCircle,
                                        contentDescription = stringResource(R.string.module_files_more),
                                        tint = MiuixTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        },
                        scrollBehavior = scrollBehavior
                    )

                    AnimatedVisibility(
                        visible = isSearching,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut()
                    ) {
                        InputField(
                            query = searchQuery,
                            onQueryChange = { searchQuery = it },
                            onSearch = {},
                            expanded = isSearching,
                            onExpandedChange = { expanded ->
                                if (!expanded) {
                                    closeSearch()
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .windowInsetsPadding(
                                    WindowInsets.systemBars.add(WindowInsets.displayCutout)
                                        .only(WindowInsetsSides.Horizontal)
                                )
                                .padding(start = 12.dp, end = 12.dp, bottom = 8.dp),
                            label = stringResource(R.string.module_files_search_hint)
                        )
                    }
                }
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
            PullToRefresh(
                modifier = Modifier
                    .fillMaxSize(),
                isRefreshing = browserState.isRefreshing,
                pullToRefreshState = pullToRefreshState,
                onRefresh = {
                    browserState.refresh()
                },
                refreshTexts = refreshTexts,
                contentPadding = PaddingValues(top = innerPadding.calculateTopPadding())
            ) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxHeight()
                        .scrollEndHaptic()
                        .overScrollVertical()
                        .nestedScroll(scrollBehavior.nestedScrollConnection)
                        .miuixBlurSource(blurBackdrop)
                        .windowInsetsPadding(
                            WindowInsets.systemBars.add(WindowInsets.displayCutout)
                                .only(WindowInsetsSides.Horizontal)
                        )
                        .padding(horizontal = 12.dp),
                    contentPadding = PaddingValues(
                        start = 0.dp,
                        top = innerPadding.calculateTopPadding() + 12.dp,
                        end = 0.dp,
                        bottom = innerPadding.calculateBottomPadding() + 12.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    overscrollEffect = null
                ) {
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.defaultColors(
                                color = MiuixTheme.colorScheme.surfaceContainer,
                                contentColor = MiuixTheme.colorScheme.onSurfaceContainer
                            )
                        ) {
                            Column {
                                if (browserState.canNavigateUp) {
                                    ModuleFilesMiuixItem(
                                        icon = MiuixIcons.Folder,
                                        title = stringResource(R.string.module_files_parent_directory),
                                        onClick = {
                                            browserState.navigateUp()
                                            closeSearch()
                                        }
                                    )
                                }

                                if (browserState.errorMessage != null && filteredEntries.isEmpty()) {
                                    Text(
                                        text = browserState.errorMessage.orEmpty(),
                                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp),
                                        color = MiuixTheme.colorScheme.error
                                    )
                                } else if (browserState.isLoading && filteredEntries.isEmpty()) {
                                    Text(
                                        text = stringResource(R.string.module_files_loading),
                                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp),
                                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                                    )
                                } else if (filteredEntries.isEmpty()) {
                                    Text(
                                        text = if (searchQuery.isNotBlank()) {
                                            stringResource(R.string.module_files_no_results)
                                        } else {
                                            stringResource(R.string.module_files_empty)
                                        },
                                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp),
                                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                                    )
                                } else {
                                    filteredEntries.forEach { entry ->
                                        Box(
                                            modifier = Modifier.combinedClickable(
                                                onClick = { openEntry(entry) },
                                                onLongClick = {
                                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                    contextMenuEntry = entry
                                                }
                                            )
                                        ) {
                                            BasicComponent(
                                                title = entry.name,
                                                startAction = {
                                                    MiuixPreferenceStartIcon(
                                                        imageVector = if (entry.isDirectory) MiuixIcons.Folder
                                                        else MiuixIcons.File,
                                                        contentDescription = null
                                                    )
                                                },
                                                endActions = {
                                                    if (entry.isDirectory) {
                                                        Icon(
                                                            imageVector = MiuixIcons.ChevronForward,
                                                            contentDescription = null,
                                                            tint = MiuixTheme.colorScheme.onSurfaceVariantActions
                                                        )
                                                    } else {
                                                        Row(
                                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                                            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                                                        ) {
                                                            moduleFileTrailingLabel(entry.name)?.let { label ->
                                                                Text(
                                                                    text = label,
                                                                    color = MiuixTheme.colorScheme.primary
                                                                )
                                                            }
                                                            if (moduleFileCanOpen(entry.name)) {
                                                                Icon(
                                                                    imageVector = MiuixIcons.ChevronForward,
                                                                    contentDescription = null,
                                                                    tint = MiuixTheme.colorScheme.onSurfaceVariantActions
                                                                )
                                                            }
                                                        }
                                                    }
                                                }
                                            )
                                            val hasCached = !entry.isDirectory &&
                                                browserState.hasCachedUrl(entry, context)
                                            val optionCount = (if (hasCached) 1 else 0) +
                                                (if (entry.isDirectory) 0 else 1) +
                                                2
                                            WindowListPopup(
                                                show = contextMenuEntry == entry,
                                                popupPositionProvider = BoxListPopupDefaults.MenuPositionProvider,
                                                alignment = PopupPositionProvider.Align.TopEnd,
                                                onDismissRequest = { contextMenuEntry = null }
                                            ) {
                                                ListPopupColumn {
                                                    var idx = 0
                                                    if (hasCached) {
                                                        DropdownImpl(
                                                            text = stringResource(R.string.module_files_update),
                                                            optionSize = optionCount,
                                                            isSelected = false,
                                                            index = idx++,
                                                            onSelectedIndexChange = {
                                                                contextMenuEntry = null
                                                                isUpdating = true
                                                                browserState.updateFile(entry, context) { result ->
                                                                    isUpdating = false
                                                                    showToast(
                                                                        if (result.data != null) context.getString(R.string.module_files_update_success)
                                                                        else result.error ?: context.getString(R.string.module_files_update_failed)
                                                                    )
                                                                }
                                                            }
                                                        )
                                                    }
                                                    if (!entry.isDirectory) {
                                                        DropdownImpl(
                                                            text = stringResource(R.string.module_files_export),
                                                            optionSize = optionCount,
                                                            isSelected = false,
                                                            index = idx++,
                                                            onSelectedIndexChange = {
                                                                contextMenuEntry = null
                                                                exportEntry(entry)
                                                            }
                                                        )
                                                    }
                                                    DropdownImpl(
                                                        text = stringResource(R.string.module_files_rename),
                                                        optionSize = optionCount,
                                                        isSelected = false,
                                                        index = idx++,
                                                        onSelectedIndexChange = {
                                                            contextMenuEntry = null
                                                            renameEntry = entry
                                                        }
                                                    )
                                                    DropdownImpl(
                                                        text = stringResource(R.string.module_files_delete),
                                                        optionSize = optionCount,
                                                        isSelected = false,
                                                        index = idx,
                                                        onSelectedIndexChange = {
                                                            contextMenuEntry = null
                                                            deleteConfirmEntry = entry
                                                        }
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                ModuleFilesMiuixNameDialog(
                    show = createFileDialogVisible,
                    title = stringResource(R.string.module_files_new_file),
                    hint = stringResource(R.string.module_files_name_hint),
                    onDismissRequest = { createFileDialogVisible = false },
                    onConfirm = {
                        browserState.createFile(it) { createFileDialogVisible = false }
                    }
                )

                ModuleFilesMiuixNameDialog(
                    show = createFolderDialogVisible,
                    title = stringResource(R.string.module_files_new_folder),
                    hint = stringResource(R.string.module_files_name_hint),
                    onDismissRequest = { createFolderDialogVisible = false },
                    onConfirm = {
                        browserState.createFolder(it) { createFolderDialogVisible = false }
                    }
                )

                ModuleFilesMiuixDownloadDialog(
                    show = downloadDialogVisible,
                    isDownloading = isDownloading,
                    onDismissRequest = { downloadDialogVisible = false },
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
                    OverlayDialog(
                        show = true,
                        title = stringResource(R.string.module_files_delete_confirm_title),
                        summary = stringResource(R.string.module_files_delete_confirm_message, entry.name),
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
                                        browserState.deleteItem(entry, context)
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

                // Rename dialog
                if (renameEntry != null) {
                    val entry = renameEntry!!
                    ModuleFilesMiuixNameDialog(
                        show = true,
                        title = stringResource(R.string.module_files_rename_title),
                        hint = stringResource(R.string.module_files_rename_hint),
                        initialValue = entry.name,
                        onDismissRequest = { renameEntry = null },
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
                    OverlayDialog(
                        show = true,
                        title = stringResource(R.string.module_files_updating),
                        summary = "",
                        renderInRootScaffold = false,
                        onDismissRequest = { },
                        content = {
                            Box(
                                modifier = Modifier.fillMaxWidth(),
                                contentAlignment = androidx.compose.ui.Alignment.Center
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
}

@Composable
private fun ModuleFilesMiuixItem(
    icon: ImageVector,
    title: String,
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
    endActions: @Composable (() -> Unit)? = {
        Icon(
            imageVector = MiuixIcons.ChevronForward,
            contentDescription = null,
            tint = MiuixTheme.colorScheme.onSurfaceVariantActions
        )
    }
) {
    val itemModifier = if (onLongClick != null) {
        Modifier.combinedClickable(
            onClick = { onClick?.invoke() },
            onLongClick = onLongClick
        )
    } else {
        Modifier
    }
    Box(modifier = itemModifier) {
        if (onClick != null && onLongClick == null) {
            BasicComponent(
                title = title,
                startAction = {
                    MiuixPreferenceStartIcon(
                        imageVector = icon,
                        contentDescription = null
                    )
                },
                endActions = { endActions?.invoke() },
                onClick = onClick
            )
        } else if (onLongClick != null) {
            BasicComponent(
                title = title,
                startAction = {
                    MiuixPreferenceStartIcon(
                        imageVector = icon,
                        contentDescription = null
                    )
                },
                endActions = { endActions?.invoke() }
            )
        } else {
            BasicComponent(
                title = title,
                startAction = {
                    MiuixPreferenceStartIcon(
                        imageVector = icon,
                        contentDescription = null
                    )
                },
                endActions = { endActions?.invoke() }
            )
        }
    }
}

@Composable
private fun ModuleFilesMiuixNameDialog(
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
private fun ModuleFilesMiuixDownloadDialog(
    show: Boolean,
    isDownloading: Boolean,
    onDismissRequest: () -> Unit,
    onConfirm: (String, String, String) -> Unit
) {
    val context = LocalContext.current
    OverlayDialog(
        show = show,
        title = stringResource(R.string.module_files_download_title),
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
                label = stringResource(R.string.module_files_download_file_name),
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

