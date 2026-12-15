package com.example

import com.example.model.ExportProgressState
import com.example.model.PhotoStyle
import com.example.model.ResumeSessionMetadata
import com.example.model.STUDY_CURRICULUM_LESSONS
import com.example.model.SlideThemeId
import com.example.model.StudyDoubt
import com.example.model.StudySession
import com.example.model.StudySessionStatus
import com.example.model.StudyTrack
import com.example.model.AYZENIX_SUPPORT_FAQS
import com.example.model.AdminSettings
import com.example.model.PresentationLayoutTemplate
import com.example.model.SupportCategory
import com.example.model.SupportPriority
import com.example.model.SupportTicket
import com.example.model.SupportTicketStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ResumeExportAndStudyTest {

    @Test
    fun resumeSessionMetadata_validatesTargetAndResolvesThemes() {
        val valid = ResumeSessionMetadata(
            userId = "user_1",
            deckId = "deck_abc",
            topic = "Zero-Trust Cloud Security",
            studentName = "Aarav",
            rollNumber = "CS-42",
            themeId = SlideThemeId.ROYAL_INDIGO.name,
            photoStyle = PhotoStyle.CINEMATIC_STUDIO.name,
            slideCount = 8L,
            lastSlideIndex = 4L,
            editingNote = "Saved at Slide 5"
        )
        assertTrue(valid.hasValidTarget())
        assertEquals(SlideThemeId.ROYAL_INDIGO, valid.resolvedTheme())
        assertEquals(PhotoStyle.CINEMATIC_STUDIO, valid.resolvedPhotoStyle())
        assertEquals(4L, valid.lastSlideIndex)

        val emptyDeck = ResumeSessionMetadata(deckId = "", topic = "AI Slides")
        val emptyTopic = ResumeSessionMetadata(deckId = "deck_1", topic = "")
        assertFalse(emptyDeck.hasValidTarget())
        assertFalse(emptyTopic.hasValidTarget())
    }

    @Test
    fun exportProgressState_defaultsAndDeterminateValues() {
        val idle = ExportProgressState()
        assertFalse(idle.isExporting)
        assertEquals("PPTX", idle.formatLabel)
        assertEquals(0f, idle.progressFraction, 0.0001f)

        val active = ExportProgressState(
            isExporting = true,
            formatLabel = "PPTX",
            deckTopic = "Cybersecurity Briefing",
            currentStep = 4,
            totalSteps = 8,
            progressFraction = 0.5f,
            statusMessage = "Packaging Slide 3 XML..."
        )
        assertTrue(active.isExporting)
        assertEquals(0.5f, active.progressFraction, 0.0001f)
        assertEquals(4, active.currentStep)
        assertEquals(8, active.totalSteps)
    }

    @Test
    fun studyTracksAndCurriculumCoverPptCybersecurityAndCoding() {
        assertEquals(StudyTrack.PPT_MASTERY, StudyTrack.fromRaw("ppt_mastery"))
        assertEquals(StudyTrack.CYBERSECURITY, StudyTrack.fromRaw("CYBERSECURITY"))
        assertEquals(StudyTrack.CODING, StudyTrack.fromRaw("coding"))
        assertEquals(StudyTrack.ALL_IN_ONE, StudyTrack.fromRaw("unknown"))

        assertEquals(StudySessionStatus.LIVE, StudySessionStatus.fromRaw("live"))
        assertEquals(StudySessionStatus.SCHEDULED, StudySessionStatus.fromRaw("SCHEDULED"))
        assertEquals(StudySessionStatus.ARCHIVED, StudySessionStatus.fromRaw("ARCHIVED"))

        val pptLessons = STUDY_CURRICULUM_LESSONS.filter { it.track == StudyTrack.PPT_MASTERY }
        val cyberLessons = STUDY_CURRICULUM_LESSONS.filter { it.track == StudyTrack.CYBERSECURITY }
        val codingLessons = STUDY_CURRICULUM_LESSONS.filter { it.track == StudyTrack.CODING }

        assertEquals(2, pptLessons.size)
        assertEquals(2, cyberLessons.size)
        assertEquals(2, codingLessons.size)
        assertTrue(STUDY_CURRICULUM_LESSONS.all {
            it.title.isNotBlank() && it.pptPracticeTopic.isNotBlank() && it.keyPoints.isNotEmpty()
        })

        val session = StudySession(
            id = "sess_1",
            instructorUid = "owner_uid",
            instructorName = "AYZENIX Mentor",
            title = "Live OWASP + Compose Class",
            track = StudyTrack.CYBERSECURITY.name,
            liveStatus = StudySessionStatus.LIVE.name
        )
        assertEquals(StudyTrack.CYBERSECURITY, session.resolvedTrack())
        assertEquals(StudySessionStatus.LIVE, session.resolvedStatus())

        val doubt = StudyDoubt(
            id = "doubt_1",
            sessionId = "sess_1",
            sessionInstructorUid = "owner_uid",
            studentUid = "stu_1",
            question = "How do Firestore custom claims work?",
            resolved = false
        )
        assertFalse(doubt.resolved)
        assertEquals("owner_uid", doubt.sessionInstructorUid)
    }

    @Test
    fun supportModelsAndFaqs_resolveAndValidateCorrectly() {
        assertEquals(SupportCategory.BUG_REPORT, SupportCategory.fromRaw("bug_report"))
        assertEquals(SupportCategory.FEATURE_REQUEST, SupportCategory.fromRaw("FEATURE_REQUEST"))
        assertEquals(SupportCategory.GENERAL_FEEDBACK, SupportCategory.fromRaw("unknown"))

        assertEquals(SupportPriority.HIGH, SupportPriority.fromRaw("high"))
        assertEquals(SupportPriority.NORMAL, SupportPriority.fromRaw("bad"))

        assertEquals(SupportTicketStatus.IN_REVIEW, SupportTicketStatus.fromRaw("in_review"))
        assertEquals(SupportTicketStatus.RESOLVED, SupportTicketStatus.fromRaw("RESOLVED"))
        assertEquals(SupportTicketStatus.OPEN, SupportTicketStatus.fromRaw("missing"))

        val ticket = SupportTicket(
            id = "tkt_1",
            userId = "u1",
            userName = "Riya",
            category = SupportCategory.EXPORT_HELP.name,
            priority = SupportPriority.HIGH.name,
            status = SupportTicketStatus.RESOLVED.name,
            rating = 99L,
            subject = "PDF handouts",
            message = "Works great!",
            adminReply = "Glad you liked it!"
        )
        assertEquals(SupportCategory.EXPORT_HELP, ticket.resolvedCategory())
        assertEquals(SupportPriority.HIGH, ticket.resolvedPriority())
        assertEquals(SupportTicketStatus.RESOLVED, ticket.resolvedStatus())
        assertEquals(5, ticket.safeRatingInt())

        assertTrue(AYZENIX_SUPPORT_FAQS.size >= 5)
        assertTrue(AYZENIX_SUPPORT_FAQS.all {
            it.question.isNotBlank() && it.answer.isNotBlank() && it.categoryTag.isNotBlank()
        })
    }

    @Test
    fun layoutTemplatesAndAdminSupportUrls_resolveCleanly() {
        assertEquals(
            PresentationLayoutTemplate.SPLIT_STORYTELLING,
            PresentationLayoutTemplate.fromRaw("SPLIT_STORYTELLING")
        )
        assertEquals(
            PresentationLayoutTemplate.DATA_METRICS_FOCUS,
            PresentationLayoutTemplate.fromRaw("DATA_METRICS_FOCUS")
        )
        assertEquals(
            PresentationLayoutTemplate.AUTO_BALANCED,
            PresentationLayoutTemplate.fromRaw("invalid_layout")
        )
        assertTrue(
            PresentationLayoutTemplate.entries.all {
                it.displayName.isNotBlank() && it.aiDirective.isNotBlank() && it.blueprintSteps.isNotEmpty()
            }
        )

        val settingsWithHandles = AdminSettings(
            supportInstagramUrl = "@ayzenix.official",
            supportWhatsAppUrl = "7631452816",
            supportFacebookUrl = "facebook.com/ayzenix.page"
        )
        assertTrue(settingsWithHandles.hasAnyCustomSupportLink())
        assertEquals("https://instagram.com/ayzenix.official", settingsWithHandles.resolvedInstagramLaunchUrl())
        assertEquals("https://facebook.com/ayzenix.page", settingsWithHandles.resolvedFacebookLaunchUrl())
        assertTrue(settingsWithHandles.resolvedWhatsAppLaunchUrl("Hello").startsWith("https://wa.me/917631452816?text="))

        val settingsWithFullUrls = AdminSettings(
            supportInstagramUrl = "https://www.instagram.com/ayush_cyber/",
            supportWhatsAppUrl = "https://wa.me/919876543210",
            supportFacebookUrl = "https://www.facebook.com/AyzenixApp"
        )
        assertEquals("https://www.instagram.com/ayush_cyber/", settingsWithFullUrls.resolvedInstagramLaunchUrl())
        assertEquals("https://www.facebook.com/AyzenixApp", settingsWithFullUrls.resolvedFacebookLaunchUrl())
        assertTrue(settingsWithFullUrls.resolvedWhatsAppLaunchUrl("Hi").startsWith("https://wa.me/919876543210?text="))
    }
}
