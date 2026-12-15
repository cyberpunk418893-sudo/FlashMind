package com.example.security

import java.net.URI

enum class PortalNavDecision {
    ALLOW_LOCAL,
    HANDLE_DEEP_ACTION,
    BLOCK
}

object SecurityUrlSanitizer {

    private val DANGEROUS_SCHEMES = listOf(
        "javascript:",
        "data:",
        "vbscript:",
        "file:",
        "content:",
        "intent:",
        "about:",
        "blob:",
        "http:"
    )

    fun hasDangerousScheme(raw: String): Boolean {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return false
        val lower = trimmed.lowercase()
        if (DANGEROUS_SCHEMES.any { lower.startsWith(it) }) return true
        // Block any explicit scheme other than https:
        val colonIdx = lower.indexOf(':')
        val slashIdx = lower.indexOf('/')
        if (colonIdx > 0 && (slashIdx == -1 || colonIdx < slashIdx)) {
            val scheme = lower.substring(0, colonIdx)
            if (scheme != "https") return true
        }
        return false
    }

    fun sanitizeHttpsUrl(raw: String, maxLength: Int = 400): String {
        val trimmed = raw.trim()
        if (trimmed.isBlank() || trimmed.any { it.isWhitespace() || it.isISOControl() }) return ""
        if (hasDangerousScheme(trimmed)) return ""

        val candidate = when {
            trimmed.startsWith("https://", ignoreCase = true) -> "https://" + trimmed.substring(8)
            trimmed.contains(".") -> "https://$trimmed"
            else -> return ""
        }.take(maxLength)

        val uri = runCatching { URI(candidate) }.getOrNull() ?: return ""
        if (!uri.scheme.equals("https", ignoreCase = true)) return ""
        if (!uri.rawUserInfo.isNullOrBlank()) return "" // Block https://trusted.com@evil.com phishing
        val host = uri.host?.trim().orEmpty()
        if (host.isBlank() || !host.contains('.') || host.startsWith('.') || host.endsWith('.')) return ""
        return candidate
    }

    fun sanitizeExternalWebUrl(raw: String, maxLength: Int = 500): String {
        val trimmed = raw.trim()
        if (trimmed.isBlank() || trimmed.any { it.isWhitespace() || it.isISOControl() }) return ""
        if (!trimmed.startsWith("https://", ignoreCase = true)) return ""
        return sanitizeHttpsUrl(trimmed, maxLength = maxLength)
    }

    fun sanitizeMeetingHttpsUrl(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.isBlank()) return ""
        return sanitizeHttpsUrl(trimmed, maxLength = 300)
    }

    fun sanitizeSocialProfileUrl(
        raw: String,
        allowedDomains: Set<String>,
        defaultBaseUrl: String,
        maxLength: Int = 250
    ): String {
        val trimmed = raw.trim()
        if (trimmed.isBlank() || trimmed.any { it.isWhitespace() || it.isISOControl() }) return ""
        if (hasDangerousScheme(trimmed)) return ""

        val firstSegment = trimmed.substringBefore('/').lowercase()
        val candidate = when {
            trimmed.startsWith("https://", ignoreCase = true) -> sanitizeHttpsUrl(trimmed, maxLength)
            allowedDomains.any { firstSegment == it || firstSegment == "www.$it" } ->
                sanitizeHttpsUrl("https://$trimmed", maxLength)
            else -> {
                val handle = trimmed.removePrefix("@").trim('/').replace(" ", "")
                if (handle.isBlank() || handle.contains(':')) ""
                else sanitizeHttpsUrl("$defaultBaseUrl$handle", maxLength)
            }
        }
        return candidate.take(maxLength)
    }

    fun normalizeAurixHandle(raw: String, defaultDomain: String = "aurix.id"): String {
        val cleanDomain = defaultDomain.trim().lowercase()
            .removePrefix("https://").removePrefix("http://").trim('/').ifBlank { "aurix.id" }
        val trimmed = raw.trim().replace(" ", "")
        if (trimmed.isBlank()) return ""
        return when {
            trimmed.contains("@") -> trimmed.take(100)
            trimmed.uppercase().startsWith("AURIX-") || trimmed.uppercase().startsWith("AYZ-") ->
                trimmed.uppercase().take(48)
            else -> "${trimmed.lowercase()}@$cleanDomain".take(100)
        }
    }

    fun buildAurixSsoLaunchUrl(
        portalUrl: String,
        aurixHandle: String,
        state: String
    ): String {
        val base = sanitizeHttpsUrl(portalUrl, maxLength = 300)
        if (base.isBlank()) return ""
        val sep = if (base.contains("?")) "&" else "?"
        val encHandle = java.net.URLEncoder.encode(aurixHandle, "UTF-8")
        val encRedirect = java.net.URLEncoder.encode("ayzenix://aurix-sso", "UTF-8")
        val encState = java.net.URLEncoder.encode(state, "UTF-8")
        return "$base${sep}client_id=flashmind&handle=$encHandle&redirect_uri=$encRedirect&state=$encState"
    }

    fun isAllowedPortalWebViewNavigation(rawUrl: String?): PortalNavDecision {
        val raw = rawUrl?.trim().orEmpty()
        if (raw.isBlank() || raw.any { it.isISOControl() }) return PortalNavDecision.BLOCK
        val uri = runCatching { URI(raw) }.getOrNull() ?: return PortalNavDecision.BLOCK
        val scheme = uri.scheme?.lowercase().orEmpty()
        val host = uri.host?.lowercase().orEmpty()
        return when {
            scheme == "ayzenix" && host == "quota-hub" -> PortalNavDecision.HANDLE_DEEP_ACTION
            scheme == "https" && host == "ayzenix.local" -> PortalNavDecision.ALLOW_LOCAL
            else -> PortalNavDecision.BLOCK
        }
    }
}

