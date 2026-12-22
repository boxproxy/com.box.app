package com.box.app.data.backend

import android.content.ContentValues
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import com.box.app.AppApplication
import java.io.File
import java.util.Locale

object BoxDatabaseStore {
    private const val DB_NAME = "box.db"
    private const val TABLE_RUNTIME_PROFILE = "runtime_profile"
    private const val TABLE_APP_SETTINGS = "app_settings"
    private const val TABLE_APP_SELECTION = "app_selection"
    private const val TABLE_APP_GID_LIST = "app_gid_list"
    private const val TABLE_CNIP_SETTINGS = "cnip_settings"
    private const val TABLE_CNIP_FORCE_UIDS = "cnip_force_uids"
    private const val TABLE_CNIP_FORCE_APPS = "cnip_force_apps"
    private const val TABLE_WIFI_MATCH_SETTINGS = "wifi_match_settings"
    private const val TABLE_WIFI_MATCH_SSIDS = "wifi_match_ssids"
    private const val TABLE_WIFI_MATCH_BSSIDS = "wifi_match_bssids"
    private const val TABLE_HOTSPOT_SETTINGS = "hotspot_settings"
    private const val TABLE_HOTSPOT_INTERFACE_SETTINGS = "hotspot_interface_settings"
    private const val TABLE_HOTSPOT_AP_INTERFACES = "hotspot_ap_interfaces"
    private const val TABLE_BLOCKED_INTERFACES = "blocked_interfaces"
    private const val TABLE_HOTSPOT_MACS = "hotspot_macs"
    private const val TABLE_INTRANET_BYPASS_SETTINGS = "intranet_bypass_settings"
    private const val TABLE_INTRANET_IPV4_CIDRS = "intranet_ipv4_cidrs"
    private const val TABLE_INTRANET_IPV6_CIDRS = "intranet_ipv6_cidrs"
    private const val DEFAULT_CNIP_IPV4_URL = "https://github.com/Hackl0us/GeoIP2-CN/raw/release/CN-ip-cidr.txt"
    private const val DEFAULT_CNIP_IPV6_URL = "https://ispip.clang.cn/all_cn_ipv6.txt"

    data class CnipRecord(
        val bypassCnip: Boolean,
        val mode: String,
        val bypassIpv4: Boolean,
        val bypassIpv6: Boolean,
        val ipv4File: String,
        val ipv4Url: String,
        val ipv6File: String,
        val ipv6Url: String,
        val forceProxyUids: Set<String>,
        val forceProxyApps: List<String>
    )

    data class WifiMatchRecord(
        val networkControlEnabled: Boolean,
        val useOnWifiDisconnect: Boolean,
        val useOnWifiConnect: Boolean,
        val enableSsidMatching: Boolean,
        val enableNetworkControlLog: Boolean,
        val listMode: String,
        val ssids: List<String>,
        val bssids: List<String>
    )

    data class HotspotRecord(
        val macFilterEnabled: Boolean,
        val macFilterMode: String,
        val hotspotApInterfaces: List<String>,
        val blockedInterfaces: List<String>,
        val macs: List<String>
    )

    data class BypassRulesRecord(
        val ipv4Cidrs: List<String>,
        val ipv6Cidrs: List<String>,
        val blockedInterfaces: List<String>
    )

    fun databaseFile(): File {
        return BoxRuntimeRepository.paths().runDir.parentFile?.resolve(DB_NAME)
            ?: File(AppApplication.appContext.filesDir, DB_NAME)
    }

    fun loadRuntimeProfile(): BoxRuntimeRepository.Profile {
        return withDatabase { db ->
            ensureSchema(db)
            ensureDefaultRows(db)
            queryRuntimeProfile(db) ?: BoxRuntimeRepository.Profile()
        } ?: BoxRuntimeRepository.Profile()
    }

    fun saveRuntimeProfile(profile: BoxRuntimeRepository.Profile) {
        withDatabase { db ->
            ensureSchema(db)
            ensureDefaultRows(db)
            db.beginTransaction()
            try {
                val values = ContentValues().apply {
                    put("id", 1)
                    put("core_name", profile.coreName)
                    put("mode", profile.mode)
                    put("proxy_mode", profile.proxyMode)
                    put("auto_sync_config", bool(profile.autoSyncConfig))
                    put("performance_mode", bool(profile.performanceMode))
                    put("clean_vendor_firewall", bool(profile.cleanVendorFirewall))
                    put("ipv6_mode", BoxRuntimeRepository.normalizeIpv6Mode(profile.ipv6Mode))
                    put("config_name", profile.configName)
                    put("tproxy_port", profile.tproxyPort)
                    put("redir_port", profile.redirPort)
                    put("quic", profile.quic)
                    put("mihomo_dns_forward", profile.mihomoDnsForward)
                    put("mihomo_dns_port", profile.mihomoDnsPort)
                    put("proxy_tcp", bool(profile.proxyTcp))
                    put("proxy_udp", bool(profile.proxyUdp))
                    put("dns_hijack_tcp", bool(profile.dnsHijackTcp))
                    put("dns_hijack_udp", bool(profile.dnsHijackUdp))
                    put("dns_hijack_mode", profile.dnsHijackMode)
                    put("cgroup_memcg", bool(profile.cgroupMemcg))
                    put("memcg_limit", profile.memcgLimit)
                    put("taskset_cpu", bool(profile.tasksetCpu))
                    put("allow_cpu", profile.allowCpu)
                    put("cgroup_blkio", bool(profile.cgroupBlkio))
                    put("weight", profile.weight)
                    put("bypass_cn", bool(profile.bypassCn))
                    put("tun_device", profile.tunDevice)
                    put("fake_ip_range", profile.fakeIpRange)
                    put("fake_ip6_range", profile.fakeIp6Range)
                    put("boot_auto_start", bool(profile.bootAutoStart))
                    putLegacyRuntimeProfileValues(db, this, profile)
                }
                db.insertWithOnConflict(TABLE_RUNTIME_PROFILE, null, values, SQLiteDatabase.CONFLICT_REPLACE)
                db.setTransactionSuccessful()
            } finally {
                db.endTransaction()
            }
        }
    }

