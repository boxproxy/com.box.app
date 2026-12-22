package com.box.app.ui.screen.tools.miuix
import com.box.app.ui.screen.tools.*

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.add
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.automirrored.rounded.WrapText
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.FormatListNumbered
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.VerticalAlignTop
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
import androidx.compose.ui.unit.sp
import com.box.app.R
import com.box.app.data.backend.ModuleFilesRepository
import com.box.app.data.backend.ShellScriptsRepository
import com.box.app.ui.theme.LocalIsDarkTheme
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import com.box.app.ui.component.miuix.MiuixCard as Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.InputField
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.SmallTopAppBar
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Back
import top.yukonga.miuix.kmp.icon.extended.Info
import top.yukonga.miuix.kmp.icon.extended.Ok
import top.yukonga.miuix.kmp.icon.extended.Search
import top.yukonga.miuix.kmp.icon.extended.Refresh
import top.yukonga.miuix.kmp.overlay.OverlayDialog
import top.yukonga.miuix.kmp.theme.MiuixTheme
import kotlinx.coroutines.yield
import kotlinx.coroutines.delay

@Composable
fun ModuleFileEditorMiuixScreen(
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
        modifier = modifier
            .fillMaxSize()
            .background(MiuixTheme.colorScheme.surface),
        topBar = {
            Column {
                    SmallTopAppBar(
                        color = MiuixTheme.colorScheme.surface,
                        title = editorState.fileName,
                        navigationIcon = {
                        IconButton(
                            onClick = requestBack
                        ) {
                            Icon(
                                imageVector = MiuixIcons.Back,
                                contentDescription = stringResource(R.string.back),
                                tint = MiuixTheme.colorScheme.onSurface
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
                                        imageVector = MiuixIcons.Refresh,
                                        contentDescription = regenerateStartupConfigLabel,
                                        tint = if (editorState.isRegeneratingStartupConfig) {
                                            MiuixTheme.colorScheme.onSurfaceVariantActions
                                        } else {
                                            MiuixTheme.colorScheme.onSurface
                                        }
                                    )
                                }
                            }
                            if (!editorState.isLoading && editorState.errorMessage == null && editorState.unsupportedReason == null) {
                                if (editorState.canEdit) {
                                    IconButton(
                                        onClick = { editorRef?.undo() },
                                        enabled = canUndo
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.Undo,
                                            contentDescription = null,
                                            tint = if (canUndo) {
                                                MiuixTheme.colorScheme.onSurface
                                            } else {
                                                MiuixTheme.colorScheme.onSurfaceVariantActions
                                            }
                                        )
                                    }
                                    IconButton(
                                        onClick = { editorRef?.redo() },
                                        enabled = canRedo
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.Redo,
                                            contentDescription = null,
                                            tint = if (canRedo) {
                                                MiuixTheme.colorScheme.onSurface
                                            } else {
                                                MiuixTheme.colorScheme.onSurfaceVariantActions
                                            }
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = {
                                        if (isSearching) {
                                            closeSearch()
                                        } else {
                                            shouldFocusSearchField = true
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
                                IconButton(
                                    onClick = { wordWrap = !wordWrap }
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.WrapText,
                                        contentDescription = wordWrapLabel,
                                        tint = if (wordWrap) {
                                            MiuixTheme.colorScheme.primary
                                        } else {
                                            MiuixTheme.colorScheme.onSurface
                                        }
                                    )
                                }
                                if (editorState.canEdit) {
                                    if (isShellScript) {
                                        IconButton(onClick = { showShellScriptEnvironmentDialog = true }) {
                                            Icon(
                                                imageVector = MiuixIcons.Info,
                                                contentDescription = stringResource(R.string.shell_scripts_environment),
                                                tint = MiuixTheme.colorScheme.onSurface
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
                                                MiuixTheme.colorScheme.onSurface
                                            } else {
                                                MiuixTheme.colorScheme.onSurfaceVariantActions
                                            }
                                        )
                                    }
                                }
                            }
                        },
                    )

                    AnimatedVisibility(
                        visible = isSearching,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 12.dp, end = 12.dp, bottom = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                InputField(
                                    query = searchQuery,
                                    onQueryChange = {
                                        searchQuery = it
                                        currentMatchIndex = -1
                                    },
                                    onSearch = {},
                                    expanded = isSearching,
                                    onExpandedChange = { expanded ->
                                        if (!expanded) {
                                            closeSearch()
                                        }
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .focusRequester(searchFocusRequester),
                                    label = stringResource(R.string.module_file_editor_search_hint)
                                )
                                IconButton(
                                    onClick = ::goToPreviousMatch,
                                    enabled = searchResultCount > 0
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.KeyboardArrowUp,
                                        contentDescription = null,
                                        tint = if (searchResultCount > 0) {
                                            MiuixTheme.colorScheme.onSurface
                                        } else {
                                            MiuixTheme.colorScheme.onSurfaceVariantActions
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
                                            MiuixTheme.colorScheme.onSurface
                                        } else {
                                            MiuixTheme.colorScheme.onSurfaceVariantActions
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
                                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                    fontSize = 13.sp
                                )
                            }
                        }
                    }
            }
        },
        contentWindowInsets = WindowInsets.systemBars.add(WindowInsets.displayCutout)
            .only(WindowInsetsSides.Horizontal)
    ) { innerPadding ->
        Box(
            modifier = Modifier.fillMaxSize()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(
                        WindowInsets.systemBars.add(WindowInsets.displayCutout)
                            .only(WindowInsetsSides.Horizontal)
                    )
            ) {
                when {
                    editorState.isLoading -> {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(
                                    start = 12.dp,
                                    top = innerPadding.calculateTopPadding() + 12.dp,
                                    end = 12.dp,
                                    bottom = innerPadding.calculateBottomPadding() + 12.dp
                                ),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            ModuleFileEditorMiuixMessageCard(text = fileLoadingText)
                        }
                    }
                    editorState.errorMessage != null -> {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(
                                    start = 12.dp,
                                    top = innerPadding.calculateTopPadding() + 12.dp,
                                    end = 12.dp,
                                    bottom = innerPadding.calculateBottomPadding() + 12.dp
                                ),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            ModuleFileEditorMiuixMessageCard(
                                text = editorState.errorMessage.orEmpty(),
                                color = MiuixTheme.colorScheme.error
                            )
                        }
                    }
                    editorState.unsupportedReason != null -> {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(
                                    start = 12.dp,
                                    top = innerPadding.calculateTopPadding() + 12.dp,
                                    end = 12.dp,
                                    bottom = innerPadding.calculateBottomPadding() + 12.dp
                                ),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            ModuleFileEditorMiuixMessageCard(
                                text = moduleFileEditorUnsupportedTextShared(editorState.unsupportedReason),
                                color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                            )
                        }
                    }
                    else -> {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(top = innerPadding.calculateTopPadding())
                                .imePadding()
                        ) {
                            Box(modifier = Modifier.weight(1f)) {
                                val editorBackground = MiuixTheme.colorScheme.surface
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
                                        foreground = MiuixTheme.colorScheme.onSurface,
                                        lineNumber = MiuixTheme.colorScheme.onSurfaceVariantSummary.copy(
                                            alpha = if (isDarkEditor) 0.84f else 0.76f
                                        ),
                                        divider = MiuixTheme.colorScheme.onSurfaceVariantSummary.copy(
                                            alpha = if (isDarkEditor) 0.56f else 0.38f
                                        ),
                                        currentLine = MiuixTheme.colorScheme.surface.copy(alpha = 0.72f),
                                        selection = MiuixTheme.colorScheme.primary.copy(
                                            alpha = if (isDarkEditor) 0.96f else 0.9f
                                        ),
                                        selectionBackground = MiuixTheme.colorScheme.primary.copy(
                                            alpha = if (isDarkEditor) 0.44f else 0.3f
                                        )
                                    ),
                                    modifier = Modifier.fillMaxSize()
                                )
                                if (editorState.isSaving) {
                                    Text(
                                        text = fileSavingText,
                                        modifier = Modifier
                                            .align(Alignment.TopStart)
                                            .padding(start = 12.dp, top = 8.dp),
                                        color = MiuixTheme.colorScheme.primary
                                    )
                                }
                            }
                            ModuleFileEditorMiuixFooter(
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

            OverlayDialog(
                show = showDiscardDialog,
                title = discardTitle,
                summary = discardBody,
                renderInRootScaffold = false,
                onDismissRequest = { showDiscardDialog = false },
                content = {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        TextButton(
                            text = stringResource(android.R.string.cancel),
                            onClick = { showDiscardDialog = false },
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(Modifier.width(20.dp))
                        TextButton(
                            text = discardConfirm,
                            onClick = {
                                showDiscardDialog = false
                                editorState.discardChanges()
                                prepareForBack()
                                onBack()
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

            OverlayDialog(
                show = showJumpToLineDialog,
                title = stringResource(R.string.module_file_editor_jump_to_line_title),
                summary = stringResource(R.string.module_file_editor_total_lines, totalLineCount),
                renderInRootScaffold = false,
                onDismissRequest = { showJumpToLineDialog = false },
                content = {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        InputField(
                            query = jumpToLineInput,
                            onQueryChange = { jumpToLineInput = it.filter(Char::isDigit) },
                            onSearch = {},
                            expanded = true,
                            onExpandedChange = {},
                            label = stringResource(R.string.module_file_editor_line_number)
                        )
                        Row(modifier = Modifier.fillMaxWidth()) {
                            TextButton(
                                text = stringResource(android.R.string.cancel),
                                onClick = { showJumpToLineDialog = false },
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(Modifier.width(20.dp))
                            TextButton(
                                text = stringResource(R.string.module_file_editor_go),
                                onClick = {
                                    jumpToLineInput.toIntOrNull()?.let { editorRef?.jumpToLine(it) }
                                    showJumpToLineDialog = false
                                },
                                enabled = jumpToLineInput.isNotBlank(),
                                modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.textButtonColors(
                                    color = MiuixTheme.colorScheme.primary,
                                    textColor = MiuixTheme.colorScheme.onPrimary
                                )
                            )
                        }
                    }
                }
            )

            if (showShellScriptEnvironmentDialog) {
                ShellScriptsMiuixEnvironmentDialog(
                    environmentVariables = ShellScriptsRepository::environmentVariables,
                    onDismissRequest = { showShellScriptEnvironmentDialog = false }
                )
            }
        }
    }
}

@Composable
private fun ModuleFileEditorMiuixFooter(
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
            .background(MiuixTheme.colorScheme.surfaceContainer)
    ) {
        diagnostics.firstOrNull()?.let { diagnostic ->
            Text(
                text = diagnostic.message,
                modifier = Modifier.padding(start = 8.dp, top = 4.dp, end = 8.dp),
                color = MiuixTheme.colorScheme.error,
                fontSize = 12.sp
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onJumpToLine) {
                Icon(Icons.Rounded.FormatListNumbered, contentDescription = "Jump to line")
            }
            Text(
                text = "Ln $cursorLine, Col $cursorColumn",
                modifier = Modifier.weight(1f),
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                fontSize = 13.sp
            )
            IconButton(onClick = onToggleStickyScroll) {
                Icon(
                    Icons.Rounded.VerticalAlignTop,
                    contentDescription = "Sticky scroll",
                    tint = if (stickyScroll) MiuixTheme.colorScheme.primary else MiuixTheme.colorScheme.onSurfaceVariantSummary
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
                    ModuleFileEditorMiuixSymbol("Tab", onTab)
                    ModuleFileEditorMiuixSymbol("<", onUnindent)
                    listOf("{", "}", "[", "]", "=", ":", "-", "$").forEach { symbol ->
                        ModuleFileEditorMiuixSymbol(symbol) { onInsertText(symbol) }
                    }
                }
            }
        }
    }
}

@Composable
private fun ModuleFileEditorMiuixSymbol(
    label: String,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .height(32.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(text = label, fontSize = 13.sp)
    }
}

@Composable
private fun ModuleFileEditorMiuixMessageCard(
    text: String,
    color: Color = MiuixTheme.colorScheme.onSurfaceVariantSummary
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.defaultColors(
            color = MiuixTheme.colorScheme.surfaceContainer,
            contentColor = MiuixTheme.colorScheme.onSurfaceContainer
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 16.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            Text(text = text, color = color)
        }
    }
}
