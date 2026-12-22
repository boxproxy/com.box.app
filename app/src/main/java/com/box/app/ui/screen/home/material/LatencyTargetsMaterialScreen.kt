package com.box.app.ui.screen.home.material
import com.box.app.ui.screen.home.*

import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeFlexibleTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.ui.graphics.Color
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.box.app.R
import com.box.app.data.LatencyTarget
import com.box.app.data.LatencyTargetsRepository
import com.box.app.ui.component.material.MaterialSegmentedGroup
import com.box.app.ui.component.material.MaterialSegmentedItem
import com.box.app.ui.component.material.MaterialSegmentedSurface
import com.box.app.ui.component.material.materialMonetPageContainerColor
import com.box.app.ui.component.material.materialMonetTopAppBarBlur
import com.box.app.ui.component.material.materialMonetBlurSource
import com.box.app.ui.component.material.materialMonetTopAppBarContainerColor
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun LatencyTargetsMaterialScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(rememberTopAppBarState())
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
    val targetConfigs = listOf(
        LatencyTargetFormState(
            index = 1,
            nameState = name1State,
            urlState = url1State,
            nameScrollState = name1ScrollState,
            urlScrollState = url1ScrollState
        ),
        LatencyTargetFormState(
            index = 2,
            nameState = name2State,
            urlState = url2State,
            nameScrollState = name2ScrollState,
            urlScrollState = url2ScrollState
        ),
        LatencyTargetFormState(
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
                    title = { Text(stringResource(R.string.latency_targets_page_title)) },
                    actions = {
                        IconButton(onClick = { saveTargets() }) {
                            Icon(
                                imageVector = Icons.Rounded.Save,
                                contentDescription = stringResource(R.string.save)
                            )
                        }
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
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .materialMonetBlurSource()
                .nestedScroll(scrollBehavior.nestedScrollConnection)
                .imePadding()
                .padding(horizontal = 16.dp),
            contentPadding = PaddingValues(
                top = paddingValues.calculateTopPadding() + 12.dp,
                bottom = paddingValues.calculateBottomPadding() + 12.dp
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            targetConfigs.forEach { config ->
                item {
                    LatencyTargetMaterialCard(config = config)
                }
            }
            item {
                MaterialSegmentedGroup(
                    modifier = Modifier.fillMaxWidth(),
                    content = listOf(
                        {
                            MaterialSegmentedItem(
                                onClick = {
                                    LatencyTargetsRepository.resetToDefaults(context)
                                    Toast.makeText(context, resetDoneText, Toast.LENGTH_SHORT).show()
                                },
                                leadingContent = {
                                    Icon(
                                        imageVector = Icons.Rounded.RestartAlt,
                                        contentDescription = null
                                    )
                                },
                                headlineContent = { Text(text = stringResource(R.string.latency_targets_reset)) },
                                supportingContent = {
                                    Text(text = stringResource(R.string.latency_targets_reset_summary))
                                }
                            )
                        }
                    )
                )
            }
        }
    }
}

@Composable
private fun LatencyTargetMaterialCard(
    config: LatencyTargetFormState
) {
    val name = config.nameState.text.toString()
    val url = config.urlState.text.toString()

    MaterialSegmentedGroup(
        modifier = Modifier.fillMaxWidth(),
        title = stringResource(R.string.latency_targets_target_title, config.index),
        content = listOf(
            {
                MaterialSegmentedSurface(modifier = Modifier.fillMaxWidth()) {
                    Box(modifier = Modifier.padding(horizontal = 20.dp, vertical = 18.dp)) {
                        Text(
                            text = latencyTargetPreview(name, url),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            },
            {
                MaterialSegmentedSurface(modifier = Modifier.fillMaxWidth()) {
                    Box(modifier = Modifier.padding(horizontal = 20.dp, vertical = 18.dp)) {
                        LatencyTargetsMaterialInputField(
                            state = config.nameState,
                            scrollState = config.nameScrollState,
                            label = stringResource(R.string.latency_targets_name_label),
                            icon = Icons.Rounded.Tune
                        )
                    }
                }
            },
            {
                MaterialSegmentedSurface(modifier = Modifier.fillMaxWidth()) {
                    Box(modifier = Modifier.padding(horizontal = 20.dp, vertical = 18.dp)) {
                        LatencyTargetsMaterialInputField(
                            state = config.urlState,
                            scrollState = config.urlScrollState,
                            label = stringResource(R.string.latency_targets_url_label),
                            icon = Icons.Rounded.Link
                        )
                    }
                }
            }
        )
    )
}

@Composable
private fun LatencyTargetsMaterialInputField(
    state: TextFieldState,
    scrollState: androidx.compose.foundation.ScrollState,
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector
) {
    OutlinedTextField(
        state = state,
        modifier = Modifier.fillMaxWidth(),
        lineLimits = TextFieldLineLimits.SingleLine,
        scrollState = scrollState,
        shape = MaterialTheme.shapes.medium,
        label = { Text(label) },
        leadingIcon = {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        colors = latencyTargetsMaterialTextFieldColors()
    )
}

@Composable
private fun latencyTargetsMaterialTextFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedContainerColor = Color.Transparent,
    unfocusedContainerColor = Color.Transparent,
    disabledContainerColor = Color.Transparent
)

private data class LatencyTargetFormState(
    val index: Int,
    val nameState: TextFieldState,
    val urlState: TextFieldState,
    val nameScrollState: androidx.compose.foundation.ScrollState,
    val urlScrollState: androidx.compose.foundation.ScrollState
)

private fun latencyTargetPreview(name: String, url: String): String {
    val cleanName = name.trim().ifBlank { "-" }
    val host = runCatching { Uri.parse(normalizeLatencyTargetUrl(url)).host }
        .getOrNull()
        .orEmpty()
        .ifBlank { normalizeLatencyTargetUrl(url) }
    return if (host.isBlank()) cleanName else "$cleanName · $host"
}

private fun normalizeLatencyTargetUrl(value: String): String {
    val trimmed = value.trim()
    if (trimmed.isBlank()) return ""
    return if (
        trimmed.startsWith("http://", ignoreCase = true) ||
        trimmed.startsWith("https://", ignoreCase = true)
    ) trimmed else "https://$trimmed"
}
