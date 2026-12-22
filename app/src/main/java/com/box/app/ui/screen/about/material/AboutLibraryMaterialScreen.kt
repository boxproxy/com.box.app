package com.box.app.ui.screen.about.material

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeFlexibleTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.box.app.R
import com.box.app.ui.component.material.MaterialSegmentedGroup
import com.box.app.ui.component.material.MaterialSegmentedItem
import com.box.app.ui.component.material.MaterialEmptyStateCard
import com.box.app.ui.component.material.materialMonetPageContainerColor
import com.box.app.ui.component.material.materialMonetTopAppBarBlur
import com.box.app.ui.component.material.materialMonetBlurSource
import com.box.app.ui.component.material.materialMonetCardContainerColor
import com.box.app.ui.component.material.materialMonetTopAppBarContainerColor
import com.mikepenz.aboutlibraries.entity.Library
import com.mikepenz.aboutlibraries.entity.License
import com.mikepenz.aboutlibraries.ui.compose.android.produceLibraries

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun AboutLibraryMaterialScreen(
    onBack: () -> Unit,
    onOpenLibrary: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(rememberTopAppBarState())
    val layoutDirection = LocalLayoutDirection.current
    val libraries by produceLibraries(R.raw.aboutlibraries)
    val items = remember(libraries) {
        libraries?.libraries.orEmpty().sortedBy { it.name.lowercase() }
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .background(materialMonetPageContainerColor()),
        containerColor = materialMonetPageContainerColor(),
        topBar = {
            Surface(
                modifier = Modifier.materialMonetTopAppBarBlur(),
                color = materialMonetTopAppBarContainerColor()
            ) {
                LargeFlexibleTopAppBar(
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = stringResource(R.string.back)
                            )
                        }
                    },
                    title = {
                        Text(
                            text = stringResource(R.string.about_libraries_title),
                            maxLines = 1
                        )
                    },
                    colors = com.box.app.ui.component.material.materialMonetTopAppBarColors(),
                    windowInsets = WindowInsets.safeDrawing.only(
                        WindowInsetsSides.Top + WindowInsetsSides.Horizontal
                    ),
                    scrollBehavior = scrollBehavior
                )
            }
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
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .nestedScroll(scrollBehavior.nestedScrollConnection),
                contentPadding = PaddingValues(
                    start = paddingValues.calculateStartPadding(layoutDirection) + 16.dp,
                    top = paddingValues.calculateTopPadding() + 12.dp,
                    end = paddingValues.calculateEndPadding(layoutDirection) + 16.dp,
                    bottom = paddingValues.calculateBottomPadding() + 12.dp
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(items, key = { it.uniqueId }) { library ->
                    AboutLibraryMaterialListCard(
                        library = library,
                        onClick = { onOpenLibrary(library.uniqueId) }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun AboutLibraryMaterialDetailScreen(
    libraryId: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(rememberTopAppBarState())
    val layoutDirection = LocalLayoutDirection.current
    val libraries by produceLibraries(R.raw.aboutlibraries)
    val library = remember(libraries, libraryId) {
        libraries?.libraries.orEmpty().firstOrNull { it.uniqueId == libraryId }
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .background(materialMonetPageContainerColor()),
        containerColor = materialMonetPageContainerColor(),
        topBar = {
            Surface(
                modifier = Modifier.materialMonetTopAppBarBlur(),
                color = materialMonetTopAppBarContainerColor()
            ) {
                LargeFlexibleTopAppBar(
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = stringResource(R.string.back)
                            )
                        }
                    },
                    title = {
                        Text(
                            text = library?.name ?: stringResource(R.string.about_libraries_title),
                            maxLines = 1
                        )
                    },
                    colors = com.box.app.ui.component.material.materialMonetTopAppBarColors(),
                    windowInsets = WindowInsets.safeDrawing.only(
                        WindowInsetsSides.Top + WindowInsetsSides.Horizontal
                    ),
                    scrollBehavior = scrollBehavior
                )
            }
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
            library?.let {
                AboutLibraryMaterialDetail(
                    library = it,
                    contentPadding = PaddingValues(
                        start = paddingValues.calculateStartPadding(layoutDirection) + 16.dp,
                        top = paddingValues.calculateTopPadding() + 12.dp,
                        end = paddingValues.calculateEndPadding(layoutDirection) + 16.dp,
                        bottom = paddingValues.calculateBottomPadding() + 12.dp
                    ),
                    modifier = Modifier
                        .fillMaxSize()
                        .nestedScroll(scrollBehavior.nestedScrollConnection)
                )
            } ?: LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .nestedScroll(scrollBehavior.nestedScrollConnection),
                contentPadding = PaddingValues(
                    start = paddingValues.calculateStartPadding(layoutDirection) + 16.dp,
                    top = paddingValues.calculateTopPadding() + 12.dp,
                    end = paddingValues.calculateEndPadding(layoutDirection) + 16.dp,
                    bottom = paddingValues.calculateBottomPadding() + 12.dp
                )
            ) {
                item {
                    MaterialEmptyStateCard(
                        title = stringResource(R.string.about_libraries_title),
                        subtitle = libraryId
                    )
                }
            }
        }
    }
}

