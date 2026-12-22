package com.box.app.ui.screen.tools.material
import com.box.app.ui.screen.tools.*

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.automirrored.rounded.WrapText
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FormatListNumbered
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.VerticalAlignTop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.surfaceColorAtElevation
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.box.app.R
import com.box.app.data.backend.ModuleFilesRepository
import com.box.app.data.backend.ShellScriptsRepository
import com.box.app.ui.component.material.MaterialMonetActionIconButton
import com.box.app.ui.component.material.MaterialSegmentedSurface
import com.box.app.ui.component.material.materialMonetActionIconColor
import com.box.app.ui.component.material.materialMonetPageContainerColor
import com.box.app.ui.theme.LocalIsDarkTheme
import kotlinx.coroutines.yield
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ModuleFileEditorMaterialScreen(
    relativePath: String,
    onBack: () -> Unit,
    enablePredictiveBackAnimation: Boolean,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val isDarkTheme = LocalIsDarkTheme.current
    val searchFocusRequester = remember { FocusRequester() }
    val editorState = rememberModuleFileEditorState(relativePath)
    val fileLoadingText = stringResource(R.string.module_file_editor_loading)
    val fileSavingText = stringResource(R.string.module_file_editor_saving)
    val saveDoneText = stringResource(R.string.common_save_success)
    val saveFailedText = stringResource(R.string.common_save_failed)
    val discardTitle = stringResource(R.string.module_file_editor_discard_title)
    val discardBody = stringResource(R.string.module_file_editor_discard_message)
    val discardConfirm = stringResource(R.string.module_file_editor_discard_confirm)
    val wordWrapLabel = stringResource(R.string.module_file_editor_word_wrap)
    val totalLineCount = editorState.currentContent.count { it == '\n' } + 1
    val regenerateStartupConfigLabel = stringResource(R.string.startup_config_regenerate)
    val startupConfigRegeneratedText = stringResource(R.string.startup_config_regenerated)
    val startupConfigGenerateFailedText = stringResource(R.string.startup_config_generate_failed)
    val isStartupConfig = remember(relativePath) { ModuleFilesRepository.isStartupConfigPath(relativePath) }
    val isShellScript = remember(relativePath) {
        relativePath.startsWith("${ShellScriptsRepository.scriptsRelativePath}/") &&
            relativePath.endsWith(".sh", ignoreCase = true)
    }
    var isSearching by rememberSaveable(relativePath) { mutableStateOf(false) }
    var searchQuery by rememberSaveable(relativePath) { mutableStateOf("") }
    var currentMatchIndex by rememberSaveable(relativePath) { mutableStateOf(-1) }
    var showDiscardDialog by rememberSaveable(relativePath) { mutableStateOf(false) }
    var showShellScriptEnvironmentDialog by rememberSaveable(relativePath) { mutableStateOf(false) }
    var lastNonBlankQuery by rememberSaveable(relativePath) { mutableStateOf<String?>(null) }
    var shouldFocusSearchField by rememberSaveable(relativePath) { mutableStateOf(false) }
    var editorRef by remember { mutableStateOf<ModuleFileCodeEditorHandle?>(null) }
    val initialWordWrap = remember(context) {
        ModuleFileEditorPreferences.isWordWrapEnabled(context)
    }
    var wordWrap by rememberSaveable { mutableStateOf(initialWordWrap) }
    val initialStickyScroll = remember(context) {
        ModuleFileEditorPreferences.isStickyScrollEnabled(context)
    }
    var stickyScroll by rememberSaveable { mutableStateOf(initialStickyScroll) }
    var searchResultCount by rememberSaveable(relativePath) { mutableStateOf(0) }
    var cursorLine by rememberSaveable(relativePath) { mutableStateOf(1) }
    var cursorColumn by rememberSaveable(relativePath) { mutableStateOf(1) }
    var showJumpToLineDialog by rememberSaveable(relativePath) { mutableStateOf(false) }
    var jumpToLineInput by rememberSaveable(relativePath) { mutableStateOf("") }
    var validationDiagnostics by remember(relativePath) {
        mutableStateOf<List<ModuleFileEditorDiagnostic>>(emptyList())
    }
    val canUndo = remember(editorRef, editorState.currentContent) {
        editorRef?.canUndo == true
    }
    val canRedo = remember(editorRef, editorState.currentContent) {
        editorRef?.canRedo == true
    }
    val closeSearch = {
        isSearching = false
        searchQuery = ""
        currentMatchIndex = -1
        searchResultCount = 0
        keyboardController?.hide()
        focusManager.clearFocus(force = true)
    }
    suspend fun focusSearchFieldOnce() {
        if (!isSearching || !shouldFocusSearchField) return
        yield()
        if (!isSearching || !shouldFocusSearchField) return
        shouldFocusSearchField = false
        runCatching { searchFocusRequester.requestFocus() }
        keyboardController?.show()
    }

    fun goToPreviousMatch() {
        val editor = editorRef ?: return
        if (searchResultCount <= 0) return
        if (editor.goToPreviousSearchMatch()) {
            shouldFocusSearchField = true
        }
    }

    fun goToNextMatch() {
        val editor = editorRef ?: return
        if (searchResultCount <= 0) return
        if (editor.goToNextSearchMatch()) {
            shouldFocusSearchField = true
        }
    }

    fun applySearchHighlight() {
        val editor = editorRef ?: return
        val query = searchQuery
        if (query.isBlank()) {
            lastNonBlankQuery = null
            searchResultCount = 0
        }
        editor.updateSearch(query)
    }

    fun prepareForBack() {
        keyboardController?.hide()
        focusManager.clearFocus(force = true)
    }

    val requestBack = {
        if (showDiscardDialog) {
            showDiscardDialog = false
        } else {
            prepareForBack()
            if (isSearching) {
                closeSearch()
            } else if (editorState.isDirty) {
                showDiscardDialog = true
            } else {
                onBack()
            }
        }
    }

    BackHandler(enabled = true) {
        requestBack()
    }

    androidx.compose.runtime.LaunchedEffect(editorRef, searchQuery) {
        applySearchHighlight()
    }

    androidx.compose.runtime.LaunchedEffect(isSearching, searchQuery, editorState.currentContent, editorRef) {
        if (!isSearching || searchQuery.isBlank()) {
            lastNonBlankQuery = null
            currentMatchIndex = -1
            searchResultCount = 0
            return@LaunchedEffect
        }
        if (lastNonBlankQuery != searchQuery) {
            lastNonBlankQuery = searchQuery
            currentMatchIndex = -1
        } else if (currentMatchIndex >= searchResultCount) {
            currentMatchIndex = -1
        }
    }

    androidx.compose.runtime.LaunchedEffect(isSearching, shouldFocusSearchField) {
        focusSearchFieldOnce()
    }
    LaunchedEffect(wordWrap) {
        ModuleFileEditorPreferences.setWordWrapEnabled(context, wordWrap)
    }
    LaunchedEffect(stickyScroll) {
        ModuleFileEditorPreferences.setStickyScrollEnabled(context, stickyScroll)
    }
    LaunchedEffect(
        editorRef,
        editorState.syntaxFilePath,
        editorState.currentContent,
        editorState.isDirty
    ) {
        if (!editorState.isDirty) {
            validationDiagnostics = emptyList()
            editorRef?.updateDiagnostics(emptyList())
            return@LaunchedEffect
        }
        delay(250)
        val diagnostics = validateModuleFileEditorContent(
            editorState.syntaxFilePath,
            editorState.currentContent
        )
        validationDiagnostics = diagnostics
        editorRef?.updateDiagnostics(diagnostics)
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = materialMonetPageContainerColor(),
        topBar = {
            Column {
                TopAppBar(
                    title = {
                        Text(
                            text = editorState.fileName,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    navigationIcon = {
                    IconButton(onClick = requestBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.back),
                            tint = materialMonetActionIconColor()
                        )
                    }
                    },
                    actions = {
                    if (isStartupConfig && !editorState.isLoading) {
                        IconButton(
                            onClick = {
                                editorState.regenerateStartupConfig { result ->
                                    val message = if (result.data != null) {
                                        startupConfigRegeneratedText
                                    } else {
                                        result.error ?: startupConfigGenerateFailedText
                                    }
                                    Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
                                }
                            },
                            enabled = !editorState.isRegeneratingStartupConfig
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = regenerateStartupConfigLabel,
                                tint = materialMonetActionIconColor(
                                    enabled = !editorState.isRegeneratingStartupConfig
                                )
                            )
                        }
                    }
                    if (!editorState.isLoading && editorState.errorMessage == null && editorState.unsupportedReason == null) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (editorState.canEdit) {
                                IconButton(
                                    onClick = { editorRef?.undo() },
                                    enabled = canUndo,
                                    colors = IconButtonDefaults.iconButtonColors(
                                        contentColor = if (canUndo) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.outline
                                        },
                                        disabledContentColor = MaterialTheme.colorScheme.outline
                                    )
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.Undo,
                                        contentDescription = null
                                    )
                                }
                                IconButton(
                                    onClick = { editorRef?.redo() },
                                    enabled = canRedo,
                                    colors = IconButtonDefaults.iconButtonColors(
                                        contentColor = if (canRedo) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.outline
                                        },
                                        disabledContentColor = MaterialTheme.colorScheme.outline
                                    )
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.Redo,
                                        contentDescription = null
                                    )
                                }
                            }
                            MaterialMonetActionIconButton(
                                onClick = {
                                    if (isSearching) {
                                        closeSearch()
                                    } else {
                                        shouldFocusSearchField = true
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
                            MaterialMonetActionIconButton(
                                onClick = { wordWrap = !wordWrap },
                                active = wordWrap
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.WrapText,
                                    contentDescription = wordWrapLabel
                                )
                            }
                            if (editorState.canEdit) {
                                if (isShellScript) {
                                    IconButton(onClick = { showShellScriptEnvironmentDialog = true }) {
                                        Icon(
                                            imageVector = Icons.Outlined.Info,
                                            contentDescription = stringResource(R.string.shell_scripts_environment),
                                            tint = materialMonetActionIconColor()
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = {
                                        editorState.save { result ->
                                            val message = if (result.data != null) {
                                                saveDoneText
                                            } else {
                                                result.error ?: saveFailedText
                                            }
                                            Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
                                        }
                                    },
                                    enabled = editorState.isDirty && !editorState.isSaving
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Save,
                                        contentDescription = stringResource(R.string.save),
                                        tint = if (editorState.isDirty && !editorState.isSaving) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.outline
                                        }
                                    )
                                }
                            }
                        }
                    }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = materialMonetPageContainerColor(),
                        scrolledContainerColor = materialMonetPageContainerColor(),
                        navigationIconContentColor = materialMonetActionIconColor(),
                        actionIconContentColor = materialMonetActionIconColor(),
                        titleContentColor = MaterialTheme.colorScheme.onSurface
                    ),
                    windowInsets = WindowInsets.safeDrawing.only(
                        WindowInsetsSides.Top + WindowInsetsSides.Horizontal
                    )
                )

                AnimatedVisibility(
                    visible = isSearching,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp, end = 16.dp, bottom = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = searchQuery,
                                onValueChange = {
                                    searchQuery = it
                                    currentMatchIndex = -1
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .focusRequester(searchFocusRequester),
                                singleLine = true,
                                shape = MaterialTheme.shapes.extraLarge,
                                leadingIcon = {
                                    Box(modifier = Modifier.padding(horizontal = 4.dp)) {
                                        Icon(
                                            imageVector = Icons.Rounded.Search,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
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
                            IconButton(
                                onClick = ::goToPreviousMatch,
                                enabled = searchResultCount > 0
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.KeyboardArrowUp,
                                    contentDescription = null,
                                    tint = if (searchResultCount > 0) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.outline
                                    }
                                )
                            }
                            IconButton(
                                onClick = ::goToNextMatch,
                                enabled = searchResultCount > 0
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.KeyboardArrowDown,
                                    contentDescription = null,
                                    tint = if (searchResultCount > 0) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.outline
                                    }
                                )
                            }
                        }
                        if (searchQuery.isNotBlank()) {
                            Text(
                                text = if (searchResultCount <= 0) {
                                    "0/0"
                                } else {
                                    "${if (currentMatchIndex >= 0) currentMatchIndex + 1 else 0}/$searchResultCount"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.outline
                            )
                        }
                    }
                }
            }
        },
        contentWindowInsets = WindowInsets.safeDrawing.only(
            WindowInsetsSides.Top + WindowInsetsSides.Horizontal
        )
    ) { paddingValues ->
        Box(
            modifier = Modifier.fillMaxSize()
        ) {
            when {
                editorState.isLoading -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(
                                start = 16.dp,
                                top = paddingValues.calculateTopPadding() + 12.dp,
                                end = 16.dp,
                                bottom = paddingValues.calculateBottomPadding() + 12.dp
                            ),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        ModuleFileEditorMaterialMessageCard(
                            text = fileLoadingText,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
                editorState.errorMessage != null -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(
                                start = 16.dp,
                                top = paddingValues.calculateTopPadding() + 12.dp,
                                end = 16.dp,
                                bottom = paddingValues.calculateBottomPadding() + 12.dp
                            ),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        ModuleFileEditorMaterialMessageCard(
                            text = editorState.errorMessage.orEmpty(),
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
                editorState.unsupportedReason != null -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(
                                start = 16.dp,
                                top = paddingValues.calculateTopPadding() + 12.dp,
                                end = 16.dp,
                                bottom = paddingValues.calculateBottomPadding() + 12.dp
                            ),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        ModuleFileEditorMaterialMessageCard(
                            text = moduleFileEditorUnsupportedTextShared(editorState.unsupportedReason),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
                else -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(top = paddingValues.calculateTopPadding())
                            .imePadding()
                    ) {
                        Box(modifier = Modifier.weight(1f)) {
                            val editorBackground = MaterialTheme.colorScheme.surface
                            val isDarkEditor = editorBackground.luminance() < 0.5f
                            ModuleFileCodeEditor(
                                text = editorState.currentContent,
                                documentRevision = editorState.documentRevision,
                                filePath = editorState.syntaxFilePath,
                                isDarkTheme = isDarkTheme,
                                wordWrap = wordWrap,
                                stickyScroll = stickyScroll,
                                readOnly = !editorState.canEdit,
                                onTextChange = editorState::updateContent,
                                onSearchStateChange = { count, index ->
                                    searchResultCount = count
                                    currentMatchIndex = index
                                },
                                onCursorPositionChange = { line, column ->
                                    cursorLine = line
                                    cursorColumn = column
                                },
                                onEditorReady = { editorRef = it },
                                colors = ModuleFileCodeEditorColors(
                                    background = editorBackground,
                                    foreground = MaterialTheme.colorScheme.onSurface,
                                    lineNumber = MaterialTheme.colorScheme.onSurfaceVariant.copy(
                                        alpha = if (isDarkEditor) 0.82f else 0.72f
                                    ),
                                    divider = MaterialTheme.colorScheme.outlineVariant.copy(
                                        alpha = if (isDarkEditor) 0.68f else 0.9f
                                    ),
                                    currentLine = MaterialTheme.colorScheme.surfaceColorAtElevation(2.dp),
                                    selection = MaterialTheme.colorScheme.primary.copy(
                                        alpha = if (isDarkEditor) 0.96f else 0.9f
                                    ),
                                    selectionBackground = MaterialTheme.colorScheme.primary.copy(
                                        alpha = if (isDarkEditor) 0.42f else 0.28f
                                    )
                                ),
                                modifier = Modifier.fillMaxSize()
                            )
                            if (editorState.isSaving) {
                                Text(
                                    text = fileSavingText,
                                    modifier = Modifier
                                        .align(Alignment.TopStart)
                                        .padding(start = 16.dp, top = 8.dp),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        ModuleFileEditorMaterialFooter(
                            cursorLine = cursorLine,
                            cursorColumn = cursorColumn,
                            stickyScroll = stickyScroll,
                            diagnostics = validationDiagnostics,
                            canEdit = editorState.canEdit,
                            onJumpToLine = { showJumpToLineDialog = true },
                            onToggleStickyScroll = { stickyScroll = !stickyScroll },
                            onInsertText = { editorRef?.insertText(it) },
                            onTab = { editorRef?.indentOrCommitTab() },
                            onUnindent = { editorRef?.unindentSelection() }
                        )
                    }
                }
            }
        }
    }

    if (showShellScriptEnvironmentDialog) {
        ShellScriptsMaterialEnvironmentDialog(
            environmentVariables = ShellScriptsRepository::environmentVariables,
            onDismissRequest = { showShellScriptEnvironmentDialog = false }
        )
    }

    if (showJumpToLineDialog) {
        AlertDialog(
            onDismissRequest = { showJumpToLineDialog = false },
            title = { Text(stringResource(R.string.module_file_editor_jump_to_line_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(R.string.module_file_editor_total_lines, totalLineCount),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = jumpToLineInput,
                        onValueChange = { jumpToLineInput = it.filter(Char::isDigit) },
                        singleLine = true,
                        label = { Text(stringResource(R.string.module_file_editor_line_number)) }
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        jumpToLineInput.toIntOrNull()?.let { editorRef?.jumpToLine(it) }
                        showJumpToLineDialog = false
                    },
                    enabled = jumpToLineInput.isNotBlank(),
                    colors = ButtonDefaults.textButtonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                ) {
                    Text(stringResource(R.string.module_file_editor_go))
                }
            },
            dismissButton = {
                TextButton(onClick = { showJumpToLineDialog = false }) {
                    Text(stringResource(android.R.string.cancel))
                }
            }
        )
    }

    if (showDiscardDialog) {
        AlertDialog(
            onDismissRequest = { showDiscardDialog = false },
            title = { Text(discardTitle) },
            text = { Text(discardBody) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDiscardDialog = false
                        editorState.discardChanges()
                        prepareForBack()
                        onBack()
                    },
                    colors = ButtonDefaults.textButtonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    )
                ) {
                    Text(discardConfirm)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showDiscardDialog = false }
                ) {
                    Text(stringResource(android.R.string.cancel))
                }
            }
        )
    }
}

