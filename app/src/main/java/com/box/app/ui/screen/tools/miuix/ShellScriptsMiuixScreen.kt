package com.box.app.ui.screen.tools.miuix

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.add
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.box.app.R
import com.box.app.data.backend.ShellScriptsRepository
import com.box.app.ui.component.BoxListPopupDefaults
import com.box.app.ui.component.miuix.MiuixPopupDefaults
import com.box.app.ui.component.miuix.MiuixPreferenceStartIcon
import com.box.app.ui.component.miuix.MiuixCard as Card
import com.box.app.ui.screen.tools.moduleFileNameFromUri
import com.box.app.ui.screen.tools.rememberShellScriptsState
import com.box.app.ui.theme.LocalEnableBlur
import com.box.app.ui.util.miuixTopBarProgressiveBlur
import com.box.app.ui.util.miuixBlurSource
import com.box.app.ui.util.rememberMiuixBlurBackdrop
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.DropdownImpl
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.ListPopupColumn
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.PopupPositionProvider
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.basic.TopAppBar
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Back
import top.yukonga.miuix.kmp.icon.extended.Copy
import top.yukonga.miuix.kmp.icon.extended.File
import top.yukonga.miuix.kmp.icon.extended.MoreCircle
import top.yukonga.miuix.kmp.overlay.OverlayDialog
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.preference.OverlayDropdownPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.PressFeedbackType
import top.yukonga.miuix.kmp.utils.overScrollVertical
import top.yukonga.miuix.kmp.utils.scrollEndHaptic
import top.yukonga.miuix.kmp.window.WindowListPopup

