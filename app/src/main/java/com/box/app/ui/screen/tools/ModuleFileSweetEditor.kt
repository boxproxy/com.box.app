package com.box.app.ui.screen.tools

import android.graphics.Typeface
import android.util.Log
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.viewinterop.AndroidView
import io.github.rosemoe.sora.event.ContentChangeEvent
import io.github.rosemoe.sora.event.PublishSearchResultEvent
import io.github.rosemoe.sora.event.SelectionChangeEvent
import io.github.rosemoe.sora.lang.diagnostic.DiagnosticRegion
import io.github.rosemoe.sora.lang.diagnostic.DiagnosticsContainer
import io.github.rosemoe.sora.lang.EmptyLanguage
import io.github.rosemoe.sora.langs.textmate.TextMateColorScheme
import io.github.rosemoe.sora.langs.textmate.TextMateLanguage
import io.github.rosemoe.sora.langs.textmate.registry.ThemeRegistry
import io.github.rosemoe.sora.widget.CodeEditor
import io.github.rosemoe.sora.widget.EditorSearcher
import io.github.rosemoe.sora.widget.schemes.EditorColorScheme

private const val MODULE_FILE_TEXTMATE_TAG = "ModuleFileTextMate"

internal data class ModuleFileCodeEditorColors(
    val background: Color,
    val foreground: Color,
    val lineNumber: Color,
    val divider: Color,
    val currentLine: Color,
    val selection: Color,
    val selectionBackground: Color
)

internal class ModuleFileCodeEditorHandle internal constructor(
    private val editor: CodeEditor,
    private val publishSearchState: () -> Unit
) {
    val canUndo: Boolean
        get() = runCatching { editor.canUndo() }.getOrDefault(false)

    val canRedo: Boolean
        get() = runCatching { editor.canRedo() }.getOrDefault(false)

    fun undo() {
        runCatching { editor.undo() }
    }

    fun redo() {
        runCatching { editor.redo() }
    }

    fun insertText(text: String) {
        if (text.isEmpty()) return
        runCatching { editor.insertText(text, text.length) }
    }

    fun indentOrCommitTab() {
        runCatching { editor.indentOrCommitTab() }
    }

    fun unindentSelection() {
        runCatching { editor.unindentSelection() }
    }

    fun jumpToLine(oneBasedLine: Int) {
        runCatching {
            val targetLine = (oneBasedLine - 1).coerceIn(0, editor.lineCount - 1)
            editor.setSelection(targetLine, 0, false)
            editor.ensurePositionVisible(targetLine, 0, true)
        }
    }

    fun updateDiagnostics(diagnostics: List<ModuleFileEditorDiagnostic>) {
        runCatching {
            val container = diagnostics.takeIf { it.isNotEmpty() }?.let { items ->
                DiagnosticsContainer().apply {
                    items.forEachIndexed { index, diagnostic ->
                        addDiagnostic(
                            DiagnosticRegion(
                                diagnostic.startOffset,
                                diagnostic.endOffset,
                                DiagnosticRegion.SEVERITY_ERROR,
                                index.toLong()
                            )
                        )
                    }
                }
            }
            editor.setDiagnostics(container)
        }
    }

    fun updateSearch(query: String) {
        runCatching {
            val searcher = editor.searcher
            if (query.isBlank()) {
                searcher.stopSearch()
            } else {
                searcher.search(query, EditorSearcher.SearchOptions(true, false))
            }
        }
        publishSearchState()
    }

    fun goToPreviousSearchMatch(): Boolean = runCatching {
        editor.searcher.gotoPrevious()
    }.getOrDefault(false).also { publishSearchState() }

    fun goToNextSearchMatch(): Boolean = runCatching {
        editor.searcher.gotoNext()
    }.getOrDefault(false).also { publishSearchState() }
}

private class ModuleFileCodeEditorViewState(
    var appliedRevision: Int,
    var syntaxSpec: ModuleFileEditorSyntaxSpec,
    var onTextChange: (String) -> Unit,
    var onSearchStateChange: (Int, Int) -> Unit,
    var onCursorPositionChange: (Int, Int) -> Unit
) {
    lateinit var handle: ModuleFileCodeEditorHandle
    var appliedConfiguration: ModuleFileCodeEditorConfiguration? = null

    fun publishSearchState(editor: CodeEditor) {
        val searcher = editor.searcher
        val count = runCatching {
            if (searcher.hasQuery()) searcher.matchedPositionCount else 0
        }.getOrDefault(0)
        val index = runCatching {
            if (searcher.hasQuery()) searcher.currentMatchedPositionIndex else -1
        }.getOrDefault(-1)
        onSearchStateChange(count, index)
    }

    fun publishCursorPosition(editor: CodeEditor) {
        val cursor = editor.cursor
        onCursorPositionChange(cursor.rightLine + 1, cursor.rightColumn + 1)
    }
}

private data class ModuleFileCodeEditorConfiguration(
    val wordWrap: Boolean,
    val readOnly: Boolean,
    val stickyScroll: Boolean,
    val colors: ModuleFileCodeEditorColors
)

