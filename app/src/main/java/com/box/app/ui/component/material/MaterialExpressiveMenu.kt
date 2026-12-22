package com.box.app.ui.component.material

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.DropdownMenuGroup as Material3DropdownMenuGroup
import androidx.compose.material3.DropdownMenuItem as Material3DropdownMenuItem
import androidx.compose.material3.DropdownMenuPopup
import androidx.compose.material3.Icon
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.MenuGroupShapes
import androidx.compose.material3.MenuItemColors
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.PopupProperties

private val MaterialExpressiveMenuGroupSpacing = 4.dp
private val MaterialExpressiveMenuShadowPadding = MenuDefaults.ShadowElevation + 8.dp

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun MaterialExpressiveDropdownMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    scrollState: ScrollState = rememberScrollState(),
    properties: PopupProperties = PopupProperties(focusable = true),
    content: @Composable ColumnScope.() -> Unit
) {
    DropdownMenuPopup(
        expanded = expanded,
        onDismissRequest = onDismissRequest,
        modifier = modifier.widthIn(min = 184.dp),
        properties = properties
    ) {
        Column(
            modifier = Modifier
                .verticalScroll(scrollState)
                .padding(MaterialExpressiveMenuShadowPadding),
            verticalArrangement = Arrangement.spacedBy(MaterialExpressiveMenuGroupSpacing),
            content = content
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun MaterialExpressiveDropdownMenuGroup(
    index: Int = 0,
    count: Int = 1,
    modifier: Modifier = Modifier,
    shapes: MenuGroupShapes = MenuDefaults.groupShape(index = index, count = count),
    containerColor: Color = MenuDefaults.groupStandardContainerColor,
    content: @Composable ColumnScope.() -> Unit
) {
    Material3DropdownMenuGroup(
        shapes = shapes,
        modifier = modifier,
        containerColor = containerColor,
        tonalElevation = MenuDefaults.TonalElevation,
        shadowElevation = MenuDefaults.ShadowElevation,
        content = content
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun MaterialExpressiveDropdownMenuItem(
    text: @Composable () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: @Composable (() -> Unit)? = null,
    trailingIcon: @Composable (() -> Unit)? = null,
    enabled: Boolean = true,
    shape: Shape = MenuDefaults.itemShape(index = 0, count = 1).shape,
    colors: MenuItemColors = materialExpressiveMenuItemColors(),
    contentPadding: PaddingValues = MenuDefaults.DropdownMenuItemContentPadding
) {
    Material3DropdownMenuItem(
        onClick = onClick,
        text = {
            ProvideTextStyle(MaterialTheme.typography.bodyLarge) {
                text()
            }
        },
        shape = shape,
        modifier = modifier,
        leadingIcon = leadingIcon,
        trailingIcon = trailingIcon,
        enabled = enabled,
        colors = colors,
        contentPadding = contentPadding
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun MaterialExpressiveSelectableDropdownMenuItem(
    selected: Boolean,
    text: @Composable () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: @Composable (() -> Unit)? = null,
    trailingIcon: @Composable (() -> Unit)? = null,
    enabled: Boolean = true,
    itemIndex: Int = 0,
    itemCount: Int = 1,
    colors: MenuItemColors = materialExpressiveSingleChoiceMenuItemColors(),
    contentPadding: PaddingValues = MenuDefaults.DropdownMenuItemContentPadding
) {
    Material3DropdownMenuItem(
        selected = selected,
        onClick = onClick,
        text = {
            ProvideTextStyle(MaterialTheme.typography.bodyLarge) {
                text()
            }
        },
        modifier = modifier,
        leadingIcon = leadingIcon,
        trailingIcon = trailingIcon,
        enabled = enabled,
        shapes = MenuDefaults.itemShape(index = itemIndex, count = itemCount),
        colors = colors,
        contentPadding = contentPadding
    )
}

@Composable
fun MaterialExpressiveCheckedDropdownMenuItem(
    checked: Boolean,
    text: @Composable () -> Unit,
    onClick: () -> Unit,
    itemIndex: Int,
    itemCount: Int,
    modifier: Modifier = Modifier,
    trailingIcon: @Composable (() -> Unit)? = null,
    enabled: Boolean = true,
    colors: MenuItemColors = materialExpressiveMenuItemColors(),
    contentPadding: PaddingValues = MenuDefaults.DropdownMenuItemContentPadding
) {
    MaterialExpressiveDropdownMenuItem(
        text = text,
        onClick = onClick,
        modifier = modifier,
        leadingIcon = {
            if (checked) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        },
        trailingIcon = trailingIcon,
        enabled = enabled,
        shape = MenuDefaults.itemShape(index = itemIndex, count = itemCount).shape,
        colors = colors,
        contentPadding = contentPadding
    )
}

@Composable
fun MaterialExpressiveActionDropdownMenuItem(
    text: @Composable () -> Unit,
    onClick: () -> Unit,
    itemIndex: Int,
    itemCount: Int,
    modifier: Modifier = Modifier,
    leadingIcon: @Composable (() -> Unit)? = null,
    trailingIcon: @Composable (() -> Unit)? = null,
    enabled: Boolean = true,
    colors: MenuItemColors = materialExpressiveMenuItemColors(),
    contentPadding: PaddingValues = MenuDefaults.DropdownMenuItemContentPadding
) {
    MaterialExpressiveDropdownMenuItem(
        text = text,
        onClick = onClick,
        modifier = modifier,
        leadingIcon = leadingIcon,
        trailingIcon = trailingIcon,
        enabled = enabled,
        shape = MenuDefaults.itemShape(index = itemIndex, count = itemCount).shape,
        colors = colors,
        contentPadding = contentPadding
    )
}

@Composable
private fun materialExpressiveMenuItemColors(): MenuItemColors = MenuDefaults.itemColors(
    textColor = MaterialTheme.colorScheme.onSurface,
    leadingIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
    trailingIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
    disabledTextColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f),
    disabledLeadingIconColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f),
    disabledTrailingIconColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
)

@Composable
private fun materialExpressiveSingleChoiceMenuItemColors(): MenuItemColors {
    val colorScheme = MaterialTheme.colorScheme
    return MenuDefaults.selectableItemColors(
        textColor = colorScheme.onSurface,
        containerColor = Color.Transparent,
        leadingIconColor = colorScheme.onSurfaceVariant,
        trailingIconColor = colorScheme.onSurfaceVariant,
        selectedContainerColor = colorScheme.tertiaryContainer,
        selectedTextColor = colorScheme.onTertiaryContainer,
        selectedLeadingIconColor = colorScheme.onTertiaryContainer,
        selectedTrailingIconColor = colorScheme.onTertiaryContainer,
        disabledTextColor = colorScheme.onSurface.copy(alpha = 0.38f),
        disabledLeadingIconColor = colorScheme.onSurface.copy(alpha = 0.38f),
        disabledTrailingIconColor = colorScheme.onSurface.copy(alpha = 0.38f)
    )
}
