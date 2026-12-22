package com.box.app.ui.screen.tools

internal data class ModuleFileEditorDiagnostic(
    val startOffset: Int,
    val endOffset: Int,
    val message: String
)

internal fun validateModuleFileEditorContent(
    filePath: String,
    content: String
): List<ModuleFileEditorDiagnostic> {
    if (content.isBlank()) return emptyList()

    return when (filePath.substringAfterLast('.', "").lowercase()) {
        "json", "jsonc" -> validateJsonc(content)
        "yaml", "yml" -> validateYaml(content)
        else -> emptyList()
    }
}

private fun validateJsonc(content: String): List<ModuleFileEditorDiagnostic> {
    return JsoncParser(content).parse()?.let(::listOf).orEmpty()
}

/**
 * A lightweight JSONC parser for editor diagnostics. It validates structure directly instead of
 * converting the content to strict JSON, which avoids false positives for supported JSONC syntax.
 */
private class JsoncParser(private val source: String) {
    private var offset = 0

    fun parse(): ModuleFileEditorDiagnostic? = try {
        skipIgnored()
        if (!atEnd()) {
            parseValue()
            skipIgnored()
            if (!atEnd()) fail("Unexpected content after the root value")
        }
        null
    } catch (error: JsoncParseFailure) {
        jsoncDiagnostic(source, error.offset, error.message.orEmpty())
    }

    private fun parseValue() {
        skipIgnored()
        when (current()) {
            '{' -> parseObject()
            '[' -> parseArray()
            '"', '\'' -> parseString(current())
            '\u0000' -> fail("Expected a value")
            else -> parseBareValue()
        }
    }

    private fun parseObject() {
        offset++
        skipIgnored()
        if (consume('}')) return

        while (true) {
            parseObjectKey()
            skipIgnored()
            expect(':', "Expected ':' after an object key")
            parseValue()
            skipIgnored()
            when {
                consume(',') -> {
                    skipIgnored()
                    if (consume('}')) return
                }

                consume('}') -> return
                atEnd() -> fail("Unclosed object")
                else -> fail("Expected ',' or '}' after an object property")
            }
        }
    }

    private fun parseArray() {
        offset++
        skipIgnored()
        if (consume(']')) return

        while (true) {
            parseValue()
            skipIgnored()
            when {
                consume(',') -> {
                    skipIgnored()
                    if (consume(']')) return
                }

                consume(']') -> return
                atEnd() -> fail("Unclosed array")
                else -> fail("Expected ',' or ']' after an array item")
            }
        }
    }

    private fun parseObjectKey() {
        skipIgnored()
        when (current()) {
            '"', '\'' -> parseString(current())
            '\u0000' -> fail("Unclosed object")
            else -> {
                val start = offset
                while (!atEnd() && !isTokenDelimiter(current())) offset++
                if (offset == start) fail("Expected an object key")
            }
        }
    }

    private fun parseString(quote: Char) {
        val start = offset++
        while (!atEnd()) {
            when (val character = source[offset++]) {
                quote -> return
                '\\' -> {
                    if (atEnd()) failAt(start, "Unterminated string")
                    if (source[offset] == '\r') {
                        offset++
                        if (!atEnd() && source[offset] == '\n') offset++
                    } else {
                        offset++
                    }
                }

                '\n', '\r' -> failAt(start, "Unterminated string")
            }
        }
        failAt(start, "Unterminated string")
    }

    private fun parseBareValue() {
        val start = offset
        if (current() == ',' || current() == ']' || current() == '}') {
            fail("Expected a value")
        }
        while (!atEnd() && !isTokenDelimiter(current())) offset++
        if (offset == start) fail("Expected a value")
    }

    private fun skipIgnored() {
        while (true) {
            while (!atEnd() && current().isWhitespace()) offset++
            when {
                source.startsWith("//", offset) -> {
                    offset += 2
                    while (!atEnd() && current() != '\n' && current() != '\r') offset++
                }

                source.startsWith("/*", offset) -> {
                    val commentStart = offset
                    offset += 2
                    while (!atEnd() && !source.startsWith("*/", offset)) offset++
                    if (atEnd()) failAt(commentStart, "Unclosed block comment")
                    offset += 2
                }

                else -> return
            }
        }
    }

