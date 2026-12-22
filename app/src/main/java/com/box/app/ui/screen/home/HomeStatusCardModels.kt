package com.box.app.ui.screen.home

import androidx.compose.ui.graphics.Color
import androidx.annotation.StringRes
import com.box.app.R

enum class HomeServiceStatus(
    val accentColor: Color,
    val containerColor: Color
) {
    Running(
        accentColor = Color(0xFF2DA44E),
        containerColor = Color(0xFFDFFAE4)
    ),
    Stopped(
        accentColor = Color(0xFF6B7280),
        containerColor = Color(0xFFF1F3F5)
    ),
    Error(
        accentColor = Color(0xFFCF222E),
        containerColor = Color(0xFFFDE7E9)
    ),
    Transition(
        accentColor = Color(0xFFD29922),
        containerColor = Color(0xFFFFF1D6)
    )
}

internal enum class HomeServiceTransitionAction(
    val targetRunning: Boolean,
    @param:StringRes val statusTextRes: Int
) {
    Start(
        targetRunning = true,
        statusTextRes = R.string.home_service_status_starting
    ),
    Stop(
        targetRunning = false,
        statusTextRes = R.string.home_service_status_stopping
    ),
    Restart(
        targetRunning = true,
        statusTextRes = R.string.home_service_status_restarting
    )
}

data class HomeStatusCardState(
    val status: HomeServiceStatus,
    val pidText: String,
    val uptimeText: String,
    val coreName: String,
    val modeName: String,
    val activeConfigName: String,
    val cpuUsagePercent: Float,
    val memoryUsedMb: Int,
    val memoryTotalMb: Int,
    val infoLine2: String = "",
    val infoLine3: String = ""
)

fun buildPreviewHomeStatusCardState(): HomeStatusCardState = HomeStatusCardState(
    status = HomeServiceStatus.Running,
    pidText = "2481",
    uptimeText = "02:18:46",
    coreName = "Mihomo",
    modeName = "TUN",
    activeConfigName = "config.yaml",
    cpuUsagePercent = 24.6f,
    memoryUsedMb = 382,
    memoryTotalMb = 1024
)

fun buildPreviewStoppedHomeStatusCardState(): HomeStatusCardState = HomeStatusCardState(
    status = HomeServiceStatus.Stopped,
    pidText = "",
    uptimeText = "",
    coreName = "Mihomo",
    modeName = "TUN",
    activeConfigName = "config.yaml",
    cpuUsagePercent = 0f,
    memoryUsedMb = 0,
    memoryTotalMb = 1024
)

fun buildPreviewTransitionHomeStatusCardState(): HomeStatusCardState = HomeStatusCardState(
    status = HomeServiceStatus.Transition,
    pidText = "",
    uptimeText = "",
    coreName = "Mihomo",
    modeName = "TUN",
    activeConfigName = "config.yaml",
    cpuUsagePercent = 0f,
    memoryUsedMb = 0,
    memoryTotalMb = 1024
)

fun buildPreviewErrorHomeStatusCardState(): HomeStatusCardState = HomeStatusCardState(
    status = HomeServiceStatus.Error,
    pidText = "",
    uptimeText = "",
    coreName = "",
    modeName = "",
    activeConfigName = "",
    cpuUsagePercent = 0f,
    memoryUsedMb = 0,
    memoryTotalMb = 1024,
    infoLine2 = "",
    infoLine3 = ""
)

internal fun statusTextRes(status: HomeServiceStatus): Int = when (status) {
    HomeServiceStatus.Running -> R.string.home_service_status_running
    HomeServiceStatus.Stopped -> R.string.home_service_status_stopped
    HomeServiceStatus.Error -> R.string.home_service_status_error
    HomeServiceStatus.Transition -> R.string.home_service_status_transition
}

internal data class HomeRuntimeConfigLineState(
    val coreModeText: String,
    val configName: String,
    val fallbackText: String
) {
    val text: String
        get() = if (configName.isBlank()) {
            fallbackText
        } else {
            "$coreModeText · $configName"
        }

    val hasConfigName: Boolean
        get() = configName.isNotBlank()
}

internal data class HomeStatusTextContent(
    val statusLine: String,
    val detailLine: String,
    val runtimeConfigLine: HomeRuntimeConfigLineState,
    val detailIsRuntimeConfig: Boolean
)

internal fun buildHomeRuntimeConfigLine(
    coreName: String,
    modeName: String,
    activeConfigName: String,
    missingConfigText: String,
    emptyConfigText: String
): HomeRuntimeConfigLineState {
    val coreAndMode = listOf(coreName, modeName).filter { it.isNotBlank() }
    if (coreAndMode.isEmpty()) {
        return HomeRuntimeConfigLineState(
            coreModeText = "",
            configName = "",
            fallbackText = emptyConfigText
        )
    }
    return HomeRuntimeConfigLineState(
        coreModeText = coreAndMode.joinToString(separator = " · "),
        configName = activeConfigName.ifBlank { missingConfigText },
        fallbackText = ""
    )
}
