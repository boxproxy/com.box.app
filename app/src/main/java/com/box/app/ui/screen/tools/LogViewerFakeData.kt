package com.box.app.ui.screen.tools

import java.util.Locale

enum class LogSortOrder {
    Descending,
    Ascending
}

enum class LogLevel {
    DEBUG,
    INFO,
    WARN,
    ERROR
}

data class LogLinePresentation(
    val rawLine: String,
    val timestampLabel: String? = null,
    val dateLabel: String? = null,
    val timeLabel: String? = null,
    val level: LogLevel = LogLevel.DEBUG,
    val body: String = rawLine
)

private data class ParsedLogMetadata(
    val timestampLabel: String? = null,
    val level: LogLevel = LogLevel.DEBUG,
    val body: String
)

private val bracketTimePrefixRegex = Regex(
    pattern = """^\s*(\[\d{2}:\d{2}:\d{2}(?:\.\d{1,3})?])\s*"""
)

private val dateTimePrefixRegex = Regex(
    pattern = """^\s*(\d{4}[-/]\d{2}[-/]\d{2}(?:[ T]\d{2}:\d{2}(?::\d{2})?(?:\.\d{1,9})?)?)\b\s*(?:[-:|]\s*)?"""
)

private val singBoxDateTimePrefixRegex = Regex(
    pattern = """^\s*((?:[+-]\d{2}:?\d{2})\s+\d{4}[-/]\d{2}[-/]\d{2}[ T]\d{2}:\d{2}(?::\d{2})?(?:\.\d{1,9})?)\b\s*(?:[-:|]\s*)?"""
)

private val englishDateTimePrefixRegex = Regex(
    pattern = """^\s*([A-Z][a-z]{2}\s+[A-Z][a-z]{2}\s+\d{1,2}\s+\d{2}:\d{2}:\d{2}(?:\s+[A-Z]{2,5})?\s+\d{4})\b\s*(?:[-:|]\s*)?"""
)

private val structuredTimeFieldRegex = Regex(
    pattern = """(?i)\btime="([^"]+)""""
)

private val structuredLogLevelRegex = Regex(
    pattern = """(?i)\blevel\s*=\s*(trace|debug|debu|info|warn|warning|wrn|error|erro|err|fatal)\b"""
)

private val structuredMessageFieldRegex = Regex(
    pattern = """(?i)\bmsg="((?:\\.|[^"])*)""""
)

private val bracketLevelRegex = Regex(
    pattern = """(?i)^\s*\[(trace|debug|debu|info|warn|warning|wrn|error|erro|err|fatal)\]\s*[:\-]?\s*"""
)

private val plainLevelRegex = Regex(
    pattern = """(?i)^\s*(trace|debug|debu|info|warn|warning|wrn|error|erro|err|fatal)\b\s*[:\-]?\s*"""
)

private val androidLevelRegex = Regex(
    pattern = """(?i)^\s*([vdiewf])\/[^:]*:\s*"""
)

private val plainTimeRegex = Regex("""\d{2}:\d{2}(?::\d{2})?(?:\.\d{1,9})?""")

private val displayTimeRegex = Regex("""(\d{2}:\d{2}(?::\d{2})?)""")

private val singBoxDateTimeRegex = Regex(
    """^([+-]\d{2}:?\d{2})\s+(\d{4}[-/]\d{2}[-/]\d{2})[ T](\d{2}:\d{2}(?::\d{2})?(?:\.\d+)?)$"""
)

private val englishWeekdays = setOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")

private val englishMonths = mapOf(
    "Jan" to 1,
    "Feb" to 2,
    "Mar" to 3,
    "Apr" to 4,
    "May" to 5,
    "Jun" to 6,
    "Jul" to 7,
    "Aug" to 8,
    "Sep" to 9,
    "Oct" to 10,
    "Nov" to 11,
    "Dec" to 12
)

fun buildVisibleLogText(
    rawText: String,
    sortOrder: LogSortOrder,
    minimumLevel: LogLevel
): String {
    if (rawText.isBlank()) return ""
    val lines = rawText.lineSequence()
        .map { it.trimEnd() }
        .filter { it.isNotBlank() }
        .filter { lineLevel(it).priority >= minimumLevel.priority }
        .toList()

    val sorted = when (sortOrder) {
        LogSortOrder.Descending -> lines.asReversed()
        LogSortOrder.Ascending -> lines
    }

    return sorted.joinToString(separator = "\n")
}

private val LogLevel.priority: Int
    get() = when (this) {
        LogLevel.DEBUG -> 0
        LogLevel.INFO -> 1
        LogLevel.WARN -> 2
        LogLevel.ERROR -> 3
    }

fun lineLevel(line: String): LogLevel {
    return analyzeLogLine(line).level
}

