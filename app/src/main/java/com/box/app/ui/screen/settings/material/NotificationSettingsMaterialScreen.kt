package com.box.app.ui.screen.settings.material

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeFlexibleTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.box.app.R
import com.box.app.data.AppSettings
import com.box.app.data.NotificationButtonAction
import com.box.app.data.NotificationClickTarget
import com.box.app.ui.component.material.MaterialExpressiveDropdownMenuGroup
import com.box.app.ui.component.material.MaterialExpressiveSelectableDropdownMenuItem
import com.box.app.ui.component.material.MaterialSegmentedDropdownItem
import com.box.app.ui.component.material.MaterialSegmentedGroup
import com.box.app.ui.component.material.MaterialSegmentedItem
import com.box.app.ui.component.material.MaterialSegmentedSurface
import com.box.app.ui.component.material.MaterialSegmentedSwitchItem
import com.box.app.ui.component.material.materialMonetBlurSource
import com.box.app.ui.component.material.materialMonetPageContainerColor
import com.box.app.ui.component.material.materialMonetTopAppBarBlur
import com.box.app.ui.component.material.materialMonetTopAppBarColors
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun NotificationSettingsMaterialScreen(
    settings: AppSettings,
    onRefreshIntervalChange: (Int) -> Unit,
    onTitleChange: (String) -> Unit,
    onContentChange: (String) -> Unit,
    onClickTargetChange: (NotificationClickTarget) -> Unit,
    onActionReloadChange: (Boolean) -> Unit,
    onActionReloadTitleChange: (String) -> Unit,
    onActionReloadTargetChange: (NotificationButtonAction) -> Unit,
    onActionStopChange: (Boolean) -> Unit,
    onActionStopTitleChange: (String) -> Unit,
    onActionStopTargetChange: (NotificationButtonAction) -> Unit,
    onActionRestartChange: (Boolean) -> Unit,
    onActionRestartTitleChange: (String) -> Unit,
    onActionRestartTargetChange: (NotificationButtonAction) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(rememberTopAppBarState())
    var clickTargetExpanded by remember { mutableStateOf(false) }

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
                title = { Text(stringResource(R.string.notification_settings_page_title)) },
                colors = materialMonetTopAppBarColors(),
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
                    .imePadding()
                    .padding(
                        PaddingValues(
                            start = 16.dp,
                            top = paddingValues.calculateTopPadding() + 8.dp,
                            end = 16.dp,
                            bottom = paddingValues.calculateBottomPadding() + 12.dp
                        )
                    ),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                NotificationRestartNoticeCard()

                NotificationRefreshIntervalCard(
                    intervalSeconds = settings.notificationRefreshIntervalSeconds,
                    onIntervalChange = onRefreshIntervalChange
                )

                MaterialSegmentedGroup(
                    modifier = Modifier.fillMaxWidth(),
                    content = listOf(
                        {
                            NotificationTextFieldItem(
                                value = settings.notificationTitle,
                                label = stringResource(R.string.notification_settings_title_template_title),
                                singleLine = true,
                                onValueChange = onTitleChange
                            )
                        },
                        {
                            NotificationTextFieldItem(
                                value = settings.notificationContent,
                                label = stringResource(R.string.notification_settings_content_template_title),
                                singleLine = false,
                                onValueChange = onContentChange
                            )
                        },
                        {
                            MaterialSegmentedDropdownItem(
                                title = stringResource(R.string.notification_settings_click_target_title),
                                selectedText = settings.notificationClickTarget.label(),
                                expanded = clickTargetExpanded,
                                onExpandedChange = { clickTargetExpanded = it }
                            ) {
                                MaterialExpressiveDropdownMenuGroup {
                                    NotificationClickTarget.entries.forEachIndexed { index, target ->
                                        MaterialExpressiveSelectableDropdownMenuItem(
                                            selected = settings.notificationClickTarget == target,
                                            itemIndex = index,
                                            itemCount = NotificationClickTarget.entries.size,
                                            text = { Text(target.label()) },
                                            onClick = {
                                                onClickTargetChange(target)
                                                clickTargetExpanded = false
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    )
                )

                NotificationTemplateTokensCard()

                NotificationButtonEditorMaterial(
                    title = stringResource(R.string.notification_settings_action_reload_title),
                    enabled = settings.notificationActionReload,
                    buttonTitle = settings.notificationActionReloadTitle,
                    selectedAction = settings.notificationActionReloadTarget,
                    onEnabledChange = onActionReloadChange,
                    onTitleChange = onActionReloadTitleChange,
                    onActionChange = onActionReloadTargetChange
                )
                NotificationButtonEditorMaterial(
                    title = stringResource(R.string.notification_settings_action_stop_title),
                    enabled = settings.notificationActionStop,
                    buttonTitle = settings.notificationActionStopTitle,
                    selectedAction = settings.notificationActionStopTarget,
                    onEnabledChange = onActionStopChange,
                    onTitleChange = onActionStopTitleChange,
                    onActionChange = onActionStopTargetChange
                )
                NotificationButtonEditorMaterial(
                    title = stringResource(R.string.notification_settings_action_restart_title),
                    enabled = settings.notificationActionRestart,
                    buttonTitle = settings.notificationActionRestartTitle,
                    selectedAction = settings.notificationActionRestartTarget,
                    onEnabledChange = onActionRestartChange,
                    onTitleChange = onActionRestartTitleChange,
                    onActionChange = onActionRestartTargetChange
                )
            }
        }
    }
}

@Composable
private fun NotificationRestartNoticeCard() {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.8f)
        ),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 0.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Lightbulb,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onTertiary,
                    modifier = Modifier.size(24.dp)
                )
                Text(
                    text = stringResource(R.string.notification_settings_restart_notice_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onTertiary
                )
            }
            Text(
                text = stringResource(R.string.notification_settings_restart_notice_summary),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onTertiary
            )
            Spacer(modifier = Modifier.size(16.dp))
        }
    }
}

