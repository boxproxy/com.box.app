package com.box.app.ui.screen.tools

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.box.app.data.backend.ModuleFilesRepository
import com.box.app.data.backend.BoxRuntimeRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

@Stable
class ModuleFileEditorState internal constructor(
    private val scope: CoroutineScope,
    val relativePath: String
) {
    var fileName by mutableStateOf(relativePath.substringAfterLast('/'))
        private set

    var displayPath by mutableStateOf(ModuleFilesRepository.buildDisplayPath(relativePath))
        private set

    var fileSizeBytes by mutableStateOf(0L)
        private set

    var originalContent by mutableStateOf("")
        private set

    var currentContent by mutableStateOf("")
        private set

    var documentRevision by mutableStateOf(0)
        private set

    var isLoading by mutableStateOf(true)
        private set

    var isSaving by mutableStateOf(false)
        private set

    var isRegeneratingStartupConfig by mutableStateOf(false)
        private set

    var canEdit by mutableStateOf(false)
        private set

    var syntaxFilePath by mutableStateOf(ModuleFilesRepository.editorSyntaxPath(relativePath))
        private set

    var errorMessage by mutableStateOf<String?>(null)
        private set

    var unsupportedReason by mutableStateOf<ModuleFilesRepository.UnsupportedReason?>(null)
        private set

    private var initialized by mutableStateOf(false)

    val isDirty: Boolean
        get() = canEdit && !isLoading && currentContent != originalContent

    fun loadInitial(force: Boolean = false) {
        if (initialized && !force) return
        initialized = true
        scope.launch {
            isLoading = true
            errorMessage = null

            val result = ModuleFilesRepository.readFile(relativePath)
            val data = result.data
            if (data != null) {
                val hadUnsavedChanges = currentContent != originalContent
                fileName = data.meta.name
                displayPath = ModuleFilesRepository.buildDisplayPath(data.meta.relativePath)
                fileSizeBytes = data.meta.sizeBytes
                syntaxFilePath = ModuleFilesRepository.editorSyntaxPath(data.meta.relativePath)
                unsupportedReason = data.unsupportedReason
                canEdit = data.meta.isEditable && data.content != null && data.unsupportedReason == null
                if (data.content != null) {
                    val newContent = data.content
                    originalContent = newContent
                    if (!hadUnsavedChanges) {
                        replaceContentFromExternal(newContent)
                    }
                } else {
                    originalContent = ""
                    if (!hadUnsavedChanges) {
                        replaceContentFromExternal("")
                    }
                }
                errorMessage = null
            } else {
                errorMessage = result.error
                canEdit = false
                syntaxFilePath = ModuleFilesRepository.editorSyntaxPath(relativePath)
                unsupportedReason = null
            }

            isLoading = false
        }
    }

    fun updateContent(value: String) {
        currentContent = value
    }

    fun discardChanges() {
        replaceContentFromExternal(originalContent)
        errorMessage = null
    }

    private fun replaceContentFromExternal(value: String) {
        if (currentContent == value) return
        currentContent = value
        documentRevision++
    }

    fun save(onComplete: (ModuleFilesRepository.Result<Unit>) -> Unit = {}) {
        if (!canEdit || isSaving) return
        scope.launch {
            isSaving = true
            val result = ModuleFilesRepository.writeFile(relativePath, currentContent)
            if (result.data != null) {
                originalContent = currentContent
                errorMessage = null
            }
            if (result.error != null) {
                errorMessage = result.error
            }
            isSaving = false
            onComplete(result)
        }
    }

    fun regenerateStartupConfig(onComplete: (BoxRuntimeRepository.Result<Unit>) -> Unit = {}) {
        if (!ModuleFilesRepository.isStartupConfigPath(relativePath) || isRegeneratingStartupConfig) return
        scope.launch {
            isRegeneratingStartupConfig = true
            val result = BoxRuntimeRepository.regenerateStartupConfig()
            if (result.data != null) {
                loadInitial(force = true)
            }
            isRegeneratingStartupConfig = false
            onComplete(result)
        }
    }

    companion object {
        fun saver(
            scope: CoroutineScope,
            relativePath: String
        ): Saver<ModuleFileEditorState, Any> = listSaver(
            save = { state ->
                listOf(
                    state.fileName,
                    state.displayPath,
                    state.fileSizeBytes,
                    state.originalContent,
                    state.currentContent,
                    state.documentRevision,
                    state.isLoading,
                    state.isSaving,
                    state.canEdit,
                    state.syntaxFilePath,
                    state.errorMessage.orEmpty(),
                    state.unsupportedReason?.name.orEmpty(),
                    state.initialized
                )
            },
            restore = { restored ->
                ModuleFileEditorState(scope, relativePath).apply {
                    fileName = restored[0] as String
                    displayPath = restored[1] as String
                    fileSizeBytes = restored[2] as Long
                    originalContent = restored[3] as String
                    currentContent = restored[4] as String
                    documentRevision = restored[5] as Int
                    isLoading = restored[6] as Boolean
                    isSaving = restored[7] as Boolean
                    canEdit = restored[8] as Boolean
                    syntaxFilePath = restored[9] as String
                    errorMessage = (restored[10] as String).ifBlank { null }
                    unsupportedReason = (restored[11] as String)
                        .ifBlank { null }
                        ?.let { value ->
                            runCatching { ModuleFilesRepository.UnsupportedReason.valueOf(value) }
                                .getOrNull()
                        }
                    initialized = restored[12] as Boolean
                }
            }
        )
    }
}

@Composable
fun rememberModuleFileEditorState(relativePath: String): ModuleFileEditorState {
    val scope = rememberCoroutineScope()
    val state = rememberSaveable(
        relativePath,
        saver = ModuleFileEditorState.saver(scope, relativePath)
    ) {
        ModuleFileEditorState(scope, relativePath)
    }

    LaunchedEffect(state, relativePath) {
        state.loadInitial()
    }

    return state
}
