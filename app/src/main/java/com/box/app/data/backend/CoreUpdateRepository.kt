package com.box.app.data.backend

import com.box.app.AppApplication
import com.box.app.R
import com.box.app.data.appText
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.InputStream
import java.util.Locale
import java.util.concurrent.TimeUnit
import java.util.zip.GZIPInputStream
import java.util.zip.ZipInputStream

object CoreUpdateRepository {
    private const val USER_AGENT = "box"
    private const val ANDROID_ARCH = "arm64"
    private const val ANDROID_MIHOMO_ARCH = "arm64-v8"
    private const val ANDROID_ZIP_ARCH = "arm64-v8a"

    data class Result(
        val isSuccess: Boolean,
        val output: String
    )

    data class LocalCoreState(
        val coreName: String,
        val targetCoreName: String,
        val isInstalled: Boolean,
        val version: String?,
        val path: String
    )

    private data class TargetCoreState(
        val targetCoreName: String,
        val isInstalled: Boolean,
        val version: String?,
        val path: String
    )

    private data class ReleaseInfo(
        val tagName: String,
        val assets: List<ReleaseAsset>
    )

    private data class ReleaseAsset(
        val name: String,
        val downloadUrl: String
    )

    private data class CorePackage(
        val requestedCore: String,
        val targetCore: String,
        val displayName: String,
        val releaseTag: String,
        val asset: ReleaseAsset,
        val archiveKind: ArchiveKind,
        val binaryNameInArchive: String
    )

