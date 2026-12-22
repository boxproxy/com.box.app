package com.box.app.ui.screen.home.miuix
import com.box.app.ui.screen.home.*

import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.add
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Save
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.box.app.R
import com.box.app.data.LatencyTarget
import com.box.app.data.LatencyTargetsRepository
import com.box.app.ui.component.miuix.MiuixPreferenceStartIcon
import com.box.app.ui.theme.LocalEnableBlur
import com.box.app.ui.util.miuixTopBarProgressiveBlur
import com.box.app.ui.util.miuixBlurSource
import com.box.app.ui.util.rememberMiuixBlurBackdrop
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.BasicComponent
import com.box.app.ui.component.miuix.MiuixCard as Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.basic.TopAppBar
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Back
import top.yukonga.miuix.kmp.icon.extended.Link
import top.yukonga.miuix.kmp.icon.extended.Reset
import top.yukonga.miuix.kmp.icon.extended.Tune
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.overScrollVertical
import top.yukonga.miuix.kmp.utils.scrollEndHaptic

@Composable
fun LatencyTargetsMiuixScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val scrollBehavior = MiuixScrollBehavior()
    val enableBlur = LocalEnableBlur.current
    val blurBackdrop = rememberMiuixBlurBackdrop(
        enabled = enableBlur,
        backgroundColor = MiuixTheme.colorScheme.surface
    )
    val blurActive = blurBackdrop != null
    val targets by LatencyTargetsRepository.targets.collectAsState()
    val name1State = rememberTextFieldState()
    val url1State = rememberTextFieldState()
    val name2State = rememberTextFieldState()
    val url2State = rememberTextFieldState()
    val name3State = rememberTextFieldState()
    val url3State = rememberTextFieldState()
    val name1ScrollState = rememberScrollState()
    val url1ScrollState = rememberScrollState()
    val name2ScrollState = rememberScrollState()
    val url2ScrollState = rememberScrollState()
    val name3ScrollState = rememberScrollState()
    val url3ScrollState = rememberScrollState()
    val resetDoneText = stringResource(R.string.latency_targets_reset_done)
    val saveDoneText = stringResource(R.string.latency_targets_save_done)
    val cardColors = CardDefaults.defaultColors(
        color = MiuixTheme.colorScheme.surfaceContainer,
        contentColor = MiuixTheme.colorScheme.onSurfaceContainer
    )
    val targetConfigs = listOf(
        LatencyTargetMiuixFormState(
            index = 1,
            nameState = name1State,
            urlState = url1State,
            nameScrollState = name1ScrollState,
            urlScrollState = url1ScrollState
        ),
        LatencyTargetMiuixFormState(
            index = 2,
            nameState = name2State,
            urlState = url2State,
            nameScrollState = name2ScrollState,
            urlScrollState = url2ScrollState
        ),
        LatencyTargetMiuixFormState(
            index = 3,
            nameState = name3State,
            urlState = url3State,
            nameScrollState = name3ScrollState,
            urlScrollState = url3ScrollState
        )
    )

    LaunchedEffect(targets) {
        name1State.setTextAndPlaceCursorAtEnd(targets.getOrNull(0)?.name.orEmpty())
        url1State.setTextAndPlaceCursorAtEnd(targets.getOrNull(0)?.url.orEmpty())
        name2State.setTextAndPlaceCursorAtEnd(targets.getOrNull(1)?.name.orEmpty())
        url2State.setTextAndPlaceCursorAtEnd(targets.getOrNull(1)?.url.orEmpty())
        name3State.setTextAndPlaceCursorAtEnd(targets.getOrNull(2)?.name.orEmpty())
        url3State.setTextAndPlaceCursorAtEnd(targets.getOrNull(2)?.url.orEmpty())
    }

    fun saveTargets() {
        scope.launch {
            LatencyTargetsRepository.setTargets(
                context,
                LatencyTarget(name1State.text.toString(), url1State.text.toString()),
                LatencyTarget(name2State.text.toString(), url2State.text.toString()),
                LatencyTarget(name3State.text.toString(), url3State.text.toString())
            )
            Toast.makeText(context, saveDoneText, Toast.LENGTH_SHORT).show()
        }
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
                    title = stringResource(R.string.latency_targets_page_title),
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
                        IconButton(onClick = { saveTargets() }) {
                            Icon(
                                imageVector = Icons.Rounded.Save,
                                contentDescription = stringResource(R.string.save),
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
                    Column(
                        modifier = Modifier.padding(vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        targetConfigs.forEach { config ->
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = cardColors
                            ) {
                                LatencyTargetMiuixCard(config = config)
                            }
                        }
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = cardColors
                        ) {
                            BasicComponent(
                                title = stringResource(R.string.latency_targets_reset),
                                summary = stringResource(R.string.latency_targets_reset_summary),
                                insideMargin = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
                                startAction = {
                                    MiuixPreferenceStartIcon(
                                        imageVector = MiuixIcons.Reset,
                                        contentDescription = null
                                    )
                                },
                                onClick = {
                                    LatencyTargetsRepository.resetToDefaults(context)
                                    Toast.makeText(context, resetDoneText, Toast.LENGTH_SHORT).show()
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LatencyTargetMiuixCard(
    config: LatencyTargetMiuixFormState
) {
    val name = config.nameState.text.toString()
    val url = config.urlState.text.toString()

    Column(modifier = Modifier.fillMaxWidth()) {
        BasicComponent(
            title = stringResource(R.string.latency_targets_target_title, config.index),
            summary = miuixLatencyTargetPreview(name, url),
            insideMargin = PaddingValues(horizontal = 18.dp, vertical = 14.dp)
        )
        TextField(
            state = config.nameState,
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 18.dp, end = 18.dp, bottom = 12.dp),
            label = stringResource(R.string.latency_targets_name_label),
            useLabelAsPlaceholder = true,
            lineLimits = TextFieldLineLimits.SingleLine,
            scrollState = config.nameScrollState,
            leadingIcon = {
                Box(
                    modifier = Modifier.size(48.dp),
                    contentAlignment = androidx.compose.ui.Alignment.Center
                ) {
                    Icon(
                        imageVector = MiuixIcons.Tune,
                        contentDescription = null
                    )
                }
            }
        )
        TextField(
            state = config.urlState,
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 18.dp, end = 18.dp, bottom = 16.dp),
            label = stringResource(R.string.latency_targets_url_label),
            useLabelAsPlaceholder = true,
            lineLimits = TextFieldLineLimits.SingleLine,
            scrollState = config.urlScrollState,
            leadingIcon = {
                Box(
                    modifier = Modifier.size(48.dp),
                    contentAlignment = androidx.compose.ui.Alignment.Center
                ) {
                    Icon(
                        imageVector = MiuixIcons.Link,
                        contentDescription = null
                    )
                }
            }
        )
    }
}

private fun miuixLatencyTargetPreview(name: String, url: String): String {
    val cleanName = name.trim().ifBlank { "-" }
    val host = runCatching { Uri.parse(miuixNormalizeLatencyUrl(url)).host }
        .getOrNull()
        .orEmpty()
        .ifBlank { miuixNormalizeLatencyUrl(url) }
    return if (host.isBlank()) cleanName else "$cleanName · $host"
}

private fun miuixNormalizeLatencyUrl(value: String): String {
    val trimmed = value.trim()
    if (trimmed.isBlank()) return ""
    return if (
        trimmed.startsWith("http://", ignoreCase = true) ||
        trimmed.startsWith("https://", ignoreCase = true)
    ) trimmed else "https://$trimmed"
}

private data class LatencyTargetMiuixFormState(
    val index: Int,
    val nameState: TextFieldState,
    val urlState: TextFieldState,
    val nameScrollState: ScrollState,
    val urlScrollState: ScrollState
)



