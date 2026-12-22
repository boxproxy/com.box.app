package com.box.app.ui.screen.tools
import androidx.compose.foundation.text.input.TextFieldState
import com.box.app.data.backend.SubscriptionRepository

import java.util.concurrent.atomic.AtomicLong

data class MihomoSubscriptionItem(
    val id: Long,
    val name: String,
    val url: String
)

private val mihomoSubscriptionItemIdGenerator = AtomicLong(System.nanoTime())

private fun nextMihomoSubscriptionItemId(): Long = mihomoSubscriptionItemIdGenerator.incrementAndGet()

fun createMihomoSubscriptionItem(
    name: String,
    url: String
): MihomoSubscriptionItem = MihomoSubscriptionItem(
    id = nextMihomoSubscriptionItemId(),
    name = name,
    url = url
)

fun createEmptyMihomoSubscriptionItem(): MihomoSubscriptionItem = MihomoSubscriptionItem(
    id = nextMihomoSubscriptionItemId(),
    name = "",
    url = ""
)

fun List<MihomoSubscriptionItem>.updateMihomoSubscriptionName(
    id: Long,
    name: String
): List<MihomoSubscriptionItem> {
    val index = indexOfFirst { it.id == id }
    if (index < 0) return this
    val current = this[index]
    if (current.name == name) return this
    return toMutableList().apply {
        this[index] = current.copy(name = name)
    }
}

fun List<MihomoSubscriptionItem>.updateMihomoSubscriptionUrl(
    id: Long,
    url: String
): List<MihomoSubscriptionItem> {
    val index = indexOfFirst { it.id == id }
    if (index < 0) return this
    val current = this[index]
    if (current.url == url) return this
    return toMutableList().apply {
        this[index] = current.copy(url = url)
    }
}

fun List<MihomoSubscriptionItem>.removeMihomoSubscriptionItemOrClear(
    id: Long
): List<MihomoSubscriptionItem> {
    val index = indexOfFirst { it.id == id }
    if (index < 0) return if (isEmpty()) listOf(createEmptyMihomoSubscriptionItem()) else this
    if (size <= 1) {
        val current = this[index]
        return listOf(current.copy(name = "", url = ""))
    }
    return toMutableList().apply { removeAt(index) }
}

internal fun buildCurrentSubscriptionSettings(
    updateSubscriptionEnabled: Boolean,
    overrideConfigEnabled: Boolean,
    pullUserAgentState: TextFieldState,
    subscriptionPathState: TextFieldState,
    mihomoProviderState: SubscriptionMihomoProviderFormState,
    mihomoItems: List<MihomoSubscriptionItem>,
    singBoxUrlState: TextFieldState
): SubscriptionRepository.SubscriptionSettings {
    val activeItems = mihomoItems
        .map { item -> item.name.trim() to item.url.trim() }
        .filter { (name, url) -> name.isNotBlank() || url.isNotBlank() }

    return SubscriptionRepository.SubscriptionSettings(
        updateSubscription = updateSubscriptionEnabled,
        renew = overrideConfigEnabled,
        pullUserAgent = pullUserAgentState.text.toString().trim().ifBlank {
            SubscriptionRepository.DEFAULT_PULL_USER_AGENT
        },
        mihomoProvidePath = subscriptionPathState.text.toString().trim(),
        mihomoUrls = activeItems.map { it.second },
        mihomoConfigs = activeItems.map { it.first },
        mihomoProviderInterval = mihomoProviderState.intervalState.text.toString().trim().ifBlank {
            ""
        },
        mihomoHealthCheckUrl = mihomoProviderState.healthCheckUrlState.text.toString().trim(),
        mihomoHealthCheckInterval = mihomoProviderState.healthCheckIntervalState.text.toString().trim(),
        mihomoHealthCheckTimeout = mihomoProviderState.healthCheckTimeoutState.text.toString().trim(),
        mihomoHealthCheckTolerance = mihomoProviderState.healthCheckToleranceState.text.toString().trim(),
        singBoxUrl = singBoxUrlState.text.toString().trim()
    )
}

internal data class SubscriptionMihomoProviderFormState(
    val intervalState: TextFieldState,
    val healthCheckUrlState: TextFieldState,
    val healthCheckIntervalState: TextFieldState,
    val healthCheckTimeoutState: TextFieldState,
    val healthCheckToleranceState: TextFieldState
)
