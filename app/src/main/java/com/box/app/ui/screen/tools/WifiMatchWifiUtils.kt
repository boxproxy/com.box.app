package com.box.app.ui.screen.tools

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.LocationManager
import android.net.wifi.ScanResult
import android.net.wifi.WifiManager
import android.os.Build
import androidx.core.content.ContextCompat

fun requiredWifiPermissions(): Array<String> {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        arrayOf(
            Manifest.permission.NEARBY_WIFI_DEVICES,
            Manifest.permission.ACCESS_FINE_LOCATION
        )
    } else {
        arrayOf(Manifest.permission.ACCESS_FINE_LOCATION)
    }
}

fun hasWifiPermissions(context: Context): Boolean {
    return requiredWifiPermissions().all { permission ->
        ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
    }
}

fun isLocationEnabled(context: Context): Boolean {
    val manager = context.applicationContext.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
        ?: return true
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        manager.isLocationEnabled
    } else {
        @Suppress("DEPRECATION")
        manager.isProviderEnabled(LocationManager.GPS_PROVIDER) ||
            manager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)
    }
}

fun normalizeSsid(raw: String): String {
    val trimmed = raw.trim().trim('"')
    return if (
        trimmed.isBlank() ||
        trimmed == "<unknown ssid>" ||
        trimmed == WifiManager.UNKNOWN_SSID
    ) {
        "<hidden>"
    } else {
        trimmed
    }
}

@SuppressLint("MissingPermission")
fun currentWifiCandidate(context: Context): WifiMatchCandidate? {
    if (!hasWifiPermissions(context)) return null
    if (!isLocationEnabled(context)) return null

    val wifiManager = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
        ?: return null

    @Suppress("DEPRECATION")
    val info = wifiManager.connectionInfo
    if (info.networkId == -1) return null

    @Suppress("DEPRECATION")
    val ssidRaw = info.ssid.orEmpty()
    val bssidRaw = info.bssid.orEmpty()

    val ssid = normalizeSsid(ssidRaw)
    val bssid = bssidRaw.trim().lowercase()
    if (bssid.isBlank()) return null
    if (bssid == "02:00:00:00:00:00") return null
    if (bssid == "00:00:00:00:00:00") return null

    @Suppress("DEPRECATION")
    val signalLevel = info.rssi

    return WifiMatchCandidate(ssid = ssid, bssid = bssid, signalLevel = signalLevel)
}

@SuppressLint("MissingPermission")
fun loadWifiCandidates(context: Context): List<WifiMatchCandidate> {
    if (!hasWifiPermissions(context)) return emptyList()
    if (!isLocationEnabled(context)) return emptyList()

    val wifiManager = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
        ?: return emptyList()

    val scanResults: List<ScanResult> =
        runCatching { wifiManager.scanResults }.getOrDefault(emptyList())

    val scannedRaw = scanResults
        .asSequence()
        .mapNotNull { result ->
            val ssidRaw = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                result.wifiSsid?.toString().orEmpty()
            } else {
                @Suppress("DEPRECATION")
                result.SSID
            }
            val ssid = normalizeSsid(ssidRaw)
            val bssid = result.BSSID?.trim().orEmpty()
            if (bssid.isBlank()) return@mapNotNull null
            if (bssid == "02:00:00:00:00:00") return@mapNotNull null
            WifiMatchCandidate(
                ssid = ssid,
                bssid = bssid.lowercase(),
                signalLevel = result.level
            )
        }
        .toList()

    val current = currentWifiCandidate(context)
    val scanned = scannedRaw
        .asSequence()
        .filterNot { candidate ->
            current != null && candidate.bssid == current.bssid && candidate.ssid == current.ssid
        }
        .distinctBy { it.bssid + "|" + it.ssid }
        .sortedWith(
            compareByDescending<WifiMatchCandidate> { it.signalLevel ?: Int.MIN_VALUE }
                .thenBy { it.ssid }
                .thenBy { it.bssid }
        )
        .toList()

    return listOfNotNull(current) + scanned
}