@Composable
fun ShellScriptsMiuixScreen(
    onBack: () -> Unit,
    onOpenScript: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val state = rememberShellScriptsState()
    val scrollBehavior = MiuixScrollBehavior()
    val enableBlur = LocalEnableBlur.current
    val blurBackdrop = rememberMiuixBlurBackdrop(
        enabled = enableBlur,
        backgroundColor = MiuixTheme.colorScheme.surface
    )
    val blurActive = blurBackdrop != null
    var showActions by rememberSaveable { mutableStateOf(false) }
    var showCreateDialog by rememberSaveable { mutableStateOf(false) }
    var showEnvironmentDialog by rememberSaveable { mutableStateOf(false) }
    var selectedForMenu by remember { mutableStateOf<ShellScriptsRepository.Script?>(null) }
    var renameScript by remember { mutableStateOf<ShellScriptsRepository.Script?>(null) }
    var deleteScript by remember { mutableStateOf<ShellScriptsRepository.Script?>(null) }
    var exportScript by remember { mutableStateOf<ShellScriptsRepository.Script?>(null) }
    var executionResult by remember { mutableStateOf<ShellScriptsRepository.Execution?>(null) }

    fun toast(message: String) {
        Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val name = moduleFileNameFromUri(context, uri)
            val bytes = withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                        ?: error("Unable to open input stream")
                }
            }
            if (name == null) {
                toast(context.getString(R.string.module_files_import_failed))
            } else {
                bytes.fold(
                    onSuccess = { content ->
                        state.import(name, content) { result ->
                            if (result.data != null) toast(context.getString(R.string.module_files_import_success))
                            else toast(result.error ?: context.getString(R.string.module_files_import_failed))
                        }
                    },
                    onFailure = { toast(it.message ?: context.getString(R.string.module_files_import_failed)) }
                )
            }
        }
    }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/x-shellscript")
    ) { uri ->
        val script = exportScript
        exportScript = null
        if (uri == null || script == null) return@rememberLauncherForActivityResult
        state.export(script) { result ->
            scope.launch {
                val writeResult = result.data?.let { content ->
                    withContext(Dispatchers.IO) {
                        runCatching {
                            context.contentResolver.openOutputStream(uri)?.use { it.write(content) }
                                ?: error("Unable to open output stream")
                        }
                    }
                }
                toast(
                    when {
                        result.error != null -> result.error
                        writeResult?.isFailure == true -> writeResult.exceptionOrNull()?.message
                            ?: context.getString(R.string.module_files_export_failed)
                        else -> context.getString(R.string.module_files_export_success)
                    }
                )
            }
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
                    title = stringResource(R.string.tools_shell_scripts_title),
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
                        Box {
                            WindowListPopup(
                                show = showActions,
                                popupPositionProvider = BoxListPopupDefaults.MenuPositionProvider,
                                alignment = PopupPositionProvider.Align.TopEnd,
                                onDismissRequest = { showActions = false }
                            ) {
                                ListPopupColumn {
                                    val actions = listOf(
                                        stringResource(R.string.shell_scripts_import) to {
                                            showActions = false
                                            importLauncher.launch(arrayOf("text/x-shellscript", "text/plain", "*/*"))
                                        },
                                        stringResource(R.string.shell_scripts_new) to {
                                            showActions = false
                                            showCreateDialog = true
                                        }
                                    )
                                    actions.forEachIndexed { index, (label, action) ->
                                        DropdownImpl(
                                            text = label,
                                            optionSize = actions.size,
                                            isSelected = false,
                                            index = index,
                                            onSelectedIndexChange = { action() }
                                        )
                                    }
                                }
                            }
                            IconButton(onClick = { showActions = true }, holdDownState = showActions) {
                                Icon(
                                    imageVector = MiuixIcons.MoreCircle,
                                    contentDescription = null,
                                    tint = MiuixTheme.colorScheme.onSurface
                                )
                            }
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
                    .fillMaxSize()
                    .scrollEndHaptic()
                    .overScrollVertical()
                    .nestedScroll(scrollBehavior.nestedScrollConnection)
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
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            pressFeedbackType = PressFeedbackType.Tilt
                        ) {
                            ShellScriptsMiuixLifecycleDropdownItem(
                                title = stringResource(R.string.shell_scripts_pre_start),
                                selectedScript = state.lifecycleScripts.preStartScript,
                                scripts = state.scripts,
                                onScriptSelected = { scriptName ->
                                    state.setPreStart(scriptName)
                                }
                            )
                            ShellScriptsMiuixLifecycleDropdownItem(
                                title = stringResource(R.string.shell_scripts_post_stop),
                                selectedScript = state.lifecycleScripts.postStopScript,
                                scripts = state.scripts,
                                onScriptSelected = { scriptName ->
                                    state.setPostStop(scriptName)
                                }
                            )
                            ArrowPreference(
                                title = stringResource(R.string.shell_scripts_environment),
                                onClick = { showEnvironmentDialog = true }
                            )
                        }

                        if (!state.isLoading && state.scripts.isEmpty()) {
                            Text(
                                text = stringResource(R.string.shell_scripts_empty),
                                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 16.dp)
                            )
                        }

                        if (state.scripts.isNotEmpty()) {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                pressFeedbackType = PressFeedbackType.Tilt
                            ) {
                                state.scripts.forEach { script ->
                                    ShellScriptsMiuixItem(
                                        script = script,
                                        isRunning = state.runningScriptName == script.name,
                                        onClick = { onOpenScript(script.relativePath) },
                                        onLongClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            selectedForMenu = script
                                        },
                                        menuExpanded = selectedForMenu == script,
                                        onDismissMenu = { selectedForMenu = null },
                                        onRun = {
                                            state.run(script) { result ->
                                                if (result.data != null) executionResult = result.data
                                                else toast(result.error ?: context.getString(R.string.shell_scripts_no_output))
                                            }
                                        },
                                        onSetPreStart = { state.setPreStart(script.name) },
                                        onSetPostStop = { state.setPostStop(script.name) },
                                        onRename = { renameScript = script },
                                        onExport = {
                                            exportScript = script
                                            exportLauncher.launch(script.name)
                                        },
                                        onDelete = { deleteScript = script }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            ShellScriptsMiuixNameDialog(
            show = showCreateDialog,
            title = stringResource(R.string.shell_scripts_new_title),
            initialValue = "",
            onDismissRequest = { showCreateDialog = false },
            onConfirm = { name ->
                state.create(name) { result ->
                    if (result.data != null) {
                        showCreateDialog = false
                    } else {
                        toast(result.error ?: context.getString(R.string.common_save_failed))
                    }
                }
            }
        )

    renameScript?.let { script ->
        ShellScriptsMiuixNameDialog(
            show = true,
            title = stringResource(R.string.module_files_rename_title),
            initialValue = script.name,
            onDismissRequest = { renameScript = null },
            onConfirm = { name ->
                state.rename(script, name) { result ->
                    if (result.data != null) renameScript = null
                    else toast(result.error ?: context.getString(R.string.common_save_failed))
                }
            }
        )
    }

    deleteScript?.let { script ->
        OverlayDialog(
            show = true,
            title = stringResource(R.string.shell_scripts_delete_title),
            summary = stringResource(R.string.shell_scripts_delete_message, script.name),
            onDismissRequest = { deleteScript = null },
            content = {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    TextButton(
                        text = stringResource(android.R.string.cancel),
                        onClick = { deleteScript = null },
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(20.dp))
                    TextButton(
                        text = stringResource(R.string.module_files_delete),
                        onClick = {
                            state.delete(script) { result ->
                                if (result.data == null) toast(result.error ?: context.getString(R.string.common_delete_failed))
                            }
                            deleteScript = null
                        },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.textButtonColors(
                            color = MiuixTheme.colorScheme.error,
                            textColor = MiuixTheme.colorScheme.onError
                        )
                    )
                }
            }
        )
    }

    executionResult?.let { execution ->
        OverlayDialog(
            show = true,
            title = stringResource(R.string.shell_scripts_result),
            summary = execution.scriptName,
            onDismissRequest = { executionResult = null },
            content = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 300.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(stringResource(R.string.shell_scripts_exit_code, execution.exitCode))
                        Text(stringResource(R.string.shell_scripts_duration, execution.durationMs))
                        if (execution.stdout.isNotBlank()) {
                            Text(stringResource(R.string.shell_scripts_stdout), color = MiuixTheme.colorScheme.onSurfaceVariantSummary)
                            SelectionContainer { Text(execution.stdout, fontFamily = FontFamily.Monospace) }
                        }
                        if (execution.stderr.isNotBlank()) {
                            Text(stringResource(R.string.shell_scripts_stderr), color = MiuixTheme.colorScheme.onSurfaceVariantSummary)
                            SelectionContainer { Text(execution.stderr, fontFamily = FontFamily.Monospace) }
                        }
                        if (execution.stdout.isBlank() && execution.stderr.isBlank()) {
                            Text(stringResource(R.string.shell_scripts_no_output))
                        }
                    }
                    TextButton(
                        text = stringResource(android.R.string.ok),
                        onClick = { executionResult = null },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.textButtonColorsPrimary()
                    )
                }
            }
        )
    }

    if (showEnvironmentDialog) {
        ShellScriptsMiuixEnvironmentDialog(
            environmentVariables = state::environmentVariables,
            onDismissRequest = { showEnvironmentDialog = false }
        )
    }
        }
    }
}