data class AurixSsoCallback(
    val token: String,
    val aurixHandle: String,
    val workspace: String
)

object DeepLinkValidator {
    private val JOIN_CODE_REGEX = Regex("^[A-Z0-9]{6,12}$")

    fun isQuotaHubDeepLink(rawUri: String?): Boolean {
        val raw = rawUri?.trim().orEmpty()
        if (raw.isBlank()) return false
        val uri = runCatching { URI(raw) }.getOrNull() ?: return false
        return uri.scheme.equals("ayzenix", ignoreCase = true) &&
            uri.host.equals("quota-hub", ignoreCase = true)
    }

    fun extractClassroomJoinCode(rawUri: String?): String? {
        val raw = rawUri?.trim().orEmpty()
        if (raw.isBlank()) return null
        val uri = runCatching { URI(raw) }.getOrNull() ?: return null
        if (!uri.scheme.equals("ayzenix", ignoreCase = true) ||
            !uri.host.equals("join", ignoreCase = true)
        ) {
            return null
        }
        val segment = uri.path.orEmpty().trim('/').substringBefore('/').uppercase()
        return segment.takeIf { JOIN_CODE_REGEX.matches(it) }
    }

    fun extractAurixSsoCallback(rawUri: String?, expectedState: String?): AurixSsoCallback? {
        val raw = rawUri?.trim().orEmpty()
        if (raw.isBlank()) return null
        val uri = runCatching { URI(raw) }.getOrNull() ?: return null
        if (!uri.scheme.equals("ayzenix", ignoreCase = true) ||
            !uri.host.equals("aurix-sso", ignoreCase = true)
        ) {
            return null
        }
        val params = parseQueryParams(uri.rawQuery.orEmpty())
        val state = params["state"].orEmpty()
        val expected = expectedState?.trim().orEmpty()
        if (expected.isNotBlank() && state != expected) {
            return null
        }
        val token = params["custom_token"]?.takeIf { it.isNotBlank() }
            ?: params["token"]?.takeIf { it.isNotBlank() }
            ?: return null
        val handle = params["aurix_id"]?.takeIf { it.isNotBlank() }
            ?: params["handle"].orEmpty()
        val workspace = params["workspace"].orEmpty()
        return AurixSsoCallback(
            token = token.take(4096),
            aurixHandle = handle.take(100),
            workspace = workspace.take(80)
        )
    }

    private fun parseQueryParams(rawQuery: String): Map<String, String> {
        if (rawQuery.isBlank()) return emptyMap()
        return rawQuery.split('&').mapNotNull { pair ->
            val idx = pair.indexOf('=')
            if (idx <= 0) return@mapNotNull null
            val key = runCatching { java.net.URLDecoder.decode(pair.substring(0, idx), "UTF-8") }
                .getOrNull()?.trim().orEmpty()
            val value = runCatching { java.net.URLDecoder.decode(pair.substring(idx + 1), "UTF-8") }
                .getOrNull()?.trim().orEmpty()
            if (key.isBlank()) null else key to value
        }.toMap()
    }
}
