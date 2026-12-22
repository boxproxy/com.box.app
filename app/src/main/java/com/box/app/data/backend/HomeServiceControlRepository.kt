package com.box.app.data.backend

import com.box.app.AppApplication
import com.box.app.R
import com.box.app.notification.BoxNotificationController
import com.box.app.tile.BoxServiceTileSync
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.concurrent.TimeUnit

object HomeServiceControlRepository {
    private const val START_SERVICE_TIMEOUT_MS = 45_000L
    private const val STOP_SERVICE_TIMEOUT_MS = 20_000L
    private const val DEFAULT_STATUS_WAIT_ATTEMPTS = 8
    private const val STOP_STATUS_WAIT_ATTEMPTS = 30
    private const val STATUS_POLL_INTERVAL_MS = 400L

    data class Result(
        val isSuccess: Boolean,
        val output: String
    )

    private val okHttpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(5, TimeUnit.SECONDS)
            .readTimeout(5, TimeUnit.SECONDS)
            .callTimeout(6, TimeUnit.SECONDS)
            .followRedirects(true)
            .build()
    }

    suspend fun startService(): Result = withContext(Dispatchers.IO) {
        val result = executeBoxctl("up", START_SERVICE_TIMEOUT_MS)
        val running = waitForServiceState(targetRunning = true)
        BoxServiceTileSync.requestUpdate()
        BoxNotificationController.syncToCurrentState(
            context = AppApplication.appContext,
            waitForRunning = false
        )
        BoxRuntimeRepository.startNetworkMonitorIfRequired()
        Result(
            isSuccess = running,
            output = if (running) "" else summarizeActionFailure(
                text(R.string.home_action_start),
                result.output
            )
        )
    }

    suspend fun stopService(): Result = withContext(Dispatchers.IO) {
        val result = executeBoxctl("down", STOP_SERVICE_TIMEOUT_MS)
        val stopped = waitForServiceState(
            targetRunning = false,
            maxAttempts = STOP_STATUS_WAIT_ATTEMPTS
        )
        val postStopScript = if (stopped) ShellScriptsRepository.runPostStopScript() else null
        val postStopError = lifecycleScriptFailure(postStopScript)
        BoxServiceTileSync.requestUpdate()
        BoxNotificationController.syncToCurrentState(
            context = AppApplication.appContext,
            waitForRunning = false
        )
        BoxRuntimeRepository.stopNetworkMonitor()
        Result(
            isSuccess = stopped && postStopError == null,
            output = when {
                !stopped -> summarizeActionFailure(text(R.string.home_action_stop), result.output)
                postStopError != null -> postStopError
                else -> ""
            }
        )
    }

    suspend fun restartService(): Result = withContext(Dispatchers.IO) {
        val stopResult = executeBoxctl("down", STOP_SERVICE_TIMEOUT_MS)
        val stopped = waitForServiceState(
            targetRunning = false,
            maxAttempts = STOP_STATUS_WAIT_ATTEMPTS
        )
        val postStopScript = if (stopped) ShellScriptsRepository.runPostStopScript() else null
        val postStopError = lifecycleScriptFailure(postStopScript)

        if (!stopped || postStopError != null) {
            BoxServiceTileSync.requestUpdate()
            BoxNotificationController.syncToCurrentState(
                context = AppApplication.appContext,
                waitForRunning = false
            )
            BoxRuntimeRepository.stopNetworkMonitor()
            return@withContext Result(
                isSuccess = false,
                output = when {
                    !stopped -> summarizeActionFailure(text(R.string.home_action_restart), stopResult.output)
                    else -> postStopError.orEmpty()
                }
            )
        }

        val startResult = executeBoxctl("up", START_SERVICE_TIMEOUT_MS)
        val running = waitForServiceState(targetRunning = true)
        BoxServiceTileSync.requestUpdate()
        BoxNotificationController.syncToCurrentState(
            context = AppApplication.appContext,
            waitForRunning = false
        )
        BoxRuntimeRepository.startNetworkMonitorIfRequired()
        Result(
            isSuccess = running,
            output = if (running) "" else summarizeActionFailure(
                text(R.string.home_action_restart),
                startResult.output
            )
        )
    }

    suspend fun reloadService(): Result = withContext(Dispatchers.IO) {
        val config = try {
            ClashApiClient.loadConfig(forceRefresh = true).data
        } catch (e: Exception) {
            return@withContext Result(
                isSuccess = false,
                output = e.message ?: text(R.string.home_service_reload_config_failed)
            )
        } ?: return@withContext Result(
            isSuccess = false,
            output = text(R.string.home_service_reload_config_failed)
        )

        val host = formatHttpHost(config.host)
        val requestBuilder = Request.Builder()
            .url("http://$host:${config.port}/configs?force=true")
            .put("{}".toRequestBody("application/json; charset=utf-8".toMediaType()))
        if (!config.secret.isNullOrBlank()) {
            requestBuilder.header("Authorization", "Bearer ${config.secret}")
        }

        return@withContext try {
            okHttpClient.newCall(requestBuilder.build()).execute().use { response ->
                val body = response.body.string().trim()
                BoxServiceTileSync.requestUpdate()
                BoxNotificationController.syncToCurrentState(
                    context = AppApplication.appContext,
                    waitForRunning = response.isSuccessful
                )
                BoxRuntimeRepository.syncNetworkMonitor()
                Result(
                    isSuccess = response.isSuccessful,
                    output = if (response.isSuccessful) {
                        body.ifBlank { text(R.string.home_service_reload_default_response) }
                    } else {
                        body.ifBlank {
                            response.message.ifBlank {
                                text(R.string.home_service_http_status, response.code)
                            }
                        }
                    }
                )
            }
        } catch (e: Exception) {
            Result(
                isSuccess = false,
                output = e.message ?: text(R.string.home_service_reload_request_failed)
            )
        }
    }

    private suspend fun executeBoxctl(action: String, timeoutMs: Long): Result {
        val boxctl = BoxRuntimeRepository.prepareBoxctl()
        if (boxctl.data == null) {
            return Result(
                isSuccess = false,
                output = boxctl.error ?: text(R.string.runtime_boxctl_unavailable)
            )
        }
        BoxRuntimeRepository.loadProfile()
        val paths = BoxRuntimeRepository.paths()
        val profile = BoxRuntimeRepository.loadProfile()
        val coreFile = paths.coreFile(profile.coreName)
        val configName = profile.configName.trim()
        if (!coreFile.exists()) {
            return Result(
                isSuccess = false,
                output = text(R.string.runtime_core_not_detected, coreFile.absolutePath)
            )
        }
        if (action == "up" || action == "restart") {
            if (configName.isBlank()) {
                return Result(
                    isSuccess = false,
                    output = text(R.string.runtime_config_not_selected)
                )
            }
            val configFile = paths.configFile(profile.coreName, configName)
            if (!configFile.isFile) {
                return Result(
                    isSuccess = false,
                    output = text(R.string.runtime_config_not_detected, configFile.absolutePath)
                )
            }

            val preStartScript = ShellScriptsRepository.runPreStartScript()
            if (preStartScript?.data?.isSuccess == false) {
                return Result(isSuccess = false, output = scriptFailureOutput(preStartScript.data))
            }
            if (preStartScript?.error != null) {
                return Result(isSuccess = false, output = preStartScript.error)
            }
        }
        val result = RootShellExecutor.execute(
            BoxRuntimeRepository.command(action),
            timeoutMs = timeoutMs
        )
        return Result(
            isSuccess = result.isSuccess,
            output = result.stderr.ifBlank { result.stdout }.trim()
        )
    }

    private suspend fun waitForServiceState(
        targetRunning: Boolean,
        maxAttempts: Int = DEFAULT_STATUS_WAIT_ATTEMPTS
    ): Boolean {
        repeat(maxAttempts) { attempt ->
            val running = BoxServiceStatusReader.loadServiceStatus().data?.isRunning
            if (running == targetRunning) {
                return true
            }
            if (attempt < maxAttempts - 1) {
                kotlinx.coroutines.delay(STATUS_POLL_INTERVAL_MS)
            }
        }
        return false
    }

    private fun summarizeActionFailure(action: String, rawOutput: String): String {
        val lines = rawOutput.lineSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .toList()
        val ignoredPrefixes = stringArray(R.array.home_service_failure_ignored_prefixes)
        val detail = lines.asReversed().firstOrNull { line ->
            ignoredPrefixes.none { prefix -> line.startsWith(prefix) }
        }
        return if (detail.isNullOrBlank()) {
            text(R.string.home_service_action_failed_for_action, action)
        } else {
            text(R.string.home_service_action_failed_for_action_with_detail, action, detail)
        }
    }

    private fun scriptFailureOutput(execution: ShellScriptsRepository.Execution): String {
        return execution.stderr.ifBlank { execution.stdout }
            .ifBlank { "${execution.scriptName} exited with ${execution.exitCode}" }
    }

    private fun lifecycleScriptFailure(
        result: ShellScriptsRepository.Result<ShellScriptsRepository.Execution>?
    ): String? {
        val execution = result?.data
        return when {
            execution != null && !execution.isSuccess -> scriptFailureOutput(execution)
            result?.error != null -> result.error
            else -> null
        }
    }

    private fun text(resId: Int, vararg args: Any): String {
        return AppApplication.appContext.getString(resId, *args)
    }

    private fun stringArray(resId: Int): Array<String> {
        return AppApplication.appContext.resources.getStringArray(resId)
    }
}
