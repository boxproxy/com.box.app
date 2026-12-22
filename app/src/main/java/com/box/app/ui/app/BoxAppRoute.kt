package com.box.app.ui.app

import androidx.compose.runtime.staticCompositionLocalOf
import kotlinx.serialization.Serializable
import top.yukonga.miuix.kmp.nav.core.NavKey

internal val LocalBoxAppRouteNavigator = staticCompositionLocalOf<(BoxAppRoute) -> Unit> { { _ -> } }

@Serializable
sealed interface BoxAppRoute : NavKey {
    @Serializable data object Main : BoxAppRoute
    @Serializable data object ProxySelector : BoxAppRoute
    @Serializable data object WebUi : BoxAppRoute
    @Serializable data object SubStore : BoxAppRoute
    @Serializable data object LatencyTargets : BoxAppRoute
    @Serializable data object CustomPolicyIcons : BoxAppRoute
    @Serializable data object ThemeSettings : BoxAppRoute
    @Serializable data object NotificationSettings : BoxAppRoute
    @Serializable data object ProxyConfig : BoxAppRoute
    @Serializable data object OtherProxyConfig : BoxAppRoute
    @Serializable data object SubscriptionManagement : BoxAppRoute
    @Serializable data object CnipSettings : BoxAppRoute
    @Serializable data object ModuleFiles : BoxAppRoute
    @Serializable data object ShellScripts : BoxAppRoute
    @Serializable data class ModuleFileEditor(val relativePath: String) : BoxAppRoute
    @Serializable data object LogViewer : BoxAppRoute
    @Serializable data object NetSpeedLocalDetails : BoxAppRoute
    @Serializable data object SubscriptionLocalDetails : BoxAppRoute
    @Serializable data object NetSpeedDetails : BoxAppRoute
    @Serializable data object SubscriptionDetails : BoxAppRoute
    @Serializable data object Rules : BoxAppRoute
    @Serializable data object AppManagement : BoxAppRoute
    @Serializable data object WifiMatch : BoxAppRoute
    @Serializable data object HotspotConfig : BoxAppRoute
    @Serializable data object BypassRules : BoxAppRoute
    @Serializable data object About : BoxAppRoute
    @Serializable data object AboutSponsorship : BoxAppRoute
    @Serializable data object AboutLibraries : BoxAppRoute
    @Serializable data class AboutLibraryDetail(val libraryId: String) : BoxAppRoute
}
