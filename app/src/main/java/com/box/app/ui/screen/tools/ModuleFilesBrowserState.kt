package com.box.app.ui.screen.tools

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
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
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import java.util.Locale

@Stable
class ModuleFilesBrowserState internal constructor(
    private val scope: CoroutineScope
) {
    var currentRelativePath by mutableStateOf("")
        private set

    var currentDisplayPath by mutableStateOf(ModuleFilesRepository.BOX_ROOT_DIR)
        private set

    var entries by mutableStateOf<List<ModuleFilesRepository.Entry>>(emptyList())
        private set

    var isLoading by mutableStateOf(true)
        private set

    var isRefreshing by mutableStateOf(false)
        private set

    var errorMessage by mutableStateOf<String?>(null)
        private set

    var savedScrollIndex by mutableStateOf(0)
        private set

    var savedScrollOffset by mutableStateOf(0)
        private set

    private var initialized by mutableStateOf(false)
    private var pendingScrollRestore by mutableStateOf(false)

    val canNavigateUp: Boolean
        get() = currentRelativePath.isNotBlank()

    fun loadInitial() {
        if (initialized) return
        initialized = true
        loadDirectory(
            targetRelativePath = currentRelativePath,
            showLoading = true,
            markRefreshing = false
        )
    }

    fun refresh() {
        loadDirectory(
            targetRelativePath = currentRelativePath,
            showLoading = entries.isEmpty(),
            markRefreshing = entries.isNotEmpty()
        )
    }

    fun openDirectory(entry: ModuleFilesRepository.Entry) {
        if (!entry.isDirectory) return
        resetSavedScroll()
        loadDirectory(targetRelativePath = entry.relativePath, showLoading = true, markRefreshing = false)
    }

    fun navigateUp() {
        resetSavedScroll()
        loadDirectory(
            targetRelativePath = currentRelativePath.parentRelativePath(),
            showLoading = true,
            markRefreshing = false
        )
    }

    fun createFile(name: String, onComplete: (ModuleFilesRepository.Result<Unit>) -> Unit = {}) {
        createItem(name = name, isDirectory = false, onComplete = onComplete)
    }

    fun createFolder(name: String, onComplete: (ModuleFilesRepository.Result<Unit>) -> Unit = {}) {
        createItem(name = name, isDirectory = true, onComplete = onComplete)
    }

    fun downloadFile(
        url: String,
        fileName: String,
        userAgent: String,
        context: Context,
        onComplete: (ModuleFilesRepository.Result<Unit>) -> Unit = {}
    ) {
        scope.launch {
            val result = ModuleFilesRepository.downloadFile(
                currentRelativeDir = currentRelativePath,
                url = url,
                fileName = fileName,
                userAgent = userAgent
            )
            if (result.data != null) {
                val nextRelativePath = if (currentRelativePath.isBlank()) fileName.trim()
                    else "${currentRelativePath.trimEnd('/')}/${fileName.trim()}"
                ModuleFilesRepository.DownloadUrlCache.save(context, nextRelativePath, url)
                val refreshed = ModuleFilesRepository.listPath(currentRelativePath)
                if (refreshed.data != null) {
                    entries = refreshed.data
                    errorMessage = null
                } else {
                    errorMessage = refreshed.error
                }
            }
            onComplete(result)
        }
    }

    fun importFile(
        fileName: String,
        content: ByteArray,
        onComplete: (ModuleFilesRepository.Result<Unit>) -> Unit = {}
    ) {
        scope.launch {
            val result = ModuleFilesRepository.importFile(
                currentRelativeDir = currentRelativePath,
                fileName = fileName,
                content = content
            )
            if (result.data != null) {
                val refreshed = ModuleFilesRepository.listPath(currentRelativePath)
                if (refreshed.data != null) {
                    entries = refreshed.data
                    errorMessage = null
                } else {
                    errorMessage = refreshed.error
                }
            }
            onComplete(result)
        }
    }

    fun deleteItem(entry: ModuleFilesRepository.Entry, context: Context, onComplete: (ModuleFilesRepository.Result<Unit>) -> Unit = {}) {
        scope.launch {
            val result = ModuleFilesRepository.deleteItem(entry.relativePath)
            if (result.data != null) {
                val normalized = entry.relativePath.trim().trim('/').removePrefix("./")
                context.getSharedPreferences("module_files_download_cache", Context.MODE_PRIVATE)
                    .edit().remove("url_$normalized").apply()
                val refreshed = ModuleFilesRepository.listPath(currentRelativePath)
                if (refreshed.data != null) {
                    entries = refreshed.data
                    errorMessage = null
                } else {
                    errorMessage = refreshed.error
                }
            }
            onComplete(result)
        }
    }

    fun renameItem(entry: ModuleFilesRepository.Entry, newName: String, context: Context, onComplete: (ModuleFilesRepository.Result<Unit>) -> Unit = {}) {
        scope.launch {
            val result = ModuleFilesRepository.renameItem(entry.relativePath, newName)
            if (result.data != null) {
                val cachedUrl = ModuleFilesRepository.DownloadUrlCache.get(context, entry.relativePath)
                if (cachedUrl != null) {
                    val parentPath = entry.relativePath.substringBeforeLast('/', "").ifBlank { "" }
                    val newRelativePath = if (parentPath.isBlank()) newName.trim()
                        else "${parentPath.trimEnd('/')}/${newName.trim()}"
                    ModuleFilesRepository.DownloadUrlCache.save(context, newRelativePath, cachedUrl)
                    val normalized = entry.relativePath.trim().trim('/').removePrefix("./")
                    context.getSharedPreferences("module_files_download_cache", Context.MODE_PRIVATE)
                        .edit().remove("url_$normalized").apply()
                }
                val refreshed = ModuleFilesRepository.listPath(currentRelativePath)
                if (refreshed.data != null) {
                    entries = refreshed.data
                    errorMessage = null
                } else {
                    errorMessage = refreshed.error
                }
            }
            onComplete(result)
        }
    }

    fun updateFile(entry: ModuleFilesRepository.Entry, context: Context, onComplete: (ModuleFilesRepository.Result<Unit>) -> Unit = {}) {
        scope.launch {
            val url = ModuleFilesRepository.DownloadUrlCache.get(context, entry.relativePath)
            if (url == null) {
                onComplete(ModuleFilesRepository.Result(error = "No download URL found"))
                return@launch
            }
            val result = ModuleFilesRepository.updateFile(entry.relativePath, url)
            if (result.data != null) {
                val refreshed = ModuleFilesRepository.listPath(currentRelativePath)
                if (refreshed.data != null) {
                    entries = refreshed.data
                    errorMessage = null
                } else {
                    errorMessage = refreshed.error
                }
            }
            onComplete(result)
        }
    }

    fun hasCachedUrl(entry: ModuleFilesRepository.Entry, context: Context): Boolean =
        ModuleFilesRepository.DownloadUrlCache.has(context, entry.relativePath)

    fun getCachedUrl(entry: ModuleFilesRepository.Entry, context: Context): String? =
        ModuleFilesRepository.DownloadUrlCache.get(context, entry.relativePath)

    private fun createItem(
        name: String,
        isDirectory: Boolean,
        onComplete: (ModuleFilesRepository.Result<Unit>) -> Unit
    ) {
        scope.launch {
            val result = ModuleFilesRepository.createItem(
                currentRelativeDir = currentRelativePath,
                name = name,
                isDirectory = isDirectory
            )
            if (result.data != null) {
                val refreshed = ModuleFilesRepository.listPath(currentRelativePath)
                if (refreshed.data != null) {
                    entries = refreshed.data
                    errorMessage = null
                } else {
                    errorMessage = refreshed.error
                }
            }
            onComplete(result)
        }
    }

    private fun loadDirectory(
        targetRelativePath: String,
        showLoading: Boolean,
        markRefreshing: Boolean
    ) {
        scope.launch {
            if (showLoading) {
                isLoading = true
            }
            if (markRefreshing) {
                isRefreshing = true
            }

            val result = ModuleFilesRepository.listPath(targetRelativePath)
            if (result.data != null) {
                currentRelativePath = targetRelativePath
                currentDisplayPath = ModuleFilesRepository.buildDisplayPath(targetRelativePath)
                entries = result.data
                errorMessage = null
            } else {
                errorMessage = result.error
            }

            isLoading = false
            isRefreshing = false
        }
    }

    fun updateSavedScroll(index: Int, offset: Int) {
        if (pendingScrollRestore) return
        savedScrollIndex = index
        savedScrollOffset = offset
    }

    fun saveScrollForReturn(index: Int, offset: Int) {
        savedScrollIndex = index
        savedScrollOffset = offset
    }

    fun shouldRestoreScroll(): Boolean = pendingScrollRestore

    fun consumeScrollRestore() {
        pendingScrollRestore = false
    }

    private fun resetSavedScroll() {
        savedScrollIndex = 0
        savedScrollOffset = 0
        pendingScrollRestore = false
    }

    companion object {
        fun saver(scope: CoroutineScope): Saver<ModuleFilesBrowserState, Any> = listSaver(
            save = { state ->
                listOf(
                    state.currentRelativePath,
                    state.savedScrollIndex,
                    state.savedScrollOffset
                )
            },
            restore = { restored ->
                ModuleFilesBrowserState(scope).apply {
                    currentRelativePath = restored[0] as String
                    currentDisplayPath = ModuleFilesRepository.buildDisplayPath(currentRelativePath)
                    savedScrollIndex = restored[1] as Int
                    savedScrollOffset = restored[2] as Int
                    initialized = false
                    pendingScrollRestore = true
                }
            }
        )
    }
}

