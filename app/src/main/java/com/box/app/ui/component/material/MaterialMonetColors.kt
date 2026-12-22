package com.box.app.ui.component.material

import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.box.app.ui.theme.LocalPureBlackDarkTheme

@Composable
fun materialMonetPageContainerColor(): Color {
    if (LocalPureBlackDarkTheme.current) return Color.Black
    return MaterialTheme.colorScheme.surfaceContainer
}

@Composable
fun materialMonetCardContainerColor(): Color {
    if (LocalPureBlackDarkTheme.current) return Color(0xFF0C0C0C)
    return MaterialTheme.colorScheme.surfaceBright
}

@Composable
fun materialMonetNestedCardContainerColor(): Color {
    if (LocalPureBlackDarkTheme.current) return Color(0xFF151515)
    return MaterialTheme.colorScheme.surfaceContainerHighest
}

@Composable
fun materialMonetEntryIconColor(): Color {
    return MaterialTheme.colorScheme.onSurfaceVariant
}

@Composable
fun materialMonetActionIconColor(
    active: Boolean = false,
    enabled: Boolean = true
): Color {
    val colorScheme = MaterialTheme.colorScheme
    return when {
        !enabled -> colorScheme.onSurface.copy(alpha = 0.38f)
        active -> colorScheme.tertiary
        else -> colorScheme.onSurfaceVariant
    }
}

@Composable
fun MaterialMonetActionIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    active: Boolean = false,
    enabled: Boolean = true,
    content: @Composable () -> Unit
) {
    IconButton(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        colors = IconButtonDefaults.iconButtonColors(
            containerColor = Color.Transparent,
            contentColor = materialMonetActionIconColor(active = active, enabled = enabled),
            disabledContainerColor = Color.Transparent,
            disabledContentColor = materialMonetActionIconColor(enabled = false)
        ),
        content = content
    )
}
