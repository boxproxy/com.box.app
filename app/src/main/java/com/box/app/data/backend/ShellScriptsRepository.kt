package com.box.app.data.backend

import android.content.Context
import android.util.Base64
import com.box.app.AppApplication
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.nio.charset.Charset

object ShellScriptsRepository {
    private const val SCRIPTS_DIR_NAME = "scripts"
    private const val PREFS_NAME = "shell_scripts"
    private const val PRE_START_SCRIPT_KEY = "pre_start_script"
    private const val POST_STOP_SCRIPT_KEY = "post_stop_script"
    private const val MAX_SCRIPT_BYTES = 1_024 * 1_024
    private const val DEFAULT_TIMEOUT_MS = 30_000L

    data class Result<T>(
        val data: T? = null,
        val error: String? = null
    )

    data class Script(
        val name: String,
        val relativePath: String,
        val sizeBytes: Long,
        val lastRun: LastRun?
    )

    data class LifecycleScripts(
        val preStartScript: String? = null,
        val postStopScript: String? = null
    )

    data class EnvironmentVariable(
        val name: String,
        val value: String
    )

    enum class Event(val value: String) {
        Manual("manual"),
        PreStart("pre-start"),
        PostStop("post-stop")
    }

    data class Execution(
        val scriptName: String,
        val event: Event,
        val stdout: String,
        val stderr: String,
        val exitCode: Int,
        val durationMs: Long
    ) {
        val isSuccess: Boolean
            get() = exitCode == 0
    }

    data class LastRun(
        val atMillis: Long,
        val exitCode: Int
    )

    val scriptsRelativePath: String
        get() = SCRIPTS_DIR_NAME

    private val scriptsDir: File
        get() = File(BoxRuntimeRepository.paths().homeDir, SCRIPTS_DIR_NAME)

    private val preferences
        get() = AppApplication.appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    suspend fun listScripts(): Result<List<Script>> = withContext(Dispatchers.IO) {
        ensureScriptsDir()
        val files = scriptsDir.listFiles()
            ?.asSequence()
            ?.filter { it.isFile && it.name.endsWith(".sh", ignoreCase = true) }
            ?.map { file ->
                Script(
                    name = file.name,
                    relativePath = relativePath(file.name),
                    sizeBytes = file.length(),
                    lastRun = loadLastRun(file.name)
                )
            }
            ?.sortedBy { it.name.lowercase() }
            ?.toList()
            ?: emptyList()
        Result(data = files)
    }

    suspend fun createScript(rawName: String): Result<Script> = withContext(Dispatchers.IO) {
        val name = normalizeScriptName(rawName) ?: return@withContext Result(error = "Invalid script name")
        ensureScriptsDir()
        val target = File(scriptsDir, name)
        if (target.exists()) return@withContext Result(error = "A script with this name already exists")

        runCatching {
            target.writeText("", Charsets.UTF_8)
        }.fold(
            onSuccess = {
                Result(
                    data = Script(
                        name = name,
                        relativePath = relativePath(name),
                        sizeBytes = target.length(),
                        lastRun = null
                    )
                )
            },
            onFailure = { Result(error = it.message ?: "Failed to create script") }
        )
    }

    suspend fun importScript(rawName: String, content: ByteArray): Result<Script> = withContext(Dispatchers.IO) {
        val name = normalizeScriptName(rawName) ?: return@withContext Result(error = "Only .sh files are supported")
        if (content.size > MAX_SCRIPT_BYTES) return@withContext Result(error = "Script is too large")
        if (content.any { it == 0.toByte() }) return@withContext Result(error = "Binary files cannot be imported")

        ensureScriptsDir()
        val target = File(scriptsDir, name)
        if (target.exists()) return@withContext Result(error = "A script with this name already exists")
        runCatching {
            target.outputStream().use { it.write(content) }
        }.fold(
            onSuccess = {
                Result(
                    data = Script(
                        name = name,
                        relativePath = relativePath(name),
                        sizeBytes = target.length(),
                        lastRun = loadLastRun(name)
                    )
                )
            },
            onFailure = { Result(error = it.message ?: "Failed to import script") }
        )
    }

    suspend fun exportScript(rawName: String): Result<ByteArray> = withContext(Dispatchers.IO) {
        val file = resolveScript(rawName) ?: return@withContext Result(error = "Script was not found")
        runCatching { file.readBytes() }
            .fold(
                onSuccess = { Result(data = it) },
                onFailure = { Result(error = it.message ?: "Failed to export script") }
            )
    }