@Composable
fun rememberModuleFilesBrowserState(): ModuleFilesBrowserState {
    val scope = rememberCoroutineScope()
    val state = rememberSaveable(
        saver = ModuleFilesBrowserState.saver(scope)
    ) {
        ModuleFilesBrowserState(scope)
    }

    LaunchedEffect(state) {
        state.loadInitial()
    }

    return state
}

fun moduleFileTrailingLabel(name: String): String? {
    val extension = name.substringAfterLast('.', "")
    return extension.takeIf { it.isNotBlank() }?.uppercase()
}

fun moduleFileCanOpen(name: String): Boolean {
    return when (name.substringAfterLast('.', "").lowercase(Locale.ROOT)) {
        "json", "yaml", "yml", "sh", "txt" -> true
        else -> false
    }
}

fun moduleFileNameFromUri(context: Context, uri: Uri): String? {
    val displayName = runCatching {
        context.contentResolver.query(
            uri,
            arrayOf(OpenableColumns.DISPLAY_NAME),
            null,
            null,
            null
        )?.use { cursor ->
            val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (index >= 0 && cursor.moveToFirst()) cursor.getString(index) else null
        }
    }.getOrNull()
    return displayName
        ?.substringAfterLast('/')
        ?.trim()
        ?.takeIf { it.isNotBlank() }
        ?: uri.lastPathSegment
            ?.substringAfterLast('/')
            ?.trim()
            ?.takeIf { it.isNotBlank() }
}

private fun String.parentRelativePath(): String {
    val trimmed = trim('/').trim()
    if (trimmed.isBlank()) return ""
    val separatorIndex = trimmed.lastIndexOf('/')
    return if (separatorIndex < 0) "" else trimmed.substring(0, separatorIndex)
}