fun parseLogLine(line: String): LogLinePresentation {
    val trimmed = line.trimEnd()
    val metadata = analyzeLogLine(trimmed)
    val (dateLabel, timeLabel) = splitDateTime(metadata.timestampLabel)
    return LogLinePresentation(
        rawLine = trimmed,
        timestampLabel = metadata.timestampLabel,
        dateLabel = dateLabel,
        timeLabel = timeLabel,
        level = metadata.level,
        body = metadata.body
    )
}

private fun defaultLogLevel(line: String): LogLevel {
    return if (extractTimestampLabel(line) != null) LogLevel.INFO else LogLevel.DEBUG
}

fun buildLogTimestampDisplay(line: LogLinePresentation): String? = when {
    !line.dateLabel.isNullOrBlank() && !line.timeLabel.isNullOrBlank() -> "${line.dateLabel} ${line.timeLabel}"
    !line.dateLabel.isNullOrBlank() -> line.dateLabel
    !line.timeLabel.isNullOrBlank() -> line.timeLabel
    !line.timestampLabel.isNullOrBlank() -> line.timestampLabel
    else -> null
}

fun buildLogPrimaryTimestampDisplay(line: LogLinePresentation): String? = when {
    !line.timeLabel.isNullOrBlank() -> line.timeLabel
    !line.dateLabel.isNullOrBlank() -> line.dateLabel
    !line.timestampLabel.isNullOrBlank() -> line.timestampLabel
    else -> null
}

fun buildLogSecondaryTimestampDisplay(line: LogLinePresentation): String? = when {
    !line.dateLabel.isNullOrBlank() && !line.timeLabel.isNullOrBlank() -> line.dateLabel
    else -> null
}

fun buildLogInlineTimestampDisplay(line: LogLinePresentation): String? = when {
    !line.dateLabel.isNullOrBlank() && !line.timeLabel.isNullOrBlank() -> "${line.dateLabel} ${line.timeLabel}"
    !line.timeLabel.isNullOrBlank() -> line.timeLabel
    !line.dateLabel.isNullOrBlank() -> line.dateLabel
    !line.timestampLabel.isNullOrBlank() -> line.timestampLabel
    else -> null
}

private fun extractTimestampLabel(line: String): String? {
    return findTimestampMatch(line)?.groupValues?.getOrNull(1)?.trim()
}

private fun stripTimestampPrefix(line: String): String {
    val match = findTimestampMatch(line) ?: return line.trimStart()
    return line.substring(match.range.last + 1).trimStart()
}

private fun splitDateTime(timestamp: String?): Pair<String?, String?> {
    if (timestamp.isNullOrBlank()) return null to null
    val bracketTime = Regex("""^\[(\d{2}:\d{2}:\d{2}(?:\.\d{1,3})?)]$""").matchEntire(timestamp)
        ?.groupValues
        ?.getOrNull(1)
    if (!bracketTime.isNullOrBlank()) {
        return null to normalizeDisplayedTime(bracketTime)
    }
    val singBoxDateTime = singBoxDateTimeRegex.matchEntire(timestamp)
    if (singBoxDateTime != null) {
        val timeZone = singBoxDateTime.groupValues[1]
        val date = singBoxDateTime.groupValues[2].replace('/', '-')
        return "$timeZone $date" to normalizeDisplayedTime(singBoxDateTime.groupValues[3])
    }
    val isoDateTime = Regex("""^(\d{4}-\d{2}-\d{2})[T ](\d{2}:\d{2}(?::\d{2})?(?:\.\d+)?)(?:Z|[+-]\d{2}:\d{2})?$""")
        .matchEntire(timestamp.replace('/', '-'))
    if (isoDateTime != null) {
        return isoDateTime.groupValues[1] to normalizeDisplayedTime(isoDateTime.groupValues[2])
    }
    parseEnglishDateTime(timestamp)?.let { return it }
    val normalized = timestamp.replace('/', '-')
    val dateTimeParts = normalized.split(Regex("""\s+"""), limit = 4)
    if (dateTimeParts.isNotEmpty() && dateTimeParts[0].matches(Regex("""\d{4}-\d{2}-\d{2}"""))) {
        val datePart = dateTimeParts[0]
        val timePart = dateTimeParts.getOrNull(1)?.takeIf { it.matches(plainTimeRegex) }
        return datePart to timePart?.let(::normalizeDisplayedTime)
    }
    if (dateTimeParts.size >= 4 && dateTimeParts[3].matches(Regex("""\d{4}"""))) {
        val datePart = dateTimeParts.take(4).joinToString(" ")
        return datePart to null
    }
    return timestamp to null
}

private fun findTimestampMatch(line: String): MatchResult? {
    return bracketTimePrefixRegex.find(line)
        ?: singBoxDateTimePrefixRegex.find(line)
        ?: dateTimePrefixRegex.find(line)
        ?: englishDateTimePrefixRegex.find(line)
}

