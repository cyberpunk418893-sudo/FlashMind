package com.example.data

import android.content.Context
import com.example.data.local.PresentationHistoryRepository
import com.example.model.AutoBugFixReport
import com.example.model.BugFixFinding
import com.example.model.BugFixSeverity
import com.example.model.DeckStatus
import com.example.model.PhotoStyle
import com.example.model.PresentationDeck
import com.example.model.PresentationLayoutTemplate
import com.example.model.PresenterProfile
import com.example.model.SlideThemeId
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

object AutoFixDeckRepairer {

    fun inspectAndRepairDeck(deck: PresentationDeck): Pair<PresentationDeck, List<String>> {
        if (deck.slides.isEmpty()) {
            return deck to emptyList()
        }
        val notes = mutableListOf<String>()

        val fixedTopic = deck.topic.trim().ifBlank {
            notes += "Restored missing deck topic"
            "Untitled Presentation"
        }
        val fixedName = deck.studentName.trim().ifBlank {
            notes += "Restored presenter name"
            "FlashMind Presenter"
        }
        val fixedRoll = deck.rollNumber.trim().ifBlank {
            notes += "Restored roll/ID reference"
            "FM-001"
        }

        val resolvedThemeName = runCatching { deck.resolvedTheme().name }.getOrElse {
            notes += "Reset invalid theme"
            SlideThemeId.OBSIDIAN_GOLD.name
        }
        if (resolvedThemeName != deck.themeId) {
            notes += "Normalized themeId to $resolvedThemeName"
        }

        val resolvedPhotoName = runCatching { deck.resolvedPhotoStyle().name }.getOrElse {
            PhotoStyle.DSLR_PHOTOJOURNALISM.name
        }
        if (resolvedPhotoName != deck.photoStyle) {
            notes += "Normalized photoStyle"
        }

        val resolvedLayoutName = runCatching { deck.resolvedLayoutTemplate().name }.getOrElse {
            PresentationLayoutTemplate.AUTO_BALANCED.name
        }
        if (resolvedLayoutName != deck.layoutTemplateId) {
            notes += "Normalized layout template"
        }

        var slidesChanged = false
        val fixedSlides = deck.slides.mapIndexed { idx, slide ->
            val expectedNum = (idx + 1).toLong()
            val cleanTitle = slide.title.trim().ifBlank {
                slidesChanged = true
                "Slide $expectedNum"
            }
            val cleanBullets = slide.bullets.map { it.trim() }.filter { it.isNotBlank() }
                .ifEmpty {
                    slidesChanged = true
                    listOf("Key insight for $cleanTitle")
                }
            if (slide.slideNumber != expectedNum || cleanTitle != slide.title || cleanBullets != slide.bullets) {
                slidesChanged = true
                slide.copy(
                    slideNumber = expectedNum,
                    title = cleanTitle,
                    bullets = cleanBullets
                )
            } else {
                slide
            }
        }
        if (slidesChanged) {
            notes += "Renumbered or normalized slide payloads"
        }

        val expectedCount = fixedSlides.size.toLong()
        if (deck.slideCount != expectedCount) {
            notes += "Synced slideCount (${deck.slideCount} -> $expectedCount)"
        }

        val fixedStatus = if (deck.resolvedStatus() == DeckStatus.DRAFT && fixedSlides.size >= 4) {
            notes += "Promoted completed stuck DRAFT to GENERATED"
            DeckStatus.GENERATED.name
        } else {
            deck.resolvedStatus().name
        }

        if (notes.isEmpty()) {
            return deck to emptyList()
        }

        return deck.copy(
            topic = fixedTopic,
            studentName = fixedName,
            rollNumber = fixedRoll,
            themeId = resolvedThemeName,
            photoStyle = resolvedPhotoName,
            layoutTemplateId = resolvedLayoutName,
            status = fixedStatus,
            slideCount = expectedCount,
            slides = fixedSlides
        ) to notes
    }
}

object AutoFixFileCleaner {
    private const val DEFAULT_STALE_MS = 7L * 24L * 60L * 60L * 1000L

    fun pruneOrphanOrZeroByteFiles(
        directories: List<File>,
        staleTempAgeMs: Long = DEFAULT_STALE_MS,
        nowMs: Long = System.currentTimeMillis()
    ): Int {
        var cleaned = 0
        for (dir in directories) {
            if (!dir.exists() || !dir.isDirectory) continue
            val children = dir.listFiles() ?: continue
            for (file in children) {
                if (file.isDirectory) {
                    cleaned += pruneOrphanOrZeroByteFiles(listOf(file), staleTempAgeMs, nowMs)
                    continue
                }
                val isZeroByte = file.length() == 0L
                val isStaleTemp = file.name.startsWith("tmp_", ignoreCase = true) &&
                    (nowMs - file.lastModified()) > staleTempAgeMs
                if (isZeroByte || isStaleTemp) {
                    if (runCatching { file.delete() }.getOrDefault(false)) {
                        cleaned++
                    }
                }
            }
        }
        return cleaned
    }
}

