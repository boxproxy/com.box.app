package com.box.app.ui.screen.tools

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import com.box.app.data.backend.ShellScriptsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

@Stable
class ShellScriptsState internal constructor(
    private val scope: CoroutineScope
) {
    var scripts by mutableStateOf<List<ShellScriptsRepository.Script>>(emptyList())
        private set
    var lifecycleScripts by mutableStateOf(ShellScriptsRepository.LifecycleScripts())
        private set
    var isLoading by mutableStateOf(true)
        private set
    var runningScriptName by mutableStateOf<String?>(null)
        private set
    var lastExecution by mutableStateOf<ShellScriptsRepository.Execution?>(null)
        private set

    fun load() {
        scope.launch {
            isLoading = true
            val result = ShellScriptsRepository.listScripts()
            scripts = result.data.orEmpty()
            lifecycleScripts = ShellScriptsRepository.loadLifecycleScripts()
            isLoading = false
        }
    }

    fun create(name: String, onComplete: (ShellScriptsRepository.Result<ShellScriptsRepository.Script>) -> Unit) {
        scope.launch {
            val result = ShellScriptsRepository.createScript(name)
            if (result.data != null) load()
            onComplete(result)
        }
    }

    fun import(name: String, content: ByteArray, onComplete: (ShellScriptsRepository.Result<ShellScriptsRepository.Script>) -> Unit) {
        scope.launch {
            val result = ShellScriptsRepository.importScript(name, content)
            if (result.data != null) load()
            onComplete(result)
        }
    }

    fun export(script: ShellScriptsRepository.Script, onComplete: (ShellScriptsRepository.Result<ByteArray>) -> Unit) {
        scope.launch {
            onComplete(ShellScriptsRepository.exportScript(script.name))
        }
    }

    fun rename(script: ShellScriptsRepository.Script, newName: String, onComplete: (ShellScriptsRepository.Result<ShellScriptsRepository.Script>) -> Unit) {
        scope.launch {
            val result = ShellScriptsRepository.renameScript(script.name, newName)
            if (result.data != null) load()
            onComplete(result)
        }
    }

    fun delete(script: ShellScriptsRepository.Script, onComplete: (ShellScriptsRepository.Result<Unit>) -> Unit) {
        scope.launch {
            val result = ShellScriptsRepository.deleteScript(script.name)
            if (result.data != null) load()
            onComplete(result)
        }
    }

    fun setPreStart(scriptName: String?) {
        ShellScriptsRepository.setPreStartScript(scriptName)
        lifecycleScripts = ShellScriptsRepository.loadLifecycleScripts()
    }

    fun setPostStop(scriptName: String?) {
        ShellScriptsRepository.setPostStopScript(scriptName)
        lifecycleScripts = ShellScriptsRepository.loadLifecycleScripts()
    }

    fun environmentVariables(event: ShellScriptsRepository.Event): List<ShellScriptsRepository.EnvironmentVariable> {
        return ShellScriptsRepository.environmentVariables(event)
    }

    fun run(script: ShellScriptsRepository.Script, onComplete: (ShellScriptsRepository.Result<ShellScriptsRepository.Execution>) -> Unit) {
        scope.launch {
            runningScriptName = script.name
            val result = ShellScriptsRepository.runScript(script.name)
            lastExecution = result.data
            runningScriptName = null
            load()
            onComplete(result)
        }
    }
}

@Composable
fun rememberShellScriptsState(): ShellScriptsState {
    val scope = rememberCoroutineScope()
    val state = androidx.compose.runtime.remember { ShellScriptsState(scope) }
    LaunchedEffect(state) {
        state.load()
    }
    return state
}
