package com.box.app.data.backend

import com.box.app.AppApplication
import com.box.app.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.security.MessageDigest
import java.util.Locale

object BoxRuntimeRepository {
    private const val BOXCTL_ASSET_PREFIX = "boxctl"
    private const val DEFAULT_MIHOMO_CONFIG_ASSET_PATH = "box/mihomo/config.yaml"
    private const val ROOT_BOOT_SCRIPT_PATH = "/data/adb/service.d/boxproxy-box.sh"

    data class Result<T>(
        val data: T? = null,
        val error: String? = null
    )

    data class RuntimePaths(
        val homeDir: File,
        val binDir: File,
        val runDir: File,
        val stateDir: File,
        val databaseFile: File,
        val boxctlFile: File,
        val bpfMatcherFile: File,
    ) {
        val mihomoDir: File
            get() = coreDir("mihomo")

        val mihomoFile: File
            get() = coreFile("mihomo")

        val startupConfigFile: File
            get() = File(stateDir, "startup-config")

        fun coreFile(coreName: String): File {
            return File(binDir, BoxRuntimeRepository.normalizeCoreName(coreName))
        }

        fun coreDir(coreName: String): File {
            return File(homeDir, BoxRuntimeRepository.coreDirectoryName(coreName))
        }

        fun configFile(coreName: String, configName: String): File {
            val normalizedCore = BoxRuntimeRepository.normalizeCoreName(coreName)
            return File(coreDir(normalizedCore), configName.trim())
        }
    }

    data class Profile(
        val coreName: String = "mihomo",
        val mode: String = "tun",
        val proxyMode: String = "core",
        val autoSyncConfig: Boolean = true,
        val performanceMode: Boolean = false,
        val cleanVendorFirewall: Boolean = false,
        val ipv6Mode: String = "enable",
        val configName: String = "",
        val tproxyPort: String = "9898",
        val redirPort: String = "9797",
        val quic: String = "enable",
        val mihomoDnsForward: String = "enable",
        val proxyTcp: Boolean = true,
        val proxyUdp: Boolean = true,
        val dnsHijackTcp: Boolean = true,
        val dnsHijackUdp: Boolean = true,
        val dnsHijackMode: String = "tproxy",
        val cgroupMemcg: Boolean = false,
        val memcgLimit: String = "100M",
        val tasksetCpu: Boolean = false,
        val allowCpu: String = "0-7",
        val cgroupBlkio: Boolean = false,
        val weight: String = "",
        val bypassCn: Boolean = false,
        val mihomoDnsPort: String = "1053",
        val tunDevice: String = "meta",
        val fakeIpRange: String = "198.18.0.1/16",
        val fakeIp6Range: String = "fc00::/18",
        val bootAutoStart: Boolean = false
    )

    fun paths(): RuntimePaths {
        val home = File(AppApplication.appContext.filesDir, "box")
        val bin = File(home, "bin")
        val run = File(home, "run")
        val state = File(run, "state")
        return RuntimePaths(
            homeDir = home,
            binDir = bin,
            runDir = run,
            stateDir = state,
            databaseFile = File(home, "box.db"),
            boxctlFile = File(bin, "boxctl"),
            bpfMatcherFile = File(bin, "boxbpf")
        )
    }

    suspend fun prepareBoxctl(): Result<File> {
        val paths = paths()
        ensureDirs(paths)

        val boxctlResult = prepareRuntimeTool(
            assetPath = "$BOXCTL_ASSET_PREFIX/arm64-v8a/boxctl",
            target = paths.boxctlFile
        )
        boxctlResult.data ?: return Result(error = boxctlResult.error ?: text(R.string.runtime_boxctl_write_failed))

        val matcherResult = prepareRuntimeTool(
            assetPath = "$BOXCTL_ASSET_PREFIX/arm64-v8a/boxbpf",
            target = paths.bpfMatcherFile
        )
        matcherResult.data ?: return Result(error = matcherResult.error ?: text(R.string.runtime_tool_write_failed))

        return Result(data = paths.boxctlFile)
    }

    suspend fun setBootAutoStartEnabled(enabled: Boolean): Result<Unit> {
        val previous = loadProfile()
        val updated = saveProfile(previous.copy(bootAutoStart = enabled))
        updated.data ?: return Result(error = updated.error ?: text(R.string.runtime_boot_autostart_save_failed))

        val scriptResult = if (enabled) {
            installRootBootScript()
        } else {
            removeRootBootScript()
        }
        if (scriptResult.data != null) {
            return Result(data = Unit)
        }

        saveProfile(previous)
        return Result(error = scriptResult.error ?: text(R.string.runtime_boot_autostart_save_failed))
    }

