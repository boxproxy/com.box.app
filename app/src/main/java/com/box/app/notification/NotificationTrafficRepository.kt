package com.box.app.notification

import com.box.app.data.backend.BoxTrafficStatsReader
import com.box.app.data.backend.HomeNetSpeedRepository

class NotificationTrafficRepository {
    data class State(
        val uploadBytesPerSec: Long,
        val downloadBytesPerSec: Long,
        val totalUploadBytes: Long?,
        val totalDownloadBytes: Long?
    )

    private data class Sample(
        val source: Source,
        val totalUploadBytes: Long,
        val totalDownloadBytes: Long,
        val timeMs: Long
    )

    private enum class Source {
        Api,
        Local
    }

    private var lastSample: Sample? = null

    suspend fun load(useApi: Boolean): State? {
        return if (useApi) {
            val totals = BoxTrafficStatsReader.loadTrafficTotals(checkServiceStatus = false) ?: return resetAndNull()
            buildState(
                source = Source.Api,
                sampleUploadBytes = totals.totalUploadBytes ?: 0L,
                sampleDownloadBytes = totals.totalDownloadBytes ?: 0L,
                displayUploadBytes = totals.totalUploadBytes,
                displayDownloadBytes = totals.totalDownloadBytes
            )
        } else {
            val snapshot = HomeNetSpeedRepository.readDeviceTrafficSnapshot() ?: return resetAndNull()
            buildState(
                source = Source.Local,
                sampleUploadBytes = snapshot.txBytes,
                sampleDownloadBytes = snapshot.rxBytes,
                displayUploadBytes = snapshot.txBytes,
                displayDownloadBytes = snapshot.rxBytes
            )
        }
    }

    fun reset() {
        lastSample = null
    }

    private fun resetAndNull(): State? {
        reset()
        return null
    }

    private fun buildState(
        source: Source,
        sampleUploadBytes: Long,
        sampleDownloadBytes: Long,
        displayUploadBytes: Long?,
        displayDownloadBytes: Long?
    ): State {
        val now = System.currentTimeMillis()
        val previous = lastSample
        val uploadBytesPerSec = if (previous != null && previous.source == source) {
            val dt = (now - previous.timeMs).coerceAtLeast(1L)
            ((sampleUploadBytes - previous.totalUploadBytes).coerceAtLeast(0L) * 1000L) / dt
        } else {
            0L
        }
        val downloadBytesPerSec = if (previous != null && previous.source == source) {
            val dt = (now - previous.timeMs).coerceAtLeast(1L)
            ((sampleDownloadBytes - previous.totalDownloadBytes).coerceAtLeast(0L) * 1000L) / dt
        } else {
            0L
        }

        lastSample = Sample(
            source = source,
            totalUploadBytes = sampleUploadBytes,
            totalDownloadBytes = sampleDownloadBytes,
            timeMs = now
        )

        return State(
            uploadBytesPerSec = uploadBytesPerSec,
            downloadBytesPerSec = downloadBytesPerSec,
            totalUploadBytes = displayUploadBytes,
            totalDownloadBytes = displayDownloadBytes
        )
    }
}
