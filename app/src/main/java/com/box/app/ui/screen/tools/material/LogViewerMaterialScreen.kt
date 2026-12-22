package com.box.app.ui.screen.tools.material
import com.box.app.ui.screen.tools.*

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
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
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import com.box.app.ui.component.material.MaterialExpressiveDropdownMenu as DropdownMenu
import com.box.app.R
import com.box.app.ui.component.material.MaterialExpressiveActionDropdownMenuItem
import com.box.app.ui.component.material.MaterialExpressiveCheckedDropdownMenuItem
import com.box.app.ui.component.material.MaterialExpressiveDropdownMenuGroup
import com.box.app.ui.component.material.MaterialExpressiveSelectableDropdownMenuItem
import com.box.app.ui.component.material.MaterialMonetActionIconButton
import com.box.app.ui.component.material.materialMonetActionIconColor
import com.box.app.ui.component.material.materialMonetCardContainerColor
import com.box.app.ui.component.material.materialMonetPageContainerColor
import com.box.app.ui.component.material.materialMonetTopAppBarBlur
import com.box.app.ui.component.material.materialMonetBlurSource
import com.box.app.ui.component.material.materialMonetTopAppBarContainerColor
import androidx.compose.foundation.shape.RoundedCornerShape

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun LogViewerMaterialScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(rememberTopAppBarState())
    val haptic = LocalHapticFeedback.current
    val pullToRefreshState = rememberPullToRefreshState()
    val logState = rememberLogViewerState()
    var showLogFileMenu by remember { mutableStateOf(false) }
    var showFilterMenu by remember { mutableStateOf(false) }
    var showDeleteDialog by rememberSaveable { mutableStateOf(false) }

    val logText = logState.visibleLogText
    val showRefreshIndicator = logState.isRefreshing || (logState.isLoading && logText.isBlank())
    val darkBadgePalette = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val parsedLines = remember(logText) {
        if (logText.isBlank()) emptyList() else logText.split('\n').map(::parseLogLine)
    }
    val coloredLogText = remember(parsedLines, darkBadgePalette) {
        buildColoredLogText(
            lines = parsedLines,
            darkTheme = darkBadgePalette
        )
    }
    val showError = !logState.errorMessage.isNullOrBlank() && logText.isBlank()
    val showLoading = logState.isLoading && logText.isBlank()
    val showEmpty = logText.isBlank() && !showError && !showLoading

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
                Column {
                    LargeFlexibleTopAppBar(
                        navigationIcon = {
                            IconButton(onClick = onBack) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = stringResource(R.string.back)
                                )
                            }
                        },
                        title = { Text(stringResource(R.string.tools_log_viewer_title)) },
                        actions = {
                            MaterialMonetActionIconButton(
                                onClick = { logState.setAutoRefresh(!logState.autoRefreshEnabled) },
                                active = logState.autoRefreshEnabled
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = stringResource(R.string.log_viewer_auto_refresh)
                                )
                            }
                            Box(
                                modifier = Modifier.wrapContentSize(Alignment.TopEnd)
                            ) {
                                IconButton(onClick = { showFilterMenu = true }) {
                                    Icon(
                                        imageVector = Icons.Rounded.Tune,
                                        contentDescription = stringResource(R.string.log_viewer_sort_label),
                                        tint = materialMonetActionIconColor()
                                    )
                                }
                                DropdownMenu(
                                    expanded = showFilterMenu,
                                    onDismissRequest = { showFilterMenu = false }
                                ) {
                                    MaterialExpressiveDropdownMenuGroup(index = 0, count = 2) {
                                        LogLevel.entries.forEachIndexed { index, level ->
                                            MaterialExpressiveSelectableDropdownMenuItem(
                                                selected = logState.minimumLevel == level,
                                                itemIndex = index,
                                                itemCount = LogLevel.entries.size,
                                                text = { Text(level.name) },
                                                onClick = {
                                                    logState.updateMinimumLevel(level)
                                                    showFilterMenu = false
                                                }
                                            )
                                        }
                                    }
                                    MaterialExpressiveDropdownMenuGroup(index = 1, count = 2) {
                                        MaterialExpressiveCheckedDropdownMenuItem(
                                            checked = logState.cardViewEnabled,
                                            itemIndex = 0,
                                            itemCount = 2,
                                            text = { Text(stringResource(R.string.log_viewer_card_view)) },
                                            onClick = {
                                                logState.updateCardViewEnabled(!logState.cardViewEnabled)
                                            }
                                        )
                                        MaterialExpressiveCheckedDropdownMenuItem(
                                            checked = logState.sortOrder == LogSortOrder.Descending,
                                            itemIndex = 1,
                                            itemCount = 2,
                                            text = { Text(stringResource(R.string.log_viewer_sort_descending)) },
                                            onClick = {
                                                val next = if (logState.sortOrder == LogSortOrder.Descending) {
                                                    LogSortOrder.Ascending
                                                } else {
                                                    LogSortOrder.Descending
                                                }
                                                logState.updateSortOrder(next)
                                            }
                                        )
                                    }
                                }
                            }
                            IconButton(
                                onClick = { showDeleteDialog = true },
                                enabled = !logState.selectedLogFile.isNullOrBlank() && !logState.isDeleting
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = stringResource(R.string.log_viewer_delete_file),
                                    tint = materialMonetActionIconColor(
                                        enabled = !logState.selectedLogFile.isNullOrBlank() && !logState.isDeleting
                                    )
                                )
                            }
                            Box(
                                modifier = Modifier.wrapContentSize(Alignment.TopEnd)
                            ) {
                                IconButton(onClick = {
                                    logState.refreshLogFiles()
                                    showLogFileMenu = true
                                }) {
                                    Icon(
                                        imageVector = Icons.Rounded.MoreVert,
                                        contentDescription = stringResource(R.string.log_viewer_file_label)
                                    )
                                }
                                DropdownMenu(
                                    expanded = showLogFileMenu,
                                    onDismissRequest = { showLogFileMenu = false }
                                ) {
                                    if (logState.logFiles.isEmpty()) {
                                        MaterialExpressiveDropdownMenuGroup {
                                            MaterialExpressiveActionDropdownMenuItem(
                                                itemIndex = 0,
                                                itemCount = 1,
                                                text = { Text(stringResource(R.string.log_viewer_no_files)) },
                                                onClick = { showLogFileMenu = false }
                                            )
                                        }
                                    } else {
                                        MaterialExpressiveDropdownMenuGroup {
                                            logState.logFiles.forEachIndexed { index, file ->
                                                MaterialExpressiveSelectableDropdownMenuItem(
                                                    selected = logState.selectedLogFile == file,
                                                    itemIndex = index,
                                                    itemCount = logState.logFiles.size,
                                                    text = { Text(file) },
                                                    onClick = {
                                                        logState.selectLogFile(file)
                                                        showLogFileMenu = false
                                                    }
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        },
                        colors = com.box.app.ui.component.material.materialMonetTopAppBarColors(),
                        windowInsets = WindowInsets.safeDrawing.only(
                            WindowInsetsSides.Top + WindowInsetsSides.Horizontal
                        ),
                        scrollBehavior = scrollBehavior
                    )

                }
            }
        },
        contentWindowInsets = WindowInsets.safeDrawing.only(
            WindowInsetsSides.Horizontal
        )
    ) { paddingValues ->
        PullToRefreshBox(
            modifier = Modifier
                .fillMaxSize()
                .materialMonetBlurSource(),
            isRefreshing = showRefreshIndicator,
            onRefresh = {
                haptic.performHapticFeedback(HapticFeedbackType.VirtualKey)
                logState.refresh(all = false)
            },
            state = pullToRefreshState,
            indicator = {
                PullToRefreshDefaults.LoadingIndicator(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = paddingValues.calculateTopPadding()),
                    isRefreshing = showRefreshIndicator,
                    state = pullToRefreshState,
                )
            }
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .nestedScroll(scrollBehavior.nestedScrollConnection)
                    .windowInsetsPadding(
                        WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)
                    )
                    .padding(horizontal = 16.dp),
                contentPadding = PaddingValues(
                        top = paddingValues.calculateTopPadding() + 12.dp,
                        bottom = paddingValues.calculateBottomPadding() + 12.dp
                )
            ) {
                if (showError || showLoading || showEmpty || !logState.cardViewEnabled) item {
                    MaterialLogCard(
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Box(
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            if (showError || showLoading || showEmpty) {
                                SelectionContainer {
                                    Text(
                                        text = when {
                                            showError -> logState.errorMessage.orEmpty()
                                            showLoading -> stringResource(R.string.log_viewer_loading)
                                            else -> stringResource(R.string.log_viewer_empty)
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 20.dp, vertical = 18.dp),
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontFamily = FontFamily.Monospace,
                                            fontSize = 12.sp
                                        ),
                                        color = when {
                                            showError -> MaterialTheme.colorScheme.error
                                            else -> MaterialTheme.colorScheme.outline
                                        }
                                    )
                                }
                            } else {
                                SelectionContainer {
                                    BasicText(
                                        text = coloredLogText,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 20.dp, vertical = 18.dp),
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontFamily = FontFamily.Monospace,
                                            fontSize = 12.sp
                                        )
                                    )
                                }
                            }
                        }
                    }
                }
                if (logState.cardViewEnabled && !showError && !showLoading && !showEmpty) {
                    parsedLines.forEachIndexed { index, line ->
                        item(key = "${line.rawLine}-$index") {
                            var expanded by rememberSaveable(line.rawLine, index) {
                                mutableStateOf(false)
                            }
                            MaterialLogEntryCard(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 8.dp),
                                line = line,
                                expanded = expanded,
                                onToggleExpanded = { expanded = !expanded },
                                onCopy = { copiedLine ->
                                    copyLogLineToClipboard(
                                        context = context,
                                        value = copiedLine,
                                        copiedText = context.getString(R.string.common_copied_to_clipboard)
                                    )
                                },
                                badgeColors = logLevelBadgeColors(
                                    level = line.level,
                                    darkTheme = darkBadgePalette
                                )
                            )
                        }
                    }
                }
            }
        }
    }

    if (showDeleteDialog && !logState.selectedLogFile.isNullOrBlank()) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = {
                Text(stringResource(R.string.log_viewer_delete_confirm_title))
            },
            text = {
                Text(
                    stringResource(
                        R.string.log_viewer_delete_confirm_message,
                        logState.selectedLogFile.orEmpty()
                    )
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteDialog = false
                        showLogFileMenu = false
                        logState.deleteSelectedLogFile()
                    }
                ) {
                    Text(
                        text = stringResource(R.string.log_viewer_delete_confirm_action),
                        color = MaterialTheme.colorScheme.error
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) {
                    Text(stringResource(android.R.string.cancel))
                }
            }
        )
    }
}