@Composable
private fun AboutLibraryMaterialListCard(
    library: Library,
    onClick: () -> Unit
) {
    MaterialSegmentedGroup(
        modifier = Modifier.fillMaxWidth(),
        content = listOf(
            {
                MaterialSegmentedItem(
                    onClick = onClick,
                    headlineContent = {
                        Text(
                            text = library.name,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    supportingContent = {
                        Text(
                            text = buildMaterialLibrarySummary(library),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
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
}

@Composable
private fun AboutLibraryMaterialDetail(
    library: Library,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier
) {
    val uriHandler = LocalUriHandler.current

    LazyColumn(
        modifier = modifier,
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            MaterialSegmentedGroup(
                modifier = Modifier.fillMaxWidth(),
                content = buildList {
                    add {
                        AboutLibraryMaterialInfoRow(
                            title = library.uniqueId,
                            summary = library.artifactVersion?.takeIf { it.isNotBlank() }
                                ?: stringResource(R.string.about_libraries_title)
                        )
                    }
                    if (!library.website.isNullOrBlank()) {
                        add {
                            AboutLibraryMaterialInfoRow(
                                title = library.website.orEmpty(),
                                summary = library.organization?.name.orEmpty().ifBlank {
                                    library.developers.joinToString { it.name ?: it.organisationUrl ?: "" }
                                        .ifBlank { library.name }
                                },
                                onClick = { uriHandler.openUri(library.website.orEmpty()) }
                            )
                        }
                    }
                }
            )
        }

        items(library.licenses.toList(), key = { it.hash }) { license ->
            AboutLibraryMaterialLicenseCard(
                license = license,
                onOpenUrl = { url -> uriHandler.openUri(url) }
            )
        }
    }
}

@Composable
private fun AboutLibraryMaterialInfoRow(
    title: String,
    summary: String,
    onClick: (() -> Unit)? = null
) {
    MaterialSegmentedItem(
        onClick = onClick ?: {},
        headlineContent = {
            Text(
                text = title,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        },
        supportingContent = {
            if (summary.isNotBlank()) {
                Text(
                    text = summary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        },
        trailingContent = if (onClick != null) {
            {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.outline
                )
            }
        } else {
            null
        }
    )
}

@Composable
private fun AboutLibraryMaterialLicenseCard(
    license: License,
    onOpenUrl: (String) -> Unit
) {
    val licenseUrl = license.url.orEmpty()
    val cardContent: @Composable ColumnScope.() -> Unit = {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(
                        if (licenseUrl.isNotBlank()) {
                            Modifier.clickable { onOpenUrl(licenseUrl) }
                        } else {
                            Modifier
                        }
                    )
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = license.name,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.titleMedium
                )
                if (licenseUrl.isNotBlank()) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.outline
                    )
                }
            }
            if (!license.licenseContent.isNullOrBlank()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 12.dp, end = 12.dp, bottom = 12.dp)
                        .clip(MaterialTheme.shapes.medium)
                        .background(MaterialTheme.colorScheme.surface)
                ) {
                    SelectionContainer {
                        Text(
                            text = license.licenseContent.orEmpty(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 12.sp
                        )
                    }
                }
            }
        }
    }
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = materialMonetCardContainerColor(),
            contentColor = MaterialTheme.colorScheme.onSurface
        ),
        shape = MaterialTheme.shapes.large,
        content = cardContent
    )
}

private fun buildMaterialLibrarySummary(library: Library): String {
    val version = library.artifactVersion?.takeIf { it.isNotBlank() }
    val license = library.licenses.firstOrNull()?.name?.takeIf { it.isNotBlank() }
    return listOfNotNull(version, license, library.uniqueId).joinToString(" · ")
}
