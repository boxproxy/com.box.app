package com.box.app.ui.screen.web.miuix

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.box.app.R
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.InfiniteProgressIndicator
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Back
import top.yukonga.miuix.kmp.icon.extended.Delete
import top.yukonga.miuix.kmp.icon.extended.Refresh
import top.yukonga.miuix.kmp.icon.extended.Tune
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun WebMiuixTopBar(
    title: String,
    refreshing: Boolean,
    clearingCache: Boolean,
    holdPanelSheet: Boolean,
    holdClearCache: Boolean,
    onBack: () -> Unit,
    onRefresh: () -> Unit,
    onOpenPanelSheet: () -> Unit,
    onOpenClearCache: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(MiuixTheme.colorScheme.surface)
            .statusBarsPadding()
            .windowInsetsPadding(WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal))
            .height(52.dp)
    ) {
        IconButton(
            onClick = onBack,
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(start = 16.dp)
        ) {
            Icon(
                imageVector = MiuixIcons.Back,
                contentDescription = stringResource(R.string.back),
                tint = MiuixTheme.colorScheme.onSurface
            )
        }

        Text(
            text = title,
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(start = 68.dp, end = 168.dp),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            color = MiuixTheme.colorScheme.onSurface
        )

        Row(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 16.dp),
            horizontalArrangement = Arrangement.End
        ) {
            IconButton(
                onClick = onRefresh,
                enabled = !clearingCache
            ) {
                if (refreshing) {
                    InfiniteProgressIndicator(
                        color = MiuixTheme.colorScheme.primary,
                        size = 18.dp,
                        strokeWidth = 1.7.dp,
                        orbitingDotSize = 1.7.dp
                    )
                } else {
                    Icon(
                        imageVector = MiuixIcons.Refresh,
                        contentDescription = stringResource(R.string.module_files_refresh),
                        tint = MiuixTheme.colorScheme.onSurface
                    )
                }
            }

            IconButton(
                onClick = onOpenPanelSheet,
                holdDownState = holdPanelSheet
            ) {
                Icon(
                    imageVector = MiuixIcons.Tune,
                    contentDescription = stringResource(R.string.web_ui_manage_panels),
                    tint = MiuixTheme.colorScheme.onSurface
                )
            }

            IconButton(
                onClick = onOpenClearCache,
                enabled = !clearingCache,
                holdDownState = holdClearCache
            ) {
                Icon(
                    imageVector = MiuixIcons.Delete,
                    contentDescription = stringResource(R.string.web_ui_clear_cache),
                    tint = if (clearingCache) {
                        MiuixTheme.colorScheme.onSurfaceVariantSummary
                    } else {
                        MiuixTheme.colorScheme.onSurface
                    }
                )
            }
        }
    }
}