    fun saveAppLanguage(language: String) {
        withDatabase { db ->
            ensureSchema(db)
            db.insertWithOnConflict(
                TABLE_APP_SETTINGS,
                null,
                ContentValues().apply {
                    put("key", KEY_APP_LANGUAGE)
                    put("value", normalizeAppLanguage(language))
                },
                SQLiteDatabase.CONFLICT_REPLACE
            )
        }
    }

    fun readSelectedUids(): Set<String> {
        return withDatabase { db ->
            ensureSchema(db)
            queryStringSet(db, TABLE_APP_SELECTION, "uid")
        }.orEmpty()
    }

    fun writeSelectedUids(uids: Set<String>) {
        withDatabase { db ->
            ensureSchema(db)
            db.beginTransaction()
            try {
                db.delete(TABLE_APP_SELECTION, null, null)
                uids.asSequence()
                    .map { it.trim() }
                    .filter { it.isNotEmpty() && it.all(Char::isDigit) }
                    .distinct()
                    .sortedBy { it.toLongOrNull() ?: Long.MAX_VALUE }
                    .forEach { uid ->
                        db.insertOrThrow(
                            TABLE_APP_SELECTION,
                            null,
                            ContentValues().apply {
                                put("uid", uid)
                            }
                        )
                    }
                db.setTransactionSuccessful()
            } finally {
                db.endTransaction()
            }
        }
    }

    fun readGidList(): List<String> {
        return withDatabase { db ->
            ensureSchema(db)
            queryStringList(db, TABLE_APP_GID_LIST, "value")
                .filter { it.all(Char::isDigit) }
        }.orEmpty()
    }

    fun writeGidList(gids: Collection<String>) {
        withDatabase { db ->
            ensureSchema(db)
            db.beginTransaction()
            try {
                replaceStringList(
                    db,
                    TABLE_APP_GID_LIST,
                    gids.asSequence()
                        .map { it.trim() }
                        .filter { it.isNotEmpty() && it.all(Char::isDigit) }
                        .distinct()
                        .sortedBy { it.toLongOrNull() ?: Long.MAX_VALUE }
                        .toList()
                )
                db.setTransactionSuccessful()
            } finally {
                db.endTransaction()
            }
        }
    }

    fun loadCnipRecord(): CnipRecord {
        return withDatabase { db ->
            ensureSchema(db)
            ensureDefaultRows(db)
            val settingsCursor = db.query(
                TABLE_CNIP_SETTINGS,
                arrayOf(
                    "bypass_cnip",
                    "cnip_mode",
                    "bypass_ipv4",
                    "bypass_ipv6",
                    "ipv4_file",
                    "ipv4_url",
                    "ipv6_file",
                    "ipv6_url"
                ),
                "id = 1",
                null,
                null,
                null,
                null
            )
            val forceUids = queryStringSet(db, TABLE_CNIP_FORCE_UIDS, "uid")
            val forceApps = queryStringList(db, TABLE_CNIP_FORCE_APPS, "value")
            settingsCursor.use { cursor ->
                if (!cursor.moveToFirst()) {
                    return@withDatabase CnipRecord(
                        bypassCnip = false,
                        mode = "ipset",
                        bypassIpv4 = false,
                        bypassIpv6 = false,
                        ipv4File = File(BoxRuntimeRepository.paths().stateDir, "cn_ip.txt").absolutePath,
                        ipv4Url = DEFAULT_CNIP_IPV4_URL,
                        ipv6File = File(BoxRuntimeRepository.paths().stateDir, "cn_ipv6.txt").absolutePath,
                        ipv6Url = DEFAULT_CNIP_IPV6_URL,
                        forceProxyUids = forceUids,
                        forceProxyApps = forceApps
                    )
                }
                CnipRecord(
                    bypassCnip = cursor.getBoolean(0),
                    mode = normalizeCnipMode(cursor.getStringOrDefault(1, "ipset")),
                    bypassIpv4 = cursor.getBoolean(2),
                    bypassIpv6 = cursor.getBoolean(3),
                    ipv4File = cursor.getStringOrDefault(4, File(BoxRuntimeRepository.paths().stateDir, "cn_ip.txt").absolutePath),
                    ipv4Url = cursor.getStringOrDefault(5, DEFAULT_CNIP_IPV4_URL),
                    ipv6File = cursor.getStringOrDefault(6, File(BoxRuntimeRepository.paths().stateDir, "cn_ipv6.txt").absolutePath),
                    ipv6Url = cursor.getStringOrDefault(7, DEFAULT_CNIP_IPV6_URL),
                    forceProxyUids = forceUids,
                    forceProxyApps = forceApps
                )
            }
        } ?: CnipRecord(
            bypassCnip = false,
            mode = "ipset",
            bypassIpv4 = false,
            bypassIpv6 = false,
            ipv4File = File(BoxRuntimeRepository.paths().stateDir, "cn_ip.txt").absolutePath,
            ipv4Url = DEFAULT_CNIP_IPV4_URL,
            ipv6File = File(BoxRuntimeRepository.paths().stateDir, "cn_ipv6.txt").absolutePath,
            ipv6Url = DEFAULT_CNIP_IPV6_URL,
            forceProxyUids = emptySet(),
            forceProxyApps = emptyList()
        )
    }

