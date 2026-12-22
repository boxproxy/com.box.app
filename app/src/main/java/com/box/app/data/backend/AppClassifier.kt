package com.box.app.data.backend

import android.content.Context

object AppClassifier {
    enum class AppRegion {
        Domestic,
        Global,
        Unknown
    }

    private val domesticPackagePrefixes = listOf(
        "cn.wps",
        "com.abc",
        "com.alicloud",
        "com.alibaba",
        "com.alipay",
        "com.aliyun",
        "com.amap",
        "com.anjuke",
        "com.autonavi",
        "com.baidu",
        "com.bilibili",
        "com.boc",
        "com.bocsoft",
        "com.bytedance",
        "com.ccb",
        "com.cheetahmobile",
        "com.chinamworld",
        "com.cib",
        "com.cmbchina",
        "com.coloros",
        "com.ctrip",
        "com.dianping",
        "com.didichuxing",
        "com.douban",
        "com.eg.android.alipaygphone",
        "com.flyme",
        "com.gionee",
        "com.heytap",
        "com.hihonor",
        "com.huawei",
        "com.hypergryph",
        "com.icbc",
        "com.ifeng",
        "com.iflytek",
        "com.iqiyi",
        "com.jd",
        "com.jingdong",
        "com.kuaishou",
        "com.kugou",
        "com.kuwo",
        "com.letv",
        "com.lianjia",
        "com.meituan",
        "com.meizu",
        "com.mihoyo",
        "com.miui",
        "com.netease",
        "com.oneplus",
        "com.oplus",
        "com.oppo",
        "com.pingan",
        "com.qidian",
        "com.qihoo",
        "com.qq",
        "com.sankuai",
        "com.sdu.didi",
        "com.sina",
        "com.smile",
        "com.sohu",
        "com.ss.android",
        "com.taobao",
        "com.tencent",
        "com.tmall",
        "com.tudou",
        "com.unionpay",
        "com.vivo",
        "com.weibo",
        "com.xiaomi",
        "com.xingin",
        "com.xunmeng",
        "com.youdao",
        "com.youku",
        "com.zhihu",
        "ctrip.android",
        "me.ele",
        "tv.danmaku.bili"
    )

    private val globalPackagePrefixes = listOf(
        "ai.openai",
        "app.revanced",
        "com.adobe",
        "com.airbnb",
        "com.amazon",
        "com.android.chrome",
        "com.apple",
        "com.booking",
        "com.discord",
        "com.dropbox",
        "com.duolingo",
        "com.ebay",
        "com.expedia",
        "com.facebook",
        "com.github",
        "com.google",
        "com.instagram",
        "com.linkedin",
        "com.medium",
        "com.microsoft",
        "com.netflix",
        "com.nintendo",
        "com.openai",
        "com.paypal",
        "com.pinterest",
        "com.quora",
        "com.reddit",
        "com.skype",
        "com.slack",
        "com.snapchat",
        "com.spotify",
        "com.twitter",
        "com.uber",
        "com.valvesoftware",
        "com.whatsapp",
        "com.x",
        "com.yahoo",
        "com.zhiliaoapp.musically",
        "jp.",
        "org.mozilla",
        "org.telegram"
    )

    fun classifyPackage(packageName: String): AppRegion {
        val normalized = packageName.trim().lowercase()
        if (normalized.isBlank()) return AppRegion.Unknown

        val domestic = domesticPackagePrefixes.any { normalized.hasPackagePrefix(it) }
        val global = globalPackagePrefixes.any { normalized.hasPackagePrefix(it) }
        return when {
            domestic && !global -> AppRegion.Domestic
            global && !domestic -> AppRegion.Global
            else -> AppRegion.Unknown
        }
    }

    fun isDomesticApp(packageName: String): Boolean {
        return classifyPackage(packageName) == AppRegion.Domestic
    }

    fun isGlobalApp(packageName: String): Boolean {
        return classifyPackage(packageName) == AppRegion.Global
    }

    @Suppress("UNUSED_PARAMETER")
    fun isChinaApp(context: Context, packageName: String, apkPathHint: String? = null): Boolean {
        return isDomesticApp(packageName)
    }

    private fun String.hasPackagePrefix(prefix: String): Boolean {
        val normalizedPrefix = prefix.lowercase()
        return this == normalizedPrefix ||
            this.startsWith("$normalizedPrefix.") ||
            normalizedPrefix.endsWith(".") && this.startsWith(normalizedPrefix)
    }
}
