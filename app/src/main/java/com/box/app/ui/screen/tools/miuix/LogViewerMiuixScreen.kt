package com.box.app.ui.screen.tools.miuix
import com.box.app.ui.screen.tools.*

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.add
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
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
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.box.app.R
import com.box.app.ui.component.BoxListPopupDefaults
import com.box.app.ui.component.miuix.LogViewerDeleteDialog
import com.box.app.ui.component.miuix.MiuixCard
import com.box.app.ui.component.miuix.miuixCardBackground
import com.box.app.ui.theme.LocalEnableBlur
import com.box.app.ui.util.miuixTopBarProgressiveBlur
import com.box.app.ui.util.miuixBlurSource
import com.box.app.ui.util.rememberMiuixBlurBackdrop
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.DropdownImpl
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.ListPopupColumn
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.PopupPositionProvider
import top.yukonga.miuix.kmp.basic.PullToRefresh
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TopAppBar
import top.yukonga.miuix.kmp.basic.rememberPullToRefreshState
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Back
import top.yukonga.miuix.kmp.icon.extended.Delete
import top.yukonga.miuix.kmp.icon.extended.MoreCircle
import top.yukonga.miuix.kmp.icon.extended.Refresh
import top.yukonga.miuix.kmp.icon.extended.Sort
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.PressFeedbackType
import top.yukonga.miuix.kmp.utils.overScrollVertical
import top.yukonga.miuix.kmp.utils.scrollEndHaptic
import top.yukonga.miuix.kmp.window.WindowListPopup
import androidx.compose.foundation.shape.RoundedCornerShape