    private suspend fun installRootBootScript(): Result<Unit> {
        val boxctl = prepareBoxctl()
        boxctl.data ?: return Result(error = boxctl.error ?: text(R.string.runtime_boxctl_unavailable))

        val script = buildRootBootScript(paths())
        val result = RootShellExecutor.execute(
            """
                set -e
                mkdir -p /data/adb/service.d
                tmp=/data/adb/service.d/.boxproxy-box.sh.tmp
                printf '%s' ${shQuote(script)} > "${'$'}tmp"
                chmod 755 "${'$'}tmp"
                chown root:root "${'$'}tmp" 2>/dev/null || true
                mv "${'$'}tmp" ${shQuote(ROOT_BOOT_SCRIPT_PATH)}
            """.trimIndent(),
            timeoutMs = 10_000L
        )
        return if (result.isSuccess) {
            Result(data = Unit)
        } else {
            Result(error = result.stderr.ifBlank { result.stdout }.ifBlank { text(R.string.runtime_boot_script_write_failed) })
        }
    }

    private suspend fun removeRootBootScript(): Result<Unit> {
        val result = RootShellExecutor.execute(
            "rm -f ${shQuote(ROOT_BOOT_SCRIPT_PATH)}",
            timeoutMs = 5_000L
        )
        return if (result.isSuccess) {
            Result(data = Unit)
        } else {
            Result(error = result.stderr.ifBlank { result.stdout }.ifBlank { text(R.string.runtime_boot_script_remove_failed) })
        }
    }

    private fun buildRootBootScript(paths: RuntimePaths): String {
        val boxHome = shQuote(paths.homeDir.absolutePath)
        val runDir = shQuote(paths.runDir.absolutePath)
        val logFile = shQuote(File(paths.runDir, "boot.log").absolutePath)
        val boxctl = shQuote(paths.boxctlFile.absolutePath)
        val db = shQuote(paths.databaseFile.absolutePath)
        val bootPrepare = shQuote(text(R.string.runtime_boot_prepare))
        val bootReady = shQuote(text(R.string.runtime_boot_ready))
        val bootNotReady = shQuote(text(R.string.runtime_boot_paths_not_ready))
        val bootStartFailedTemplate = shQuote(text(R.string.runtime_boot_start_failed, "__CODE__"))
        return """
            #!/system/bin/sh
            # Generated by Box App.
            (
              export PATH="/data/adb/magisk:/data/adb/ksu/bin:/data/adb/ap/bin:/system/bin:/system/xbin:${'$'}PATH"
              export BOXCTL_STDOUT_LOG_LINE=1
              box_home=$boxHome
              run_dir=$runDir
              log_file=$logFile
              boxctl=$boxctl
              db=$db

              timestamp() {
                date '+%Y-%m-%d %H:%M:%S' 2>/dev/null || date 2>/dev/null || echo "-"
              }

              boot_log() {
                mkdir -p "${'$'}run_dir" >/dev/null 2>&1 || true
                echo "$(timestamp) [Info] ${'$'}*" >> "${'$'}log_file" 2>/dev/null || true
              }

              wait_system_ready() {
                i=0
                while [ "${'$'}i" -lt 90 ]; do
                  boot_completed="$(getprop sys.boot_completed 2>/dev/null)"
                  if [ "${'$'}boot_completed" = "1" ] && [ -d "${'$'}box_home" ]; then
                    return 0
                  fi
                  sleep 2
                  i=$((i + 1))
                done
                [ -d "${'$'}box_home" ]
              }

              wait_runtime_ready() {
                i=0
                while [ "${'$'}i" -lt 8640 ]; do
                  if [ -x "${'$'}boxctl" ] && [ -f "${'$'}db" ]; then
                    return 0
                  fi
                  sleep 5
                  i=$((i + 1))
                done
                return 1
              }

              wait_system_ready >/dev/null 2>&1 || true
              mkdir -p "${'$'}run_dir" >/dev/null 2>&1 || true
              : > "${'$'}log_file" 2>/dev/null || true
              boot_log $bootPrepare

              if ! wait_runtime_ready; then
                boot_log $bootNotReady
                exit 1
              fi

              "${'$'}boxctl" --db "${'$'}db" boot >> "${'$'}log_file" 2>&1
              start_code=${'$'}?
              if [ "${'$'}start_code" -eq 0 ]; then
                boot_log $bootReady
              else
                boot_log "$(printf '%s' $bootStartFailedTemplate | sed "s/__CODE__/${'$'}start_code/g")"
              fi
            ) >/dev/null 2>&1 &
            exit 0
        """.trimIndent()
    }

