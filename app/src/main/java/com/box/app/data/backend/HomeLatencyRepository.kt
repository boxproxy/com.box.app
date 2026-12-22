package com.box.app.data.backend

import com.box.app.data.LatencyTarget
import kotlinx.coroutines.async
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

object HomeLatencyRepository {

    sealed interface MeasureResult {
        data class Success(val latencyMs: Long) : MeasureResult
        data object NotAvailable : MeasureResult
    }

    private val defaults = listOf(
        LatencyTarget("Baidu", "https://baidu.com"),
        LatencyTarget("Cloudflare", "https://cloudflare.com"),
        LatencyTarget("Google", "https://google.com")
    )

    private val refreshMutex = Mutex()
    private var warmupDone = false
    data class LatencyState(
        val loading: Boolean = true,
        val measured: Boolean = false,
        val results: List<MeasureResult?> = List(3) { null },
        val targets: List<LatencyTarget> = defaults
    )

    private val _state = MutableStateFlow(LatencyState())
    val state: StateFlow<LatencyState> = _state.asStateFlow()

    private val okHttpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(5, TimeUnit.SECONDS)
            .readTimeout(5, TimeUnit.SECONDS)
            .callTimeout(6, TimeUnit.SECONDS)
            .followRedirects(false)
            .build()
    }

    suspend fun ensureLoaded(targets: List<LatencyTarget>) {
        val resolvedTargets = buildResolvedTargets(targets)
        val current = _state.value
        if (current.measured && current.targets == resolvedTargets) return
        refresh(targets)
    }

    suspend fun refresh(targets: List<LatencyTarget>) = refreshMutex.withLock {
        val resolvedTargets = buildResolvedTargets(targets)
        val existing = _state.value.results
        val working = MutableList<MeasureResult?>(3) { index -> existing.getOrNull(index) }
        _state.value = LatencyState(
            loading = true,
            measured = _state.value.measured && _state.value.targets == resolvedTargets,
            results = if (_state.value.targets == resolvedTargets) existing else List(3) { null },
            targets = resolvedTargets
        )
        val results = refreshTargetsLocked(resolvedTargets) { index, result ->
            working[index] = result
            _state.value = _state.value.copy(results = working.toList())
        }
        _state.value = LatencyState(
            loading = false,
            measured = true,
            results = results.map { it },
            targets = resolvedTargets
        )
    }

    suspend fun refreshTargets(
        targets: List<LatencyTarget>,
        onProgress: suspend (index: Int, result: MeasureResult) -> Unit = { _, _ -> }
    ): List<MeasureResult> = refreshMutex.withLock {
        refreshTargetsLocked(buildResolvedTargets(targets), onProgress)
    }

    private suspend fun refreshTargetsLocked(
        resolvedTargets: List<LatencyTarget>,
        onProgress: suspend (index: Int, result: MeasureResult) -> Unit = { _, _ -> }
    ): List<MeasureResult> {
        if (!warmupDone) {
            warmupDone = true
            runCatching {
                coroutineScope {
                    resolvedTargets.map { target ->
                        async { measureLatency(target.url) }
                    }.forEach { it.await() }
                }
            }
        }

        return coroutineScope {
            val resultChannel = Channel<Pair<Int, MeasureResult>>(capacity = resolvedTargets.size)
            resolvedTargets.forEachIndexed { index, target ->
                launch {
                    resultChannel.send(index to measureLatency(target.url))
                }
            }

            val results = MutableList<MeasureResult?>(resolvedTargets.size) { null }
            repeat(resolvedTargets.size) {
                val (index, result) = resultChannel.receive()
                results[index] = result
                onProgress(index, result)
            }
            resultChannel.close()
            results.map { it ?: MeasureResult.NotAvailable }
        }
    }

    private fun buildResolvedTargets(targets: List<LatencyTarget>): List<LatencyTarget> {
        return List(3) { index ->
            targets.getOrNull(index) ?: defaults[index]
        }
    }

    private suspend fun measureLatency(url: String): MeasureResult = withContext(Dispatchers.IO) {
        try {
            val request = Request.Builder()
                .url(url)
                .get()
                .header("User-Agent", "BoxApp/Latency")
                .header("Range", "bytes=0-0")
                .build()

            val start = System.nanoTime()
            okHttpClient.newCall(request).execute().use { response ->
                if (response.code > 0) {
                    val end = System.nanoTime()
                    MeasureResult.Success((end - start) / 1_000_000)
                } else {
                    MeasureResult.NotAvailable
                }
            }
        } catch (_: Exception) {
            MeasureResult.NotAvailable
        }
    }
}