    fun loadWifiMatchRecord(): WifiMatchRecord {
        return withDatabase { db ->
            ensureSchema(db)
            ensureDefaultRows(db)
            val settingsCursor = db.query(
                TABLE_WIFI_MATCH_SETTINGS,
                arrayOf(
                    "network_control_enabled",
                    "use_on_wifi_disconnect",
                    "use_on_wifi_connect",
                    "enable_ssid_matching",
                    "enable_network_control_log",
                    "list_mode"
                ),
                "id = 1",
                null,
                null,
                null,
                null
            )
            val ssids = queryStringList(db, TABLE_WIFI_MATCH_SSIDS, "value")
            val bssids = queryStringList(db, TABLE_WIFI_MATCH_BSSIDS, "value")
            settingsCursor.use { cursor ->
                if (!cursor.moveToFirst()) {
                    return@withDatabase defaultWifiMatchRecord(ssids, bssids)
                }
                WifiMatchRecord(
                    networkControlEnabled = cursor.getBoolean(0, false),
                    useOnWifiDisconnect = cursor.getBoolean(1, true),
                    useOnWifiConnect = cursor.getBoolean(2, true),
                    enableSsidMatching = cursor.getBoolean(3, false),
                    enableNetworkControlLog = cursor.getBoolean(4, true),
                    listMode = cursor.getStringOrDefault(5, "blacklist"),
                    ssids = ssids,
                    bssids = bssids
                )
            }
        } ?: defaultWifiMatchRecord(emptyList(), emptyList())
    }

    fun saveWifiMatchRecord(record: WifiMatchRecord) {
        withDatabase { db ->
            ensureSchema(db)
            ensureDefaultRows(db)
            db.beginTransaction()
            try {
                db.update(
                    TABLE_WIFI_MATCH_SETTINGS,
                    ContentValues().apply {
                        put("network_control_enabled", bool(record.networkControlEnabled))
                        put("use_on_wifi_disconnect", bool(record.useOnWifiDisconnect))
                        put("use_on_wifi_connect", bool(record.useOnWifiConnect))
                        put("enable_ssid_matching", bool(record.enableSsidMatching))
                        put("enable_network_control_log", bool(record.enableNetworkControlLog))
                        put("list_mode", record.listMode)
                    },
                    "id = 1",
                    null
                )
                replaceStringList(db, TABLE_WIFI_MATCH_SSIDS, record.ssids)
                replaceStringList(db, TABLE_WIFI_MATCH_BSSIDS, record.bssids)
                db.setTransactionSuccessful()
            } finally {
                db.endTransaction()
            }
        }
    }

    fun loadHotspotRecord(): HotspotRecord {
        return withDatabase { db ->
            ensureSchema(db)
            ensureDefaultRows(db)
            val settingsCursor = db.query(
                TABLE_HOTSPOT_SETTINGS,
                arrayOf("mac_filter", "mac_mode"),
                "id = 1",
                null,
                null,
                null,
                null
            )
            val hotspotApInterfaces = queryStringList(db, TABLE_HOTSPOT_AP_INTERFACES, "value")
            val blockedInterfaces = queryStringList(db, TABLE_BLOCKED_INTERFACES, "value")
            val macs = queryStringList(db, TABLE_HOTSPOT_MACS, "value")
            settingsCursor.use { cursor ->
                if (!cursor.moveToFirst()) {
                    return@withDatabase defaultHotspotRecord(hotspotApInterfaces, blockedInterfaces, macs)
                }
                if (hotspotApInterfaces.isEmpty()) {
                    return@withDatabase defaultHotspotRecord(hotspotApInterfaces, blockedInterfaces, macs)
                }
                HotspotRecord(
                    macFilterEnabled = cursor.getBoolean(0, false),
                    macFilterMode = cursor.getStringOrDefault(1, "blacklist"),
                    hotspotApInterfaces = hotspotApInterfaces,
                    blockedInterfaces = blockedInterfaces,
                    macs = macs
                )
            }
        } ?: defaultHotspotRecord(emptyList(), emptyList(), emptyList())
    }

