package com.box.app.ui.screen.tools.material

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeFlexibleTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.box.app.R
import com.box.app.data.backend.ShellScriptsRepository
import com.box.app.ui.component.material.MaterialExpressiveActionDropdownMenuItem
import com.box.app.ui.component.material.MaterialExpressiveDropdownMenu as DropdownMenu
import com.box.app.ui.component.material.MaterialExpressiveDropdownMenuGroup
import com.box.app.ui.component.material.MaterialSegmentedGroup
import com.box.app.ui.component.material.MaterialSegmentedDropdownItem
import com.box.app.ui.component.material.MaterialSegmentedItem
import com.box.app.ui.component.material.materialMonetBlurSource
import com.box.app.ui.component.material.materialMonetPageContainerColor
import com.box.app.ui.component.material.materialMonetTopAppBarBlur
import com.box.app.ui.component.material.materialMonetTopAppBarColors
import com.box.app.ui.screen.tools.moduleFileNameFromUri
import com.box.app.ui.screen.tools.rememberShellScriptsState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ShellScriptsMaterialScreen(
    onBack: () -> Unit,
    onOpenScript: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val state = rememberShellScriptsState()
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(rememberTopAppBarState())
    val layoutDirection = LocalLayoutDirection.current
    var showActionsMenu by rememberSaveable { mutableStateOf(false) }
    var showCreateDialog by rememberSaveable { mutableStateOf(false) }
    var showEnvironmentDialog by rememberSaveable { mutableStateOf(false) }
    var selectedForMenu by remember { mutableStateOf<ShellScriptsRepository.Script?>(null) }
    var renameScript by remember { mutableStateOf<ShellScriptsRepository.Script?>(null) }
    var deleteScript by remember { mutableStateOf<ShellScriptsRepository.Script?>(null) }
    var exportScript by remember { mutableStateOf<ShellScriptsRepository.Script?>(null) }
    var preStartMenuExpanded by remember { mutableStateOf(false) }
    var postStopMenuExpanded by remember { mutableStateOf(false) }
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
                            if (result.data != null) {
                                toast(context.getString(R.string.module_files_import_success))
                            } else {
                                toast(result.error ?: context.getString(R.string.module_files_import_failed))
                            }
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
            .background(materialMonetPageContainerColor()),
        containerColor = materialMonetPageContainerColor(),
        topBar = {
            LargeFlexibleTopAppBar(
                modifier = Modifier.materialMonetTopAppBarBlur(),
                title = { Text(stringResource(R.string.tools_shell_scripts_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.back)
                        )
                    }
                },
                actions = {
                    Box {
                        DropdownMenu(
                            expanded = showActionsMenu,
                            onDismissRequest = { showActionsMenu = false }
                        ) {
                            MaterialExpressiveDropdownMenuGroup {
                                val actions = listOf(
                                    stringResource(R.string.shell_scripts_new) to {
                                        showActionsMenu = false
                                        showCreateDialog = true
                                    },
                                    stringResource(R.string.shell_scripts_import) to {
                                        showActionsMenu = false
                                        importLauncher.launch(arrayOf("text/x-shellscript", "text/plain", "*/*"))
                                    }
                                )
                                actions.forEachIndexed { index, (label, action) ->
                                    MaterialExpressiveActionDropdownMenuItem(
                                        itemIndex = index,
                                        itemCount = actions.size,
                                        text = { Text(label) },
                                        onClick = action
                                    )
                                }
                            }
                        }
                        IconButton(onClick = { showActionsMenu = true }) {
                            Icon(
                                imageVector = Icons.Rounded.MoreVert,
                                contentDescription = null
                            )
                        }
                    }
                },
                colors = materialMonetTopAppBarColors(),
                scrollBehavior = scrollBehavior,
                windowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)
            )
        }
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
                            top = paddingValues.calculateTopPadding() + 8.dp,
                            end = paddingValues.calculateEndPadding(layoutDirection) + 16.dp,
                            bottom = paddingValues.calculateBottomPadding() + 16.dp
                        )
                    ),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                MaterialSegmentedGroup(
                    modifier = Modifier.fillMaxWidth(),
                    content = listOf(
                        {
                            ShellScriptsMaterialLifecycleMenuItem(
                                title = stringResource(R.string.shell_scripts_pre_start),
                                selectedScript = state.lifecycleScripts.preStartScript,
                                expanded = preStartMenuExpanded,
                                onExpandedChange = { preStartMenuExpanded = it },
                                scripts = state.scripts,
                                onScriptSelected = { scriptName ->
                                    state.setPreStart(scriptName)
                                    preStartMenuExpanded = false
                                }
                            )
                        },
                        {
                            ShellScriptsMaterialLifecycleMenuItem(
                                title = stringResource(R.string.shell_scripts_post_stop),
                                selectedScript = state.lifecycleScripts.postStopScript,
                                expanded = postStopMenuExpanded,
                                onExpandedChange = { postStopMenuExpanded = it },
                                scripts = state.scripts,
                                onScriptSelected = { scriptName ->
                                    state.setPostStop(scriptName)
                                    postStopMenuExpanded = false
                                }
                            )
                        },
                        {
                            MaterialSegmentedItem(
                                modifier = Modifier.fillMaxWidth(),
                                onClick = { showEnvironmentDialog = true },
                                headlineContent = {
                                    Text(stringResource(R.string.shell_scripts_environment))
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

                if (!state.isLoading && state.scripts.isEmpty()) {
                    Text(
                        text = stringResource(R.string.shell_scripts_empty),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 16.dp)
                    )
                }

                if (state.scripts.isNotEmpty()) {
                    MaterialSegmentedGroup(
                        modifier = Modifier.fillMaxWidth(),
                        content = state.scripts.map { script ->
                            {
                                ShellScriptsMaterialItem(
                                    script = script,
                                    isRunning = state.runningScriptName == script.name,
                                    onClick = { onOpenScript(script.relativePath) },
                                    onLongClick = { selectedForMenu = script },
                                    menuExpanded = selectedForMenu == script,
                                    onDismissMenu = { selectedForMenu = null },
                                    onRun = {
                                        state.run(script) { result ->
                                            if (result.data != null) {
                                                executionResult = result.data
                                            } else {
                                                toast(result.error ?: context.getString(R.string.shell_scripts_no_output))
                                            }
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
                    )
                }
            }
        }
    }

    if (showCreateDialog) {
        ShellScriptsMaterialNameDialog(
            title = stringResource(R.string.shell_scripts_new_title),
            initialName = "",
            onDismiss = { showCreateDialog = false },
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
    }

    renameScript?.let { script ->
        ShellScriptsMaterialNameDialog(
            title = stringResource(R.string.module_files_rename_title),
            initialName = script.name,
            onDismiss = { renameScript = null },
            onConfirm = { name ->
                state.rename(script, name) { result ->
                    if (result.data != null) {
                        renameScript = null
                    } else {
                        toast(result.error ?: context.getString(R.string.common_save_failed))
                    }
                }
            }
        )
    }

    deleteScript?.let { script ->
        AlertDialog(
            onDismissRequest = { deleteScript = null },
            title = { Text(stringResource(R.string.shell_scripts_delete_title)) },
            text = { Text(stringResource(R.string.shell_scripts_delete_message, script.name)) },
            confirmButton = {
                TextButton(onClick = {
                    state.delete(script) { result ->
                        if (result.data == null) toast(result.error ?: context.getString(R.string.common_delete_failed))
                    }
                    deleteScript = null
                }) {
                    Text(stringResource(R.string.module_files_delete), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteScript = null }) { Text(stringResource(android.R.string.cancel)) }
            }
        )
    }

    executionResult?.let { execution ->
        AlertDialog(
            onDismissRequest = { executionResult = null },
            title = { Text(stringResource(R.string.shell_scripts_result)) },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(execution.scriptName, style = MaterialTheme.typography.titleSmall)
                    Text(stringResource(R.string.shell_scripts_exit_code, execution.exitCode))
                    Text(stringResource(R.string.shell_scripts_duration, execution.durationMs))
                    if (execution.stdout.isNotBlank()) {
                        Text(stringResource(R.string.shell_scripts_stdout), style = MaterialTheme.typography.labelLarge)
                        SelectionContainer { Text(execution.stdout, fontFamily = FontFamily.Monospace) }
                    }
                    if (execution.stderr.isNotBlank()) {
                        Text(stringResource(R.string.shell_scripts_stderr), style = MaterialTheme.typography.labelLarge)
                        SelectionContainer { Text(execution.stderr, fontFamily = FontFamily.Monospace) }
                    }
                    if (execution.stdout.isBlank() && execution.stderr.isBlank()) {
                        Text(stringResource(R.string.shell_scripts_no_output))
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { executionResult = null }) { Text(stringResource(android.R.string.ok)) }
            }
        )
    }

    if (showEnvironmentDialog) {
        ShellScriptsMaterialEnvironmentDialog(
            environmentVariables = state::environmentVariables,
            onDismissRequest = { showEnvironmentDialog = false }
        )
    }
}

@Composable
private fun ShellScriptsMaterialLifecycleMenuItem(
    title: String,
    selectedScript: String?,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    scripts: List<ShellScriptsRepository.Script>,
    onScriptSelected: (String?) -> Unit
) {
    MaterialSegmentedDropdownItem(
        title = title,
        selectedText = selectedScript ?: stringResource(R.string.shell_scripts_not_set),
        expanded = expanded,
        onExpandedChange = onExpandedChange
    ) {
        com.box.app.ui.component.material.MaterialExpressiveDropdownMenuGroup {
            val options = listOf<String?>(null) + scripts.map { it.name }
            options.forEachIndexed { index, scriptName ->
                com.box.app.ui.component.material.MaterialExpressiveSelectableDropdownMenuItem(
                    selected = selectedScript == scriptName,
                    itemIndex = index,
                    itemCount = options.size,
                    text = {
                        Text(scriptName ?: stringResource(R.string.shell_scripts_clear))
                    },
                    onClick = { onScriptSelected(scriptName) }
                )
            }
        }
    }
}

@Composable
internal fun ShellScriptsMaterialEnvironmentDialog(
    environmentVariables: (ShellScriptsRepository.Event) -> List<ShellScriptsRepository.EnvironmentVariable>,
    onDismissRequest: () -> Unit
) {
    val context = LocalContext.current
    val copiedText = stringResource(R.string.common_copied_to_clipboard)
    val events = ShellScriptsRepository.Event.entries
    var selectedEventIndex by rememberSaveable { mutableStateOf(0) }
    var eventMenuExpanded by remember { mutableStateOf(false) }
    val selectedEvent = events[selectedEventIndex]
    val variables = environmentVariables(selectedEvent)
    val eventLabels = events.map { event ->
        when (event) {
            ShellScriptsRepository.Event.Manual -> stringResource(R.string.shell_scripts_manual_run)
            ShellScriptsRepository.Event.PreStart -> stringResource(R.string.shell_scripts_pre_start)
            ShellScriptsRepository.Event.PostStop -> stringResource(R.string.shell_scripts_post_stop)
        }
    }

    AlertDialog(
        onDismissRequest = onDismissRequest,
        title = { Text(stringResource(R.string.shell_scripts_environment)) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                MaterialSegmentedGroup(
                    modifier = Modifier.fillMaxWidth(),
                    content = listOf {
                        MaterialSegmentedDropdownItem(
                            title = stringResource(R.string.shell_scripts_environment_context),
                            selectedText = eventLabels[selectedEventIndex],
                            expanded = eventMenuExpanded,
                            onExpandedChange = { eventMenuExpanded = it }
                        ) {
                            MaterialExpressiveDropdownMenuGroup {
                                events.forEachIndexed { index, event ->
                                    com.box.app.ui.component.material.MaterialExpressiveSelectableDropdownMenuItem(
                                        selected = selectedEvent == event,
                                        itemIndex = index,
                                        itemCount = events.size,
                                        text = { Text(eventLabels[index]) },
                                        onClick = {
                                            selectedEventIndex = index
                                            eventMenuExpanded = false
                                        }
                                    )
                                }
                            }
                        }
                    }
                )
                MaterialSegmentedGroup(
                    modifier = Modifier.fillMaxWidth(),
                    content = variables.map { variable ->
                        {
                            val reference = "\$${variable.name}"
                            MaterialSegmentedItem(
                                modifier = Modifier.fillMaxWidth(),
                                onClick = {
                                    copyShellScriptReference(context, reference, copiedText)
                                },
                                headlineContent = {
                                    Text(
                                        text = reference,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                },
                                supportingContent = {
                                    Text(
                                        text = variable.value.ifBlank {
                                            context.getString(R.string.shell_scripts_not_set)
                                        },
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                trailingContent = {
                                    Icon(
                                        imageVector = Icons.Rounded.ContentCopy,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            )
                        }
                    }
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismissRequest) {
                Text(stringResource(android.R.string.ok))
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

@Composable
private fun ShellScriptsMaterialItem(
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
    Box(modifier = Modifier.fillMaxWidth()) {
        MaterialSegmentedItem(
            modifier = Modifier.fillMaxWidth(),
            onClick = onClick,
            onLongClick = onLongClick,
            leadingContent = {
                Icon(
                    imageVector = Icons.Rounded.Description,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            headlineContent = { Text(script.name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
            trailingContent = {
                IconButton(onClick = onRun, enabled = !isRunning) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = stringResource(R.string.shell_scripts_run),
                        tint = if (isRunning) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.primary
                    )
                }
            }
        )
        DropdownMenu(
            expanded = menuExpanded,
            onDismissRequest = onDismissMenu
        ) {
            MaterialExpressiveDropdownMenuGroup {
                val actions = listOf(
                    stringResource(R.string.shell_scripts_run) to onRun,
                    stringResource(R.string.shell_scripts_set_pre_start) to onSetPreStart,
                    stringResource(R.string.shell_scripts_set_post_stop) to onSetPostStop,
                    stringResource(R.string.module_files_rename) to onRename,
                    stringResource(R.string.module_files_export) to onExport,
                    stringResource(R.string.module_files_delete) to onDelete
                )
                actions.forEachIndexed { index, (label, action) ->
                    MaterialExpressiveActionDropdownMenuItem(
                        itemIndex = index,
                        itemCount = actions.size,
                        text = { Text(label) },
                        onClick = {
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
private fun ShellScriptsMaterialNameDialog(
    title: String,
    initialName: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var name by remember(initialName) { mutableStateOf(initialName) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                singleLine = true,
                label = { Text(stringResource(R.string.shell_scripts_name_hint)) }
            )
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(name) }, enabled = name.isNotBlank()) {
                Text(stringResource(android.R.string.ok))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(android.R.string.cancel)) }
        }
    )
}