@Composable
private fun ModuleFileEditorMaterialFooter(
    cursorLine: Int,
    cursorColumn: Int,
    stickyScroll: Boolean,
    diagnostics: List<ModuleFileEditorDiagnostic>,
    canEdit: Boolean,
    onJumpToLine: () -> Unit,
    onToggleStickyScroll: () -> Unit,
    onInsertText: (String) -> Unit,
    onTab: () -> Unit,
    onUnindent: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceColorAtElevation(2.dp))
    ) {
        diagnostics.firstOrNull()?.let { diagnostic ->
            Text(
                text = diagnostic.message,
                modifier = Modifier.padding(start = 12.dp, top = 4.dp, end = 12.dp),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.error,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onJumpToLine, modifier = Modifier.size(36.dp)) {
                Icon(Icons.Rounded.FormatListNumbered, contentDescription = "Jump to line")
            }
            Text(
                text = "Ln $cursorLine, Col $cursorColumn",
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            IconButton(onClick = onToggleStickyScroll, modifier = Modifier.size(36.dp)) {
                Icon(
                    Icons.Rounded.VerticalAlignTop,
                    contentDescription = "Sticky scroll",
                    tint = if (stickyScroll) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        if (canEdit) {
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .padding(horizontal = 4.dp)
                        .horizontalScroll(rememberScrollState())
                        .widthIn(min = maxWidth - 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ModuleFileEditorMaterialSymbol("Tab", onTab)
                    ModuleFileEditorMaterialSymbol("<", onUnindent)
                    listOf("{", "}", "[", "]", "=", ":", "-", "$").forEach { symbol ->
                        ModuleFileEditorMaterialSymbol(symbol) { onInsertText(symbol) }
                    }
                }
            }
        }
    }
}

@Composable
private fun ModuleFileEditorMaterialSymbol(
    label: String,
    onClick: () -> Unit
) {
    TextButton(
        onClick = onClick,
        modifier = Modifier.height(32.dp),
        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
    ) {
        Text(label, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
private fun ModuleFileEditorMaterialMessageCard(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.outline
) {
    MaterialSegmentedSurface(modifier = modifier) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 18.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.bodyMedium,
                color = color
            )
        }
    }
}
