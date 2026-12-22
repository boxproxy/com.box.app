package com.box.app.data.backend

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.Locale
import java.util.concurrent.TimeUnit

object HomePublicIpRepository {

    data class PublicGeoIpInfo(
        val ip: String,
        val country: String,
        val countryCode: String,
        val asn: String,
        val asnOrganization: String,
        val isp: String
    )

    data class PublicIpState(
        val summary: PublicGeoIpInfo?,
        val ipv4: PublicGeoIpInfo?,
        val ipv6: PublicGeoIpInfo?
    )

    data class CachedPublicIpState(
        val loading: Boolean = true,
        val data: PublicIpState = PublicIpState(
            summary = null,
            ipv4 = null,
            ipv6 = null
        ),
        val loaded: Boolean = false
    )

    private val refreshMutex = Mutex()
    private val _state = MutableStateFlow(CachedPublicIpState())
    val state: StateFlow<CachedPublicIpState> = _state.asStateFlow()

    private val okHttpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(5, TimeUnit.SECONDS)
            .readTimeout(5, TimeUnit.SECONDS)
            .callTimeout(6, TimeUnit.SECONDS)
            .followRedirects(true)
            .build()
    }

    suspend fun ensureLoaded() {
        if (_state.value.loaded) return
        refresh()
    }

    suspend fun refresh() = refreshMutex.withLock {
        _state.value = _state.value.copy(loading = true)
        val data = getPublicIpState()
        _state.value = CachedPublicIpState(
            loading = false,
            data = data,
            loaded = true
        )
    }

    suspend fun getPublicIpState(): PublicIpState = withContext(Dispatchers.IO) {
        val ipv4 = fetchPublicGeoIp("https://api-ipv4.ip.sb/geoip")
        val ipv6 = fetchPublicGeoIp("https://api-ipv6.ip.sb/geoip")
        PublicIpState(
            summary = ipv4 ?: ipv6,
            ipv4 = ipv4,
            ipv6 = ipv6
        )
    }

    private fun fetchPublicGeoIp(endpoint: String): PublicGeoIpInfo? {
        return try {
            val request = Request.Builder()
                .url(endpoint)
                .get()
                .header("User-Agent", "BoxApp/Android")
                .build()

            okHttpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return null
                val body = response.body.string()
                val json = JSONObject(body)
                val asnValue = json.opt("asn")
                PublicGeoIpInfo(
                    ip = json.optString("ip", "-").ifBlank { "-" },
                    country = json.optString("country", "-").ifBlank { "-" },
                    countryCode = json.optString("country_code", "-")
                        .ifBlank { "-" }
                        .uppercase(Locale.getDefault()),
                    asn = when (asnValue) {
                        null -> "-"
                        is Number -> asnValue.toLong().toString()
                        else -> asnValue.toString().ifBlank { "-" }
                    },
                    asnOrganization = json.optString("asn_organization", "-").ifBlank { "-" },
                    isp = json.optString("isp", "-").ifBlank { "-" }
                )
            }
        } catch (_: Exception) {
            null
        }
    }
}