class AutoBugFixEngine(
    private val context: Context,
    private val repository: SlideCraftRepository,
    private val historyRepository: PresentationHistoryRepository
) {
    suspend fun runFullAutoFix(
        currentUserId: String,
        currentUserName: String,
        currentProfile: PresenterProfile?,
        userDecks: List<PresentationDeck>,
        allDecksForAdmin: List<PresentationDeck> = emptyList(),
        existingStudentsForAdmin: List<PresenterProfile> = emptyList(),
        includeAdminDirectorySync: Boolean = false,
        hasNotifPermission: Boolean = true,
        isGuestPreview: Boolean = false
    ): AutoBugFixReport = withContext(Dispatchers.IO) {
        val findings = mutableListOf<BugFixFinding>()
        var totalIssues = 0
        var totalRepaired = 0

        // 1. Deck integrity & stuck DRAFT check
        var repairedDecksCount = 0
        var emptySlidesDecksCount = 0
        val repairedDecksToSync = mutableListOf<PresentationDeck>()
        for (deck in userDecks) {
            if (deck.slides.isEmpty()) {
                emptySlidesDecksCount++
                continue
            }
            val (fixed, notes) = AutoFixDeckRepairer.inspectAndRepairDeck(deck)
            if (notes.isNotEmpty()) {
                totalIssues++
                if (!isGuestPreview) {
                    val saved = repository.savePresentation(fixed)
                    if (saved.isSuccess) {
                        repairedDecksCount++
                        totalRepaired++
                        repairedDecksToSync += fixed
                    }
                } else {
                    repairedDecksCount++
                    totalRepaired++
                    repairedDecksToSync += fixed
                }
            }
        }
        totalIssues += emptySlidesDecksCount
        findings += when {
            repairedDecksCount > 0 -> BugFixFinding(
                id = "deck_integrity",
                title = "Presentation Integrity & Drafts",
                subsystem = "Decks",
                status = BugFixSeverity.FIXED,
                summary = "Auto-repaired $repairedDecksCount deck(s) (slide counts, blank bullets, or stuck drafts).",
                repairedCount = repairedDecksCount
            )
            emptySlidesDecksCount > 0 -> BugFixFinding(
                id = "deck_integrity",
                title = "Presentation Integrity & Drafts",
                subsystem = "Decks",
                status = BugFixSeverity.NEEDS_ATTENTION,
                summary = "$emptySlidesDecksCount deck(s) contain 0 slides. Open them and tap Recover Slides."
            )
            else -> BugFixFinding(
                id = "deck_integrity",
                title = "Presentation Integrity & Drafts",
                subsystem = "Decks",
                status = BugFixSeverity.HEALTHY,
                summary = "All ${userDecks.size} presentation(s) verified with consistent slides and metadata."
            )
        }

        // 2. Offline Room History & Thumbnail Parity
        var historySynced = false
        try {
            val targetList = (repairedDecksToSync + userDecks).distinctBy { it.id }
            historyRepository.syncExistingDecks(targetList)
            historySynced = true
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
        }
        findings += BugFixFinding(
            id = "offline_history",
            title = "Offline Cache & Thumbnails",
            subsystem = "Local Room DB",
            status = if (historySynced) BugFixSeverity.HEALTHY else BugFixSeverity.NEEDS_ATTENTION,
            summary = if (historySynced) {
                "Offline history and deck cover thumbnails synced cleanly."
            } else {
                "Could not refresh local offline history; retry when storage is available."
            }
        )

        // 3. Corrupted / Zero-Byte Cache Hygiene
        val cacheDirs = listOf(
            File(context.cacheDir, "exports"),
            File(context.cacheDir, "studio_images"),
            File(context.filesDir, "deck_thumbnails"),
            File(context.filesDir, "slide_photos")
        )
        val cleanedFiles = AutoFixFileCleaner.pruneOrphanOrZeroByteFiles(cacheDirs)
        if (cleanedFiles > 0) {
            totalIssues += cleanedFiles
            totalRepaired += cleanedFiles
        }
        findings += BugFixFinding(
            id = "storage_hygiene",
            title = "Corrupted Cache & Temp Hygiene",
            subsystem = "Storage",
            status = if (cleanedFiles > 0) BugFixSeverity.FIXED else BugFixSeverity.HEALTHY,
            summary = if (cleanedFiles > 0) {
                "Removed $cleanedFiles corrupted zero-byte or stale temporary media file(s)."
            } else {
                "No zero-byte images or stale export temp files detected."
            },
            repairedCount = cleanedFiles
        )

        // 4. Presenter Profile Parity (Self + Optional Admin Directory Repair)
        if (!isGuestPreview && currentUserId.isNotBlank() && currentProfile == null) {
            totalIssues++
            val autoProfile = PresenterProfile(
                userId = currentUserId,
                studentName = currentUserName.ifBlank { "FlashMind User" }.take(80),
                rollNumber = "FM-${currentUserId.take(6).uppercase()}",
                course = "General",
                institution = "FlashMind"
            )
            val saved = repository.savePresenterProfile(autoProfile)
            if (saved.isSuccess) {
                totalRepaired++
                findings += BugFixFinding(
                    id = "profile_parity",
                    title = "Presenter Profile Sync",
                    subsystem = "Firestore /users",
                    status = BugFixSeverity.FIXED,
                    summary = "Provisioned missing presenter profile in cloud directory.",
                    repairedCount = 1
                )
            } else {
                findings += BugFixFinding(
                    id = "profile_parity",
                    title = "Presenter Profile Sync",
                    subsystem = "Firestore /users",
                    status = BugFixSeverity.NEEDS_ATTENTION,
                    summary = "Profile missing in cloud; open Profile and tap Save Defaults."
                )
            }
        } else if (includeAdminDirectorySync && !isGuestPreview) {
            val existingUids = existingStudentsForAdmin.map { it.userId }.toHashSet()
            val missingCreators = allDecksForAdmin
                .filter { it.userId.isNotBlank() && it.userId !in existingUids }
                .groupBy { it.userId }
            var fixedCreators = 0
            for ((uid, decks) in missingCreators) {
                totalIssues++
                val latest = decks.first()
                val repairedProfile = PresenterProfile(
                    userId = uid,
                    studentName = latest.studentName.ifBlank { "FlashMind Creator" }.take(80),
                    rollNumber = latest.rollNumber.ifBlank { "FM-${uid.take(6).uppercase()}" }.take(40),
                    course = latest.course.take(80),
                    institution = latest.institution.ifBlank { "FlashMind" }.take(120),
                    preferredThemeId = latest.resolvedTheme().name
                )
                if (repository.adminUpdateStudentProfile(repairedProfile).isSuccess) {
                    fixedCreators++
                    totalRepaired++
                }
            }
            findings += BugFixFinding(
                id = "directory_parity",
                title = "Student Directory Parity",
                subsystem = "Admin Sync",
                status = when {
                    fixedCreators > 0 -> BugFixSeverity.FIXED
                    missingCreators.isNotEmpty() -> BugFixSeverity.NEEDS_ATTENTION
                    else -> BugFixSeverity.HEALTHY
                },
                summary = when {
                    fixedCreators > 0 -> "Auto-synced $fixedCreators missing creator profile(s) into /users directory."
                    missingCreators.isNotEmpty() -> "${missingCreators.size} deck creator(s) still lack directory profiles (Owner permission needed)."
                    else -> "Every deck creator matches a verified /users profile."
                },
                repairedCount = fixedCreators
            )
        } else {
            findings += BugFixFinding(
                id = "profile_parity",
                title = "Presenter Profile Sync",
                subsystem = "Account",
                status = BugFixSeverity.HEALTHY,
                summary = "Account profile defaults and cloud UID identity are valid."
            )
        }

        // 5. Notification / Telemetry Health Check
        if (!hasNotifPermission) {
            totalIssues++
            findings += BugFixFinding(
                id = "notif_health",
                title = "System Notification Alerts",
                subsystem = "Permissions",
                status = BugFixSeverity.NEEDS_ATTENTION,
                summary = "Android notifications are disabled; enable them in Profile to receive export & AI alerts."
            )
        } else {
            findings += BugFixFinding(
                id = "notif_health",
                title = "System Notification Alerts",
                subsystem = "Permissions",
                status = BugFixSeverity.HEALTHY,
                summary = "Notification channel & alert delivery active."
            )
        }

        val summaryText = when {
            totalRepaired > 0 && totalIssues <= totalRepaired ->
                "Auto Bug Fix repaired $totalRepaired issue(s). System is now healthy."
            totalRepaired > 0 ->
                "Repaired $totalRepaired issue(s); ${totalIssues - totalRepaired} item(s) need user or Owner action."
            totalIssues > 0 ->
                "Detected $totalIssues item(s) needing attention."
            else ->
                "All systems scanned clean — 0 bugs detected."
        }

        AutoBugFixReport(
            scannedAtMillis = System.currentTimeMillis(),
            totalIssuesFound = totalIssues,
            totalRepaired = totalRepaired,
            findings = findings,
            summaryText = summaryText
        )
    }
}
