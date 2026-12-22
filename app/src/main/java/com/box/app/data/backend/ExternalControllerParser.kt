package com.box.app.data.backend

import org.json.JSONObject

internal data class ExternalControllerEndpoint(
    val host: String? = null,
    val port: Int? = null
)

internal data class SingBoxClashApiConfig(
    val endpoint: ExternalControllerEndpoint,
    val secret: String?
)

internal fun parseExternalControllerEndpoint(rawValue: String?): ExternalControllerEndpoint? {
    val normalized = rawValue
        ?.substringBefore('#')
        ?.trim()
        .orEmpty()
    if (normalized.isBlank()) return null

    val endpointText = normalized
        .removePrefix("external-controller:")
        .removePrefix("external_controller:")
        .trim()
        .let(::stripWrappedQuotes)

    val authority = endpointText
        .removePrefix("http://")
        .removePrefix("https://")
        .substringBefore('/')
        .substringBefore('?')
        .trim()
    if (authority.isBlank()) return null

    Regex("""^:(\d{1,5})$""")
        .matchEntire(authority)
        ?.let { match ->
            val port = parseControllerPort(match.groupValues[1]) ?: return null
            return ExternalControllerEndpoint(port = port)
        }

    Regex("""^\[(.+)]:(\d{2,5})$""")
        .matchEntire(authority)
        ?.let { match ->
            val port = parseControllerPort(match.groupValues[2]) ?: return null
            return ExternalControllerEndpoint(host = match.groupValues[1].trim(), port = port)
        }

    Regex("""^(.+):(\d{2,5})$""")
        .matchEntire(authority)
        ?.let { match ->
            val host = match.groupValues.getOrNull(1)?.trim().takeIf { !it.isNullOrBlank() }
            val port = parseControllerPort(match.groupValues.getOrNull(2))
            if (host != null && port != null) {
                return ExternalControllerEndpoint(host = host, port = port)
            }
        }

    if (authority.matches(Regex("""^\d{1,5}$"""))) {
        val port = parseControllerPort(authority) ?: return null
        return ExternalControllerEndpoint(port = port)
    }

    return null
}

internal fun parseSingBoxClashApiConfig(jsonText: String): SingBoxClashApiConfig? {
    return runCatching {
        val clashApi = JSONObject(jsonText)
            .optJSONObject("experimental")
            ?.optJSONObject("clash_api")
            ?: return null
        val endpoint = parseExternalControllerEndpoint(
            clashApi.optString("external_controller").trim().takeIf { it.isNotEmpty() }
        ) ?: return null
        SingBoxClashApiConfig(
            endpoint = endpoint,
            secret = clashApi.optString("secret").trim().takeIf { it.isNotEmpty() }
        )
    }.getOrNull()
}

private fun parseControllerPort(value: String?): Int? {
    return value?.toIntOrNull()?.takeIf { it in 1..65535 }
}

private fun stripWrappedQuotes(value: String): String {
    if (value.length < 2) return value
    val first = value.first()
    val last = value.last()
    return if ((first == '"' && last == '"') || (first == '\'' && last == '\'')) {
        value.substring(1, value.length - 1).trim()
    } else {
        value
    }
}

internal fun formatExternalControllerEndpoint(host: String?, port: Int?): String {
    val normalizedHost = host?.trim().orEmpty()
    if (normalizedHost.isBlank() || port == null) return "--"
    val displayHost = if (normalizedHost.contains(':') && !normalizedHost.startsWith('[')) {
        "[$normalizedHost]"
    } else {
        normalizedHost
    }
    return "$displayHost:$port"
}

internal fun formatHttpHost(host: String): String {
    val normalizedHost = host.trim()
    return if (normalizedHost.contains(':') && !normalizedHost.startsWith('[')) {
        "[$normalizedHost]"
    } else {
        normalizedHost
    }
}
