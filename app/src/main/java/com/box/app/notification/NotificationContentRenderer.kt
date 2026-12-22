package com.box.app.notification

import android.content.Context
import com.box.app.R
import com.box.app.data.AppSettings
import com.box.app.data.backend.BoxServiceStatusReader
import com.box.app.data.backend.HomeNetSpeedRepository
import java.util.Locale
import kotlin.math.max

class NotificationContentRenderer(
    private val context: Context
) {
    data class Rendered(
        val title: String,
        val content: String,
        val expandedText: String
    )

    data class TemplateData(
        val core: String? = null,
        val mode: String? = null,
        val config: String? = null
    )

    private data class RuntimeStatus(
        val statusText: String,
        val pidText: String,
        val coreText: String,
        val modeText: String,
        val configText: String,
        val uptimeText: String,
        val cpuText: String,
        val memoryText: String,
        val uploadText: String,
        val downloadText: String,
        val totalUploadText: String,
        val totalDownloadText: String
    )

    fun render(
        settings: AppSettings,
        status: BoxServiceStatusReader.ServiceStatus,
        loadedAtMs: Long,
        traffic: NotificationTrafficRepository.State?,
        templateData: TemplateData = TemplateData()
    ): Rendered {
        val totalUploadText = traffic?.totalUploadBytes?.let(HomeNetSpeedRepository::formatBytes) ?: "-"
        val totalDownloadText = traffic?.totalDownloadBytes?.let(HomeNetSpeedRepository::formatBytes) ?: "-"
        val runtimeStatus = RuntimeStatus(
            statusText = context.getString(R.string.home_service_status_running),
            pidText = status.pidText.ifBlank { "-" },
            coreText = templateData.core.orEmpty().ifBlank { "-" },
            modeText = templateData.mode.orEmpty().ifBlank { "-" },
            configText = templateData.config.orEmpty().ifBlank { "-" },
            uptimeText = formatUptime(status, loadedAtMs),
            cpuText = formatCpu(status.cpuUsagePercent),
            memoryText = formatMemory(status.memoryPssMb),
            uploadText = HomeNetSpeedRepository.formatSpeed((traffic?.uploadBytesPerSec ?: 0L).toDouble()),
            downloadText = HomeNetSpeedRepository.formatSpeed((traffic?.downloadBytesPerSec ?: 0L).toDouble()),
            totalUploadText = totalUploadText,
            totalDownloadText = totalDownloadText
        )

        val fallbackTitle = AppSettings.DEFAULT_NOTIFICATION_TITLE
        val title = applyTemplate(settings.notificationTitle, runtimeStatus).ifBlank { fallbackTitle }
        val content = applyTemplate(settings.notificationContent, runtimeStatus)
            .trim()
            .ifBlank { applyTemplate(AppSettings.DEFAULT_NOTIFICATION_CONTENT, runtimeStatus).trim() }
        val expandedText = content.ifBlank {
            applyTemplate(AppSettings.DEFAULT_NOTIFICATION_CONTENT, runtimeStatus).trim()
        }
        return Rendered(
            title = title,
            content = content.lineSequence().firstOrNull { it.isNotBlank() } ?: expandedText,
            expandedText = expandedText
        )
    }

    fun templateRequiresProfileData(settings: AppSettings): Boolean {
        val template = "${settings.notificationTitle}\n${settings.notificationContent}"
        return template.contains("{core}") ||
            template.contains("{mode}") ||
            template.contains("{config}")
    }

    private fun applyTemplate(
        template: String,
        status: RuntimeStatus
    ): String {
        return template
            .replace("{status}", status.statusText)
            .replace("{pid}", status.pidText)
            .replace("{core}", status.coreText)
            .replace("{mode}", status.modeText)
            .replace("{config}", status.configText)
            .replace("{proxyGroup}", "-")
            .replace("{currentProxy}", "-")
            .replace("{uptime}", status.uptimeText)
            .replace("{cpu}", status.cpuText)
            .replace("{memory}", status.memoryText)
            .replace("{upload}", status.uploadText)
            .replace("{download}", status.downloadText)
            .replace("{totalUpload}", status.totalUploadText)
            .replace("{totalDownload}", status.totalDownloadText)
    }

    private fun formatCpu(value: Float): String {
        return String.format(Locale.US, "%.0f%%", value.coerceAtLeast(0f))
    }

    private fun formatMemory(value: Int): String {
        return if (value > 0) "$value MB" else "-"
    }

    private fun formatUptime(
        status: BoxServiceStatusReader.ServiceStatus,
        loadedAtMs: Long
    ): String {
        val minutes = if (status.startedSec != null) {
            max(0, ((System.currentTimeMillis() / 1000 - status.startedSec).toInt() / 60))
        } else {
            val base = status.uptimeMinutes ?: return ""
            val extra = ((System.currentTimeMillis() - loadedAtMs).coerceAtLeast(0L) / 60_000L).toInt()
            base + extra
        }
        return when {
            minutes < 1 -> context.getString(R.string.home_uptime_less_than_minute)
            minutes < 60 -> context.getString(R.string.home_uptime_minutes, minutes)
            else -> {
                val hours = minutes / 60
                val remainingMinutes = minutes % 60
                if (hours >= 24) {
                    val days = hours / 24
                    val remainingHours = hours % 24
                    context.getString(
                        R.string.home_uptime_days_hours_minutes,
                        days,
                        remainingHours,
                        remainingMinutes
                    )
                } else {
                    context.getString(R.string.home_uptime_hours_minutes, hours, remainingMinutes)
                }
            }
        }
    }
}
