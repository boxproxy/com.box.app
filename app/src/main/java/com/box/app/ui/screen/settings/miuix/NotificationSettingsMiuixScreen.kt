package com.box.app.ui.screen.settings.miuix

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.add
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.material.icons.Icons
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.box.app.R
import com.box.app.data.AppSettings
import com.box.app.data.NotificationButtonAction
import com.box.app.data.NotificationClickTarget
import com.box.app.ui.component.miuix.MiuixCard
import com.box.app.ui.component.miuix.miuixCardClick
import com.box.app.ui.theme.LocalEnableBlur
import com.box.app.ui.util.miuixTopBarProgressiveBlur
import com.box.app.ui.util.miuixBlurSource
import com.box.app.ui.util.rememberMiuixBlurBackdrop
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.SliderDefaults
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.basic.TopAppBar
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Back
import top.yukonga.miuix.kmp.icon.extended.Copy
import top.yukonga.miuix.kmp.preference.OverlayDropdownPreference
import top.yukonga.miuix.kmp.preference.SliderPreference
import top.yukonga.miuix.kmp.preference.SwitchPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.overScrollVertical
import top.yukonga.miuix.kmp.utils.scrollEndHaptic
import kotlin.math.roundToInt

@Composable
fun NotificationSettingsMiuixScreen(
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
    val scrollBehavior = MiuixScrollBehavior()
    val enableBlur = LocalEnableBlur.current
    val blurBackdrop = rememberMiuixBlurBackdrop(
        enabled = enableBlur,
        backgroundColor = MiuixTheme.colorScheme.surface
    )
    val blurActive = blurBackdrop != null
    var sliderValue by remember(settings.notificationRefreshIntervalSeconds) {
        mutableFloatStateOf(settings.notificationRefreshIntervalSeconds.toFloat())
    }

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
                TopAppBar(
                    color = if (blurActive) Color.Transparent else MiuixTheme.colorScheme.surface,
                    title = stringResource(R.string.notification_settings_page_title),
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
            LazyColumn(
                modifier = Modifier
                    .fillMaxHeight()
                    .scrollEndHaptic()
                    .overScrollVertical()
                    .nestedScroll(scrollBehavior.nestedScrollConnection)
                    .imePadding()
                    .padding(horizontal = 12.dp),
                contentPadding = innerPadding,
                verticalArrangement = Arrangement.spacedBy(12.dp),
                overscrollEffect = null
            ) {
                item {
                    NotificationRestartNoticeMiuixCard(
                        modifier = Modifier
                            .padding(top = 12.dp)
                            .fillMaxWidth()
                    )
                }

                item {
                    MiuixCard(modifier = Modifier.fillMaxWidth()) {
                        SliderPreference(
                            value = sliderValue,
                            onValueChange = { sliderValue = it },
                            title = stringResource(R.string.notification_settings_refresh_interval_title),
                            valueText = stringResource(
                                R.string.notification_settings_refresh_interval_value,
                                sliderValue.roundToInt()
                            ),
                            onValueChangeFinished = { onRefreshIntervalChange(sliderValue.roundToInt()) },
                            valueRange = 0f..20f,
                            showKeyPoints = true,
                            keyPoints = listOf(0f, 5f, 10f, 15f, 20f),
                            magnetThreshold = 0.02f,
                            hapticEffect = SliderDefaults.SliderHapticEffect.Step
                        )
                    }
                }

                item {
                    MiuixCard(modifier = Modifier.fillMaxWidth()) {
                        NotificationMiuixTextField(
                            value = settings.notificationTitle,
                            label = stringResource(R.string.notification_settings_title_template_title),
                            singleLine = true,
                            onValueChange = onTitleChange
                        )
                        NotificationMiuixTextField(
                            value = settings.notificationContent,
                            label = stringResource(R.string.notification_settings_content_template_title),
                            singleLine = false,
                            onValueChange = onContentChange
                        )
                        OverlayDropdownPreference(
                            title = stringResource(R.string.notification_settings_click_target_title),
                            items = NotificationClickTarget.entries.map { it.label() },
                            selectedIndex = NotificationClickTarget.entries
                                .indexOf(settings.notificationClickTarget)
                                .coerceAtLeast(0),
                            onSelectedIndexChange = { index ->
                                onClickTargetChange(NotificationClickTarget.entries[index])
                            }
                        )
                    }
                }

                item {
                    NotificationTemplateTokensMiuixCard()
                }

                item {
                    NotificationButtonEditorMiuix(
                        title = stringResource(R.string.notification_settings_action_reload_title),
                        enabled = settings.notificationActionReload,
                        buttonTitle = settings.notificationActionReloadTitle,
                        selectedAction = settings.notificationActionReloadTarget,
                        onEnabledChange = onActionReloadChange,
                        onTitleChange = onActionReloadTitleChange,
                        onActionChange = onActionReloadTargetChange
                    )
                }
                item {
                    NotificationButtonEditorMiuix(
                        title = stringResource(R.string.notification_settings_action_stop_title),
                        enabled = settings.notificationActionStop,
                        buttonTitle = settings.notificationActionStopTitle,
                        selectedAction = settings.notificationActionStopTarget,
                        onEnabledChange = onActionStopChange,
                        onTitleChange = onActionStopTitleChange,
                        onActionChange = onActionStopTargetChange
                    )
                }
                item {
                    NotificationButtonEditorMiuix(
                        title = stringResource(R.string.notification_settings_action_restart_title),
                        enabled = settings.notificationActionRestart,
                        buttonTitle = settings.notificationActionRestartTitle,
                        selectedAction = settings.notificationActionRestartTarget,
                        onEnabledChange = onActionRestartChange,
                        onTitleChange = onActionRestartTitleChange,
                        onActionChange = onActionRestartTargetChange
                    )
                }
                item {
                    Spacer(modifier = Modifier.height(12.dp))
                }
            }
        }
    }
}

