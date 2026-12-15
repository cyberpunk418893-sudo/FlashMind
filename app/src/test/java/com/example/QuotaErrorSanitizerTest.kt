package com.example

import com.example.data.QuotaErrorSanitizer
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class QuotaErrorSanitizerTest {

    @Test
    fun stripsGoogleAiStudioAndAiDevUrlsFromQuotaMessages() {
        val rawGoogleError = RuntimeException(
            "You exceeded your current quota, please check your plan and billing details. " +
                "For more information on this error, head to: https://ai.google.dev/gemini-api/docs/rate-limits " +
                "or https://ai.dev/rate-limit or https://aistudio.google.com/app/apikey"
        )
        val sanitized = QuotaErrorSanitizer.sanitizeAiError(rawGoogleError)

        assertFalse(sanitized.contains("ai.google.dev", ignoreCase = true))
        assertFalse(sanitized.contains("ai.dev", ignoreCase = true))
        assertFalse(sanitized.contains("aistudio.google.com", ignoreCase = true))
        assertTrue(sanitized.contains(QuotaErrorSanitizer.AYZENIX_PORTAL_URL))
        assertTrue(QuotaErrorSanitizer.containsPortalOrQuotaHint(sanitized))
    }

    @Test
    fun replacesStandaloneExternalAiUrlInRawText() {
        val raw = "Details available at https://ai.dev/rate-limit?tab=usage for this key."
        val sanitized = QuotaErrorSanitizer.sanitizeRawMessage(raw).orEmpty()

        assertFalse(sanitized.contains("ai.dev", ignoreCase = true))
        assertTrue(sanitized.contains(QuotaErrorSanitizer.AYZENIX_PORTAL_URL))
    }

    @Test
    fun replacesOldUnhostedPortalUrlWithDeepLink() {
        val raw = "Check quota status at https://ayzenix.studio/quota-hub now."
        val sanitized = QuotaErrorSanitizer.sanitizeRawMessage(raw).orEmpty()

        assertFalse(sanitized.contains("ayzenix.studio", ignoreCase = true))
        assertTrue(sanitized.contains("ayzenix://quota-hub"))
        assertTrue(QuotaErrorSanitizer.containsPortalOrQuotaHint(sanitized))
    }

    @Test
    fun preservesNormalNonQuotaErrors() {
        val raw = RuntimeException("Please connect to Wi-Fi and retry.")
        val sanitized = QuotaErrorSanitizer.sanitizeAiError(raw)

        assertTrue(sanitized == "Please connect to Wi-Fi and retry.")
        assertFalse(QuotaErrorSanitizer.containsPortalOrQuotaHint(sanitized))
    }
}
