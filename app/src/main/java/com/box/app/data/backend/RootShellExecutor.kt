package com.box.app.data.backend

import com.box.app.R
import com.box.app.data.appText
import com.topjohnwu.superuser.Shell
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.util.concurrent.TimeUnit
import java.util.concurrent.TimeoutException

object RootShellExecutor {
    private const val DEFAULT_COMMAND_TIMEOUT_MS = 60_000L

    data class Result(
        val stdout: String,
        val stderr: String,
        val exitCode: Int
    ) {
        val isSuccess: Boolean
            get() = exitCode == 0
    }

    private data class ShellSession(
        val shell: Shell,
        val mutex: Mutex = Mutex(),
        var lastUsedAt: Long = System.currentTimeMillis(),
        var commandCount: Int = 0
    ) {
        fun isAlive(): Boolean = shell.isAlive

        fun touch() {
            lastUsedAt = System.currentTimeMillis()
            commandCount++
        }
    }

    private val sessions = mutableListOf<ShellSession>()
    private val sessionsMutex = Mutex()

    private const val MAX_SESSIONS = 2
    private const val SESSION_MAX_COMMANDS = 120
    private const val SESSION_IDLE_TIMEOUT_MS = 300_000L
    suspend fun warmUp(minSessions: Int = 1) = withContext(Dispatchers.IO) {
        val target = minSessions.coerceIn(1, MAX_SESSIONS)
        sessionsMutex.withLock {
            cleanupLocked()
            while (sessions.size < target) {
                val created = createSessionLocked() ?: break
                sessions += created
            }
        }
    }

    suspend fun isRootAvailable(): Boolean {
        val result = execute("id -u")
        return result.isSuccess && result.stdout.trim() == "0"
    }

    suspend fun isRootGrantedPassive(): Boolean = withContext(Dispatchers.IO) {
        if (Shell.isAppGrantedRoot() == true) {
            return@withContext true
        }
        sessionsMutex.withLock {
            cleanupLocked()
            sessions.any { it.isAlive() && it.shell.isRoot }
        }
    }

    suspend fun requestRootAccess(): Boolean {
        closeAll()
        return withContext(Dispatchers.IO) {
            val shell = createShell(timeoutSeconds = 60) ?: return@withContext false

            if (!shell.isAlive || !shell.isRoot) {
                runCatching { shell.close() }
                return@withContext false
            }

            val stdout = mutableListOf<String>()
            val stderr = mutableListOf<String>()
            val granted = runCatching {
                val result = shell
                    .newJob()
                    .add("id -u")
                    .to(stdout, stderr)
                    .enqueue()
                    .get(60_000L, TimeUnit.MILLISECONDS)
                result.code == 0 && stdout.joinToString("\n").trim() == "0"
            }.getOrDefault(false)

            if (granted) {
                sessionsMutex.withLock {
                    cleanupLocked()
                    sessions += ShellSession(shell)
                }
            } else {
                runCatching { shell.close() }
            }
            granted
        }
    }

    suspend fun execute(
        command: String,
        timeoutMs: Long = DEFAULT_COMMAND_TIMEOUT_MS
    ): Result = execute(listOf(command), timeoutMs)

    suspend fun execute(
        commands: List<String>,
        timeoutMs: Long = DEFAULT_COMMAND_TIMEOUT_MS
    ): Result = withContext(Dispatchers.IO) {
        require(commands.isNotEmpty()) { "commands must not be empty" }
        require(timeoutMs > 0L) { "timeoutMs must be positive" }

        var attempts = 0
        while (attempts < 8) {
            val session = acquireSession()
            if (session == null) {
                delay(
                    when (attempts) {
                        0, 1 -> 50L
                        2, 3 -> 100L
                        4, 5 -> 200L
                        else -> 400L
                    }
                )
                attempts++
                continue
            }

            return@withContext session.mutex.withLock {
                try {
                    session.touch()

                    val stdout = mutableListOf<String>()
                    val stderr = mutableListOf<String>()
                    val future = session.shell
                        .newJob()
                        .add(*commands.toTypedArray())
                        .to(stdout, stderr)
                        .enqueue()

                    val result = future.get(timeoutMs, TimeUnit.MILLISECONDS)
                    Result(
                        stdout = stdout.joinToString("\n"),
                        stderr = stderr.joinToString("\n"),
                        exitCode = result.code
                    )
                } catch (error: TimeoutException) {
                    invalidateSession(session)
                    Result(stdout = "", stderr = appText(R.string.runtime_root_shell_timeout), exitCode = -1)
                } catch (error: Exception) {
                    invalidateSession(session)
                    Result(
                        stdout = "",
                        stderr = error.message ?: appText(R.string.runtime_root_shell_error),
                        exitCode = -1
                    )
                }
            }
        }

        Result(stdout = "", stderr = appText(R.string.runtime_root_shell_unavailable), exitCode = -1)
    }

