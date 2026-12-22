package com.box.app.ui.screen.about.miuix

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.add
import com.box.app.R
import com.box.app.ui.component.miuix.MiuixCard
import com.box.app.ui.component.miuix.miuixCardClick
import com.box.app.ui.theme.LocalEnableBlur
import com.box.app.ui.util.miuixBlurSource
import com.box.app.ui.util.miuixTopBarProgressiveBlur
import com.box.app.ui.util.rememberMiuixBlurBackdrop
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.HorizontalDivider as MiuixHorizontalDivider
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TopAppBar
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Back
import top.yukonga.miuix.kmp.icon.extended.Copy
import top.yukonga.miuix.kmp.icon.extended.ChevronForward
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.overScrollVertical
import top.yukonga.miuix.kmp.utils.scrollEndHaptic

@Composable
fun AboutSponsorshipMiuixScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scrollBehavior = MiuixScrollBehavior()
    val layoutDirection = LocalLayoutDirection.current
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    val afdianUrl = stringResource(R.string.about_link_afdian_url)
    val copiedMessage = stringResource(R.string.about_sponsorship_address_copied)
    val copyAddress: (String, String) -> Unit = { label, address ->
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        clipboard?.setPrimaryClip(ClipData.newPlainText(label, address))
        Toast.makeText(context, copiedMessage, Toast.LENGTH_SHORT).show()
    }
    val blurBackdrop = rememberMiuixBlurBackdrop(
        enabled = LocalEnableBlur.current,
        backgroundColor = MiuixTheme.colorScheme.surface
    )

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .background(MiuixTheme.colorScheme.surface),
        topBar = {
            TopAppBar(
                modifier = Modifier.miuixTopBarProgressiveBlur(blurBackdrop),
                color = if (blurBackdrop != null) Color.Transparent else MiuixTheme.colorScheme.surface,
                title = stringResource(R.string.about_sponsorship_title),
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = MiuixIcons.Back,
                            contentDescription = stringResource(R.string.back),
                            tint = MiuixTheme.colorScheme.onSurface
                        )
                    }
                },
                scrollBehavior = scrollBehavior
            )
        },
        popupHost = { },
        contentWindowInsets = WindowInsets.systemBars.add(WindowInsets.displayCutout)
            .only(WindowInsetsSides.Horizontal)
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxHeight()
                .miuixBlurSource(blurBackdrop)
                .scrollEndHaptic()
                .overScrollVertical()
                .nestedScroll(scrollBehavior.nestedScrollConnection),
            contentPadding = PaddingValues(
                start = innerPadding.calculateStartPadding(layoutDirection) + 12.dp,
                top = innerPadding.calculateTopPadding() + 12.dp,
                end = innerPadding.calculateEndPadding(layoutDirection) + 12.dp,
                bottom = innerPadding.calculateBottomPadding() + 12.dp
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            overscrollEffect = null
        ) {
            item {
                MiuixCard(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.defaultColors(
                        color = MiuixTheme.colorScheme.surfaceContainer,
                        contentColor = MiuixTheme.colorScheme.onSurfaceContainer
                    )
                ) {
                    SponsorshipMiuixRow(
                            modifier = Modifier.miuixCardClick(
                                showIndication = true,
                                onClick = { uriHandler.openUri(afdianUrl) }
                            ),
                            title = stringResource(R.string.about_sponsorship_afdian_title),
                            trailing = {
                                Icon(
                                    imageVector = MiuixIcons.ChevronForward,
                                    contentDescription = null,
                                    tint = MiuixTheme.colorScheme.onSurfaceVariantSummary
                                )
                            }
                        )
                }
            }
            item {
                MiuixCard(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.defaultColors(
                        color = MiuixTheme.colorScheme.surfaceContainer,
                        contentColor = MiuixTheme.colorScheme.onSurfaceContainer
                    )
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = stringResource(R.string.about_sponsorship_crypto_title),
                            modifier = Modifier.padding(start = 18.dp, top = 14.dp, end = 18.dp),
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                        )
                        SponsorshipMiuixRow(
                            title = stringResource(R.string.about_sponsorship_usdt_title),
                            supporting = {
                                Text(
                                    text = stringResource(R.string.about_sponsorship_usdt_address),
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 12.sp,
                                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                                )
                            },
                            trailing = {
                                IconButton(
                                    onClick = {
                                        copyAddress(
                                            "USDT (TRC20)",
                                            context.getString(R.string.about_sponsorship_usdt_address)
                                        )
                                    }
                                ) {
                                    Icon(
                                        imageVector = MiuixIcons.Copy,
                                        contentDescription = stringResource(R.string.about_sponsorship_copy_address),
                                        tint = MiuixTheme.colorScheme.onSurfaceVariantSummary
                                    )
                                }
                            }
                        )
                        MiuixHorizontalDivider(modifier = Modifier.padding(horizontal = 18.dp))
                        SponsorshipMiuixRow(
                            title = stringResource(R.string.about_sponsorship_usdt_ton_title),
                            supporting = {
                                Text(
                                    text = stringResource(R.string.about_sponsorship_usdt_ton_address),
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 12.sp,
                                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                                )
                            },
                            trailing = {
                                IconButton(
                                    onClick = {
                                        copyAddress(
                                            "USDT (TON)",
                                            context.getString(R.string.about_sponsorship_usdt_ton_address)
                                        )
                                    }
                                ) {
                                    Icon(
                                        imageVector = MiuixIcons.Copy,
                                        contentDescription = stringResource(R.string.about_sponsorship_copy_address),
                                        tint = MiuixTheme.colorScheme.onSurfaceVariantSummary
                                    )
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SponsorshipMiuixRow(
    modifier: Modifier = Modifier,
    title: String,
    trailing: @Composable () -> Unit,
    supporting: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(text = title, color = MiuixTheme.colorScheme.onSurface)
            supporting?.invoke()
        }
        trailing()
    }
}
