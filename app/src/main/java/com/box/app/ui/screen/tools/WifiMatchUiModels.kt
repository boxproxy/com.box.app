package com.box.app.ui.screen.tools

import java.util.concurrent.atomic.AtomicLong

data class EditableTextRow(
    val id: Long,
    val value: String
)

data class WifiMatchCandidate(
    val ssid: String,
    val bssid: String,
    val signalLevel: Int? = null
)

data class HotspotClientCandidate(
    val deviceName: String,
    val macAddress: String
)

private val editableTextRowIdGenerator = AtomicLong(System.nanoTime())

private fun nextEditableTextRowId(): Long = editableTextRowIdGenerator.incrementAndGet()

fun createEmptyEditableTextRow(): EditableTextRow = EditableTextRow(
    id = nextEditableTextRowId(),
    value = ""
)

fun buildEditableTextRows(vararg values: String): List<EditableTextRow> {
    return if (values.isEmpty()) {
        listOf(createEmptyEditableTextRow())
    } else {
        values.map { value ->
            EditableTextRow(
                id = nextEditableTextRowId(),
                value = value
            )
        }
    }
}

fun List<EditableTextRow>.updateEditableTextRow(
    id: Long,
    value: String
): List<EditableTextRow> {
    val index = indexOfFirst { it.id == id }
    if (index < 0) return this
    val current = this[index]
    if (current.value == value) return this
    return toMutableList().apply {
        this[index] = current.copy(value = value)
    }
}

fun List<EditableTextRow>.nonBlankValues(): List<String> {
    return map { it.value.trim() }
        .filter { it.isNotEmpty() }
        .distinct()
}

fun List<EditableTextRow>.removeEditableTextRowOrClear(
    id: Long
): List<EditableTextRow> {
    val index = indexOfFirst { it.id == id }
    if (index < 0) return if (isEmpty()) listOf(createEmptyEditableTextRow()) else this
    if (size <= 1) {
        val current = this[index]
        return listOf(current.copy(value = ""))
    }
    return toMutableList().apply { removeAt(index) }
}