@Composable
internal fun ModuleFileCodeEditor(
    text: String,
    documentRevision: Int,
    filePath: String,
    isDarkTheme: Boolean,
    wordWrap: Boolean,
    stickyScroll: Boolean,
    colors: ModuleFileCodeEditorColors,
    modifier: Modifier = Modifier,
    readOnly: Boolean = false,
    onTextChange: (String) -> Unit,
    onSearchStateChange: (matchCount: Int, currentMatchIndex: Int) -> Unit = { _, _ -> },
    onCursorPositionChange: (line: Int, column: Int) -> Unit = { _, _ -> },
    onEditorReady: (ModuleFileCodeEditorHandle?) -> Unit = {}
) {
    val syntaxSpec = moduleFileEditorSyntaxSpec(filePath, isDarkTheme)
    val editorConfiguration = ModuleFileCodeEditorConfiguration(
        wordWrap = wordWrap,
        readOnly = readOnly,
        stickyScroll = stickyScroll,
        colors = colors
    )

    key(filePath) {
        DisposableEffect(filePath) {
            onDispose { onEditorReady(null) }
        }

        AndroidView(
            factory = { context ->
                CodeEditor(context).also { editor ->
                    val state = ModuleFileCodeEditorViewState(
                        appliedRevision = documentRevision,
                        syntaxSpec = syntaxSpec,
                        onTextChange = onTextChange,
                        onSearchStateChange = onSearchStateChange,
                        onCursorPositionChange = onCursorPositionChange
                    )
                    state.handle = ModuleFileCodeEditorHandle(editor) {
                        state.publishSearchState(editor)
                    }
                    editor.tag = state
                    editor.setText(text)
                    applyModuleFileEditorSyntax(editor, state, syntaxSpec, editorConfiguration)
                    applyEditorTypeface(editor)
                    editor.subscribeAlways(ContentChangeEvent::class.java) {
                        state.onTextChange(editor.text.toString())
                        state.publishSearchState(editor)
                        state.publishCursorPosition(editor)
                    }
                    editor.subscribeAlways(PublishSearchResultEvent::class.java) {
                        state.publishSearchState(editor)
                    }
                    editor.subscribeAlways(SelectionChangeEvent::class.java) { event ->
                        state.publishCursorPosition(editor)
                        if (event.cause == SelectionChangeEvent.CAUSE_SEARCH) {
                            state.publishSearchState(editor)
                        }
                    }
                    state.publishCursorPosition(editor)
                    onEditorReady(state.handle)
                }
            },
            update = { editor ->
                val state = editor.tag as? ModuleFileCodeEditorViewState ?: return@AndroidView
                state.onTextChange = onTextChange
                state.onSearchStateChange = onSearchStateChange
                state.onCursorPositionChange = onCursorPositionChange
                if (state.appliedRevision != documentRevision) {
                    state.appliedRevision = documentRevision
                    editor.setText(text)
                }
                applyModuleFileEditorSyntax(editor, state, syntaxSpec, editorConfiguration)
                state.publishCursorPosition(editor)
                onEditorReady(state.handle)
            },
            modifier = modifier
        )
    }
}