    private enum class ArchiveKind {
        Gzip,
        TarGz,
        Zip,
        Direct
    }

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .followRedirects(true)
            .followSslRedirects(true)
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(90, TimeUnit.SECONDS)
            .callTimeout(150, TimeUnit.SECONDS)
            .build()
    }

    suspend fun updateCore(coreName: String): Result = withContext(Dispatchers.IO) {
        val requestedCore = normalizeRequestedCoreName(coreName)
        val workDir = File(AppApplication.appContext.cacheDir, "core_update")
        runCatching {
            BoxRuntimeRepository.ensureDirs()
            workDir.deleteRecursively()
            workDir.mkdirs()

            val pkg = resolvePackage(requestedCore)
            val archive = File(workDir, pkg.asset.name.ifBlank { "${pkg.requestedCore}.download" })
            val extracted = File(workDir, pkg.targetCore)

            download(pkg.asset.downloadUrl, archive)
            extractBinary(pkg, archive, extracted)
            installBinary(pkg, extracted)

            val restarted = restartIfCurrentCoreRunning(pkg.targetCore)
            val targetSuffix = if (pkg.requestedCore != pkg.targetCore) {
                appText(R.string.core_update_installed_as, displayCoreName(pkg.targetCore))
            } else {
                ""
            }
            val suffix = if (restarted) appText(R.string.core_update_service_restarted) else ""
            Result(
                isSuccess = true,
                output = appText(R.string.core_update_completed, pkg.displayName, pkg.releaseTag, targetSuffix, suffix)
            )
        }.getOrElse { error ->
            Result(
                isSuccess = false,
                output = error.message?.takeIf { it.isNotBlank() } ?: appText(R.string.core_update_failed)
            )
        }.also {
            runCatching { workDir.deleteRecursively() }
        }
    }

    suspend fun loadLocalCoreStates(coreNames: List<String>): Map<String, LocalCoreState> =
        withContext(Dispatchers.IO) {
            val normalizedNames = coreNames.map(::normalizeRequestedCoreName)
            val targetStates = mutableMapOf<String, TargetCoreState>()
            normalizedNames
                .map(::targetCoreName)
                .distinct()
                .forEach { targetCore ->
                    targetStates[targetCore] = readTargetCoreState(targetCore)
                }

            normalizedNames.associateWith { normalized ->
                val targetCore = targetCoreName(normalized)
                val targetState = targetStates.getValue(targetCore)
                LocalCoreState(
                    coreName = normalized,
                    targetCoreName = targetCore,
                    isInstalled = targetState.isInstalled,
                    version = targetState.version,
                    path = targetState.path
                )
            }
        }

    private suspend fun readTargetCoreState(targetCore: String): TargetCoreState {
        val coreFile = BoxRuntimeRepository.paths().coreFile(targetCore)
        if (!coreFile.isFile || coreFile.length() <= 0L) {
            return TargetCoreState(
                targetCoreName = targetCore,
                isInstalled = false,
                version = null,
                path = coreFile.absolutePath
            )
        }

        val version = readCoreVersion(coreFile)
        return TargetCoreState(
            targetCoreName = targetCore,
            isInstalled = true,
            version = version.takeIf { it.isNotBlank() },
            path = coreFile.absolutePath
        )
    }

    private suspend fun readCoreVersion(coreFile: File): String {
        val path = shQuote(coreFile.absolutePath)
        val result = RootShellExecutor.execute(
            """
            core=$path
            if [ -x "${'$'}core" ]; then
                for arg in --version -v version; do
                    line=$("${'$'}core" "${'$'}arg" 2>/dev/null | head -n 1)
                    if [ -n "${'$'}line" ]; then
                        printf '%s\n' "${'$'}line"
                        exit 0
                    fi
                done
            fi
            """.trimIndent(),
            timeoutMs = 8_000L
        )
        return result.stdout.lineSequence().firstOrNull { it.isNotBlank() }?.trim().orEmpty()
    }

    private fun normalizeRequestedCoreName(coreName: String): String {
        return when (val normalized = coreName.trim().lowercase(Locale.ROOT)) {
            "" -> "mihomo"
            "mihomosmart", "mihomo-smart" -> "mihomo_smart"
            "singbox" -> "sing-box"
            "singbox_ref1nd", "singbox-ref1nd", "sing-box-ref1nd" -> "sing-box_ref1nd"
            else -> normalized
        }
    }

    private fun targetCoreName(coreName: String): String {
        return when (coreName) {
            "mihomo_smart" -> "mihomo"
            "sing-box_ref1nd" -> "sing-box"
            else -> BoxRuntimeRepository.normalizeCoreName(coreName)
        }
    }

    private fun displayCoreName(coreName: String): String {
        return when (BoxRuntimeRepository.normalizeCoreName(coreName)) {
            "mihomo" -> "Mihomo"
            "sing-box" -> "Sing-Box"
            "xray" -> "Xray"
            "v2fly" -> "V2Fly"
            "hysteria" -> "Hysteria"
            else -> coreName
        }
    }

    private fun resolvePackage(coreName: String): CorePackage {
        return when (coreName) {
            "mihomo" -> {
                val stable = ProxySettingsRepository.loadCoreUpdateSettingsSync().mihomoStableEnabled
                val release = if (stable) {
                    fetchLatestRelease("MetaCubeX/mihomo", stableOnly = true)
                } else {
                    fetchReleaseByTag("MetaCubeX/mihomo", "Prerelease-Alpha")
                }
                val asset = if (stable) {
                    release.findAsset(
                        Regex("""mihomo-android-$ANDROID_MIHOMO_ARCH-${Regex.escape(release.tagName)}\.gz""")
                    )
                } else {
                    release.findAsset(Regex("""mihomo-android-$ANDROID_MIHOMO_ARCH-alpha-[A-Za-z0-9._-]+\.gz"""))
                }
                CorePackage(
                    requestedCore = "mihomo",
                    targetCore = "mihomo",
                    displayName = "Mihomo",
                    releaseTag = if (stable) release.tagName else asset.name.removePrefix("mihomo-android-$ANDROID_MIHOMO_ARCH-").removeSuffix(".gz"),
                    asset = asset,
                    archiveKind = ArchiveKind.Gzip,
                    binaryNameInArchive = "mihomo"
                )
            }
            "mihomo_smart" -> {
                val release = fetchReleaseByTag("vernesong/mihomo", "Prerelease-Alpha")
                val asset = release.findAsset(
                    Regex("""mihomo-android-$ANDROID_MIHOMO_ARCH-alpha-smart-[A-Fa-f0-9]+\.gz""")
                )
                CorePackage(
                    requestedCore = "mihomo_smart",
                    targetCore = "mihomo",
                    displayName = "Mihomo Smart",
                    releaseTag = asset.name.removePrefix("mihomo-android-$ANDROID_MIHOMO_ARCH-alpha-").removeSuffix(".gz"),
                    asset = asset,
                    archiveKind = ArchiveKind.Gzip,
                    binaryNameInArchive = "mihomo"
                )
            }
            "sing-box" -> {
                val stable = ProxySettingsRepository.loadCoreUpdateSettingsSync().singBoxStableEnabled
                val release = fetchLatestRelease("SagerNet/sing-box", stableOnly = stable)
                val version = release.tagName.removePrefix("v")
                val asset = release.findAsset(
                    Regex("""sing-box-${Regex.escape(version)}-android-$ANDROID_ARCH\.tar\.gz""")
                )
                CorePackage(
                    requestedCore = "sing-box",
                    targetCore = "sing-box",
                    displayName = "Sing-Box",
                    releaseTag = release.tagName,
                    asset = asset,
                    archiveKind = ArchiveKind.TarGz,
                    binaryNameInArchive = "sing-box"
                )
            }
            "sing-box_ref1nd" -> {
                val stable = ProxySettingsRepository.loadCoreUpdateSettingsSync().singBoxStableEnabled
                val release = fetchLatestRelease("reF1nd/sing-box-releases", stableOnly = stable)
                val version = release.tagName.removePrefix("v")
                val asset = release.findAsset(
                    Regex("""sing-box-${Regex.escape(version)}-android-$ANDROID_ARCH\.tar\.gz""")
                )
                CorePackage(
                    requestedCore = "sing-box_ref1nd",
                    targetCore = "sing-box",
                    displayName = "Sing-Box reF1nd",
                    releaseTag = release.tagName,
                    asset = asset,
                    archiveKind = ArchiveKind.TarGz,
                    binaryNameInArchive = "sing-box"
                )
            }
            "xray" -> {
                val release = fetchLatestRelease("XTLS/Xray-core", stableOnly = false)
                val asset = release.findAsset(Regex("""Xray-android-$ANDROID_ZIP_ARCH\.zip"""))
                CorePackage(
                    requestedCore = "xray",
                    targetCore = "xray",
                    displayName = "Xray",
                    releaseTag = release.tagName,
                    asset = asset,
                    archiveKind = ArchiveKind.Zip,
                    binaryNameInArchive = "xray"
                )
            }
            "v2fly" -> {
                val release = fetchLatestRelease("v2fly/v2ray-core", stableOnly = false)
                val asset = release.findAsset(Regex("""v2ray-android-$ANDROID_ZIP_ARCH\.zip"""))
                CorePackage(
                    requestedCore = "v2fly",
                    targetCore = "v2fly",
                    displayName = "V2Fly",
                    releaseTag = release.tagName,
                    asset = asset,
                    archiveKind = ArchiveKind.Zip,
                    binaryNameInArchive = "v2ray"
                )
            }
            "hysteria" -> {
                val release = fetchLatestRelease("apernet/hysteria", stableOnly = false)
                val asset = release.findAsset(Regex("""hysteria-android-$ANDROID_ARCH$"""))
                CorePackage(
                    requestedCore = "hysteria",
                    targetCore = "hysteria",
                    displayName = "Hysteria",
                    releaseTag = release.tagName,
                    asset = asset,
                    archiveKind = ArchiveKind.Direct,
                    binaryNameInArchive = "hysteria"
                )
            }
            else -> error(appText(R.string.core_update_unknown_core, coreName))
        }
    }

    private fun fetchLatestRelease(repo: String, stableOnly: Boolean): ReleaseInfo {
        if (stableOnly) {
            return fetchReleaseObject("https://api.github.com/repos/$repo/releases/latest")
        }

        val body = getText("https://api.github.com/repos/$repo/releases")
        val releases = JSONArray(body)
        for (index in 0 until releases.length()) {
            val release = releases.optJSONObject(index) ?: continue
            if (!release.optBoolean("draft", false)) {
                return release.toReleaseInfo()
            }
        }
        error(appText(R.string.core_update_release_not_found, repo))
    }

    private fun fetchReleaseByTag(repo: String, tag: String): ReleaseInfo {
        return fetchReleaseObject("https://api.github.com/repos/$repo/releases/tags/$tag")
    }

    private fun fetchReleaseObject(url: String): ReleaseInfo {
        return JSONObject(getText(url)).toReleaseInfo()
    }

    private fun getText(url: String): String {
        val request = Request.Builder()
            .url(url)
            .header("Accept", "application/vnd.github+json")
            .header("User-Agent", USER_AGENT)
            .get()
            .build()
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                error(appText(R.string.core_update_version_fetch_failed, response.code))
            }
            return response.body.string()
        }
    }

    private fun JSONObject.toReleaseInfo(): ReleaseInfo {
        if (optBoolean("draft", false)) {
            error(appText(R.string.core_update_version_unavailable, optString("tag_name")))
        }
        val assetsJson = optJSONArray("assets") ?: JSONArray()
        val assets = buildList {
            for (index in 0 until assetsJson.length()) {
                val asset = assetsJson.optJSONObject(index) ?: continue
                val name = asset.optString("name").trim()
                val downloadUrl = asset.optString("browser_download_url").trim()
                if (name.isNotBlank() && downloadUrl.isNotBlank()) {
                    add(ReleaseAsset(name = name, downloadUrl = downloadUrl))
                }
            }
        }
        return ReleaseInfo(
            tagName = optString("tag_name").trim().ifBlank { optString("name").trim() },
            assets = assets
        )
    }

    private fun ReleaseInfo.findAsset(pattern: Regex): ReleaseAsset {
        return assets.firstOrNull { asset -> pattern.matches(asset.name) }
            ?: error(appText(R.string.core_update_arm64_asset_not_found, tagName.ifBlank { "latest" }))
    }

    private fun download(url: String, target: File) {
        val request = Request.Builder()
            .url(DownloadUrlAccelerator.accelerate(url))
            .header("User-Agent", USER_AGENT)
            .get()
            .build()
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                error(appText(R.string.common_http_status, response.code))
            }
            target.parentFile?.mkdirs()
            FileOutputStream(target).use { output ->
                response.body.byteStream().use { input ->
                    input.copyTo(output)
                }
            }
        }
        if (!target.isFile || target.length() <= 0L) {
            error(appText(R.string.common_download_empty))
        }
    }

    private fun extractBinary(pkg: CorePackage, archive: File, target: File) {
        target.parentFile?.mkdirs()
        when (pkg.archiveKind) {
            ArchiveKind.Gzip -> GZIPInputStream(FileInputStream(archive)).use { input ->
                FileOutputStream(target).use { output -> input.copyTo(output) }
            }
            ArchiveKind.TarGz -> GZIPInputStream(FileInputStream(archive)).use { input ->
                extractFromTar(input, pkg.binaryNameInArchive, target)
            }
            ArchiveKind.Zip -> extractFromZip(archive, pkg.binaryNameInArchive, target)
            ArchiveKind.Direct -> archive.copyTo(target, overwrite = true)
        }
        if (!target.isFile || target.length() <= 0L) {
            error(appText(R.string.core_update_archive_core_missing, pkg.binaryNameInArchive))
        }
    }

    private fun extractFromZip(zipFile: File, binaryName: String, target: File) {
        ZipInputStream(FileInputStream(zipFile)).use { zip ->
            while (true) {
                val entry = zip.nextEntry ?: break
                val entryName = entry.name.substringAfterLast('/')
                if (!entry.isDirectory && entryName == binaryName) {
                    FileOutputStream(target).use { output -> zip.copyTo(output) }
                    zip.closeEntry()
                    return
                }
                zip.closeEntry()
            }
        }
        error(appText(R.string.core_update_archive_core_missing, binaryName))
    }

    private fun extractFromTar(input: InputStream, binaryName: String, target: File) {
        val header = ByteArray(TAR_BLOCK_SIZE)
        while (true) {
            val read = input.readFullyOrNull(header)
            if (!read || header.all { it.toInt() == 0 }) break

            val name = tarName(header)
            val size = tarOctal(header, 124, 12)
            val type = header[156].toInt().toChar()
            val isFile = type == '0' || type == '\u0000'
            if (isFile && name.substringAfterLast('/') == binaryName) {
                FileOutputStream(target).use { output ->
                    input.copyExactlyTo(output, size)
                }
                input.skipTarPadding(size)
                return
            }
            input.skipExactly(size)
            input.skipTarPadding(size)
        }
        error(appText(R.string.core_update_archive_core_missing, binaryName))
    }

    private fun tarName(header: ByteArray): String {
        val name = tarString(header, 0, 100)
        val prefix = tarString(header, 345, 155)
        return if (prefix.isBlank()) name else "$prefix/$name"
    }

    private fun tarString(header: ByteArray, offset: Int, length: Int): String {
        val end = (offset until offset + length)
            .firstOrNull { header[it].toInt() == 0 }
            ?: (offset + length)
        return header.copyOfRange(offset, end).toString(Charsets.UTF_8).trim()
    }

    private fun tarOctal(header: ByteArray, offset: Int, length: Int): Long {
        val text = tarString(header, offset, length).trim()
        return text.takeIf { it.isNotBlank() }?.toLongOrNull(8) ?: 0L
    }

    private fun InputStream.readFullyOrNull(buffer: ByteArray): Boolean {
        var offset = 0
        while (offset < buffer.size) {
            val read = read(buffer, offset, buffer.size - offset)
            if (read < 0) return false
            offset += read
        }
        return true
    }

    private fun InputStream.copyExactlyTo(output: FileOutputStream, bytes: Long) {
        val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
        var remaining = bytes
        while (remaining > 0L) {
            val read = read(buffer, 0, minOf(buffer.size.toLong(), remaining).toInt())
            if (read < 0) error(appText(R.string.core_update_archive_incomplete))
            output.write(buffer, 0, read)
            remaining -= read
        }
    }

    private fun InputStream.skipExactly(bytes: Long) {
        var remaining = bytes
        val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
        while (remaining > 0L) {
            val skipped = skip(remaining)
            if (skipped > 0L) {
                remaining -= skipped
                continue
            }
            val read = read(buffer, 0, minOf(buffer.size.toLong(), remaining).toInt())
            if (read < 0) error(appText(R.string.core_update_archive_incomplete))
            remaining -= read
        }
    }

    private fun InputStream.skipTarPadding(size: Long) {
        val padding = (TAR_BLOCK_SIZE - (size % TAR_BLOCK_SIZE)).let {
            if (it == TAR_BLOCK_SIZE.toLong()) 0L else it
        }
        skipExactly(padding)
    }

    private suspend fun installBinary(pkg: CorePackage, source: File) {
        val paths = BoxRuntimeRepository.paths()
        val target = paths.coreFile(pkg.targetCore)
        val tempTarget = File(paths.binDir, ".${pkg.targetCore}.new")

        val command = listOf(
            "mkdir -p ${shQuote(paths.binDir.absolutePath)}",
            "cp -f ${shQuote(source.absolutePath)} ${shQuote(tempTarget.absolutePath)}",
            "chown root:net_admin ${shQuote(tempTarget.absolutePath)} 2>/dev/null || true",
            "chmod 0755 ${shQuote(tempTarget.absolutePath)}",
            "mv -f ${shQuote(tempTarget.absolutePath)} ${shQuote(target.absolutePath)}"
        ).joinToString(" && ")

        val result = RootShellExecutor.execute(command, timeoutMs = 30_000L)
        if (!result.isSuccess) {
            error(result.stderr.ifBlank { result.stdout }.ifBlank { appText(R.string.core_update_write_failed) })
        }
        if (!target.isFile || target.length() <= 0L) {
            error(appText(R.string.core_update_write_failed_path, target.absolutePath))
        }
    }

    private suspend fun restartIfCurrentCoreRunning(targetCore: String): Boolean {
        val profile = BoxRuntimeRepository.loadProfile()
        val currentCore = BoxRuntimeRepository.normalizeCoreName(profile.coreName)
        if (currentCore != targetCore) return false
        if (BoxServiceStatusReader.currentCorePid() == null) return false

        val boxctl = BoxRuntimeRepository.prepareBoxctl()
        boxctl.data ?: error(boxctl.error ?: appText(R.string.core_update_boxctl_unavailable_restart))
        val result = RootShellExecutor.execute(
            BoxRuntimeRepository.command("restart"),
            timeoutMs = 120_000L
        )
        if (!result.isSuccess) {
            error(result.stderr.ifBlank { result.stdout }.ifBlank { appText(R.string.core_update_restart_failed) })
        }
        return true
    }

    private fun shQuote(value: String): String {
        return "'" + value.replace("'", "'\\''") + "'"
    }

    private const val TAR_BLOCK_SIZE = 512
}
