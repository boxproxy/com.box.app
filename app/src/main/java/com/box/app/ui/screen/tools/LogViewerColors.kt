package com.box.app.ui.screen.tools

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle

data class LogLevelBadgeColors(
    val contentColor: Color,
    val containerColor: Color
)

fun logLevelBadgeColors(
    level: LogLevel,
    darkTheme: Boolean
): LogLevelBadgeColors {
    val contentColor = when (level) {
        LogLevel.DEBUG -> if (darkTheme) Color(0xFFB0BEC5) else Color(0xFF546E7A)
        LogLevel.INFO -> if (darkTheme) Color(0xFF64B5F6) else Color(0xFF1565C0)
        LogLevel.WARN -> if (darkTheme) Color(0xFFFFD54F) else Color(0xFFB26A00)
        LogLevel.ERROR -> if (darkTheme) Color(0xFFFF8A80) else Color(0xFFC62828)
    }
    val containerAlpha = when (level) {
        LogLevel.DEBUG -> if (darkTheme) 0.22f else 0.14f
        LogLevel.INFO -> if (darkTheme) 0.22f else 0.14f
        LogLevel.WARN -> if (darkTheme) 0.24f else 0.16f
        LogLevel.ERROR -> if (darkTheme) 0.24f else 0.16f
    }
    return LogLevelBadgeColors(
        contentColor = contentColor,
        containerColor = contentColor.copy(alpha = containerAlpha)
    )
}

fun buildColoredLogText(
    lines: List<LogLinePresentation>,
    darkTheme: Boolean
): AnnotatedString = buildAnnotatedString {
    lines.forEachIndexed { index, line ->
        withStyle(
            SpanStyle(
                color = logLevelBadgeColors(
                    level = line.level,
                    darkTheme = darkTheme
                ).contentColor
            )
        ) {
            append(line.rawLine)
        }
        if (index != lines.lastIndex) {
            append('\n')
        }
    }
}
