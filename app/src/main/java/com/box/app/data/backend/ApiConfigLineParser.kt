package com.box.app.data.backend

internal object ApiConfigLineParser {
    fun yamlScalarValue(line: String, key: String): String? {
        val match = Regex(
            pattern = "^\\s*${Regex.escape(key)}\\s*:\\s*(.*)$",
            option = RegexOption.IGNORE_CASE
        ).find(line) ?: return null
        return parseYamlScalar(match.groupValues.getOrNull(1).orEmpty())
            .trim()
            .takeIf { it.isNotEmpty() }
    }

    private fun parseYamlScalar(raw: String): String {
        val text = raw.trimStart()
        if (text.isEmpty()) return ""
        return when (text.first()) {
            '\'' -> parseSingleQuoted(text)
            '"' -> parseDoubleQuoted(text)
            else -> parsePlain(text)
        }
    }

    private fun parsePlain(text: String): String {
        val builder = StringBuilder()
        text.forEachIndexed { index, char ->
            if (char == '#' && (index == 0 || text[index - 1].isWhitespace())) {
                return builder.toString().trimEnd()
            }
            builder.append(char)
        }
        return builder.toString().trimEnd()
    }

    private fun parseSingleQuoted(text: String): String {
        val builder = StringBuilder()
        var index = 1
        while (index < text.length) {
            val char = text[index]
            if (char == '\'') {
                if (index + 1 < text.length && text[index + 1] == '\'') {
                    builder.append('\'')
                    index += 2
                } else {
                    break
                }
            } else {
                builder.append(char)
                index += 1
            }
        }
        return builder.toString()
    }

    private fun parseDoubleQuoted(text: String): String {
        val builder = StringBuilder()
        var index = 1
        while (index < text.length) {
            val char = text[index]
            if (char == '"') break
            if (char == '\\' && index + 1 < text.length) {
                val escaped = text[index + 1]
                builder.append(
                    when (escaped) {
                        '0' -> '\u0000'
                        'a' -> '\u0007'
                        'b' -> '\b'
                        't' -> '\t'
                        'n' -> '\n'
                        'v' -> '\u000B'
                        'f' -> '\u000C'
                        'r' -> '\r'
                        'e' -> '\u001B'
                        else -> escaped
                    }
                )
                index += 2
            } else {
                builder.append(char)
                index += 1
            }
        }
        return builder.toString()
    }
}
