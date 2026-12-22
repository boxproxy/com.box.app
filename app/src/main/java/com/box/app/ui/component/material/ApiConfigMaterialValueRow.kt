package com.box.app.ui.component.material
import com.box.app.ui.component.*

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.box.app.R

@Composable
internal fun ApiConfigMaterialValueRow(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    obscurable: Boolean = false,
    revealKey: String? = null,
    valueColor: Color = MaterialTheme.colorScheme.onSurface,
    labelWidth: Dp = 56.dp
) {
    val context = LocalContext.current
    var revealed by remember(revealKey, obscurable) {
        mutableStateOf(
            obscurable && revealKey?.let { ApiConfigRevealPreferences.isRevealed(context, it) } == true
        )
    }
    val hidden = obscurable && !revealed
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(labelWidth)
        )
        Text(
            text = if (hidden) value.asMaskedApiConfigValue() else value,
            style = MaterialTheme.typography.bodyMedium,
            color = valueColor,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (obscurable) {
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .clip(CircleShape)
                    .clickable {
                        revealed = !revealed
                        revealKey?.let {
                            ApiConfigRevealPreferences.setRevealed(context, it, revealed)
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (revealed) {
                        Icons.Rounded.Visibility
                    } else {
                        Icons.Rounded.VisibilityOff
                    },
                    contentDescription = stringResource(
                        if (revealed) {
                            R.string.home_api_config_hide_value
                        } else {
                            R.string.home_api_config_show_value
                        }
                    ),
                    modifier = Modifier.size(17.dp),
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}