private fun configureModuleFileCodeEditor(
    editor: CodeEditor,
    state: ModuleFileCodeEditorViewState,
    configuration: ModuleFileCodeEditorConfiguration
) {
    if (state.appliedConfiguration == configuration) return
    state.appliedConfiguration = configuration
    val colors = configuration.colors
    runCatching { editor.setBlockLineEnabled(true) }
    runCatching { editor.setHighlightCurrentBlock(true) }
    runCatching { editor.props.drawSideBlockLine = true }
    runCatching { editor.props.autoIndent = false }
    runCatching { editor.props.symbolPairAutoCompletion = false }
    runCatching { editor.setBlockLineWidth(1f) }
    runCatching { editor.setDividerWidth(editor.dpUnit) }
    runCatching { editor.setDividerMargin(editor.dpUnit * 4, editor.dpUnit * 4) }
    runCatching { editor.setLineNumberMarginLeft(editor.dpUnit * 8) }
    runCatching { editor.setWordwrap(configuration.wordWrap) }
    runCatching { editor.setDisplayLnPanel(false) }
    runCatching { editor.setEditable(!configuration.readOnly) }
    runCatching {
        editor.props.stickyScroll = configuration.stickyScroll
        editor.props.stickyScrollMaxLines = 2
        editor.props.stickyScrollAutoCollapse = true
    }

    val scheme = editor.colorScheme
    val matchedBackground = colors.selectionBackground.copy(
        alpha = (colors.selectionBackground.alpha * 0.45f).coerceAtLeast(0.08f)
    ).compositeOver(colors.background)
    val matchedBorder = colors.selection.copy(
        alpha = (colors.selection.alpha * 0.38f).coerceAtLeast(0.18f)
    )
    scheme.setColor(EditorColorScheme.WHOLE_BACKGROUND, colors.background.toArgb())
    scheme.setColor(EditorColorScheme.TEXT_NORMAL, colors.foreground.toArgb())
    scheme.setColor(EditorColorScheme.LINE_NUMBER_BACKGROUND, colors.background.toArgb())
    scheme.setColor(EditorColorScheme.LINE_NUMBER, colors.lineNumber.toArgb())
    scheme.setColor(EditorColorScheme.LINE_NUMBER_CURRENT, colors.selection.toArgb())
    scheme.setColor(EditorColorScheme.LINE_DIVIDER, colors.divider.toArgb())
    scheme.setColor(EditorColorScheme.CURRENT_ROW_BORDER, colors.divider.copy(alpha = 0.55f).toArgb())
    scheme.setColor(EditorColorScheme.CURRENT_LINE, colors.currentLine.toArgb())
    scheme.setColor(EditorColorScheme.SELECTION_INSERT, colors.selection.toArgb())
    scheme.setColor(EditorColorScheme.SELECTION_HANDLE, colors.selection.toArgb())
    scheme.setColor(EditorColorScheme.SELECTED_TEXT_BACKGROUND, colors.selectionBackground.toArgb())
    scheme.setColor(EditorColorScheme.SELECTED_TEXT_BORDER, colors.selection.copy(alpha = 0.7f).toArgb())
    scheme.setColor(EditorColorScheme.MATCHED_TEXT_BACKGROUND, matchedBackground.toArgb())
    scheme.setColor(EditorColorScheme.MATCHED_TEXT_BORDER, matchedBorder.toArgb())
    scheme.setColor(EditorColorScheme.BLOCK_LINE_CURRENT, colors.selection.copy(alpha = 0.45f).toArgb())
    scheme.setColor(EditorColorScheme.BLOCK_LINE, colors.divider.copy(alpha = 0.4f).toArgb())
    scheme.setColor(EditorColorScheme.SIDE_BLOCK_LINE, colors.selection.copy(alpha = 0.58f).toArgb())
    scheme.setColor(EditorColorScheme.LINE_NUMBER_PANEL, colors.background.toArgb())
    scheme.setColor(EditorColorScheme.LINE_NUMBER_PANEL_TEXT, colors.lineNumber.toArgb())
    scheme.setColor(EditorColorScheme.SCROLL_BAR_THUMB, colors.lineNumber.copy(alpha = 0.28f).toArgb())
    scheme.setColor(EditorColorScheme.SCROLL_BAR_THUMB_PRESSED, colors.lineNumber.copy(alpha = 0.5f).toArgb())
    scheme.setColor(EditorColorScheme.SCROLL_BAR_TRACK, 0x00000000)
    editor.invalidate()
}

private data class ModuleFileEditorSyntaxSpec(
    val scopeName: String?,
    val themeName: String
)

private fun moduleFileEditorSyntaxSpec(
    filePath: String,
    isDarkTheme: Boolean
): ModuleFileEditorSyntaxSpec {
    val fileName = filePath.substringAfterLast('/').substringAfterLast('\\')
    val extension = fileName.substringAfterLast('.', "").lowercase()
    val scopeName = when {
        extension in setOf("sh", "bash", "zsh") -> "source.shell"
        fileName.startsWith("box.") || fileName.endsWith(".inotify") ||
            fileName.startsWith("start.") || fileName.startsWith("ctr.") || fileName.startsWith("net.") -> "source.shell"
        extension in setOf("yaml", "yml") -> "source.yaml"
        extension in setOf("json", "jsonc") -> "source.json"
        else -> null
    }
    return ModuleFileEditorSyntaxSpec(
        scopeName = scopeName,
        themeName = if (isDarkTheme) "darcula" else "light"
    )
}

private fun applyModuleFileEditorSyntax(
    editor: CodeEditor,
    state: ModuleFileCodeEditorViewState,
    syntaxSpec: ModuleFileEditorSyntaxSpec,
    configuration: ModuleFileCodeEditorConfiguration
) {
    if (state.syntaxSpec != syntaxSpec || editor.colorScheme !is TextMateColorScheme) {
        state.syntaxSpec = syntaxSpec
        state.appliedConfiguration = null
        val themeResult = runCatching {
            ThemeRegistry.getInstance().setTheme(syntaxSpec.themeName)
            editor.colorScheme = TextMateColorScheme.create(ThemeRegistry.getInstance())
            editor.setEditorLanguage(
                syntaxSpec.scopeName?.let { TextMateLanguage.create(it, true) } ?: EmptyLanguage()
            )
        }
        themeResult.exceptionOrNull()?.let {
            Log.w(MODULE_FILE_TEXTMATE_TAG, "Failed to apply TextMate language ${syntaxSpec.scopeName}", it)
        }
    }
    configureModuleFileCodeEditor(editor, state, configuration)
}

private fun applyEditorTypeface(editor: CodeEditor) {
    runCatching { editor.setTypefaceText(Typeface.MONOSPACE) }
    runCatching { editor.setTypefaceLineNumber(Typeface.MONOSPACE) }
}