    suspend fun renameScript(rawName: String, rawNewName: String): Result<Script> = withContext(Dispatchers.IO) {
        val source = resolveScript(rawName) ?: return@withContext Result(error = "Script was not found")
        val newName = normalizeScriptName(rawNewName) ?: return@withContext Result(error = "Invalid script name")
        val target = File(scriptsDir, newName)
        if (source.name != newName && target.exists()) {
            return@withContext Result(error = "A script with this name already exists")
        }
        if (source.name != newName && !source.renameTo(target)) {
            return@withContext Result(error = "Failed to rename script")
        }

        if (source.name != newName) {
            updateLifecycleReferences(source.name, newName)
            moveLastRun(source.name, newName)
        }
        Result(
            data = Script(
                name = newName,
                relativePath = relativePath(newName),
                sizeBytes = target.length(),
                lastRun = loadLastRun(newName)
            )
        )
    }

    suspend fun deleteScript(rawName: String): Result<Unit> = withContext(Dispatchers.IO) {
        val file = resolveScript(rawName) ?: return@withContext Result(error = "Script was not found")
        if (!file.delete()) return@withContext Result(error = "Failed to delete script")
        updateLifecycleReferences(file.name, null)
        clearLastRun(file.name)
        Result(data = Unit)
    }

    fun loadLifecycleScripts(): LifecycleScripts {
        val rawPreStart = preferences.getString(PRE_START_SCRIPT_KEY, null)
        val rawPostStop = preferences.getString(POST_STOP_SCRIPT_KEY, null)
        val preStart = rawPreStart.takeIf(::scriptExists)
        val postStop = rawPostStop.takeIf(::scriptExists)
        if ((rawPreStart != null && preStart == null) || (rawPostStop != null && postStop == null)) {
            preferences.edit().apply {
                if (rawPreStart != null && preStart == null) remove(PRE_START_SCRIPT_KEY)
                if (rawPostStop != null && postStop == null) remove(POST_STOP_SCRIPT_KEY)
            }.apply()
        }
        return LifecycleScripts(preStartScript = preStart, postStopScript = postStop)
    }

    fun setPreStartScript(scriptName: String?): Result<Unit> = setLifecycleScript(
        preferenceKey = PRE_START_SCRIPT_KEY,
        scriptName = scriptName
    )

    fun setPostStopScript(scriptName: String?): Result<Unit> = setLifecycleScript(
        preferenceKey = POST_STOP_SCRIPT_KEY,
        scriptName = scriptName
    )

    suspend fun runScript(
        rawName: String,
        event: Event = Event.Manual,
        timeoutMs: Long = DEFAULT_TIMEOUT_MS
    ): Result<Execution> = withContext(Dispatchers.IO) {
        val script = resolveScript(rawName) ?: return@withContext Result(error = "Script was not found")
        val profile = BoxRuntimeRepository.loadProfile()
        val command = buildExecutionCommand(script, event, profile)
        val startedAt = System.currentTimeMillis()
        val result = RootShellExecutor.executeIsolated(command, timeoutMs)
        val execution = Execution(
            scriptName = script.name,
            event = event,
            stdout = result.stdout,
            stderr = result.stderr,
            exitCode = result.exitCode,
            durationMs = (System.currentTimeMillis() - startedAt).coerceAtLeast(0L)
        )
        saveLastRun(execution)
        Result(data = execution)
    }

    suspend fun runPreStartScript(): Result<Execution>? {
        val scriptName = loadLifecycleScripts().preStartScript ?: return null
        return runScript(scriptName, Event.PreStart)
    }

    suspend fun runPostStopScript(): Result<Execution>? {
        val scriptName = loadLifecycleScripts().postStopScript ?: return null
        return runScript(scriptName, Event.PostStop)
    }

    fun environmentVariables(event: Event): List<EnvironmentVariable> {
        val profile = BoxRuntimeRepository.loadProfile()
        return environmentVariables(event, profile)
    }

    fun relativePath(name: String): String = "$SCRIPTS_DIR_NAME/$name"

    private fun ensureScriptsDir() {
        BoxRuntimeRepository.ensureDirs()
        scriptsDir.mkdirs()
    }

    private fun resolveScript(rawName: String): File? {
        val name = normalizeScriptName(rawName) ?: return null
        val target = File(scriptsDir, name)
        return target.takeIf { it.isFile && it.parentFile == scriptsDir }
    }

    private fun scriptExists(rawName: String?): Boolean {
        val name = rawName ?: return false
        return resolveScript(name) != null
    }

    private fun normalizeScriptName(rawName: String): String? {
        val name = rawName.trim()
        if (!name.endsWith(".sh", ignoreCase = true)) return null
        if (!SCRIPT_NAME_PATTERN.matches(name)) return null
        return name
    }