    suspend fun syncNetworkMonitor(): Result<Unit> {
        val boxctl = prepareBoxctl()
        boxctl.data ?: return Result(error = boxctl.error ?: text(R.string.runtime_boxctl_unavailable))

        return runMonitorCommand("monitor")
    }

    suspend fun startNetworkMonitorIfRequired(): Result<Unit> {
        return syncNetworkMonitor()
    }

    suspend fun stopNetworkMonitor(): Result<Unit> {
        return syncNetworkMonitor()
    }

    private suspend fun runMonitorCommand(action: String): Result<Unit> {
        val result = RootShellExecutor.execute(
            command(action),
            timeoutMs = 3_000L
        )
        return if (result.isSuccess) {
            Result(data = Unit)
        } else {
            Result(
                error = result.stderr.ifBlank { result.stdout }.ifBlank {
                    text(R.string.runtime_network_monitor_failed)
                }
            )
        }
    }

    private suspend fun prepareRuntimeTool(assetPath: String, target: File): Result<File> {
        val assetBytes = try {
            AppApplication.appContext.assets.open(assetPath).use { input ->
                input.readBytes()
            }
        } catch (_: Exception) {
            val resId = if (target.name == "boxctl") {
                R.string.runtime_boxctl_asset_missing
            } else {
                R.string.runtime_tool_asset_missing
            }
            return Result(error = text(resId, assetPath))
        }

        val writeResult = writeRuntimeToolAsset(target, assetBytes)
        writeResult.data ?: return Result(error = writeResult.error ?: text(R.string.runtime_tool_write_failed))

        val chmodResult = chmod(target)
        chmodResult.data ?: return Result(error = chmodResult.error ?: text(R.string.runtime_tool_chmod_failed))

        return Result(data = writeResult.data)
    }

    private suspend fun writeRuntimeToolAsset(target: File, assetBytes: ByteArray): Result<File> {
        val assetDigest = sha256(assetBytes)
        val existingDigest = runCatching { sha256(target) }.getOrDefault("")
        val needsRefresh = !target.exists() ||
            target.length() != assetBytes.size.toLong() ||
            existingDigest != assetDigest

        if (!needsRefresh) {
            return Result(data = target)
        }

        return try {
            target.parentFile?.mkdirs()
            target.outputStream().use { output ->
                output.write(assetBytes)
            }
            Result(data = target)
        } catch (error: Exception) {
            RootShellExecutor.execute("rm -f ${shQuote(target.absolutePath)}")
            try {
                target.outputStream().use { output ->
                    output.write(assetBytes)
                }
                Result(data = target)
            } catch (retryError: Exception) {
                Result(error = retryError.message ?: error.message ?: text(R.string.runtime_tool_write_failed))
            }
        }
    }

    private fun sha256(file: File): String {
        if (!file.exists() || file.length() <= 0L) {
            return ""
        }
        return file.inputStream().use { input ->
            val digest = MessageDigest.getInstance("SHA-256")
            val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
            while (true) {
                val read = input.read(buffer)
                if (read <= 0) {
                    break
                }
                digest.update(buffer, 0, read)
            }
            digest.digest().joinToString("") { "%02x".format(it) }
        }
    }

