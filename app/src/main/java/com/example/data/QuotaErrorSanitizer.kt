package com.example.data

import com.google.firebase.ai.type.QuotaExceededException

object QuotaErrorSanitizer {
    const val AYZENIX_PORTAL_URL = "ayzenix://quota-hub"

    private val EXTERNAL_AI_URL_REGEX = Regex(
        pattern = """https?://[^\s\)\]"'<>]*?(?:ai\.dev|aistudio\.google\.com|ai\.google\.dev|generativelanguage\.googleapis\.com|makersuite\.google\.com|console\.cloud\.google\.com|cloud\.google\.com/vertex-ai|ayzenix\.studio)[^\s\)\]"'<>]*""",
        option = RegexOption.IGNORE_CASE
    )

    private val QUOTA_KEYWORDS = listOf(
        "quota",
        "resource_exhausted",
        "rate limit",
        "rate-limit",
        "too many requests",
        "exceeded your current quota",
        "429",
        "ai.dev",
        "aistudio.google.com",
        "ai.google.dev",
        "generativelanguage.googleapis.com",
        "ayzenix.studio"
    )

    private val RETRY_IN_REGEX = Regex("""retry in\s+([0-9]+(?:\.[0-9]+)?s?)""", RegexOption.IGNORE_CASE)

    private fun collectCauseText(throwable: Throwable?, rawMessage: String? = null): String {
        val parts = mutableListOf<String>()
        if (!rawMessage.isNullOrBlank()) parts += rawMessage
        var current = throwable
        var depth = 0
        while (current != null && depth < 6) {
            current.localizedMessage?.takeIf { it.isNotBlank() }?.let { parts += it }
            current.message?.takeIf { it.isNotBlank() }?.let { parts += it }
            parts += current::class.java.simpleName
            current = current.cause
            depth++
        }
        return parts.joinToString(" ").lowercase()
    }

    private fun extractSpecificCauseMessage(throwable: Throwable?): String? {
        var current = throwable
        var depth = 0
        var fallbackCandidate: String? = null
        while (current != null && depth < 6) {
            val msg = current.localizedMessage?.takeIf { it.isNotBlank() }
                ?: current.message?.takeIf { it.isNotBlank() }
            if (msg != null) {
                if (!msg.equals("Something went wrong", ignoreCase = true) &&
                    !msg.equals("Unknown error", ignoreCase = true)
                ) {
                    return msg
                }
                if (fallbackCandidate == null) fallbackCandidate = msg
            }
            current = current.cause
            depth++
        }
        return fallbackCandidate
    }

    fun isQuotaOrRateLimitError(throwable: Throwable?, rawMessage: String? = null): Boolean {
        var current = throwable
        var depth = 0
        while (current != null && depth < 6) {
            if (current is QuotaExceededException) return true
            current = current.cause
            depth++
        }
        val combined = collectCauseText(throwable, rawMessage)
        return QUOTA_KEYWORDS.any { keyword -> combined.contains(keyword) }
    }

    fun isBlazeOrZeroLimitError(throwable: Throwable?, rawMessage: String? = null): Boolean {
        val combined = collectCauseText(throwable, rawMessage)
        return combined.contains("limit: 0") ||
            combined.contains("limit:0") ||
            combined.contains("blaze") ||
            combined.contains("billing")
    }

    fun containsPortalOrQuotaHint(message: String?): Boolean {
        if (message.isNullOrBlank()) return false
        val lower = message.lowercase()
        return lower.contains(AYZENIX_PORTAL_URL.lowercase()) ||
            lower.contains("quota-hub") ||
            QUOTA_KEYWORDS.any { lower.contains(it) }
    }

    private fun buildBrandedQuotaMessage(rawText: String?): String {
        val lower = rawText.orEmpty().lowercase()
        val retryHint = RETRY_IN_REGEX.find(rawText.orEmpty())?.groupValues?.getOrNull(1)?.let {
            " Retry in ~$it."
        }.orEmpty()
        val zeroLimitHint = if (lower.contains("limit: 0") || lower.contains("limit:0") || lower.contains("billing") || lower.contains("blaze")) {
            " (Project/model free-tier limit is 0 — Blaze billing or Flash-Lite 3.5 required)."
        } else {
            ""
        }
        return "AYZENIX AI capacity limit reached for this window$zeroLimitHint$retryHint Switch to Flash-Lite 3.5 or open the built-in AYZENIX Quota Website ($AYZENIX_PORTAL_URL)."
    }

    fun sanitizeAiError(
        throwable: Throwable?,
        fallbackMessage: String = "AI request could not complete. Please try again."
    ): String {
        val combined = collectCauseText(throwable)
        if (isQuotaOrRateLimitError(throwable, combined)) {
            return buildBrandedQuotaMessage(combined)
        }
        if ("app check" in combined || "403" in combined || "permission_denied" in combined) {
            return "AYZENIX AI security verification (App Check) was rejected for this build. Restart the app from launcher or ensure Firebase AI Logic is enabled."
        }
        if ("unknownhostexception" in combined || "unable to resolve host" in combined || "network is unreachable" in combined || "failed to connect" in combined) {
            return "Network connection issue while reaching AYZENIX AI. Please check your internet connection and retry."
        }
        val raw = extractSpecificCauseMessage(throwable)
        if (raw != null && raw.equals("Something went wrong", ignoreCase = true)) {
            return "AYZENIX AI stream was interrupted for this prompt. Please retry or switch between AYZENIX Hydrogen 4 and AYZENIX Lite."
        }
        return sanitizeRawMessage(raw) ?: fallbackMessage
    }

    fun sanitizeRawMessage(rawMessage: String?): String? {
        if (rawMessage.isNullOrBlank()) return null
        if (isQuotaOrRateLimitError(null, rawMessage) || EXTERNAL_AI_URL_REGEX.containsMatchIn(rawMessage)) {
            val cleaned = EXTERNAL_AI_URL_REGEX.replace(rawMessage, AYZENIX_PORTAL_URL)
            // If raw Google boilerplate quota text is present, return clean concise branded message instead
            val lower = rawMessage.lowercase()
            if (lower.contains("exceeded your current quota") ||
                lower.contains("quota metric") ||
                lower.contains("generativelanguage") ||
                lower.contains("for more information on this error") ||
                lower.contains("please retry in") ||
                lower.contains("resource_exhausted")
            ) {
                return buildBrandedQuotaMessage(rawMessage)
            }
            return cleaned
        }
        return rawMessage
    }
}
