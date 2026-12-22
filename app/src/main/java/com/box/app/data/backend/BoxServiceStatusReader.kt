package com.box.app.data.backend

import android.system.ErrnoException
import android.system.Os
import android.system.OsConstants
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.max

object BoxServiceStatusReader {
    private const val PROC_STAT_HZ = 100.0
    private const val ROOT_METRICS_TIMEOUT_MS = 2_000L

    data class Result<T>(
        val data: T? = null,
        val error: String? = null
    )

    data class ServiceStatus(
        val isRunning: Boolean,
        val pidText: String,
        val uptimeMinutes: Int?,
        val startedSec: Long? = null,
        val cpuUsagePercent: Float = 0f,
        val memoryPssMb: Int = 0,
        val memoryTotalMb: Int = 0
    )

    private data class ProcessMetrics(
        val cpuUsagePercent: Float,
        val memoryPssMb: Int,
        val memoryTotalMb: Int
    )

    private data class ProcessMetricLines(
        val statLine: String,
        val rssLine: String,
        val smapsLines: String,
        val memTotalLine: String
    ) {
        val hasAnyProcessData: Boolean
            get() = statLine.isNotBlank() || hasMemoryData

        val hasMemoryData: Boolean
            get() = rssLine.isNotBlank() || smapsLines.isNotBlank()
    }

    private var lastProcessCpuTimeJiffies: Long = 0L
    private var lastProcessCpuSampleTimeMs: Long = 0L

    suspend fun loadServiceStatus(
        allowRootFallback: Boolean = true,
        allowRootMetricsFallback: Boolean = allowRootFallback,
        includeMetrics: Boolean = true
    ): Result<ServiceStatus> = withContext(Dispatchers.IO) {
        val runningPid = readRunningPid(allowRootFallback)
        if (runningPid == null) {
            resetCpuSampling()
            return@withContext Result(data = ServiceStatus(false, "", null))
        }

        val pid = runningPid.pid
        val startedSec = runningPid.startedSec
        val uptimeMinutes = if (startedSec != null) {
            max(0, ((System.currentTimeMillis() / 1000 - startedSec).toInt() / 60))
        } else {
            null
        }

        val metrics = if (includeMetrics) {
            readProcessMetrics(pid, allowRootMetricsFallback)
        } else {
            ProcessMetrics(cpuUsagePercent = 0f, memoryPssMb = 0, memoryTotalMb = 0)
        }
        Result(
            data = ServiceStatus(
                isRunning = true,
                pidText = pid,
                uptimeMinutes = uptimeMinutes,
                startedSec = startedSec,
                cpuUsagePercent = metrics.cpuUsagePercent,
                memoryPssMb = metrics.memoryPssMb,
                memoryTotalMb = metrics.memoryTotalMb
            )
        )
    }

    suspend fun currentCorePid(): String? = withContext(Dispatchers.IO) {
        readRunningPid(allowRootFallback = true)?.pid
    }

    private data class RunningPid(
        val pid: String,
        val startedSec: Long?
    )

    private suspend fun readRunningPid(allowRootFallback: Boolean): RunningPid? {
        return readRunningPidFromFiles()
            ?: if (allowRootFallback) readRunningPidFromRoot() else null
    }

    private fun readRunningPidFromFiles(): RunningPid? {
        val pidFile = BoxRuntimeRepository.paths().runDir.resolve("box.pid")
        val pid = runCatching {
            pidFile.readLines()
                .firstOrNull()
                ?.trim()
                ?.trim('\r')
        }.getOrNull()
            ?.takeIf { it.isNotEmpty() && it.all(Char::isDigit) }
            ?: return null

        if (!isProcessAlive(pid)) {
            return null
        }

        val startedSec = pidFile.lastModified()
            .takeIf { it > 0L }
            ?.div(1000L)
        val bootTimeSec = readBootTimeFromProcStat()
        if (startedSec != null && bootTimeSec != null && startedSec < bootTimeSec) {
            return null
        }

        return RunningPid(pid = pid, startedSec = startedSec)
    }