private fun analyzeLogLine(line: String): ParsedLogMetadata {
    parseStructuredFieldLog(line)?.let { return it }

    val timestamp = extractTimestampLabel(line)
    val contentWithoutTimestamp = stripTimestampPrefix(line)
    val level = extractStructuredLevel(contentWithoutTimestamp) ?: defaultLogLevel(line)
    val body = stripLeadingDecoration(contentWithoutTimestamp)
        .ifBlank { contentWithoutTimestamp }
        .ifBlank { line.trim() }
    return ParsedLogMetadata(
        timestampLabel = timestamp,
        level = level,
        body = body
    )
}

private fun parseStructuredFieldLog(line: String): ParsedLogMetadata? {
    val timeMatch = structuredTimeFieldRegex.find(line)
    val levelMatch = structuredLogLevelRegex.find(line)
    val msgMatch = structuredMessageFieldRegex.find(line)
    if (timeMatch == null && levelMatch == null && msgMatch == null) return null

    val remaining = line
        .replace(structuredTimeFieldRegex, "")
        .replace(structuredLogLevelRegex, "")
        .replace(structuredMessageFieldRegex, "")
        .replace(Regex("""\s+"""), " ")
        .trim()

    val message = buildList {
        msgMatch?.groupValues?.getOrNull(1)
            ?.replace("\\\"", "\"")
            ?.replace("\\n", "\n")
            ?.trim()
            ?.takeIf { it.isNotBlank() }
            ?.let(::add)
        remaining
            .trim()
            .trimStart(':', '-', '|')
            .trim()
            .takeIf { it.isNotBlank() }
            ?.let(::add)
    }.joinToString(" · ")

    return ParsedLogMetadata(
        timestampLabel = timeMatch?.groupValues?.getOrNull(1),
        level = levelMatch?.groupValues?.getOrNull(1)?.let(::mapTokenToLogLevel) ?: LogLevel.INFO,
        body = message.ifBlank { line.trim() }
    )
}

private fun extractStructuredLevel(line: String): LogLevel? {
    structuredLogLevelRegex.find(line)?.groupValues?.getOrNull(1)?.let(::mapTokenToLogLevel)?.let { return it }
    bracketLevelRegex.find(line)?.groupValues?.getOrNull(1)?.let(::mapTokenToLogLevel)?.let { return it }
    plainLevelRegex.find(line)?.groupValues?.getOrNull(1)?.let(::mapTokenToLogLevel)?.let { return it }
    androidLevelRegex.find(line)?.groupValues?.getOrNull(1)?.let { marker ->
        return when (marker.lowercase()) {
            "v", "d" -> LogLevel.DEBUG
            "i" -> LogLevel.INFO
            "w" -> LogLevel.WARN
            "e", "f" -> LogLevel.ERROR
            else -> null
        }
    }
    return null
}

private fun stripLeadingDecoration(line: String): String {
    val afterBracket = bracketLevelRegex.replaceFirst(line, "")
    if (afterBracket != line) return afterBracket.trimStart()

    val afterPlain = plainLevelRegex.replaceFirst(line, "")
    if (afterPlain != line) return afterPlain.trimStart()

    val afterAndroid = androidLevelRegex.replaceFirst(line, "")
    if (afterAndroid != line) return afterAndroid.trimStart()

    return line.trimStart()
}

private fun mapTokenToLogLevel(token: String): LogLevel = when (token.lowercase()) {
    "trace", "debug", "debu" -> LogLevel.DEBUG
    "info" -> LogLevel.INFO
    "warn", "warning", "wrn" -> LogLevel.WARN
    "error", "erro", "err", "fatal" -> LogLevel.ERROR
    else -> LogLevel.DEBUG
}

private fun parseEnglishDateTime(timestamp: String): Pair<String?, String?>? {
    val parts = timestamp.trim().split(Regex("""\s+"""))
    if (parts.size !in 5..6) return null
    if (parts.first() !in englishWeekdays) return null

    val month = englishMonths[parts.getOrNull(1)] ?: return null
    val day = parts.getOrNull(2)?.toIntOrNull() ?: return null
    val time = parts.getOrNull(3)?.takeIf { it.matches(plainTimeRegex) } ?: return null
    val year = parts.last().toIntOrNull() ?: return null
    val zone = parts.getOrNull(4)?.takeIf { parts.size == 6 }

    val dateLabel = String.format(Locale.US, "%04d-%02d-%02d", year, month, day)
    val timeLabel = listOfNotNull(normalizeDisplayedTime(time), zone).joinToString(" ")
    return dateLabel to timeLabel
}

private fun normalizeDisplayedTime(value: String): String {
    return displayTimeRegex.find(value)?.groupValues?.getOrNull(1) ?: value
}
