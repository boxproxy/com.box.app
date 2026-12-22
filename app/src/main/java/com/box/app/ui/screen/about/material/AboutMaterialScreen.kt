package com.box.app.ui.screen.about.material
import com.box.app.ui.screen.about.AboutAppIconPreview

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeFlexibleTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.box.app.BuildConfig
import com.box.app.BuildVariantConfig
import com.box.app.R
import com.box.app.data.AppIconManager
import com.box.app.ui.component.material.MaterialSegmentedGroup
import com.box.app.ui.component.material.MaterialSegmentedItem
import com.box.app.ui.component.material.materialMonetPageContainerColor
import com.box.app.ui.component.material.materialMonetTopAppBarBlur
import com.box.app.ui.component.material.materialMonetBlurSource

private data class AboutLinkItem(
    val title: String,
    val url: String
)

private data class AboutEngineItem(
    val title: String,
    val url: String
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun AboutMaterialScreen(
    onBack: () -> Unit,
    onOpenLibraries: () -> Unit,
    onOpenSponsorship: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(rememberTopAppBarState())
    val context = LocalContext.current
    val layoutDirection = LocalLayoutDirection.current
    val uriHandler = LocalUriHandler.current
    var selectedIconVariant by rememberSaveable {
        mutableStateOf(AppIconManager.load(context))
    }
    var showIconDialog by rememberSaveable { mutableStateOf(false) }
    val iconSwitchedText = stringResource(R.string.about_app_icon_switched)
    val links = listOf(
        AboutLinkItem(
            stringResource(R.string.about_link_github_title),
            BuildVariantConfig.projectGitHubUrl
        ),
        AboutLinkItem(
            stringResource(R.string.about_link_telegram_title),
            stringResource(R.string.about_link_telegram_url)
        )
    )
    val engines = listOf(
        AboutEngineItem("mihomo", "https://github.com/metacubex/mihomo"),
        AboutEngineItem("sing-box", "https://github.com/sagernet/sing-box"),
        AboutEngineItem("xray", "https://github.com/xtls/xray-core"),
        AboutEngineItem("v2fly", "https://github.com/v2fly/v2ray-core"),
        AboutEngineItem("hysteria", "https://github.com/apernet/hysteria")
    )
    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .background(materialMonetPageContainerColor()),
        containerColor = materialMonetPageContainerColor(),
        topBar = {
            LargeFlexibleTopAppBar(
                modifier = Modifier.materialMonetTopAppBarBlur(),
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.back)
                        )
                    }
                },
                title = { Text(stringResource(R.string.about_title)) },
                colors = com.box.app.ui.component.material.materialMonetTopAppBarColors(),
                windowInsets = WindowInsets.safeDrawing.only(
                    WindowInsetsSides.Top + WindowInsetsSides.Horizontal
                ),
                scrollBehavior = scrollBehavior
            )
        },
        contentWindowInsets = WindowInsets.safeDrawing.only(
            WindowInsetsSides.Top + WindowInsetsSides.Horizontal
        )
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .materialMonetBlurSource()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .nestedScroll(scrollBehavior.nestedScrollConnection)
                    .verticalScroll(rememberScrollState())
                    .padding(
                        PaddingValues(
                            start = paddingValues.calculateStartPadding(layoutDirection) + 16.dp,
                            top = paddingValues.calculateTopPadding() + 12.dp,
                            end = paddingValues.calculateEndPadding(layoutDirection) + 16.dp,
                            bottom = paddingValues.calculateBottomPadding() + 12.dp
                        )
                    ),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(92.dp),
                    contentAlignment = Alignment.Center
                ) {
                    AboutAppIconPreview(
                        variant = selectedIconVariant,
                        modifier = Modifier.size(92.dp),
                        frameless = true,
                        onClick = { showIconDialog = true }
                    )
                }
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.headlineLarge.copy(fontSize = 30.sp),
                    fontWeight = FontWeight.SemiBold
                )
                AboutMaterialVersionLine(
                    value = BuildConfig.VERSION_NAME
                )
            }

            MaterialSegmentedGroup(
                modifier = Modifier.fillMaxWidth(),
                content = listOf(
                    {
                        MaterialSegmentedItem(
                            onClick = onOpenSponsorship,
                            headlineContent = {
                                Text(text = stringResource(R.string.about_sponsorship_title))
                            },
                            trailingContent = {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.outline
                                )
                            }
                        )
                    }
                )
            )

            MaterialSegmentedGroup(
                modifier = Modifier.fillMaxWidth(),
                content = links.map { item ->
                    {
                        MaterialSegmentedItem(
                            onClick = { uriHandler.openUri(item.url) },
                            headlineContent = { Text(text = item.title) },
                            trailingContent = {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.outline
                                )
                            }
                        )
                    }
                }
            )

            MaterialSegmentedGroup(
                modifier = Modifier.fillMaxWidth(),
                content = engines.map { item ->
                    {
                        MaterialSegmentedItem(
                            onClick = { uriHandler.openUri(item.url) },
                            headlineContent = { Text(text = item.title) },
                            trailingContent = {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.outline
                                )
                            }
                        )
                    }
                }
            )

            MaterialSegmentedGroup(
                modifier = Modifier.fillMaxWidth(),
                content = listOf(
                    {
                        MaterialSegmentedItem(
                            onClick = onOpenLibraries,
                            headlineContent = { Text(text = stringResource(R.string.about_libraries_title)) },
                            trailingContent = {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.outline
                                )
                            }
                        )
                    }
                )
            )
            }
        }
    }

    AboutMaterialAppIconDialog(
        show = showIconDialog,
        selectedVariant = selectedIconVariant,
        onDismissRequest = { showIconDialog = false },
        onSelectVariant = { variant ->
            if (variant == selectedIconVariant) return@AboutMaterialAppIconDialog
            AppIconManager.apply(context, variant)
            selectedIconVariant = variant
            Toast.makeText(context, iconSwitchedText, Toast.LENGTH_SHORT).show()
        }
    )
}

@Composable
private fun AboutMaterialVersionLine(
    value: String,
    modifier: Modifier = Modifier,
    emphasized: Boolean = false
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = if (emphasized) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
            fontWeight = if (emphasized) FontWeight.Medium else FontWeight.Normal
        )
    }
}
