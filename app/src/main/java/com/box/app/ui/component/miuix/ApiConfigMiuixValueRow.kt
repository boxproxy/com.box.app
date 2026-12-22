package com.box.app.ui.component.miuix
import com.box.app.ui.component.*

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.unit.sp
import com.box.app.R
import top.yukonga.miuix.kmp.basic.Icon as MiuixIcon
import top.yukonga.miuix.kmp.basic.Text as MiuixText
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Hide
import top.yukonga.miuix.kmp.icon.extended.Show
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun ApiConfigMiuixValueRow(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    obscurable: Boolean = false,
    revealKey: String? = null,
    valueColor: Color = MiuixTheme.colorScheme.onSurface,
    labelWidth: Dp = 48.dp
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
        MiuixText(
            text = label,
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            fontSize = 13.sp,
            modifier = Modifier.width(labelWidth)
        )
        MiuixText(
            text = if (hidden) value.asMaskedApiConfigValue() else value,
            color = valueColor,
            fontSize = 13.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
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
                MiuixIcon(
                    imageVector = if (revealed) {
                        MiuixIcons.Show
                    } else {
                        MiuixIcons.Hide
                    },
                    contentDescription = stringResource(
                        if (revealed) {
                            R.string.home_api_config_hide_value
                        } else {
                            R.string.home_api_config_show_value
                        }
                    ),
                    modifier = Modifier.size(17.dp),
                    tint = MiuixTheme.colorScheme.onSurfaceVariantSummary
                )
            }
        }
    }
}
