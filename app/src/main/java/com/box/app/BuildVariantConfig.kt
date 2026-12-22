package com.box.app

import com.box.app.data.backend.BoxRuntimeRepository

object BuildVariantConfig {
    const val isBfr: Boolean = false

    const val supportsCnip: Boolean = true
    const val supportsAutoModifyConfig: Boolean = true
    const val supportsBoxOnlyOtherProxyOptions: Boolean = true
    const val supportsBootAutoStartSetting: Boolean = true
    const val supportsAcceleratedDownloadSetting: Boolean = true
    const val supportsBssidWifiMatching: Boolean = true
    const val supportsHotspotConfig: Boolean = true

    const val brandName: String = "Box"

    const val projectGitHubUrl: String = "https://github.com/boxproxy/boxproxy"

    fun configDirectoryForCore(binName: String): String =
        BoxRuntimeRepository.coreDirectoryName(binName)

    fun activeConfigKeyForCore(binName: String): String = when (binName) {
        "mihomo" -> "name_mihomo_config"
        "sing-box" -> "name_sing_config"
        else -> "name_${binName}_config"
    }

    fun subscriptionUrlKey(): String = "subscription_url_mihomo"

    fun subscriptionProvideConfigKey(): String = "name_provide_mihomo_config"

    fun subscriptionProvidePathKey(): String = "mihomo_provide_path"
}