@Composable
fun LogViewerMiuixScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scrollBehavior = MiuixScrollBehavior()
    val enableBlur = LocalEnableBlur.current
    val blurBackdrop = rememberMiuixBlurBackdrop(
        enabled = enableBlur,
        backgroundColor = MiuixTheme.colorScheme.surface
    )
    val blurActive = blurBackdrop != null
    val pullToRefreshState = rememberPullToRefreshState()
    val refreshTexts = listOf(
        stringResource(R.string.refresh_pulling),
        stringResource(R.string.refresh_release),
        stringResource(R.string.refresh_refresh),
        stringResource(R.string.refresh_complete),
    )
    val logState = rememberLogViewerState()
    var showFilterMenu by remember { mutableStateOf(false) }
    var showLogFileMenu by remember { mutableStateOf(false) }
    var showDeleteDialog by rememberSaveable { mutableStateOf(false) }
    val cardColors = CardDefaults.defaultColors(
        color = MiuixTheme.colorScheme.surfaceContainer,
        contentColor = MiuixTheme.colorScheme.onSurfaceContainer
    )

    val logText = logState.visibleLogText
    val darkBadgePalette = MiuixTheme.colorScheme.surface.luminance() < 0.5f
    val parsedLines = remember(logText) {
        if (logText.isBlank()) emptyList() else logText.split('\n').map(::parseLogLine)
    }
    val coloredLogText = remember(parsedLines, darkBadgePalette) {
        buildColoredLogText(
            lines = parsedLines,
            darkTheme = darkBadgePalette
        )
    }
    val isBlank = logText.isBlank()
    val showError = !logState.errorMessage.isNullOrBlank() && isBlank
    val showLoading = logState.isLoading && isBlank
    val showEmpty = isBlank && !showError && !showLoading

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .background(MiuixTheme.colorScheme.surface),
        topBar = {
            Box(
                modifier = Modifier.miuixTopBarProgressiveBlur(
                    backdrop = blurBackdrop
                )
            ) {
                Column {
                    TopAppBar(
                        color = if (blurActive) Color.Transparent else MiuixTheme.colorScheme.surface,
                        title = stringResource(R.string.tools_log_viewer_title),
                        navigationIcon = {
                            IconButton(onClick = onBack) {
                                Icon(
                                    imageVector = MiuixIcons.Back,
                                    contentDescription = stringResource(R.string.back),
                                    tint = MiuixTheme.colorScheme.onSurface
                                )
                            }
                        },
                        actions = {
                            IconButton(onClick = { logState.setAutoRefresh(!logState.autoRefreshEnabled) }) {
                                Icon(
                                    imageVector = MiuixIcons.Refresh,
                                    contentDescription = stringResource(R.string.log_viewer_auto_refresh),
                                    tint = if (logState.autoRefreshEnabled) {
                                        MiuixTheme.colorScheme.primary
                                    } else {
                                        MiuixTheme.colorScheme.onSurface
                                    }
                                )
                            }
                            Box {
                                WindowListPopup(
                                    show = showFilterMenu,
                                    popupPositionProvider = BoxListPopupDefaults.MenuPositionProvider,
                                    alignment = PopupPositionProvider.Align.TopEnd,
                                    onDismissRequest = { showFilterMenu = false }
                                ) {
                                    ListPopupColumn {
                                        LogLevel.entries.forEachIndexed { index, level ->
                                            DropdownImpl(
                                                text = level.name,
                                                optionSize = LogLevel.entries.size,
                                                isSelected = logState.minimumLevel == level,
                                                index = index,
                                                onSelectedIndexChange = {
                                                    logState.updateMinimumLevel(level)
                                                    showFilterMenu = false
                                                }
                                            )
                                        }
                                        HorizontalDivider()
                                        DropdownImpl(
                                            text = stringResource(R.string.log_viewer_card_view),
                                            optionSize = 2,
                                            isSelected = logState.cardViewEnabled,
                                            index = LogLevel.entries.size,
                                            onSelectedIndexChange = {
                                                logState.updateCardViewEnabled(!logState.cardViewEnabled)
                                                showFilterMenu = false
                                            }
                                        )
                                        DropdownImpl(
                                            text = stringResource(R.string.log_viewer_sort_descending),
                                            optionSize = 2,
                                            isSelected = logState.sortOrder == LogSortOrder.Descending,
                                            index = LogLevel.entries.size + 1,
                                            onSelectedIndexChange = {
                                                val next = if (logState.sortOrder == LogSortOrder.Descending) {
                                                    LogSortOrder.Ascending
                                                } else {
                                                    LogSortOrder.Descending
                                                }
                                                logState.updateSortOrder(next)
                                                showFilterMenu = false
                                            }
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = { showFilterMenu = true },
                                    holdDownState = showFilterMenu
                                ) {
                                    Icon(
                                        imageVector = MiuixIcons.Sort,
                                        contentDescription = stringResource(R.string.log_viewer_sort_label),
                                        tint = MiuixTheme.colorScheme.onSurface
                                    )
                                }
                            }
                            IconButton(
                                onClick = {
                                    if (!logState.selectedLogFile.isNullOrBlank() && !logState.isDeleting) {
                                        showDeleteDialog = true
                                    }
                                }
                            ) {
                                Icon(
                                    imageVector = MiuixIcons.Delete,
                                    contentDescription = stringResource(R.string.log_viewer_delete_file),
                                    tint = if (!logState.selectedLogFile.isNullOrBlank() && !logState.isDeleting) {
                                        MiuixTheme.colorScheme.onSurface
                                    } else {
                                        MiuixTheme.colorScheme.onSurfaceVariantSummary
                                    }
                                )
                            }
                            Box {
                                WindowListPopup(
                                    show = showLogFileMenu,
                                    popupPositionProvider = BoxListPopupDefaults.MenuPositionProvider,
                                    alignment = PopupPositionProvider.Align.TopEnd,
                                    onDismissRequest = { showLogFileMenu = false }
                                ) {
                                    ListPopupColumn {
                                        if (logState.logFiles.isEmpty()) {
                                            DropdownImpl(
                                                text = stringResource(R.string.log_viewer_no_files),
                                                optionSize = 1,
                                                isSelected = true,
                                                index = 0,
                                                onSelectedIndexChange = { showLogFileMenu = false }
                                            )
                                        } else {
                                            logState.logFiles.forEachIndexed { index, file ->
                                                DropdownImpl(
                                                    text = file,
                                                    optionSize = logState.logFiles.size,
                                                    isSelected = logState.selectedLogFile == file,
                                                    index = index,
                                                    onSelectedIndexChange = {
                                                        logState.selectLogFile(file)
                                                        showLogFileMenu = false
                                                    }
                                                )
                                            }
                                        }
                                    }
                                }
                                IconButton(
                                    onClick = {
                                        logState.refreshLogFiles()
                                        showLogFileMenu = true
                                    },
                                    holdDownState = showLogFileMenu
                                ) {
                                    Icon(
                                        imageVector = MiuixIcons.MoreCircle,
                                        contentDescription = stringResource(R.string.log_viewer_file_label),
                                        tint = MiuixTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        },
                        scrollBehavior = scrollBehavior
                    )
                }
            }
        },
        contentWindowInsets = WindowInsets.systemBars.add(WindowInsets.displayCutout)
            .only(WindowInsetsSides.Horizontal)
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .miuixBlurSource(blurBackdrop)
        ) {
            PullToRefresh(
                modifier = Modifier
                    .fillMaxSize(),
                isRefreshing = logState.isRefreshing,
                pullToRefreshState = pullToRefreshState,
                onRefresh = {
                    logState.refresh(all = false)
                },
                refreshTexts = refreshTexts,
                contentPadding = androidx.compose.foundation.layout.PaddingValues(
                    top = innerPadding.calculateTopPadding()
                )
            ) {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .scrollEndHaptic()
                        .overScrollVertical()
                        .nestedScroll(scrollBehavior.nestedScrollConnection)
                        .miuixBlurSource(blurBackdrop)
                        .windowInsetsPadding(
                            WindowInsets.systemBars.add(WindowInsets.displayCutout)
                                .only(WindowInsetsSides.Horizontal)
                        )
                        .padding(horizontal = 12.dp),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(
                        top = innerPadding.calculateTopPadding() + 12.dp,
                        bottom = 12.dp
                    ),
                    overscrollEffect = null
                ) {
                    if (showError || showLoading || showEmpty || !logState.cardViewEnabled) item {
                        MiuixLogBackgroundCard(
                            modifier = Modifier.fillMaxWidth(),
                            color = cardColors.color,
                            insideMargin = PaddingValues(horizontal = 18.dp, vertical = 16.dp)
                        ) {
                            Box(
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                if (showError || showLoading || isBlank) {
                                    SelectionContainer {
                                        val fallbackText = when {
                                            showError -> logState.errorMessage.orEmpty()
                                            showLoading -> stringResource(R.string.log_viewer_loading)
                                            else -> stringResource(R.string.log_viewer_empty)
                                        }
                                        val fallbackColor = when {
                                            showError -> MiuixTheme.colorScheme.error
                                            else -> MiuixTheme.colorScheme.onSurfaceVariantSummary
                                        }

                                        Text(
                                            text = fallbackText,
                                            modifier = Modifier.fillMaxWidth(),
                                            color = fallbackColor,
                                            fontFamily = FontFamily.Monospace,
                                            fontSize = 12.sp
                                        )
                                    }
                                } else {
                                    SelectionContainer {
                                        BasicText(
                                            text = coloredLogText,
                                            modifier = Modifier.fillMaxWidth(),
                                            style = androidx.compose.ui.text.TextStyle(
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
                                MiuixLogEntryCard(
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
                                    ),
                                    cardColors = cardColors
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (!logState.selectedLogFile.isNullOrBlank()) {
        LogViewerDeleteDialog(
            show = showDeleteDialog,
            fileName = logState.selectedLogFile.orEmpty(),
            onDismissRequest = { showDeleteDialog = false },
            onConfirm = {
                showDeleteDialog = false
                showLogFileMenu = false
                logState.deleteSelectedLogFile()
            }
        )
    }
}

@Composable
private fun MiuixLogEntryCard(
    modifier: Modifier = Modifier,
    line: LogLinePresentation,
    expanded: Boolean,
    onToggleExpanded: () -> Unit,
    onCopy: (String) -> Unit,
    badgeColors: LogLevelBadgeColors,
    cardColors: top.yukonga.miuix.kmp.basic.CardColors
) {
    MiuixCard(
        modifier = modifier
            .animateContentSize(),
        colors = cardColors,
        insideMargin = PaddingValues(horizontal = 15.dp, vertical = 12.dp),
        pressFeedbackType = PressFeedbackType.Sink,
        showIndication = true,
        onClick = onToggleExpanded,
        onLongPress = { onCopy(line.rawLine.ifBlank { line.body }) }
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                MiuixLogLevelBadge(
                    level = line.level,
                    containerColor = badgeColors.containerColor,
                    contentColor = badgeColors.contentColor
                )
                Spacer(modifier = Modifier.weight(1f))
                buildLogInlineTimestampDisplay(line)?.let { timestamp ->
                    Text(
                        text = timestamp,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Text(
                text = line.body.ifBlank { line.rawLine },
                modifier = Modifier.fillMaxWidth(),
                color = MiuixTheme.colorScheme.onSurface,
                fontFamily = FontFamily.Monospace,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = if (expanded) Int.MAX_VALUE else 3,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun MiuixLogBackgroundCard(
    modifier: Modifier = Modifier,
    color: Color,
    insideMargin: PaddingValues,
    content: @Composable () -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .miuixCardBackground(
                color = color,
                cornerRadius = 18.dp
            )
    ) {
        Box(modifier = Modifier.padding(insideMargin)) {
            content()
        }
    }
}

@Composable
private fun MiuixLogLevelBadge(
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
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.4.sp
        )
    }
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

private fun levelBadgeText(level: LogLevel): String = when (level) {
    LogLevel.DEBUG -> "DEBUG"
    LogLevel.INFO -> "INFO"
    LogLevel.WARN -> "WARN"
    LogLevel.ERROR -> "ERROR"
}