    fun saveHotspotRecord(record: HotspotRecord) {
        withDatabase { db ->
            ensureSchema(db)
            ensureDefaultRows(db)
            db.beginTransaction()
            try {
                db.update(
                    TABLE_HOTSPOT_SETTINGS,
                    ContentValues().apply {
                        put("mac_filter", bool(record.macFilterEnabled))
                        put("mac_mode", record.macFilterMode)
                    },
                    "id = 1",
                    null
                )
                replaceStringList(db, TABLE_HOTSPOT_AP_INTERFACES, record.hotspotApInterfaces)
                replaceStringList(db, TABLE_BLOCKED_INTERFACES, record.blockedInterfaces)
                replaceStringList(db, TABLE_HOTSPOT_MACS, record.macs)
                db.setTransactionSuccessful()
            } finally {
                db.endTransaction()
            }
        }
    }

    fun saveCnipRecord(record: CnipRecord) {
        withDatabase { db ->
            ensureSchema(db)
            ensureDefaultRows(db)
            db.beginTransaction()
            try {
                db.update(
                    TABLE_CNIP_SETTINGS,
                    ContentValues().apply {
                        put("bypass_cnip", bool(record.bypassCnip))
                        put("cnip_mode", normalizeCnipMode(record.mode))
                        put("bypass_ipv4", bool(record.bypassIpv4))
                        put("bypass_ipv6", bool(record.bypassIpv6))
                        put("ipv4_file", record.ipv4File)
                        put("ipv4_url", record.ipv4Url)
                        put("ipv6_file", record.ipv6File)
                        put("ipv6_url", record.ipv6Url)
                    },
                    "id = 1",
                    null
                )
                db.delete(TABLE_CNIP_FORCE_UIDS, null, null)
                record.forceProxyUids.asSequence()
                    .map { it.trim() }
                    .filter { it.isNotEmpty() && it.all(Char::isDigit) }
                    .distinct()
                    .sortedBy { it.toLongOrNull() ?: Long.MAX_VALUE }
                    .forEach { uid ->
                        db.insertOrThrow(
                            TABLE_CNIP_FORCE_UIDS,
                            null,
                            ContentValues().apply { put("uid", uid) }
                        )
                    }
                replaceStringList(db, TABLE_CNIP_FORCE_APPS, record.forceProxyApps)
                db.setTransactionSuccessful()
            } finally {
                db.endTransaction()
            }
        }
    }

    fun loadBypassRulesRecord(): BypassRulesRecord {
        return withDatabase { db ->
            ensureSchema(db)
            ensureDefaultRows(db)
            BypassRulesRecord(
                ipv4Cidrs = queryStringList(db, TABLE_INTRANET_IPV4_CIDRS, "value"),
                ipv6Cidrs = queryStringList(db, TABLE_INTRANET_IPV6_CIDRS, "value"),
                blockedInterfaces = queryStringList(db, TABLE_BLOCKED_INTERFACES, "value")
            )
        } ?: BypassRulesRecord(
            ipv4Cidrs = defaultIntranetIpv4Cidrs,
            ipv6Cidrs = defaultIntranetIpv6Cidrs,
            blockedInterfaces = emptyList()
        )
    }

    fun saveBypassRulesRecord(record: BypassRulesRecord) {
        withDatabase { db ->
            ensureSchema(db)
            ensureDefaultRows(db)
            db.beginTransaction()
            try {
                db.insertWithOnConflict(
                    TABLE_INTRANET_BYPASS_SETTINGS,
                    null,
                    ContentValues().apply {
                        put("id", 1)
                        put("initialized", 1)
                    },
                    SQLiteDatabase.CONFLICT_REPLACE
                )
                db.insertWithOnConflict(
                    TABLE_HOTSPOT_INTERFACE_SETTINGS,
                    null,
                    ContentValues().apply {
                        put("id", 1)
                        put("initialized", 1)
                    },
                    SQLiteDatabase.CONFLICT_REPLACE
                )
                replaceStringList(db, TABLE_INTRANET_IPV4_CIDRS, record.ipv4Cidrs)
                replaceStringList(db, TABLE_INTRANET_IPV6_CIDRS, record.ipv6Cidrs)
                replaceStringList(db, TABLE_BLOCKED_INTERFACES, record.blockedInterfaces)
                db.setTransactionSuccessful()
            } finally {
                db.endTransaction()
            }
        }
    }