    private suspend fun readRunningPidFromRoot(): RunningPid? {
        val pidPath = BoxRuntimeRepository.paths().runDir.resolve("box.pid").absolutePath
        val command = """
            pid_path=${BoxRuntimeRepository.shQuote(pidPath)}
            pid="${'$'}(cat "${'$'}pid_path" 2>/dev/null | head -n 1 | tr -d '\r')"
            case "${'$'}pid" in
              ''|*[!0-9]*)
                exit 0
                ;;
            esac

            if [ ! -d "/proc/${'$'}pid" ]; then
              exit 0
            fi

            started="${'$'}(stat -c %Y "${'$'}pid_path" 2>/dev/null | head -n 1)"
            case "${'$'}started" in
              ''|*[!0-9]*)
                started=0
                ;;
            esac

            boot_time="${'$'}(awk '/^btime / {print ${'$'}2; exit}' /proc/stat 2>/dev/null)"
            case "${'$'}boot_time" in
              ''|*[!0-9]*)
                boot_time=0
                ;;
            esac

            if [ "${'$'}started" -gt 0 ] && [ "${'$'}boot_time" -gt 0 ] && [ "${'$'}started" -lt "${'$'}boot_time" ]; then
              exit 0
            fi

            echo "${'$'}pid"
            echo "${'$'}started"
        """.trimIndent()

        val result = RootShellExecutor.execute(command)
        if (!result.isSuccess && result.stdout.isBlank()) {
            return null
        }

        val lines = result.stdout
            .lineSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .toList()
        val pid = lines.getOrNull(0)?.takeIf { it.all(Char::isDigit) } ?: return null
        val startedSec = lines.getOrNull(1)
            ?.toLongOrNull()
            ?.takeIf { it > 0L }
        return RunningPid(pid = pid, startedSec = startedSec)
    }

    private suspend fun readProcessMetrics(
        pid: String,
        allowRootMetricsFallback: Boolean
    ): ProcessMetrics {
        var lines = readProcessMetricLinesFromFiles(pid)
        if (allowRootMetricsFallback && !lines.hasMemoryData) {
            val rootLines = readProcessMetricLinesFromRoot(pid)
            if (rootLines.hasAnyProcessData) {
                lines = rootLines
            }
        }
        if (!lines.hasAnyProcessData) {
            return ProcessMetrics(
                cpuUsagePercent = 0f,
                memoryPssMb = 0,
                memoryTotalMb = readMemoryTotalMb(lines.memTotalLine)
            )
        }
        return ProcessMetrics(
            cpuUsagePercent = readCpuUsagePercent(lines.statLine),
            memoryPssMb = readMemoryPssMb(lines.rssLine, lines.smapsLines),
            memoryTotalMb = readMemoryTotalMb(lines.memTotalLine)
        )
    }

    private fun readProcessMetricLinesFromFiles(pid: String): ProcessMetricLines {
        return ProcessMetricLines(
            statLine = readFirstLine(File("/proc/$pid/stat")).orEmpty(),
            rssLine = readMatchingLine(File("/proc/$pid/status"), "VmRSS:").orEmpty(),
            smapsLines = readSmapsRollup(File("/proc/$pid/smaps_rollup")).orEmpty(),
            memTotalLine = readMatchingLine(File("/proc/meminfo"), "MemTotal:").orEmpty()
        )
    }

    private suspend fun readProcessMetricLinesFromRoot(pid: String): ProcessMetricLines {
        val separator = "\n---SEP---\n"
        val command = """
            cat /proc/$pid/stat 2>/dev/null | head -n 1
            echo '$separator'
            grep '^VmRSS:' /proc/$pid/status 2>/dev/null | head -n 1
            echo '$separator'
            cat /proc/$pid/smaps_rollup 2>/dev/null | grep -E '^(Pss|Private_Clean|Private_Dirty):' || true
            echo '$separator'
            grep '^MemTotal:' /proc/meminfo 2>/dev/null | head -n 1
        """.trimIndent()
        val result = RootShellExecutor.execute(command, timeoutMs = ROOT_METRICS_TIMEOUT_MS)
        if (result.exitCode != 0 || result.stdout.isBlank()) {
            return ProcessMetricLines(
                statLine = "",
                rssLine = "",
                smapsLines = "",
                memTotalLine = ""
            )
        }

        val parts = result.stdout.split(separator)
        return ProcessMetricLines(
            statLine = parts.getOrNull(0)?.trim().orEmpty(),
            rssLine = parts.getOrNull(1)?.trim().orEmpty(),
            smapsLines = parts.getOrNull(2)?.trim().orEmpty(),
            memTotalLine = parts.getOrNull(3)?.trim().orEmpty()
        )
    }