    /**
     * Runs a user-controlled task without occupying the shared runtime command pool.
     * Long-running scripts must not delay core control, status reads, or config updates.
     */
    suspend fun executeIsolated(
        command: String,
        timeoutMs: Long = DEFAULT_COMMAND_TIMEOUT_MS
    ): Result = withContext(Dispatchers.IO) {
        require(timeoutMs > 0L) { "timeoutMs must be positive" }

        val timeoutSeconds = ((timeoutMs + 999L) / 1_000L).coerceAtLeast(1L)
        val shell = createShell(timeoutSeconds) ?: return@withContext Result(
            stdout = "",
            stderr = appText(R.string.runtime_root_shell_unavailable),
            exitCode = -1
        )

        try {
            if (!shell.isAlive || !shell.isRoot) {
                return@withContext Result(
                    stdout = "",
                    stderr = appText(R.string.runtime_root_shell_unavailable),
                    exitCode = -1
                )
            }

            val stdout = mutableListOf<String>()
            val stderr = mutableListOf<String>()
            val result = shell
                .newJob()
                .add(command)
                .to(stdout, stderr)
                .enqueue()
                .get(timeoutMs, TimeUnit.MILLISECONDS)
            Result(
                stdout = stdout.joinToString("\n"),
                stderr = stderr.joinToString("\n"),
                exitCode = result.code
            )
        } catch (_: TimeoutException) {
            Result(stdout = "", stderr = appText(R.string.runtime_root_shell_timeout), exitCode = -1)
        } catch (error: Exception) {
            Result(
                stdout = "",
                stderr = error.message ?: appText(R.string.runtime_root_shell_error),
                exitCode = -1
            )
        } finally {
            runCatching { shell.close() }
        }
    }

    suspend fun closeAll() {
        sessionsMutex.withLock {
            sessions.forEach(::closeSession)
            sessions.clear()
        }
    }

    private suspend fun acquireSession(): ShellSession? = sessionsMutex.withLock {
        cleanupLocked()

        sessions
            .firstOrNull { it.isAlive() && !it.mutex.isLocked && it.commandCount < SESSION_MAX_COMMANDS }
            ?.let { return@withLock it }

        if (sessions.size >= MAX_SESSIONS) {
            return@withLock null
        }

        createSessionLocked()?.also { sessions += it }
    }

    private fun createSessionLocked(): ShellSession? {
        val shell = createShell(timeoutSeconds = 12) ?: return null

        if (!shell.isAlive || !shell.isRoot) {
            runCatching { shell.close() }
            return null
        }

        return ShellSession(shell)
    }

    private fun createShell(timeoutSeconds: Long): Shell? {
        return runCatching {
            Shell.Builder.create()
                .setFlags(Shell.FLAG_MOUNT_MASTER)
                .setTimeout(timeoutSeconds)
                .build()
        }.getOrNull()
    }

    private fun cleanupLocked() {
        val now = System.currentTimeMillis()
        val iterator = sessions.iterator()
        while (iterator.hasNext()) {
            val session = iterator.next()
            val shouldRemove = !session.isAlive() ||
                session.commandCount >= SESSION_MAX_COMMANDS ||
                now - session.lastUsedAt > SESSION_IDLE_TIMEOUT_MS
            if (shouldRemove) {
                iterator.remove()
                closeSession(session)
            }
        }
    }

    private suspend fun invalidateSession(session: ShellSession) {
        sessionsMutex.withLock {
            sessions.remove(session)
            closeSession(session)
        }
    }

    private fun closeSession(session: ShellSession) {
        runCatching { session.shell.close() }
    }
}