@Composable
private fun MaterialLogEntryCard(
    modifier: Modifier = Modifier,
    line: LogLinePresentation,
    expanded: Boolean,
    onToggleExpanded: () -> Unit,
    onCopy: (String) -> Unit,
    badgeColors: LogLevelBadgeColors
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .animateContentSize(),
        colors = CardDefaults.cardColors(
            containerColor = materialMonetCardContainerColor(),
            contentColor = MaterialTheme.colorScheme.onSurface
        ),
        shape = RoundedCornerShape(18.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .combinedClickable(
                    onClick = onToggleExpanded,
                    onLongClick = {
                        onCopy(line.rawLine.ifBlank { line.body })
                    }
                )
                .padding(horizontal = 13.dp, vertical = 11.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                MaterialLogLevelBadge(
                    level = line.level,
                    containerColor = badgeColors.containerColor,
                    contentColor = badgeColors.contentColor
                )
                Spacer(modifier = Modifier.weight(1f))
                buildLogInlineTimestampDisplay(line)?.let { timestamp ->
                    Text(
                        text = timestamp,
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Text(
                text = line.body.ifBlank { line.rawLine },
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontFamily = FontFamily.Monospace,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = if (expanded) Int.MAX_VALUE else 3,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun MaterialLogLevelBadge(
    level: LogLevel,
    containerColor: Color,
    contentColor: Color
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(containerColor)
            .padding(horizontal = 9.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = levelBadgeText(level),
            color = contentColor,
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.4.sp
            )
        )
    }
}

private fun levelBadgeText(level: LogLevel): String = when (level) {
    LogLevel.DEBUG -> "DEBUG"
    LogLevel.INFO -> "INFO"
    LogLevel.WARN -> "WARN"
    LogLevel.ERROR -> "ERROR"
}

private fun copyLogLineToClipboard(
    context: Context,
    value: String,
    copiedText: String
) {
    val clipboardManager = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
    clipboardManager.setPrimaryClip(ClipData.newPlainText("log_line", value))
    Toast.makeText(context, copiedText, Toast.LENGTH_SHORT).show()
}

@Composable
private fun MaterialLogCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = materialMonetCardContainerColor(),
            contentColor = MaterialTheme.colorScheme.onSurface
        ),
        shape = MaterialTheme.shapes.large
    ) {
        Column(content = content)
    }
}