    private fun sha256(bytes: ByteArray): String {
        val digest = MessageDigest.getInstance("SHA-256")
        digest.update(bytes)
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    fun loadProfile(): Profile {
        return BoxDatabaseStore.loadRuntimeProfile()
    }

    fun saveProfile(profile: Profile): Result<Unit> {
        ensureDirs(paths())
        BoxDatabaseStore.saveRuntimeProfile(profile)
        return Result(data = Unit)
    }

    fun updateProfile(transform: (Profile) -> Profile): Result<Unit> {
        return saveProfile(transform(loadProfile()))
    }

    fun ensureDirs(paths: RuntimePaths = paths()) {
        paths.homeDir.mkdirs()
        paths.binDir.mkdirs()
        paths.runDir.mkdirs()
        paths.stateDir.mkdirs()
        supportedCoreNames.forEach { paths.coreDir(it).mkdirs() }
        ensureDefaultConfigAssets(paths)
    }

    private fun ensureDefaultConfigAssets(paths: RuntimePaths) {
        ensureAssetFile(
            assetPath = DEFAULT_MIHOMO_CONFIG_ASSET_PATH,
            target = paths.configFile("mihomo", "config.yaml")
        )
    }

    private fun ensureAssetFile(assetPath: String, target: File) {
        if (target.exists()) {
            return
        }
        runCatching {
            target.parentFile?.mkdirs()
            AppApplication.appContext.assets.open(assetPath).use { input ->
                target.outputStream().use { output ->
                    input.copyTo(output)
                }
            }
        }
    }

    fun command(action: String): String {
        val paths = paths()
        return "${shQuote(paths.boxctlFile.absolutePath)} --db ${shQuote(paths.databaseFile.absolutePath)} $action"
    }

    suspend fun regenerateStartupConfig(): Result<Unit> = withContext(Dispatchers.IO) {
        val boxctl = prepareBoxctl()
        if (boxctl.data == null) {
            return@withContext Result(error = boxctl.error ?: text(R.string.runtime_boxctl_unavailable))
        }

        val profile = loadProfile()
        val configName = profile.configName.trim()
        if (configName.isBlank()) {
            return@withContext Result(error = text(R.string.runtime_config_not_selected))
        }
        if (normalizeCoreName(profile.coreName) in setOf("xray", "v2fly")) {
            return@withContext Result(error = text(R.string.startup_config_generate_unsupported))
        }
        val configFile = paths().configFile(profile.coreName, configName)
        if (!configFile.isFile) {
            return@withContext Result(error = text(R.string.runtime_config_not_detected, configFile.absolutePath))
        }

        val result = RootShellExecutor.execute(command("config sync"))
        if (!result.isSuccess) {
            return@withContext Result(
                error = result.stderr.ifBlank { result.stdout }.ifBlank { text(R.string.startup_config_generate_failed) }
            )
        }
        Result(data = Unit)
    }

    private suspend fun chmod(file: File): Result<File> {
        val result = RootShellExecutor.execute("chmod 755 ${shQuote(file.absolutePath)}")
        return if (result.isSuccess) {
            Result(data = file)
        } else {
            Result(error = result.stderr.ifBlank { result.stdout }.ifBlank { text(R.string.runtime_boxctl_chmod_failed) })
        }
    }

    fun shQuote(raw: String): String {
        return "'" + raw.replace("'", "'\\''") + "'"
    }

    val supportedCoreNames: List<String> = listOf("mihomo", "sing-box", "xray", "v2fly", "hysteria")

    fun normalizeCoreName(raw: String?): String {
        val normalized = raw?.trim()?.lowercase(Locale.ROOT).orEmpty()
        return when (normalized) {
            "singbox" -> "sing-box"
            "mihomo_smart" -> "mihomo"
            "sing-box_ref1nd" -> "sing-box"
            in supportedCoreNames -> normalized
            else -> "mihomo"
        }
    }

    fun normalizeIpv6Mode(raw: String?, legacyEnabled: Boolean = true): String {
        return when (raw?.trim()?.lowercase(Locale.ROOT)) {
            "enable", "enabled", "true", "1" -> "enable"
            "disable", "disabled", "system_disable", "off" -> "disable"
            "bypass", "bypassed", "false", "0" -> "bypass"
            else -> if (legacyEnabled) "enable" else "bypass"
        }
    }

    fun normalizeNetworkMode(raw: String?): String {
        return when (raw?.trim()?.lowercase(Locale.ROOT)) {
            "tun", "tproxy", "redirect", "mixed", "enhance" -> raw.trim().lowercase(Locale.ROOT)
            else -> "tun"
        }
    }

    fun coreDirectoryName(coreName: String): String {
        return normalizeCoreName(coreName)
    }

    fun configFileFor(profile: Profile): File {
        val paths = paths()
        return paths.configFile(profile.coreName, profile.configName)
    }

    private fun text(resId: Int, vararg args: Any): String {
        return AppApplication.appContext.getString(resId, *args)
    }
}