@Composable
private fun NotificationRefreshIntervalCard(
    intervalSeconds: Int,
    onIntervalChange: (Int) -> Unit
) {
    var sliderValue by remember(intervalSeconds) {
        mutableFloatStateOf(intervalSeconds.toFloat())
    }

    MaterialSegmentedSurface(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.notification_settings_refresh_interval_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = stringResource(
                        R.string.notification_settings_refresh_interval_value,
                        sliderValue.roundToInt()
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Slider(
                value = sliderValue,
                onValueChange = {
                    sliderValue = snapNotificationIntervalValue(
                        value = it,
                        keyPoints = NOTIFICATION_INTERVAL_KEY_POINTS,
                        threshold = NOTIFICATION_INTERVAL_MAGNET_THRESHOLD
                    )
                },
                onValueChangeFinished = { onIntervalChange(sliderValue.roundToInt()) },
                valueRange = 0f..20f,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

private val NOTIFICATION_INTERVAL_KEY_POINTS = listOf(0f, 5f, 10f, 15f, 20f)
private const val NOTIFICATION_INTERVAL_MAGNET_THRESHOLD = 0.4f

private fun snapNotificationIntervalValue(
    value: Float,
    keyPoints: List<Float>,
    threshold: Float
): Float {
    val nearest = keyPoints.minByOrNull { kotlin.math.abs(value - it) } ?: return value
    return if (kotlin.math.abs(value - nearest) <= threshold) nearest else value
}

@Composable
private fun NotificationTemplateTokensCard() {
    val context = LocalContext.current
    val summary = stringResource(R.string.notification_settings_template_tokens_summary)
    val copiedText = stringResource(R.string.common_copied_to_clipboard)
    val tokens = remember(summary) { notificationTemplateTokens(summary) }
    MaterialSegmentedGroup(
        modifier = Modifier.fillMaxWidth(),
        title = stringResource(R.string.notification_settings_template_tokens_title),
        content = tokens.map { token ->
            {
                MaterialSegmentedSurface(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                copyTemplateTokenToClipboard(
                                    context = context,
                                    value = token.value,
                                    copiedText = copiedText
                                )
                            }
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = token.value,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = token.description,
                            modifier = Modifier
                                .padding(start = 10.dp)
                                .weight(1f),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Icon(
                            imageVector = Icons.Filled.ContentCopy,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    )
}

private data class NotificationTemplateToken(
    val value: String,
    val description: String
)

private fun notificationTemplateTokens(summary: String): List<NotificationTemplateToken> {
    return summary.lineSequence().mapNotNull { line ->
        val separator = line.indexOf(':')
        if (separator <= 0) return@mapNotNull null
        val value = line.substring(0, separator).trim()
        val description = line.substring(separator + 1).trim()
        value.takeIf { it.isNotEmpty() && description.isNotEmpty() }
            ?.let { NotificationTemplateToken(value = it, description = description) }
    }.toList()
}

private fun copyTemplateTokenToClipboard(
    context: Context,
    value: String,
    copiedText: String
) {
    val clipboardManager = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
    clipboardManager.setPrimaryClip(ClipData.newPlainText("notification_template_token", value))
    Toast.makeText(context, copiedText, Toast.LENGTH_SHORT).show()
}

@Composable
private fun NotificationButtonEditorMaterial(
    title: String,
    enabled: Boolean,
    buttonTitle: String,
    selectedAction: NotificationButtonAction,
    onEnabledChange: (Boolean) -> Unit,
    onTitleChange: (String) -> Unit,
    onActionChange: (NotificationButtonAction) -> Unit
) {
    var actionExpanded by remember { mutableStateOf(false) }

    MaterialSegmentedGroup(
        modifier = Modifier.fillMaxWidth(),
        title = title,
        content = listOf(
            {
                MaterialSegmentedSwitchItem(
                    title = stringResource(R.string.notification_settings_button_enabled_title),
                    checked = enabled,
                    onCheckedChange = onEnabledChange
                )
            },
            {
                NotificationTextFieldItem(
                    value = buttonTitle,
                    label = stringResource(R.string.notification_settings_button_name_title),
                    singleLine = true,
                    onValueChange = onTitleChange
                )
            },
            {
                MaterialSegmentedDropdownItem(
                    title = stringResource(R.string.notification_settings_button_action_title),
                    selectedText = selectedAction.label(),
                    expanded = actionExpanded,
                    onExpandedChange = { actionExpanded = it }
                ) {
                    MaterialExpressiveDropdownMenuGroup {
                        NotificationButtonAction.entries.forEachIndexed { index, action ->
                            MaterialExpressiveSelectableDropdownMenuItem(
                                selected = selectedAction == action,
                                itemIndex = index,
                                itemCount = NotificationButtonAction.entries.size,
                                text = { Text(action.label()) },
                                onClick = {
                                    onActionChange(action)
                                    actionExpanded = false
                                }
                            )
                        }
                    }
                }
            }
        )
    )
}

@Composable
private fun NotificationTextFieldItem(
    value: String,
    label: String,
    singleLine: Boolean,
    onValueChange: (String) -> Unit
) {
    val state = rememberTextFieldState(initialText = value)
    val currentValue by rememberUpdatedState(value)

    LaunchedEffect(value) {
        if (state.text.toString() != value) {
            state.setTextAndPlaceCursorAtEnd(value)
        }
    }
    LaunchedEffect(state) {
        snapshotFlow { state.text.toString() }.collect { text ->
            if (text != currentValue) {
                onValueChange(text)
            }
        }
    }

    MaterialSegmentedItem(
        onClick = {},
        headlineContent = {
            OutlinedTextField(
                state = state,
                modifier = Modifier.fillMaxWidth(),
                label = { Text(label) },
                lineLimits = if (singleLine) {
                    TextFieldLineLimits.SingleLine
                } else {
                    TextFieldLineLimits.MultiLine()
                },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = Color.Transparent,
                    unfocusedContainerColor = Color.Transparent,
                    disabledContainerColor = Color.Transparent
                )
            )
        }
    )
}

@Composable
private fun NotificationButtonAction.label(): String = when (this) {
    NotificationButtonAction.OpenApp -> stringResource(R.string.notification_click_target_app)
    NotificationButtonAction.OpenPanel -> stringResource(R.string.notification_click_target_panel)
    NotificationButtonAction.OpenProxySelector -> stringResource(R.string.notification_click_target_proxy_selector)
    NotificationButtonAction.OpenWebUi -> stringResource(R.string.notification_click_target_webui)
    NotificationButtonAction.OpenLogs -> stringResource(R.string.notification_click_target_logs)
    NotificationButtonAction.Reload -> stringResource(R.string.home_action_reload)
    NotificationButtonAction.Stop -> stringResource(R.string.home_action_stop)
    NotificationButtonAction.Restart -> stringResource(R.string.home_action_restart)
}

@Composable
private fun NotificationClickTarget.label(): String = when (this) {
    NotificationClickTarget.App -> stringResource(R.string.notification_click_target_app)
    NotificationClickTarget.Panel -> stringResource(R.string.notification_click_target_panel)
    NotificationClickTarget.ProxySelector -> stringResource(R.string.notification_click_target_proxy_selector)
    NotificationClickTarget.WebUi -> stringResource(R.string.notification_click_target_webui)
    NotificationClickTarget.Logs -> stringResource(R.string.notification_click_target_logs)
}
