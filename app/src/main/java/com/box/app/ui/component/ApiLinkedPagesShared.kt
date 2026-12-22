package com.box.app.ui.component

import androidx.annotation.StringRes
import com.box.app.R

internal enum class ApiLinkedPage(@param:StringRes val labelRes: Int) {
    ProxySelector(R.string.nav_proxy_selector),
    Subscription(R.string.home_card_subscription),
    NetSpeed(R.string.home_card_net_speed),
    Rules(R.string.rules_page_title),
    RuleProviders(R.string.rules_tab_providers)
}

internal fun ApiLinkedPage.openAction(
    onOpenProxySelector: () -> Unit,
    onOpenNetSpeed: () -> Unit,
    onOpenSubscription: () -> Unit,
    onOpenRules: () -> Unit,
    onOpenRuleProviders: () -> Unit
): () -> Unit = when (this) {
    ApiLinkedPage.ProxySelector -> onOpenProxySelector
    ApiLinkedPage.NetSpeed -> onOpenNetSpeed
    ApiLinkedPage.Subscription -> onOpenSubscription
    ApiLinkedPage.Rules -> onOpenRules
    ApiLinkedPage.RuleProviders -> onOpenRuleProviders
}

internal fun apiLinkedPages(
    showProxySelector: Boolean,
    showRuleProviders: Boolean
): List<ApiLinkedPage> {
    return ApiLinkedPage.entries.filter { page ->
        (showProxySelector || page != ApiLinkedPage.ProxySelector) &&
            (showRuleProviders || page != ApiLinkedPage.RuleProviders)
    }
}
