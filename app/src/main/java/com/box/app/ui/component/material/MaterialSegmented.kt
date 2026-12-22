package com.box.app.ui.component.material

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemColors
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.ListItemShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.SegmentedListItem as Material3SegmentedListItem
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
private val LocalMaterialSegmentedShapes = compositionLocalOf<ListItemShapes?> { null }

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun defaultMaterialSegmentedColors(): ListItemColors = ListItemDefaults.segmentedColors().copy(
    containerColor = materialMonetCardContainerColor(),
    disabledContainerColor = materialMonetCardContainerColor(),
    leadingContentColor = materialMonetEntryIconColor(),
    trailingContentColor = materialMonetEntryIconColor(),
    supportingContentColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
)

@Composable
private fun defaultMaterialSegmentedContainerColor() =
    materialMonetCardContainerColor()

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun materialSegmentedShapes(index: Int, count: Int): ListItemShapes {
    val base = ListItemDefaults.segmentedShapes(index, count)
    return if (count == 1) {
        base.copy(shape = MaterialTheme.shapes.large)
    } else {
        base
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun MaterialSegmentedGroup(
    modifier: Modifier = Modifier,
    title: String? = null,
    titleTrailingContent: (@Composable () -> Unit)? = null,
    content: List<@Composable () -> Unit>
) {
    if (content.isEmpty()) return

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (!title.isNullOrEmpty()) {
            if (titleTrailingContent == null) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = title,
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    titleTrailingContent()
                }
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            content.forEachIndexed { index, item ->
                CompositionLocalProvider(
                    LocalMaterialSegmentedShapes provides materialSegmentedShapes(
                        index = index,
                        count = content.size
                    )
                ) {
                    item()
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun MaterialSegmentedSlot(
    index: Int,
    count: Int,
    content: @Composable () -> Unit
) {
    CompositionLocalProvider(
        LocalMaterialSegmentedShapes provides materialSegmentedShapes(
            index = index,
            count = count
        )
    ) {
        content()
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun MaterialSegmentedSurface(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Surface(
        modifier = modifier,
        shape = LocalMaterialSegmentedShapes.current?.shape ?: MaterialTheme.shapes.large,
        color = defaultMaterialSegmentedContainerColor()
    ) {
        content()
    }
}

@Composable
fun MaterialEmptyStateCard(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    leadingContent: (@Composable () -> Unit)? = null
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = defaultMaterialSegmentedContainerColor(),
            contentColor = MaterialTheme.colorScheme.onSurface
        ),
        shape = MaterialTheme.shapes.large
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            leadingContent?.invoke()
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = if (leadingContent == null) TextAlign.Center else TextAlign.Start,
                    modifier = Modifier.fillMaxWidth()
                )
                subtitle?.takeIf { it.isNotBlank() }?.let {
                    Text(
                        text = it,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = if (leadingContent == null) TextAlign.Center else TextAlign.Start,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun MaterialSegmentedItem(
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
    onLongClickLabel: String? = null,
    enabled: Boolean = true,
    colors: ListItemColors = defaultMaterialSegmentedColors(),
    interactionSource: MutableInteractionSource? = null,
    headlineContent: @Composable () -> Unit,
    supportingContent: @Composable (() -> Unit)? = null,
    leadingContent: @Composable (() -> Unit)? = null,
    trailingContent: @Composable (() -> Unit)? = null
) {
    Material3SegmentedListItem(
        onClick = onClick,
        onLongClick = onLongClick,
        onLongClickLabel = onLongClickLabel,
        enabled = enabled,
        colors = colors,
        interactionSource = interactionSource,
        shapes = LocalMaterialSegmentedShapes.current ?: ListItemDefaults.segmentedShapes(0, 1),
        modifier = modifier,
        leadingContent = leadingContent,
        trailingContent = trailingContent,
        supportingContent = supportingContent,
        verticalAlignment = Alignment.CenterVertically,
        content = headlineContent
    )
}

@Composable
fun MaterialSegmentedDropdownItem(
    title: String,
    selectedText: String,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    summary: String? = null,
    icon: ImageVector? = null,
    selectedLeadingContent: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val density = LocalDensity.current
    val trailingSize = remember { mutableStateOf(IntSize.Zero) }
    val anchorSizeModifier = trailingSize.value
        .takeIf { it.width > 0 && it.height > 0 }
        ?.let { size ->
            Modifier.size(
                width = with(density) { size.width.toDp() },
                height = with(density) { size.height.toDp() }
            )
        } ?: Modifier

    Box(modifier = modifier.fillMaxWidth()) {
        MaterialSegmentedItem(
            modifier = Modifier.fillMaxWidth(),
            onClick = {
                if (!enabled) return@MaterialSegmentedItem
                onExpandedChange(true)
            },
            enabled = enabled,
            headlineContent = { Text(text = title) },
            supportingContent = summary?.let { { Text(text = it) } },
            leadingContent = icon?.let {
                {
                    Icon(
                        imageVector = it,
                        contentDescription = null
                    )
                }
            },
            trailingContent = {
                Row(
                    modifier = Modifier.onSizeChanged { trailingSize.value = it },
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    selectedLeadingContent?.invoke()
                    Text(
                        text = selectedText,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (enabled) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                }
            }
        )
        Box(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .then(anchorSizeModifier)
        ) {
            MaterialExpressiveDropdownMenu(
                expanded = expanded,
                onDismissRequest = { onExpandedChange(false) },
                content = content
            )
        }
    }
}

@Composable
fun MaterialSegmentedSwitchItem(
    title: String,
    summary: String? = null,
    icon: ImageVector? = null,
    checked: Boolean,
    enabled: Boolean = true,
    onCheckedChange: (Boolean) -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }

    MaterialSegmentedItem(
        onClick = {
            if (!enabled) return@MaterialSegmentedItem
            onCheckedChange(!checked)
        },
        enabled = enabled,
        interactionSource = interactionSource,
        headlineContent = { Text(text = title) },
        supportingContent = summary?.let { { Text(text = it) } },
        leadingContent = icon?.let {
            {
                Icon(
                    imageVector = it,
                    contentDescription = null
                )
            }
        },
        trailingContent = {
            MaterialCheckedSwitch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                enabled = enabled
            )
        }
    )
}