@Composable
private fun ShellScriptsMiuixLifecycleDropdownItem(
    title: String,
    selectedScript: String?,
    scripts: List<ShellScriptsRepository.Script>,
    onScriptSelected: (String?) -> Unit
) {
    val options = listOf<String?>(null) + scripts.map { it.name }
    val selectedIndex = options.indexOf(selectedScript).coerceAtLeast(0)

    OverlayDropdownPreference(
        items = options.map { it ?: stringResource(R.string.shell_scripts_clear) },
        selectedIndex = selectedIndex,
        title = title,
        onSelectedIndexChange = { index -> onScriptSelected(options[index]) }
    )
}

@Composable
internal fun ShellScriptsMiuixEnvironmentDialog(
    environmentVariables: (ShellScriptsRepository.Event) -> List<ShellScriptsRepository.EnvironmentVariable>,
    onDismissRequest: () -> Unit
) {
    val context = LocalContext.current
    val copiedText = stringResource(R.string.common_copied_to_clipboard)
    val events = ShellScriptsRepository.Event.entries
    var selectedEventIndex by rememberSaveable { mutableStateOf(0) }
    val selectedEvent = events[selectedEventIndex]
    val variables = environmentVariables(selectedEvent)
    val eventLabels = events.map { event ->
        when (event) {
            ShellScriptsRepository.Event.Manual -> stringResource(R.string.shell_scripts_manual_run)
            ShellScriptsRepository.Event.PreStart -> stringResource(R.string.shell_scripts_pre_start)
            ShellScriptsRepository.Event.PostStop -> stringResource(R.string.shell_scripts_post_stop)
        }
    }

    OverlayDialog(
        show = true,
        title = stringResource(R.string.shell_scripts_environment),
        onDismissRequest = onDismissRequest,
        content = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 360.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = MiuixPopupDefaults.cardColors()
                    ) {
                        OverlayDropdownPreference(
                            items = eventLabels,
                            selectedIndex = selectedEventIndex,
                            title = stringResource(R.string.shell_scripts_environment_context),
                            onSelectedIndexChange = { selectedEventIndex = it }
                        )
                    }
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = MiuixPopupDefaults.cardColors()
                    ) {
                        variables.forEach { variable ->
                            val reference = "\$${variable.name}"
                            BasicComponent(
                                title = reference,
                                summary = variable.value.ifBlank {
                                    stringResource(R.string.shell_scripts_not_set)
                                },
                                onClick = {
                                    copyShellScriptReference(context, reference, copiedText)
                                },
                                endActions = {
                                    Icon(
                                        imageVector = MiuixIcons.Copy,
                                        contentDescription = null,
                                        tint = MiuixTheme.colorScheme.onSurfaceVariantActions
                                    )
                                }
                            )
                        }
                    }
                }
                TextButton(
                    text = stringResource(android.R.string.ok),
                    onClick = onDismissRequest,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.textButtonColorsPrimary()
                )
            }
        }
    )
}