    private fun expect(expected: Char, message: String) {
        if (!consume(expected)) fail(message)
    }

    private fun consume(expected: Char): Boolean {
        if (current() != expected) return false
        offset++
        return true
    }

    private fun current(): Char = source.getOrNull(offset) ?: '\u0000'

    private fun atEnd(): Boolean = offset >= source.length

    private fun fail(message: String): Nothing = failAt(offset, message)

    private fun failAt(errorOffset: Int, message: String): Nothing {
        throw JsoncParseFailure(errorOffset, message)
    }
}

private class JsoncParseFailure(
    val offset: Int,
    message: String
) : RuntimeException(message)

private fun isTokenDelimiter(character: Char): Boolean =
    character.isWhitespace() || character in ",:{}[]"

private fun jsoncDiagnostic(
    content: String,
    requestedOffset: Int,
    message: String
): ModuleFileEditorDiagnostic {
    val offset = requestedOffset.coerceIn(0, content.length)
    val line = content.take(offset).count { it == '\n' } + 1
    val previousLineBreak = content.lastIndexOf('\n', (offset - 1).coerceAtLeast(0))
    val column = offset - previousLineBreak
    return diagnosticAt(content, offset, "Invalid JSONC at line $line, column $column: $message")
}

private fun validateYaml(content: String): List<ModuleFileEditorDiagnostic> {
    val diagnostics = mutableListOf<ModuleFileEditorDiagnostic>()
    var lineStart = 0
    content.lineSequence().forEach { line ->
        val indentation = line.takeWhile { it == ' ' || it == '\t' }
        val tabIndex = indentation.indexOf('\t')
        if (tabIndex >= 0) {
            diagnostics += diagnosticAt(
                content,
                lineStart + tabIndex,
                "YAML indentation must use spaces instead of tabs"
            )
        }
        lineStart += line.length + 1
    }

    val stack = ArrayDeque<Pair<Char, Int>>()
    var quote: Char? = null
    var escaped = false
    var comment = false
    content.forEachIndexed { index, character ->
        if (comment) {
            if (character == '\n') comment = false
            return@forEachIndexed
        }
        if (quote != null) {
            if (character == quote && !escaped) quote = null
            escaped = character == '\\' && !escaped
            return@forEachIndexed
        }
        when (character) {
            '#' -> comment = true
            '\'', '"' -> quote = character
            '[', '{' -> stack.addLast(character to index)
            ']' -> closeYamlPair(content, diagnostics, stack, '[', index)
            '}' -> closeYamlPair(content, diagnostics, stack, '{', index)
        }
    }
    quote?.let {
        diagnostics += diagnosticAt(content, content.lastIndex, "Unterminated YAML string")
    }
    while (stack.isNotEmpty()) {
        val (opening, index) = stack.removeLast()
        diagnostics += diagnosticAt(content, index, "Unclosed '$opening' in YAML flow value")
    }
    return diagnostics.distinctBy { it.startOffset to it.message }
}

private fun closeYamlPair(
    content: String,
    diagnostics: MutableList<ModuleFileEditorDiagnostic>,
    stack: ArrayDeque<Pair<Char, Int>>,
    expected: Char,
    index: Int
) {
    val opening = stack.removeLastOrNull()
    if (opening?.first != expected) {
        diagnostics += diagnosticAt(content, index, "Unexpected closing bracket in YAML flow value")
    }
}

private fun diagnosticAt(
    content: String,
    requestedOffset: Int,
    message: String
): ModuleFileEditorDiagnostic {
    val start = requestedOffset.coerceIn(0, content.lastIndex.coerceAtLeast(0))
    val end = (start + 1).coerceAtMost(content.length)
    return ModuleFileEditorDiagnostic(start, end.coerceAtLeast(start + 1), message)
}

private val OFFSET_PATTERN = Regex("(?:offset|position)\\s+(\\d+)", RegexOption.IGNORE_CASE)