    private fun readCpuUsagePercent(statLine: String): Float {
        val parts = statLine.split(Regex("\\s+"))
        if (parts.size <= 16) return 0f

        val utime = parts[13].toLongOrNull() ?: 0L
        val stime = parts[14].toLongOrNull() ?: 0L
        val cutime = parts[15].toLongOrNull() ?: 0L
        val cstime = parts[16].toLongOrNull() ?: 0L
        val total = utime + stime + cutime + cstime

        val now = System.currentTimeMillis()
        val usage = if (lastProcessCpuTimeJiffies != 0L && lastProcessCpuSampleTimeMs != 0L) {
            val cpuDiff = (total - lastProcessCpuTimeJiffies).coerceAtLeast(0L)
            val timeDiffMs = (now - lastProcessCpuSampleTimeMs).coerceAtLeast(1L)
            (100.0 * (cpuDiff / PROC_STAT_HZ) / (timeDiffMs / 1000.0))
                .coerceIn(0.0, 100.0)
                .toFloat()
        } else {
            0f
        }

        lastProcessCpuTimeJiffies = total
        lastProcessCpuSampleTimeMs = now
        return usage
    }

    private fun readMemoryPssMb(
        rssLine: String,
        smapsLines: String
    ): Int {
        val rssKb = rssLine.split(Regex("\\s+"))
            .getOrNull(1)
            ?.toLongOrNull()

        val pssKb = Regex("^Pss:\\s+(\\d+)\\s+kB$", RegexOption.MULTILINE)
            .find(smapsLines)
            ?.groupValues
            ?.getOrNull(1)
            ?.toLongOrNull()

        val displayKb = pssKb ?: rssKb ?: 0L
        return (displayKb / 1024L).toInt()
    }

    private fun readMemoryTotalMb(memTotalLine: String): Int {
        return memTotalLine.split(Regex("\\s+"))
            .getOrNull(1)
            ?.toLongOrNull()
            ?.div(1024L)
            ?.toInt()
            ?: 0
    }

    private fun readBootTimeFromProcStat(): Long? {
        return runCatching {
            File("/proc/stat").useLines { lines ->
                lines.firstNotNullOfOrNull { line ->
                    line.takeIf { it.startsWith("btime ") }
                        ?.split(Regex("\\s+"))
                        ?.getOrNull(1)
                        ?.toLongOrNull()
                }
            }
        }.getOrNull()
    }

    private fun isProcessAlive(pid: String): Boolean {
        if (File("/proc/$pid").isDirectory) {
            return true
        }
        val pidInt = pid.toIntOrNull() ?: return false
        return try {
            Os.kill(pidInt, 0)
            true
        } catch (error: ErrnoException) {
            error.errno == OsConstants.EPERM
        } catch (_: Exception) {
            false
        }
    }

    private fun readFirstLine(file: File): String? {
        return runCatching {
            file.bufferedReader().use { it.readLine()?.trim() }
        }.getOrNull()
    }

    private fun readMatchingLine(file: File, prefix: String): String? {
        return runCatching {
            file.useLines { lines ->
                lines.firstOrNull { it.startsWith(prefix) }?.trim()
            }
        }.getOrNull()
    }

    private fun readSmapsRollup(file: File): String? {
        return runCatching {
            file.useLines { lines ->
                lines
                    .filter { line ->
                        line.startsWith("Pss:") ||
                            line.startsWith("Private_Clean:") ||
                            line.startsWith("Private_Dirty:")
                    }
                    .joinToString("\n") { it.trim() }
            }
        }.getOrNull()
    }

    private fun resetCpuSampling() {
        lastProcessCpuTimeJiffies = 0L
        lastProcessCpuSampleTimeMs = 0L
    }
}