private fun copyShellScriptReference(
    context: Context,
    value: String,
    copiedText: String
) {
    val clipboardManager = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
    clipboardManager.setPrimaryClip(ClipData.newPlainText("shell_script_variable", value))
    Toast.makeText(context, copiedText, Toast.LENGTH_SHORT).show()
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ShellScriptsMiuixItem(
    script: ShellScriptsRepository.Script,
    isRunning: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    menuExpanded: Boolean,
    onDismissMenu: () -> Unit,
    onRun: () -> Unit,
    onSetPreStart: () -> Unit,
    onSetPostStop: () -> Unit,
    onRename: () -> Unit,
    onExport: () -> Unit,
    onDelete: () -> Unit
) {
    Box(
        modifier = Modifier.combinedClickable(
            onClick = onClick,
            onLongClick = onLongClick
        )
    ) {
        BasicComponent(
            title = script.name,
            startAction = {
                MiuixPreferenceStartIcon(
                    imageVector = MiuixIcons.File,
                    contentDescription = null
                )
            },
            endActions = {
                IconButton(onClick = onRun, enabled = !isRunning) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = stringResource(R.string.shell_scripts_run),
                        tint = if (isRunning) {
                            MiuixTheme.colorScheme.onSurfaceVariantActions
                        } else {
                            MiuixTheme.colorScheme.primary
                        }
                    )
                }
            }
        )
        WindowListPopup(
            show = menuExpanded,
            popupPositionProvider = BoxListPopupDefaults.MenuPositionProvider,
            alignment = PopupPositionProvider.Align.TopEnd,
            onDismissRequest = onDismissMenu
        ) {
            ListPopupColumn {
                val actions = listOf(
                    stringResource(R.string.shell_scripts_run) to onRun,
                    stringResource(R.string.shell_scripts_set_pre_start) to onSetPreStart,
                    stringResource(R.string.shell_scripts_set_post_stop) to onSetPostStop,
                    stringResource(R.string.module_files_rename) to onRename,
                    stringResource(R.string.module_files_export) to onExport,
                    stringResource(R.string.module_files_delete) to onDelete
                )
                actions.forEachIndexed { index, (label, action) ->
                    DropdownImpl(
                        text = label,
                        optionSize = actions.size,
                        isSelected = false,
                        index = index,
                        onSelectedIndexChange = {
                            onDismissMenu()
                            action()
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun ShellScriptsMiuixNameDialog(
    show: Boolean,
    title: String,
    initialValue: String,
    onDismissRequest: () -> Unit,
    onConfirm: (String) -> Unit
) {
    OverlayDialog(
        show = show,
        title = title,
        onDismissRequest = onDismissRequest,
        content = {
            var value by remember(show, initialValue) { mutableStateOf(initialValue) }
            TextField(
                value = value,
                onValueChange = { value = it },
                modifier = Modifier.padding(bottom = 20.dp),
                label = stringResource(R.string.shell_scripts_name_hint),
                maxLines = 1
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                TextButton(
                    text = stringResource(android.R.string.cancel),
                    onClick = onDismissRequest,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(20.dp))
                TextButton(
                    text = stringResource(android.R.string.ok),
                    onClick = { value.trim().takeIf { it.isNotEmpty() }?.let(onConfirm) },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.textButtonColorsPrimary()
                )
            }
        }
    )
}
