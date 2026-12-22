package com.box.app.ui.screen.tools

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextRange
import com.box.app.R
import com.box.app.data.backend.ModuleFilesRepository

@Composable
internal fun moduleFileEditorUnsupportedTextShared(
    reason: ModuleFilesRepository.UnsupportedReason?
): String = when (reason) {
    ModuleFilesRepository.UnsupportedReason.BinaryContent,
    ModuleFilesRepository.UnsupportedReason.TypeNotSupported,
    null -> stringResource(R.string.module_file_editor_not_supported_type)
}

internal fun formatModuleFileSizeShared(sizeBytes: Long): String {
    return when {
        sizeBytes >= 1024 * 1024 -> String.format("%.1f MB", sizeBytes / 1024f / 1024f)
        sizeBytes >= 1024 -> String.format("%.1f KB", sizeBytes / 1024f)
        else -> "$sizeBytes B"
    }
}

internal fun findModuleFileSearchMatches(
    content: String,
    query: String
): List<TextRange> {
    val normalizedQuery = query.trim()
    if (normalizedQuery.isEmpty()) return emptyList()

    val matches = mutableListOf<TextRange>()
    var startIndex = 0
    while (startIndex <= content.length - normalizedQuery.length) {
        val foundIndex = content.indexOf(
            string = normalizedQuery,
            startIndex = startIndex,
            ignoreCase = true
        )
        if (foundIndex < 0) break
        matches += TextRange(foundIndex, foundIndex + normalizedQuery.length)
        startIndex = foundIndex + normalizedQuery.length
    }
    return matches
}