@Composable
private fun NotificationRestartNoticeMiuixCard(modifier: Modifier = Modifier) {
    MiuixCard(
        modifier = modifier,
        colors = CardDefaults.defaultColors(
            color = MiuixTheme.colorScheme.primaryContainer.copy(alpha = 0.25f),
            contentColor = MiuixTheme.colorScheme.onSurface
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Text(
                text = stringResource(R.string.notification_settings_restart_notice_summary),
                style = MiuixTheme.textStyles.body2,
                color = MiuixTheme.colorScheme.primary,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
private fun NotificationTemplateTokensMiuixCard() {
    val context = LocalContext.current
    val summary = stringResource(R.string.notification_settings_template_tokens_summary)
    val copiedText = stringResource(R.string.common_copied_to_clipboard)
    val tokens = remember(summary) { notificationTemplateTokens(summary) }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = stringResource(R.string.notification_settings_template_tokens_title),
            color = MiuixTheme.colorScheme.primary,
            fontSize = MiuixTheme.textStyles.body2.fontSize
        )
        MiuixCard(modifier = Modifier.fillMaxWidth()) {
            tokens.forEach { token ->
                NotificationTemplateTokenMiuixRow(
                    token = token,
                    onCopy = {
                        copyTemplateTokenToClipboard(
                            context = context,
                            value = token.value,
                            copiedText = copiedText
                        )
                    }
                )
            }
        }
    }
}

@Composable
private fun NotificationTemplateTokenMiuixRow(
    token: NotificationTemplateToken,
    onCopy: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .miuixCardClick(showIndication = true, onClick = onCopy)
            .padding(horizontal = 18.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = token.value,
            color = MiuixTheme.colorScheme.primary,
            fontSize = MiuixTheme.textStyles.body2.fontSize,
            fontWeight = FontWeight.SemiBold
        )
        Text(
            text = token.description,
            modifier = Modifier
                .padding(start = 10.dp)
                .weight(1f),
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            fontSize = MiuixTheme.textStyles.body2.fontSize
        )
        Icon(
            imageVector = MiuixIcons.Copy,
            contentDescription = null,
            tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            modifier = Modifier
                .padding(start = 10.dp)
                .size(18.dp)
        )
    }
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
private fun NotificationButtonEditorMiuix(
    title: String,
    enabled: Boolean,
    buttonTitle: String,
    selectedAction: NotificationButtonAction,
    onEnabledChange: (Boolean) -> Unit,
    onTitleChange: (String) -> Unit,
    onActionChange: (NotificationButtonAction) -> Unit
) {
    MiuixCard(modifier = Modifier.fillMaxWidth()) {
        SwitchPreference(
            title = title,
            checked = enabled,
            onCheckedChange = onEnabledChange
        )
        NotificationMiuixTextField(
            value = buttonTitle,
            label = stringResource(R.string.notification_settings_button_name_title),
            singleLine = true,
            onValueChange = onTitleChange
        )
        OverlayDropdownPreference(
            title = stringResource(R.string.notification_settings_button_action_title),
            items = NotificationButtonAction.entries.map { it.label() },
            selectedIndex = NotificationButtonAction.entries
                .indexOf(selectedAction)
                .coerceAtLeast(0),
            onSelectedIndexChange = { index ->
                onActionChange(NotificationButtonAction.entries[index])
            }
        )
    }
}

@Composable
private fun NotificationMiuixTextField(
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

    TextField(
        state = state,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp, vertical = 10.dp),
        label = label,
        useLabelAsPlaceholder = false,
        lineLimits = if (singleLine) {
            TextFieldLineLimits.SingleLine
        } else {
            TextFieldLineLimits.MultiLine()
        },
        scrollState = rememberScrollState()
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
