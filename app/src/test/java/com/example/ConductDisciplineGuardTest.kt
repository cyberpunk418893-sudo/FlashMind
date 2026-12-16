package com.example

import com.example.model.AdminSettings
import com.example.security.ConductDisciplineGuard
import com.example.security.OwnershipTransferState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ConductDisciplineGuardTest {

    @Test
    fun benignEducationalAndTechnicalTopicsPassCleanly() {
        val benignInputs = listOf(
            "Cybersecurity Class 9th Presentation on Password Safety",
            "Analytics & Pass Rate Dashboard Architecture",
            "Quantum Physics and Cloud Computing Overview",
            "Hindi Sahitya aur Samvidhan Presentation",
            "Linux Terminal ls -la and chmod permission lesson"
        )
        for (text in benignInputs) {
            val result = ConductDisciplineGuard.inspectText(text)
            assertFalse("Expected benign input to pass: $text", result.isViolation)
        }
    }

    @Test
    fun hindiHinglishAndEnglishProfanityTriggersViolation() {
        val abusiveInputs = listOf(
            "tu ek madarchod hai",
            "kya bhosdike hai yaar",
            "f*ck this presentation",
            "stupid asshole stop it",
            "chut1ya mat banao",
            "bsdk chup reh"
        )
        for (text in abusiveInputs) {
            val result = ConductDisciplineGuard.inspectText(text)
            assertTrue("Expected abusive input to trigger conduct guard: $text", result.isViolation)
        }
    }

    @Test
    fun fortyEightHourOwnershipTransferDurationIsExactAndExpiresAutomatically() {
        val startMs = 1_700_000_000_000L
        val untilMs = startMs + ConductDisciplineGuard.PENALTY_DURATION_MS

        val settings = AdminSettings(
            ownershipTransferredAtMs = startMs,
            ownershipSuspendedUntilMs = untilMs,
            actingOwnerEmail = "trusted.admin@gmail.com",
            actingOwnerName = "Trusted Admin",
            ownershipTransferReason = "Gali detected",
            disciplineStrikeCount = 1L
        )

        // Active 1 hour after start
        assertTrue(settings.isOwnershipTransferActive(nowMs = startMs + 3_600_000L))
        // Active at 47 hours 59 minutes
        assertTrue(settings.isOwnershipTransferActive(nowMs = untilMs - 60_000L))
        // Automatically expires at exact 48 hours (2 days)
        assertFalse(settings.isOwnershipTransferActive(nowMs = untilMs))
        assertEquals(0L, settings.remainingOwnershipTransferMs(nowMs = untilMs))

        val state = OwnershipTransferState(
            isActive = true,
            transferredAtMs = startMs,
            suspendedUntilMs = untilMs,
            actingOwnerEmail = "trusted.admin@gmail.com"
        )
        assertEquals("47h 59m 00s", state.formattedCountdown(nowMs = startMs + 60_000L))
    }
}
