package com.example

import com.example.data.AutoFixDeckRepairer
import com.example.data.AutoFixFileCleaner
import com.example.data.SentinelHeuristicAnalyzer
import com.example.model.ActivityCategory
import com.example.model.ActivitySeverity
import com.example.model.DeckStatus
import com.example.model.FcmDeviceRecord
import com.example.model.PhotoStyle
import com.example.model.PresentationDeck
import com.example.model.PresentationLayoutTemplate
import com.example.model.PresenterProfile
import com.example.model.SlideItem
import com.example.model.SlideThemeId
import com.example.model.SupportPriority
import com.example.model.SupportTicket
import com.example.model.SupportTicketStatus
import com.example.model.UserActivityLog
import com.example.model.WatchRiskLevel
import com.google.firebase.Timestamp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.file.Files
import java.util.Date

class AutoBugFixAndAiSentinelTest {

    @Test
    fun `AutoFixDeckRepairer repairs metadata, slide numbering, bullets, count, and stuck drafts`() {
        val brokenSlides = listOf(
            SlideItem(slideNumber = 9L, title = "  ", bullets = emptyList()),
            SlideItem(slideNumber = 0L, title = "Architecture", bullets = listOf(" ", "Layer A")),
            SlideItem(slideNumber = 3L, title = "Benchmarks", bullets = listOf("99.1% uptime")),
            SlideItem(slideNumber = 99L, title = "Conclusion", bullets = listOf("Summary point"))
        )
        val brokenDeck = PresentationDeck(
            id = "deck_broken",
            userId = "u1",
            topic = "   ",
            studentName = "",
            rollNumber = " ",
            themeId = "NON_EXISTENT_THEME",
            layoutTemplateId = "BROKEN_LAYOUT",
            photoStyle = "BROKEN_STYLE",
            status = DeckStatus.DRAFT.name,
            slideCount = 1L,
            slides = brokenSlides
        )

        val (repaired, notes) = AutoFixDeckRepairer.inspectAndRepairDeck(brokenDeck)

        assertTrue(notes.isNotEmpty())
        assertEquals("Untitled Presentation", repaired.topic)
        assertEquals("FlashMind Presenter", repaired.studentName)
        assertEquals("FM-001", repaired.rollNumber)
        assertEquals(SlideThemeId.AYZENIX_CYBER.name, repaired.themeId)
        assertEquals(PresentationLayoutTemplate.AUTO_BALANCED.name, repaired.layoutTemplateId)
        assertEquals(PhotoStyle.DSLR_PHOTOJOURNALISM.name, repaired.photoStyle)
        assertEquals(4L, repaired.slideCount)
        assertEquals(DeckStatus.GENERATED.name, repaired.status)

        assertEquals(listOf(1L, 2L, 3L, 4L), repaired.slides.map { it.slideNumber })
        assertEquals("Slide 1", repaired.slides[0].title)
        assertEquals(listOf("Key insight for Slide 1"), repaired.slides[0].bullets)
        assertEquals(listOf("Layer A"), repaired.slides[1].bullets)
    }

    @Test
    fun `AutoFixDeckRepairer keeps short drafts as DRAFT and skips empty-slide decks cleanly`() {
        val shortDraft = PresentationDeck(
            id = "deck_short_draft",
            userId = "u1",
            topic = "Quick Outline",
            studentName = "Aarav",
            rollNumber = "CS-12",
            themeId = SlideThemeId.OBSIDIAN_GOLD.name,
            layoutTemplateId = PresentationLayoutTemplate.AUTO_BALANCED.name,
            photoStyle = PhotoStyle.DSLR_PHOTOJOURNALISM.name,
            status = DeckStatus.DRAFT.name,
            slideCount = 2L,
            slides = listOf(
                SlideItem(slideNumber = 1L, title = "Intro", bullets = listOf("Point 1")),
                SlideItem(slideNumber = 2L, title = "Goals", bullets = listOf("Point 2"))
            )
        )
        val (checkedShort, shortNotes) = AutoFixDeckRepairer.inspectAndRepairDeck(shortDraft)
        assertTrue(shortNotes.isEmpty())
        assertEquals(DeckStatus.DRAFT.name, checkedShort.status)

        val emptyDeck = shortDraft.copy(id = "deck_empty", slides = emptyList(), slideCount = 0L)
        val (checkedEmpty, emptyNotes) = AutoFixDeckRepairer.inspectAndRepairDeck(emptyDeck)
        assertTrue(emptyNotes.isEmpty())
        assertTrue(checkedEmpty.slides.isEmpty())
    }

    @Test
    fun `AutoFixFileCleaner deletes zero-byte and stale temp files while preserving valid media`() {
        val tempRoot = Files.createTempDirectory("flashmind_autofix_test").toFile()
        try {
            val zeroByteFile = File(tempRoot, "corrupt_slide.png").apply { createNewFile() }
            val staleTempFile = File(tempRoot, "tmp_export_old.pptx").apply {
                writeText("old temp")
                setLastModified(1_000L)
            }
            val freshTempFile = File(tempRoot, "tmp_export_fresh.pptx").apply {
                writeText("fresh temp")
            }
            val nestedDir = File(tempRoot, "nested").apply { mkdirs() }
            val healthySlideImg = File(nestedDir, "slide_cover.png").apply {
                writeText("valid image payload")
            }

            val nowMs = 1_000L + 10L * 24L * 60L * 60L * 1000L
            freshTempFile.setLastModified(nowMs - 60_000L)

            val deletedCount = AutoFixFileCleaner.pruneOrphanOrZeroByteFiles(
                directories = listOf(tempRoot),
                nowMs = nowMs
            )

            assertEquals(2, deletedCount)
            assertFalse(zeroByteFile.exists())
            assertFalse(staleTempFile.exists())
            assertTrue(freshTempFile.exists())
            assertTrue(healthySlideImg.exists())
        } finally {
            tempRoot.deleteRecursively()
        }
    }