    private fun ensureSchema(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS $TABLE_RUNTIME_PROFILE (
                id INTEGER PRIMARY KEY CHECK(id = 1),
                core_name TEXT NOT NULL,
                mode TEXT NOT NULL,
                proxy_mode TEXT NOT NULL,
                auto_sync_config INTEGER NOT NULL,
                performance_mode INTEGER NOT NULL,
                clean_vendor_firewall INTEGER NOT NULL DEFAULT 0,
                ipv6_mode TEXT NOT NULL DEFAULT 'enable',
                config_name TEXT NOT NULL,
                tproxy_port TEXT NOT NULL,
                redir_port TEXT NOT NULL,
                quic TEXT NOT NULL,
                mihomo_dns_forward TEXT NOT NULL,
                mihomo_dns_port TEXT NOT NULL,
                proxy_tcp INTEGER NOT NULL,
                proxy_udp INTEGER NOT NULL,
                dns_hijack_tcp INTEGER NOT NULL,
                dns_hijack_udp INTEGER NOT NULL,
                dns_hijack_mode TEXT NOT NULL,
                cgroup_memcg INTEGER NOT NULL,
                memcg_limit TEXT NOT NULL,
                taskset_cpu INTEGER NOT NULL,
                allow_cpu TEXT NOT NULL,
                cgroup_blkio INTEGER NOT NULL,
                weight TEXT NOT NULL,
                bypass_cn INTEGER NOT NULL,
                tun_device TEXT NOT NULL,
                fake_ip_range TEXT NOT NULL,
                fake_ip6_range TEXT NOT NULL,
                boot_auto_start INTEGER NOT NULL
            )
            """.trimIndent()
        )
        ensureColumn(db, TABLE_RUNTIME_PROFILE, "boot_auto_start", "INTEGER NOT NULL DEFAULT 0")
        ensureColumn(db, TABLE_RUNTIME_PROFILE, "clean_vendor_firewall", "INTEGER NOT NULL DEFAULT 0")
        ensureColumn(db, TABLE_RUNTIME_PROFILE, "ipv6_mode", "TEXT NOT NULL DEFAULT 'enable'")
        ensureColumn(db, TABLE_RUNTIME_PROFILE, "taskset_cpu", "INTEGER NOT NULL DEFAULT 0")
        migrateLegacyRuntimeProfileColumns(db)
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS $TABLE_APP_SELECTION (
                uid INTEGER PRIMARY KEY
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS $TABLE_APP_SETTINGS (
                key TEXT PRIMARY KEY,
                value TEXT NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS $TABLE_APP_GID_LIST (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                value TEXT NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS $TABLE_CNIP_SETTINGS (
                id INTEGER PRIMARY KEY CHECK(id = 1),
                bypass_cnip INTEGER NOT NULL,
                cnip_mode TEXT NOT NULL DEFAULT 'ipset',
                bypass_ipv4 INTEGER NOT NULL,
                bypass_ipv6 INTEGER NOT NULL,
                ipv4_file TEXT NOT NULL,
                ipv4_url TEXT NOT NULL,
                ipv6_file TEXT NOT NULL,
                ipv6_url TEXT NOT NULL
            )
            """.trimIndent()
        )
        ensureColumn(db, TABLE_CNIP_SETTINGS, "cnip_mode", "TEXT NOT NULL DEFAULT 'ipset'")
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS $TABLE_CNIP_FORCE_UIDS (
                uid INTEGER PRIMARY KEY
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS $TABLE_CNIP_FORCE_APPS (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                value TEXT NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS $TABLE_WIFI_MATCH_SETTINGS (
                id INTEGER PRIMARY KEY CHECK(id = 1),
                network_control_enabled INTEGER NOT NULL,
                use_on_wifi_disconnect INTEGER NOT NULL,
                use_on_wifi_connect INTEGER NOT NULL,
                enable_ssid_matching INTEGER NOT NULL,
                enable_network_control_log INTEGER NOT NULL,
                list_mode TEXT NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS $TABLE_WIFI_MATCH_SSIDS (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                value TEXT NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS $TABLE_WIFI_MATCH_BSSIDS (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                value TEXT NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS $TABLE_HOTSPOT_SETTINGS (
                id INTEGER PRIMARY KEY CHECK(id = 1),
                mac_filter INTEGER NOT NULL,
                mac_mode TEXT NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS $TABLE_HOTSPOT_INTERFACE_SETTINGS (
                id INTEGER PRIMARY KEY CHECK(id = 1),
                initialized INTEGER NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS $TABLE_HOTSPOT_AP_INTERFACES (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                value TEXT NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS $TABLE_BLOCKED_INTERFACES (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                value TEXT NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS $TABLE_HOTSPOT_MACS (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                value TEXT NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS $TABLE_INTRANET_BYPASS_SETTINGS (
                id INTEGER PRIMARY KEY CHECK(id = 1),
                initialized INTEGER NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS $TABLE_INTRANET_IPV4_CIDRS (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                value TEXT NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS $TABLE_INTRANET_IPV6_CIDRS (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                value TEXT NOT NULL
            )
            """.trimIndent()
        )
    }

    private fun ensureDefaultRows(db: SQLiteDatabase) {
        val profile = BoxRuntimeRepository.Profile()
        db.insertWithOnConflict(
            TABLE_RUNTIME_PROFILE,
            null,
            ContentValues().apply {
                put("id", 1)
                put("core_name", profile.coreName)
                put("mode", profile.mode)
                put("proxy_mode", profile.proxyMode)
                put("auto_sync_config", bool(profile.autoSyncConfig))
                put("performance_mode", bool(profile.performanceMode))
                put("clean_vendor_firewall", bool(profile.cleanVendorFirewall))
                put("ipv6_mode", BoxRuntimeRepository.normalizeIpv6Mode(profile.ipv6Mode))
                put("config_name", profile.configName)
                put("tproxy_port", profile.tproxyPort)
                put("redir_port", profile.redirPort)
                put("quic", profile.quic)
                put("mihomo_dns_forward", profile.mihomoDnsForward)
                put("mihomo_dns_port", profile.mihomoDnsPort)
                put("proxy_tcp", bool(profile.proxyTcp))
                put("proxy_udp", bool(profile.proxyUdp))
                put("dns_hijack_tcp", bool(profile.dnsHijackTcp))
                put("dns_hijack_udp", bool(profile.dnsHijackUdp))
                put("dns_hijack_mode", profile.dnsHijackMode)
                put("cgroup_memcg", bool(profile.cgroupMemcg))
                put("memcg_limit", profile.memcgLimit)
                put("taskset_cpu", bool(profile.tasksetCpu))
                put("allow_cpu", profile.allowCpu)
                put("cgroup_blkio", bool(profile.cgroupBlkio))
                put("weight", profile.weight)
                put("bypass_cn", bool(profile.bypassCn))
                put("tun_device", profile.tunDevice)
                put("fake_ip_range", profile.fakeIpRange)
                put("fake_ip6_range", profile.fakeIp6Range)
                put("boot_auto_start", bool(profile.bootAutoStart))
                putLegacyRuntimeProfileValues(db, this, profile)
            },
            SQLiteDatabase.CONFLICT_IGNORE
        )
        db.insertWithOnConflict(
            TABLE_APP_SETTINGS,
            null,
            ContentValues().apply {
                put("key", KEY_APP_LANGUAGE)
                put("value", defaultAppLanguage())
            },
            SQLiteDatabase.CONFLICT_IGNORE
        )
        db.insertWithOnConflict(
            TABLE_CNIP_SETTINGS,
            null,
            ContentValues().apply {
                put("id", 1)
                put("bypass_cnip", 0)
                put("cnip_mode", "ipset")
                put("bypass_ipv4", 0)
                put("bypass_ipv6", 0)
                put("ipv4_file", File(BoxRuntimeRepository.paths().stateDir, "cn_ip.txt").absolutePath)
                put("ipv4_url", DEFAULT_CNIP_IPV4_URL)
                put("ipv6_file", File(BoxRuntimeRepository.paths().stateDir, "cn_ipv6.txt").absolutePath)
                put("ipv6_url", DEFAULT_CNIP_IPV6_URL)
            },
            SQLiteDatabase.CONFLICT_IGNORE
        )
        fillDefaultCnipUrls(db)
        db.insertWithOnConflict(
            TABLE_WIFI_MATCH_SETTINGS,
            null,
            ContentValues().apply {
                put("id", 1)
                put("network_control_enabled", 0)
                put("use_on_wifi_disconnect", 1)
                put("use_on_wifi_connect", 1)
                put("enable_ssid_matching", 0)
                put("enable_network_control_log", 1)
                put("list_mode", "blacklist")
            },
            SQLiteDatabase.CONFLICT_IGNORE
        )
        db.insertWithOnConflict(
            TABLE_HOTSPOT_SETTINGS,
            null,
            ContentValues().apply {
                put("id", 1)
                put("mac_filter", 0)
                put("mac_mode", "blacklist")
            },
            SQLiteDatabase.CONFLICT_IGNORE
        )
        val intranetInitialized = db.insertWithOnConflict(
            TABLE_INTRANET_BYPASS_SETTINGS,
            null,
            ContentValues().apply {
                put("id", 1)
                put("initialized", 1)
            },
            SQLiteDatabase.CONFLICT_IGNORE
        )
        if (intranetInitialized != -1L &&
            queryStringList(db, TABLE_INTRANET_IPV4_CIDRS, "value").isEmpty() &&
            queryStringList(db, TABLE_INTRANET_IPV6_CIDRS, "value").isEmpty()
        ) {
            defaultIntranetIpv4Cidrs.forEachIndexed { index, cidr ->
                db.insertWithOnConflict(
                    TABLE_INTRANET_IPV4_CIDRS,
                    null,
                    ContentValues().apply {
                        put("id", index + 1)
                        put("value", cidr)
                    },
                    SQLiteDatabase.CONFLICT_IGNORE
                )
            }
            defaultIntranetIpv6Cidrs.forEachIndexed { index, cidr ->
                db.insertWithOnConflict(
                    TABLE_INTRANET_IPV6_CIDRS,
                    null,
                    ContentValues().apply {
                        put("id", index + 1)
                        put("value", cidr)
                    },
                    SQLiteDatabase.CONFLICT_IGNORE
                )
            }
        }
        val hotspotApInterfaces = queryStringList(db, TABLE_HOTSPOT_AP_INTERFACES, "value")
        val blockedInterfaces = queryStringList(db, TABLE_BLOCKED_INTERFACES, "value")
        if (
            hotspotApInterfaces.toSet() == legacyHotspotApInterfaces.toSet() &&
            blockedInterfaces.isEmpty()
        ) {
            db.delete(TABLE_HOTSPOT_AP_INTERFACES, null, null)
        }
        normalizeStringTable(db, TABLE_HOTSPOT_AP_INTERFACES)
        normalizeStringTable(db, TABLE_BLOCKED_INTERFACES)
        normalizeStringTable(db, TABLE_INTRANET_IPV4_CIDRS)
        normalizeStringTable(db, TABLE_INTRANET_IPV6_CIDRS)
    }

    private fun normalizeCnipMode(value: String?): String {
        return when (value?.trim()?.lowercase()) {
            "ebpf" -> "ebpf"
            else -> "ipset"
        }
    }

    private fun fillDefaultCnipUrls(db: SQLiteDatabase) {
        db.update(
            TABLE_CNIP_SETTINGS,
            ContentValues().apply {
                put("ipv4_url", DEFAULT_CNIP_IPV4_URL)
            },
            "id = 1 AND (ipv4_url IS NULL OR TRIM(ipv4_url) = '')",
            null
        )
        db.update(
            TABLE_CNIP_SETTINGS,
            ContentValues().apply {
                put("ipv6_url", DEFAULT_CNIP_IPV6_URL)
            },
            "id = 1 AND (ipv6_url IS NULL OR TRIM(ipv6_url) = '')",
            null
        )
    }

    private fun queryRuntimeProfile(db: SQLiteDatabase): BoxRuntimeRepository.Profile? {
        val cursor = db.query(
            TABLE_RUNTIME_PROFILE,
            arrayOf(
                "core_name",
                "mode",
                "proxy_mode",
                "auto_sync_config",
                "performance_mode",
                "clean_vendor_firewall",
                "ipv6_mode",
                "config_name",
                "tproxy_port",
                "redir_port",
                "quic",
                "mihomo_dns_forward",
                "mihomo_dns_port",
                "proxy_tcp",
                "proxy_udp",
                "dns_hijack_tcp",
                "dns_hijack_udp",
                "dns_hijack_mode",
                "cgroup_memcg",
                "memcg_limit",
                "taskset_cpu",
                "allow_cpu",
                "cgroup_blkio",
                "weight",
                "bypass_cn",
                "tun_device",
                "fake_ip_range",
                "fake_ip6_range",
                "boot_auto_start"
            ),
            "id = 1",
            null,
            null,
            null,
            null
        )
        return cursor.use { c ->
            if (!c.moveToFirst()) return null
            BoxRuntimeRepository.Profile(
                coreName = c.getStringOrDefault(0, "mihomo"),
                mode = BoxRuntimeRepository.normalizeNetworkMode(c.getStringOrDefault(1, "tun")),
                proxyMode = c.getStringOrDefault(2, "core"),
                autoSyncConfig = c.getBoolean(3, true),
                performanceMode = c.getBoolean(4, false),
                cleanVendorFirewall = c.getBoolean(5, false),
                ipv6Mode = BoxRuntimeRepository.normalizeIpv6Mode(c.getStringOrDefault(6, "")),
                configName = c.getStringOrDefault(7, ""),
                tproxyPort = c.getStringOrDefault(8, "9898"),
                redirPort = c.getStringOrDefault(9, "9797"),
                quic = c.getStringOrDefault(10, "enable"),
                mihomoDnsForward = c.getStringOrDefault(11, "enable"),
                mihomoDnsPort = c.getStringOrDefault(12, "1053"),
                proxyTcp = c.getBoolean(13, true),
                proxyUdp = c.getBoolean(14, true),
                dnsHijackTcp = c.getBoolean(15, true),
                dnsHijackUdp = c.getBoolean(16, true),
                dnsHijackMode = c.getStringOrDefault(17, "tproxy"),
                cgroupMemcg = c.getBoolean(18, false),
                memcgLimit = c.getStringOrDefault(19, "100M"),
                tasksetCpu = c.getBoolean(20, false),
                allowCpu = c.getStringOrDefault(21, "0-7"),
                cgroupBlkio = c.getBoolean(22, false),
                weight = c.getStringOrDefault(23, ""),
                bypassCn = c.getBoolean(24, false),
                tunDevice = c.getStringOrDefault(25, "meta"),
                fakeIpRange = c.getStringOrDefault(26, "198.18.0.1/16"),
                fakeIp6Range = c.getStringOrDefault(27, "fc00::/18"),
                bootAutoStart = c.getBoolean(28, false)
            )
        }
    }

    private fun ensureColumn(
        db: SQLiteDatabase,
        table: String,
        column: String,
        definition: String
    ) {
        if (!hasColumn(db, table, column)) {
            db.execSQL("ALTER TABLE $table ADD COLUMN $column $definition")
        }
    }

    private fun migrateLegacyRuntimeProfileColumns(db: SQLiteDatabase) {
        if (hasColumn(db, TABLE_RUNTIME_PROFILE, "cgroup_cpuset") &&
            hasColumn(db, TABLE_RUNTIME_PROFILE, "taskset_cpu")
        ) {
            db.execSQL(
                """
                UPDATE $TABLE_RUNTIME_PROFILE
                SET taskset_cpu = cgroup_cpuset
                WHERE id = 1 AND taskset_cpu = 0 AND cgroup_cpuset != 0
                """.trimIndent()
            )
        }
        if (hasColumn(db, TABLE_RUNTIME_PROFILE, "ipv6") &&
            hasColumn(db, TABLE_RUNTIME_PROFILE, "ipv6_mode")
        ) {
            db.execSQL(
                """
                UPDATE $TABLE_RUNTIME_PROFILE
                SET ipv6_mode = CASE WHEN ipv6 = 0 THEN 'bypass' ELSE 'enable' END
                WHERE id = 1 AND (ipv6_mode IS NULL OR ipv6_mode = '')
                """.trimIndent()
            )
        }
    }

    private fun putLegacyRuntimeProfileValues(
        db: SQLiteDatabase,
        values: ContentValues,
        profile: BoxRuntimeRepository.Profile
    ) {
        if (hasColumn(db, TABLE_RUNTIME_PROFILE, "cgroup_cpuset")) {
            values.put("cgroup_cpuset", bool(profile.tasksetCpu))
        }
        if (hasColumn(db, TABLE_RUNTIME_PROFILE, "ipv6")) {
            values.put("ipv6", bool(BoxRuntimeRepository.normalizeIpv6Mode(profile.ipv6Mode) == "enable"))
        }
    }

    private fun hasColumn(db: SQLiteDatabase, table: String, column: String): Boolean {
        val cursor = db.rawQuery("PRAGMA table_info($table)", null)
        return cursor.use { c ->
            var found = false
            while (c.moveToNext()) {
                if (c.getStringOrNull(1) == column) {
                    found = true
                    break
                }
            }
            found
        }
    }

    private fun queryStringSet(db: SQLiteDatabase, table: String, column: String): Set<String> {
        val cursor = db.query(table, arrayOf(column), null, null, null, null, column)
        return cursor.use { c ->
            buildSet {
                while (c.moveToNext()) {
                    c.getStringOrNull(0)?.trim()
                        ?.takeIf { it.isNotEmpty() }
                        ?.let(::add)
                }
            }
        }
    }

    private fun queryStringList(db: SQLiteDatabase, table: String, column: String): List<String> {
        return normalizedStringList(queryRawStringList(db, table, column))
    }

    private fun queryRawStringList(db: SQLiteDatabase, table: String, column: String): List<String> {
        val cursor = db.query(table, arrayOf(column), null, null, null, null, "id")
        return cursor.use { c ->
            buildList {
                while (c.moveToNext()) {
                    c.getStringOrNull(0)?.trim()
                        ?.takeIf { it.isNotEmpty() }
                        ?.let(::add)
                }
            }
        }
    }

    private fun normalizeStringTable(db: SQLiteDatabase, table: String, column: String = "value") {
        val rawValues = queryRawStringList(db, table, column)
        val normalizedValues = normalizedStringList(rawValues)
        if (rawValues != normalizedValues) {
            replaceStringList(db, table, normalizedValues)
        }
    }

    private fun normalizedStringList(values: List<String>): List<String> {
        return values.asSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
            .toList()
    }

    private fun replaceStringList(db: SQLiteDatabase, table: String, values: List<String>) {
        db.delete(table, null, null)
        normalizedStringList(values)
            .forEach { value ->
                db.insertOrThrow(
                    table,
                    null,
                    ContentValues().apply {
                        put("value", value)
                    }
                )
            }
    }

    private fun defaultWifiMatchRecord(
        ssids: List<String>,
        bssids: List<String>
    ): WifiMatchRecord {
        return WifiMatchRecord(
            networkControlEnabled = false,
            useOnWifiDisconnect = true,
            useOnWifiConnect = true,
            enableSsidMatching = false,
            enableNetworkControlLog = true,
            listMode = "blacklist",
            ssids = ssids,
            bssids = bssids
        )
    }

    private fun defaultHotspotRecord(
        hotspotApInterfaces: List<String>,
        blockedInterfaces: List<String>,
        macs: List<String>
    ): HotspotRecord {
        return HotspotRecord(
            macFilterEnabled = false,
            macFilterMode = "blacklist",
            hotspotApInterfaces = hotspotApInterfaces.ifEmpty { listOf("wlan2") },
            blockedInterfaces = blockedInterfaces,
            macs = macs
        )
    }

    private val legacyHotspotApInterfaces = listOf("ap+", "wlan+", "rndis+", "swlan+", "ncm+", "eth+")

    private val defaultIntranetIpv4Cidrs = listOf(
        "0.0.0.0/8",
        "10.0.0.0/8",
        "100.64.0.0/10",
        "127.0.0.0/8",
        "169.254.0.0/16",
        "172.16.0.0/12",
        "192.0.0.0/24",
        "192.0.2.0/24",
        "192.88.99.0/24",
        "192.168.0.0/16",
        "198.51.100.0/24",
        "203.0.113.0/24",
        "224.0.0.0/4",
        "240.0.0.0/4",
        "255.255.255.0/24",
        "255.255.255.255/32"
    )

    private val defaultIntranetIpv6Cidrs = listOf(
        "::/128",
        "::1/128",
        "::ffff:0:0/96",
        "100::/64",
        "64:ff9b::/96",
        "2001::/32",
        "2001:10::/28",
        "2001:20::/28",
        "2001:db8::/32",
        "2002::/16",
        "fe80::/10",
        "ff00::/8"
    )

    private fun <T> withDatabase(block: (SQLiteDatabase) -> T): T? {
        val file = databaseFile()
        file.parentFile?.mkdirs()
        val db = SQLiteDatabase.openOrCreateDatabase(file, null)
        return try {
            block(db)
        } finally {
            db.close()
        }
    }

    private fun Cursor.getBoolean(index: Int, default: Boolean = false): Boolean {
        return if (isNull(index)) default else getInt(index) != 0
    }

    private fun Cursor.getStringOrDefault(index: Int, default: String): String {
        return getStringOrNull(index) ?: default
    }

    private fun Cursor.getStringOrNull(index: Int): String? {
        return if (isNull(index)) null else getString(index)
    }

    private fun bool(value: Boolean): Int = if (value) 1 else 0

    private fun normalizeAppLanguage(value: String): String {
        return if (value.equals("en", ignoreCase = true)) "en" else "zh-CN"
    }

    private fun defaultAppLanguage(): String {
        return if (Locale.getDefault().language.equals("zh", ignoreCase = true)) "zh-CN" else "en"
    }

    private const val KEY_APP_LANGUAGE = "app_language"
}