    private fun setLifecycleScript(preferenceKey: String, scriptName: String?): Result<Unit> {
        if (scriptName != null && !scriptExists(scriptName)) {
            return Result(error = "Script was not found")
        }
        preferences.edit().apply {
            if (scriptName == null) remove(preferenceKey) else putString(preferenceKey, scriptName)
        }.apply()
        return Result(data = Unit)
    }

    private fun updateLifecycleReferences(oldName: String, newName: String?) {
        val preStart = preferences.getString(PRE_START_SCRIPT_KEY, null)
        val postStop = preferences.getString(POST_STOP_SCRIPT_KEY, null)
        preferences.edit().apply {
            if (preStart == oldName) {
                if (newName == null) remove(PRE_START_SCRIPT_KEY) else putString(PRE_START_SCRIPT_KEY, newName)
            }
            if (postStop == oldName) {
                if (newName == null) remove(POST_STOP_SCRIPT_KEY) else putString(POST_STOP_SCRIPT_KEY, newName)
            }
        }.apply()
    }

    private fun buildExecutionCommand(
        script: File,
        event: Event,
        profile: BoxRuntimeRepository.Profile
    ): String {
        return buildString {
            environmentVariables(event, profile).forEach { variable ->
                appendLine("export ${variable.name}=${BoxRuntimeRepository.shQuote(variable.value)}")
            }
            appendLine("cd ${BoxRuntimeRepository.shQuote(scriptsDir.absolutePath)}")
            append("/system/bin/sh ${BoxRuntimeRepository.shQuote(script.absolutePath)}")
        }
    }

    private fun environmentVariables(
        event: Event,
        profile: BoxRuntimeRepository.Profile
    ): List<EnvironmentVariable> {
        val paths = BoxRuntimeRepository.paths()
        val configName = profile.configName.trim()
        val configPath = configName.takeIf { it.isNotEmpty() }
            ?.let { paths.configFile(profile.coreName, it).absolutePath }
            .orEmpty()
        return listOf(
            EnvironmentVariable("BOX_EVENT", event.value),
            EnvironmentVariable("BOX_HOME", paths.homeDir.absolutePath),
            EnvironmentVariable("BOX_CORE", profile.coreName),
            EnvironmentVariable("BOX_CORE_PATH", paths.coreFile(profile.coreName).absolutePath),
            EnvironmentVariable("BOX_CONFIG", profile.configName),
            EnvironmentVariable("BOX_CONFIG_PATH", configPath),
            EnvironmentVariable("BOX_STARTUP_CONFIG_PATH", paths.startupConfigFile.absolutePath),
            EnvironmentVariable("BOX_MODE", profile.mode),
            EnvironmentVariable("BOX_PROXY_MODE", profile.proxyMode),
            EnvironmentVariable("BOX_SCRIPTS_DIR", scriptsDir.absolutePath),
            EnvironmentVariable("BOX_RUN_DIR", paths.runDir.absolutePath),
            EnvironmentVariable("BOX_STATE_DIR", paths.stateDir.absolutePath)
        )
    }

    private fun loadLastRun(scriptName: String): LastRun? {
        val encoded = scriptKey(scriptName)
        val atMillis = preferences.getLong("${encoded}_at", 0L)
        if (atMillis <= 0L) return null
        return LastRun(
            atMillis = atMillis,
            exitCode = preferences.getInt("${encoded}_code", -1)
        )
    }

    private fun saveLastRun(execution: Execution) {
        val encoded = scriptKey(execution.scriptName)
        preferences.edit()
            .putLong("${encoded}_at", System.currentTimeMillis())
            .putInt("${encoded}_code", execution.exitCode)
            .apply()
    }

    private fun moveLastRun(oldName: String, newName: String) {
        val oldKey = scriptKey(oldName)
        val newKey = scriptKey(newName)
        val lastRun = loadLastRun(oldName)
        preferences.edit().apply {
            if (lastRun != null) {
                putLong("${newKey}_at", lastRun.atMillis)
                putInt("${newKey}_code", lastRun.exitCode)
            }
            remove("${oldKey}_at")
            remove("${oldKey}_code")
        }.apply()
    }

    private fun clearLastRun(scriptName: String) {
        val encoded = scriptKey(scriptName)
        preferences.edit()
            .remove("${encoded}_at")
            .remove("${encoded}_code")
            .apply()
    }

    private fun scriptKey(name: String): String {
        val encoded = Base64.encodeToString(name.toByteArray(Charset.forName("UTF-8")), Base64.NO_WRAP or Base64.URL_SAFE)
        return "script_$encoded"
    }

    private val SCRIPT_NAME_PATTERN = Regex("[A-Za-z0-9][A-Za-z0-9._ -]*\\.sh", RegexOption.IGNORE_CASE)

}