    @Test
    fun `SentinelHeuristicAnalyzer scores Flagged, Watchlist, and Normal users accurately`() {
        val nowMs = 1_700_000_000_000L
        val recentTs = Timestamp(Date(nowMs - 30_000L))

        val students = listOf(
            PresenterProfile(userId = "u_normal", studentName = "Riya Sharma", rollNumber = "FM-101"),
            PresenterProfile(userId = "u_flagged", studentName = "Vikram Dev", rollNumber = "FM-202")
        )

        val decks = listOf(
            PresentationDeck(
                id = "d_ok",
                userId = "u_normal",
                topic = "Clean Energy",
                status = DeckStatus.GENERATED.name,
                slides = listOf(SlideItem(1L, "Solar", bullets = listOf("Clean")))
            ),
            PresentationDeck(
                id = "d_empty",
                userId = "u_flagged",
                topic = "Broken Deck",
                status = DeckStatus.DRAFT.name,
                slides = emptyList()
            ),
            PresentationDeck(
                id = "d_watch_orphan",
                userId = "u_missing_profile",
                topic = "No Profile Deck",
                studentName = "Karan",
                status = DeckStatus.GENERATED.name,
                slides = listOf(SlideItem(1L, "AI", bullets = listOf("Fast")))
            )
        )

        val flaggedBurstLogs = (1..5).map { idx ->
            UserActivityLog(
                id = "log_burst_$idx",
                userId = "u_flagged",
                userName = "Vikram Dev",
                category = if (idx == 5) ActivityCategory.BURST_ALERT.name else ActivityCategory.DECK_ERROR.name,
                severity = if (idx == 5) ActivitySeverity.CRITICAL.name else ActivitySeverity.WARNING.name,
                actionTitle = "Event $idx",
                reviewedByAdmin = false,
                createdAt = recentTs
            )
        }

        val tickets = listOf(
            SupportTicket(
                id = "t_1",
                userId = "u_flagged",
                priority = SupportPriority.HIGH.name,
                status = SupportTicketStatus.OPEN.name
            )
        )

        val devices = listOf(
            FcmDeviceRecord(userId = "u_normal", email = "riya@example.com", displayName = "Riya Sharma")
        )

        val summaries = SentinelHeuristicAnalyzer.computeUserWatchSummaries(
            students = students,
            allDecks = decks,
            activityLogs = flaggedBurstLogs,
            supportTickets = tickets,
            registeredDevices = devices,
            nowMillis = nowMs
        )

        assertEquals(3, summaries.size)
        // Highest risk user must appear first
        val flagged = summaries[0]
        assertEquals("u_flagged", flagged.userId)
        assertEquals(WatchRiskLevel.FLAGGED, flagged.riskLevel)
        assertTrue(flagged.riskScore >= 80)
        assertEquals(5, flagged.unreviewedAlertCount)

        val missingProfile = summaries.first { it.userId == "u_missing_profile" }
        assertFalse(missingProfile.hasProfileDoc)
        assertEquals(WatchRiskLevel.WATCHLIST, missingProfile.riskLevel)
        assertTrue(missingProfile.watchReasons.any { it.contains("Missing /users", ignoreCase = true) })

        val normal = summaries.first { it.userId == "u_normal" }
        assertEquals(WatchRiskLevel.NORMAL, normal.riskLevel)
        assertEquals(0, normal.riskScore)
        assertTrue(normal.hasFcmDevice)

        val snapshot = SentinelHeuristicAnalyzer.buildAiContextSnapshot(summaries, flaggedBurstLogs)
        assertTrue(snapshot.contains("TOTAL_MONITORED_USERS: 3"))
        assertTrue(snapshot.contains("FLAGGED_USERS: 1"))
        assertTrue(snapshot.contains("WATCHLIST_USERS: 1"))
        assertTrue(snapshot.contains("u_flagged"))
    }

    @Test
    fun `UserActivityLog defaults reviewedByAdmin false and resolves unknown categories safely`() {
        val defaultLog = UserActivityLog(userId = "u1", actionTitle = "Session Open")
        assertFalse(defaultLog.reviewedByAdmin)
        assertEquals(ActivitySeverity.INFO, defaultLog.resolvedSeverity())
        assertEquals(ActivityCategory.SESSION, defaultLog.resolvedCategory())

        val oddCaseLog = UserActivityLog(
            severity = "critical",
            category = "auto_fix"
        )
        assertEquals(ActivitySeverity.CRITICAL, oddCaseLog.resolvedSeverity())
        assertEquals(ActivityCategory.AUTO_FIX, oddCaseLog.resolvedCategory())

        val corruptLog = UserActivityLog(
            severity = "NOT_REAL",
            category = "BOGUS"
        )
        assertEquals(ActivitySeverity.INFO, corruptLog.resolvedSeverity())
        assertEquals(ActivityCategory.SESSION, corruptLog.resolvedCategory())
    }
}
