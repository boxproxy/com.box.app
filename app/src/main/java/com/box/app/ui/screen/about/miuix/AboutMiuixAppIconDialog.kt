package com.box.app.ui.screen.about.miuix
import com.box.app.ui.screen.about.AboutAppIconPreview
import com.box.app.ui.screen.about.appIconVariantLabelRes

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.box.app.R
import com.box.app.data.AppIconVariant
import com.box.app.ui.component.miuix.MiuixCard
import top.yukonga.miuix.kmp.basic.CardDefaults as MiuixCardDefaults
import top.yukonga.miuix.kmp.basic.Icon as MiuixIcon
import top.yukonga.miuix.kmp.basic.TextButton as MiuixTextButton
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Ok
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.window.WindowDialog

@Composable
internal fun AboutMiuixAppIconDialog(
    show: Boolean,
    selectedVariant: AppIconVariant,
    onDismissRequest: () -> Unit,
    onSelectVariant: (AppIconVariant) -> Unit
) {
    WindowDialog(
        show = show,
        title = stringResource(R.string.about_app_icon_dialog_title),
        summary = stringResource(R.string.about_app_icon_dialog_message),
        onDismissRequest = onDismissRequest,
        content = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AppIconVariant.entries.forEach { variant ->
                    AboutMiuixAppIconOptionCard(
                        variant = variant,
                        selected = variant == selectedVariant,
                        onClick = {
                            onSelectVariant(variant)
                            onDismissRequest()
                        }
                    )
                }
                MiuixTextButton(
                    text = stringResource(android.R.string.cancel),
                    onClick = onDismissRequest,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    )
}

@Composable
private fun AboutMiuixAppIconOptionCard(
    variant: AppIconVariant,
    selected: Boolean,
    onClick: () -> Unit
) {
    MiuixCard(
        modifier = Modifier.fillMaxWidth(),
        colors = MiuixCardDefaults.defaultColors(
            color = if (selected) {
                MiuixTheme.colorScheme.secondaryContainer
            } else {
                MiuixTheme.colorScheme.surfaceContainer
            }
        ),
        onClick = onClick
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AboutAppIconPreview(variant = variant, modifier = Modifier.size(48.dp))
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                top.yukonga.miuix.kmp.basic.Text(
                    text = stringResource(appIconVariantLabelRes(variant)),
                    color = MiuixTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                top.yukonga.miuix.kmp.basic.Text(
                    text = stringResource(
                        if (selected) {
                            R.string.about_app_icon_current
                        } else {
                            R.string.about_app_icon_tap_to_apply
                        }
                    ),
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (selected) {
                MiuixIcon(
                    imageVector = MiuixIcons.Ok,
                    contentDescription = null,
                    tint = MiuixTheme.colorScheme.primary
                )
            }
        }
    }
}
