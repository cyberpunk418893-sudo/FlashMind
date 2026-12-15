package com.example

import com.example.model.AdminInvite
import com.example.model.AdminUserRecord
import com.example.model.DeckStatus
import com.example.model.PhotoStyle
import com.example.model.PresentationLayoutTemplate
import com.example.model.SlideThemeId
import com.example.model.UserRole
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pure-JVM regression tests for startup / post-login crash hardening invariants.
 */
class StartupAndCrashHardeningTest {

    @Test
    fun `UserRole fromFirestoreRole defaults safely to STUDENT for unknown or blank strings`() {
        assertEquals(UserRole.STUDENT, UserRole.fromFirestoreRole(null))
        assertEquals(UserRole.STUDENT, UserRole.fromFirestoreRole(""))
        assertEquals(UserRole.STUDENT, UserRole.fromFirestoreRole("UNKNOWN_ROLE"))
        assertEquals(UserRole.STUDENT, UserRole.fromFirestoreRole("student"))

        assertEquals(UserRole.OWNER, UserRole.fromFirestoreRole("OWNER"))
        assertEquals(UserRole.OWNER, UserRole.fromFirestoreRole("HACKER"))
        assertEquals(UserRole.OWNER, UserRole.fromFirestoreRole("HACKER_ROLE"))
        assertEquals(UserRole.ADMIN, UserRole.fromFirestoreRole("HALF_ADMIN"))
        assertEquals(UserRole.ADMIN, UserRole.fromFirestoreRole("admin"))
        assertEquals(UserRole.SUB_ADMIN, UserRole.fromFirestoreRole("SUB_ADMIN"))
        assertEquals(UserRole.MODERATOR, UserRole.fromFirestoreRole("MODERATOR"))
        assertEquals(UserRole.EDITOR, UserRole.fromFirestoreRole("EDITOR"))

        assertEquals(UserRole.OWNER, UserRole.entries.first())
        assertEquals(0, UserRole.OWNER.hierarchyRank)
        assertEquals("HACKER ROLE", UserRole.OWNER.shortBadge)
        assertTrue(UserRole.OWNER.isHackerRoot)
        assertTrue(UserRole.OWNER.hierarchyRank < UserRole.ADMIN.hierarchyRank)

        assertFalse(UserRole.STUDENT.hasAdminAccess)
        assertTrue(UserRole.ADMIN.hasAdminAccess)
    }

    @Test
    fun `AdminUserRecord and AdminInvite default blank role to ADMIN cleanly`() {
        assertEquals(UserRole.ADMIN, AdminUserRecord(role = "").resolvedRole())
        assertEquals(UserRole.SUB_ADMIN, AdminInvite(role = "SUB_ADMIN").resolvedRole())
        assertEquals(UserRole.ADMIN, AdminInvite(role = "").resolvedRole())
    }

    @Test
    fun `Model enum fromRaw resolvers tolerate null, blank, and malformed values`() {
        assertEquals(SlideThemeId.AYZENIX_CYBER, SlideThemeId.fromRaw(null))
        assertEquals(SlideThemeId.AYZENIX_CYBER, SlideThemeId.fromRaw("BROKEN_THEME"))

        assertEquals(PresentationLayoutTemplate.AUTO_BALANCED, PresentationLayoutTemplate.fromRaw(null))
        assertEquals(PresentationLayoutTemplate.AUTO_BALANCED, PresentationLayoutTemplate.fromRaw("BROKEN"))

        assertEquals(PhotoStyle.DSLR_PHOTOJOURNALISM, PhotoStyle.fromRaw(null))
        assertEquals(PhotoStyle.DSLR_PHOTOJOURNALISM, PhotoStyle.fromRaw("BROKEN"))

        assertEquals(DeckStatus.GENERATED, DeckStatus.fromRaw(null))
        assertEquals(DeckStatus.GENERATED, DeckStatus.fromRaw("BROKEN"))
    }

    @Test
    fun `DesignThemeCategory and SlideThemeId resolve non-null themes and categories without circular init deadlock`() {
        com.example.model.DesignThemeCategory.entries.forEach { category ->
            org.junit.Assert.assertNotNull("defaultTheme for $category should not be null", category.defaultTheme)
            org.junit.Assert.assertTrue(category.defaultTheme.displayName.isNotBlank())
            org.junit.Assert.assertEquals(category, category.defaultTheme.category)
        }

        SlideThemeId.entries.forEach { theme ->
            org.junit.Assert.assertNotNull("category for $theme should not be null", theme.category)
            org.junit.Assert.assertTrue(theme.displayName.isNotBlank())
        }
    }

    @Test
    fun `AyzenixIdCardHelper resolves deterministic role-prefixed IDs and validates custom formats`() {
        assertEquals(
            com.example.model.AyzenixIdCardHelper.OWNER_ID_CARD_NUMBER,
            com.example.model.AyzenixIdCardHelper.resolve(UserRole.OWNER, "", "any_seed")
        )
        assertEquals("AYZ-HCK-0001", com.example.model.AyzenixIdCardHelper.OWNER_ID_CARD_NUMBER)

        val adminId1 = com.example.model.AyzenixIdCardHelper.resolve(UserRole.ADMIN, "", "uid_alpha_1")
        val adminId2 = com.example.model.AyzenixIdCardHelper.resolve(UserRole.ADMIN, "", "uid_alpha_1")
        assertEquals(adminId1, adminId2)
        assertTrue(adminId1.startsWith("AYZ-ADM-"))

        val subId = com.example.model.AyzenixIdCardHelper.resolve(UserRole.SUB_ADMIN, "", "uid_sub_1")
        assertTrue(subId.startsWith("AYZ-SUB-"))

        val modId = com.example.model.AyzenixIdCardHelper.resolve(UserRole.MODERATOR, "", "uid_mod_1")
        assertTrue(modId.startsWith("AYZ-MOD-"))

        val edtId = com.example.model.AyzenixIdCardHelper.resolve(UserRole.EDITOR, "", "uid_edt_1")
        assertTrue(edtId.startsWith("AYZ-EDT-"))

        val stuId = com.example.model.AyzenixIdCardHelper.resolve(UserRole.STUDENT, "", "uid_stu_1")
        assertTrue(stuId.startsWith("AYZ-STU-"))

        assertEquals(
            "AYZ-ADM-0007",
            com.example.model.AyzenixIdCardHelper.resolve(UserRole.ADMIN, " ayz-adm-0007 ", "uid_alpha_1")
        )
        assertTrue(com.example.model.AyzenixIdCardHelper.isValidCustomFormat("AYZ-ADM-0007"))
        assertFalse(com.example.model.AyzenixIdCardHelper.isValidCustomFormat("ab"))

        assertEquals(
            "AYZ-SUB-0099",
            AdminUserRecord(uid = "u1", role = "SUB_ADMIN", idCardNumber = "AYZ-SUB-0099").resolvedIdCardNumber()
        )
        assertTrue(
            AdminInvite(id = "inv1", email = "ta@example.com", role = "MODERATOR")
                .resolvedIdCardNumber()
                .startsWith("AYZ-MOD-")
        )
    }

    @Test
    fun `AdminSettings wireless update helpers require newer versionCode and valid HTTPS URL`() {
        val validUpdate = com.example.model.AdminSettings(
            latestVersionCode = 11L,
            latestVersionName = "10.1.0",
            updateApkUrl = "https://drive.google.com/file/d/abc123/view",
            updateChangelog = "New Apex Omni v10 themes & viva simulator"
        )
        assertTrue(validUpdate.isUpdateAvailableFor(installedVersionCode = 10))
        assertFalse(validUpdate.isUpdateAvailableFor(installedVersionCode = 11))
        assertFalse(validUpdate.isUpdateAvailableFor(installedVersionCode = 12))
        assertEquals("v10.1.0 (Build 11)", validUpdate.resolvedLatestVersionLabel())

        // Insecure http:// URLs must be rejected
        val insecureUpdate = validUpdate.copy(updateApkUrl = "http://example.com/app.apk")
        assertEquals("", insecureUpdate.resolvedUpdateHttpsUrl())
        assertFalse(insecureUpdate.isUpdateAvailableFor(installedVersionCode = 10))

        // Bare domain normalizes cleanly to https://
        val bareDomain = validUpdate.copy(updateApkUrl = "github.com/ayush/ayzenix/releases/latest")
        assertEquals(
            "https://github.com/ayush/ayzenix/releases/latest",
            bareDomain.resolvedUpdateHttpsUrl()
        )
        assertTrue(bareDomain.isUpdateAvailableFor(installedVersionCode = 10))
    }

    @Test
    fun `AdminSettings white label and custom support phone resolve cleanly`() {
        val customSettings = com.example.model.AdminSettings(
            brandName = "Apex AI",
            brandTagline = "Apex Omni v10 • Hack The Limits",
            customSupportPhone = "+91 9876543210"
        )
        assertEquals("Apex AI", customSettings.brandName)
        val waUrl = customSettings.resolvedWhatsAppLaunchUrl(fallbackPhoneDigits = "917631452816")
        assertTrue(waUrl.contains("919876543210"))
    }

    @Test
    fun `V10 Apex Omni readiness scoring, slide themes, and glass mood resolve cleanly`() {
        val emptyDeck = com.example.model.PresentationDeck(topic = "Empty", slides = emptyList())
        val emptyMetrics = com.example.ui.components.computeDeckReadinessMetrics(emptyDeck)
        assertEquals(0, emptyMetrics.overallScore)
        assertEquals("N/A", emptyMetrics.grade)

        val richSlides = listOf(
            com.example.model.SlideItem(
                slideNumber = 1L,
                title = "Quantum Edge Inference",
                bullets = listOf("Sub-10ms latency", "On-device quantization", "Zero cloud leak"),
                speakerNotes = "Explain how edge quantization keeps data private and fast.",
                imageFileName = "slide_0.png"
            ),
            com.example.model.SlideItem(
                slideNumber = 2L,
                title = "System Architecture",
                bullets = listOf("Dual-pass pipeline", "Hardware NPU dispatch", "Adaptive batching"),
                speakerNotes = "Walk through each block of the inference graph calmly.",
                imageFileName = "slide_1.png"
            )
        )
        val readyDeck = com.example.model.PresentationDeck(
            topic = "Apex Omni Pitch",
            themeId = SlideThemeId.APEX_QUANTUM_V10.name,
            slides = richSlides
        )
        val metrics = com.example.ui.components.computeDeckReadinessMetrics(readyDeck)
        assertEquals(100, metrics.notesCoveragePct)
        assertEquals(100, metrics.visualCoveragePct)
        assertTrue(metrics.overallScore >= 90)
        assertEquals("A+", metrics.grade)

        assertEquals(SlideThemeId.APEX_QUANTUM_V10, SlideThemeId.fromRaw("APEX_QUANTUM_V10"))
        assertEquals(SlideThemeId.NEBULA_OMNI_V10, SlideThemeId.fromRaw("NEBULA_OMNI_V10"))
        assertEquals("Apex Omni v10", com.example.ui.theme.AyzenixGlassMood.APEX_OMNI_V10.displayName)
    }

    @Test
    fun `SecurityUrlSanitizer blocks dangerous schemes, http downgrades, and userinfo spoofing`() {
        val sanitize = com.example.security.SecurityUrlSanitizer
        // Dangerous schemes must be rejected across all helpers
        assertEquals("", sanitize.sanitizeHttpsUrl("javascript:alert(1)"))
        assertEquals("", sanitize.sanitizeHttpsUrl("file:///etc/passwd"))
        assertEquals("", sanitize.sanitizeHttpsUrl("intent://scan/#Intent;end"))
        assertEquals("", sanitize.sanitizeHttpsUrl("http://evil.example.com/apk"))
        assertEquals("", sanitize.sanitizeHttpsUrl("https://trusted.com@evil.com/path"))
        assertEquals("", sanitize.sanitizeMeetingHttpsUrl("http://meet.example.com/abc"))
        assertEquals("", sanitize.sanitizeMeetingHttpsUrl("javascript:fetch('x')"))
        assertEquals("", sanitize.sanitizeExternalWebUrl("content://com.example/secret"))

        // Valid HTTPS links pass cleanly
        assertEquals(
            "https://meet.google.com/abc-defg-hij",
            sanitize.sanitizeMeetingHttpsUrl("https://meet.google.com/abc-defg-hij")
        )

        // Social URLs in AdminSettings reject javascript/http while normalizing handles
        val maliciousSettings = com.example.model.AdminSettings(
            supportInstagramUrl = "javascript:alert(1)",
            supportFacebookUrl = "http://phish.example.com/login",
            supportWhatsAppUrl = "intent://evil/#Intent;end"
        )
        assertEquals("", maliciousSettings.resolvedInstagramLaunchUrl())
        assertEquals("", maliciousSettings.resolvedFacebookLaunchUrl())
        assertTrue(maliciousSettings.resolvedWhatsAppLaunchUrl().startsWith("https://wa.me/"))

        val cleanSocial = com.example.model.AdminSettings(
            supportInstagramUrl = "@ayzenix.official",
            supportFacebookUrl = "https://facebook.com/ayzenix.lab"
        )
        assertEquals("https://instagram.com/ayzenix.official", cleanSocial.resolvedInstagramLaunchUrl())
        assertEquals("https://facebook.com/ayzenix.lab", cleanSocial.resolvedFacebookLaunchUrl())
    }

    @Test
    fun `WebView navigation allowlist and DeepLinkValidator permit only trusted ayzenix origins`() {
        val sanitize = com.example.security.SecurityUrlSanitizer
        assertEquals(
            com.example.security.PortalNavDecision.ALLOW_LOCAL,
            sanitize.isAllowedPortalWebViewNavigation("https://ayzenix.local/quota-hub")
        )
        assertEquals(
            com.example.security.PortalNavDecision.HANDLE_DEEP_ACTION,
            sanitize.isAllowedPortalWebViewNavigation("ayzenix://quota-hub?action=flash_lite")
        )
        assertEquals(
            com.example.security.PortalNavDecision.BLOCK,
            sanitize.isAllowedPortalWebViewNavigation("file:///data/data/com.example/shared_prefs/x.xml")
        )
        assertEquals(
            com.example.security.PortalNavDecision.BLOCK,
            sanitize.isAllowedPortalWebViewNavigation("https://evil.example.com/steal")
        )
        assertEquals(
            com.example.security.PortalNavDecision.BLOCK,
            sanitize.isAllowedPortalWebViewNavigation("javascript:window.AyzenixPortal.closePortal()")
        )

        assertTrue(com.example.security.DeepLinkValidator.isQuotaHubDeepLink("ayzenix://quota-hub?ref=banner"))
        assertFalse(com.example.security.DeepLinkValidator.isQuotaHubDeepLink("https://evil.com/?q=quota-hub"))
        assertEquals("AYZ742", com.example.security.DeepLinkValidator.extractClassroomJoinCode("ayzenix://join/ayz742"))
        assertEquals(null, com.example.security.DeepLinkValidator.extractClassroomJoinCode("https://evil.com/join/AYZ742"))

        // AURIX SSO Handle & Deep Link CSRF protection
        assertEquals("ayush@aurix.id", sanitize.normalizeAurixHandle("ayush", "aurix.id"))
        assertEquals("AURIX-007", sanitize.normalizeAurixHandle("aurix-007", "aurix.id"))
        assertEquals("", sanitize.buildAurixSsoLaunchUrl("http://insecure.aurix.id", "ayush@aurix.id", "st123"))
        val safeAurixUrl = sanitize.buildAurixSsoLaunchUrl("https://sso.aurix.id/auth", "ayush@aurix.id", "st123")
        assertTrue(safeAurixUrl.startsWith("https://sso.aurix.id/auth?"))
        assertTrue(safeAurixUrl.contains("state=st123"))

        val validCb = com.example.security.DeepLinkValidator.extractAurixSsoCallback(
            "ayzenix://aurix-sso?custom_token=tok_abc&aurix_id=ayush%40aurix.id&state=st123",
            expectedState = "st123"
        )
        assertEquals("tok_abc", validCb?.token)
        assertEquals("ayush@aurix.id", validCb?.aurixHandle)
        assertEquals(
            null,
            com.example.security.DeepLinkValidator.extractAurixSsoCallback(
                "ayzenix://aurix-sso?custom_token=tok_abc&state=wrong_state",
                expectedState = "st123"
            )
        )
    }

    @Test
    fun `In-App Live Classroom stage mode, whiteboard strokes, and session models resolve cleanly`() {
        assertEquals(com.example.model.LiveStageMode.STAGE, com.example.model.LiveStageMode.fromRaw(null))
        assertEquals(com.example.model.LiveStageMode.WHITEBOARD, com.example.model.LiveStageMode.fromRaw("whiteboard"))
        assertEquals(com.example.model.LiveStageMode.SLIDES, com.example.model.LiveStageMode.fromRaw("SLIDES"))

        val strokes = listOf(
            com.example.model.WhiteboardStroke(
                colorKey = "CYAN",
                points = listOf(
                    com.example.model.WhiteboardPoint(0.15f, 0.25f),
                    com.example.model.WhiteboardPoint(0.85f, 0.75f)
                )
            )
        )
        val encodedWb = com.example.model.WhiteboardStroke.encodeList(strokes)
        val decodedWb = com.example.model.WhiteboardStroke.decodeList(encodedWb)
        assertEquals(1, decodedWb.size)
        assertEquals("CYAN", decodedWb.first().colorKey)
        assertEquals(2, decodedWb.first().points.size)
        assertTrue(com.example.model.WhiteboardStroke.decodeList("not-json").isEmpty())

        val session = com.example.model.StudySession(
            id = "cls_123",
            instructorUid = "host_1",
            title = "Cybersecurity Live In-App",
            inAppRoomEnabled = true,
            cameraLive = true,
            micLive = true,
            liveStageMode = "WHITEBOARD"
        )
        assertTrue(session.inAppRoomEnabled)
        assertEquals(com.example.model.LiveStageMode.WHITEBOARD, session.resolvedStageMode())

        val participant = com.example.model.StudyParticipant(
            sessionId = "cls_123",
            uid = "stu_1",
            displayName = "Rahul",
            roleLabel = "STUDENT",
            handRaised = true
        )
        assertTrue(participant.handRaised)
        assertEquals("STUDENT", participant.roleLabel)
    }

    @Test
    fun `V20 Quantum Infinity post-class AI PPT fields, glass mood, and V20 themes resolve cleanly`() {
        val noRecap = com.example.model.StudySession(
            id = "cls_empty",
            instructorUid = "host_1",
            title = "Live Python Class"
        )
        assertFalse(noRecap.hasRecapPpt())

        val partialRecap = noRecap.copy(recapDeckId = "recap_123", recapSlideCount = 0L)
        assertFalse(partialRecap.hasRecapPpt())

        val readyRecap = noRecap.copy(
            recapDeckId = "recap_123",
            recapJoinCode = "AYZ159",
            recapDeckTitle = "Live Python Recap",
            recapSlideCount = 6L
        )
        assertTrue(readyRecap.hasRecapPpt())
        assertEquals("AYZ159", readyRecap.recapJoinCode)
        assertEquals(6L, readyRecap.recapSlideCount)

        assertEquals(SlideThemeId.TITANIUM_V15, SlideThemeId.fromRaw("TITANIUM_V15"))
        assertEquals(SlideThemeId.QUANTUM_PULSE_V15, SlideThemeId.fromRaw("QUANTUM_PULSE_V15"))
        assertEquals(SlideThemeId.QUANTUM_INFINITY_V20, SlideThemeId.fromRaw("QUANTUM_INFINITY_V20"))
        assertEquals(SlideThemeId.NEBULA_PULSE_V20, SlideThemeId.fromRaw("NEBULA_PULSE_V20"))
        assertEquals(SlideThemeId.AETHER_SINGULARITY_V25, SlideThemeId.fromRaw("AETHER_SINGULARITY_V25"))
        assertEquals(SlideThemeId.SOLAR_AURORA_V25, SlideThemeId.fromRaw("SOLAR_AURORA_V25"))
        assertEquals(SlideThemeId.HYPERNOVA_V30, SlideThemeId.fromRaw("HYPERNOVA_V30"))
        assertEquals(SlideThemeId.CHROME_NOIR_V30, SlideThemeId.fromRaw("CHROME_NOIR_V30"))
        assertEquals("Quantum Infinity v20", com.example.ui.theme.AyzenixGlassMood.QUANTUM_INFINITY_V20.displayName)
        assertEquals("Aether Singularity v25", com.example.ui.theme.AyzenixGlassMood.AETHER_SINGULARITY_V25.displayName)
        assertEquals("HyperNova Sovereign v30", com.example.ui.theme.AyzenixGlassMood.HYPERNOVA_V30.displayName)
        assertEquals(
            com.example.ui.theme.AyzenixGlassMood.HYPERNOVA_V30,
            com.example.ui.theme.AyzenixGlassMood.fromRaw(null)
        )
    }

    @Test
    fun `AppEvolutionCatalog contains ordered v1 to v30_0_0 releases and Blue Pulse models initialize cleanly`() {
        val releases = com.example.model.AppEvolutionCatalog.allReleases
        assertEquals(9, releases.size)
        assertEquals(
            listOf("v1.0", "v2.0", "v5.0", "v7.0", "v10.0", "v15.0", "v20.0.1", "v25.0.0", "v30.0.0"),
            releases.map { it.versionTag }
        )
        assertEquals(releases.size, releases.map { it.id }.distinct().size)
        releases.forEach { rel ->
            assertTrue("${rel.versionTag} needs storySummary", rel.storySummary.isNotBlank())
            assertTrue("${rel.versionTag} needs uiLookDescription", rel.uiLookDescription.isNotBlank())
            assertTrue("${rel.versionTag} needs mockupBullets", rel.mockupBullets.size >= 2)
            assertTrue("${rel.versionTag} needs keyFeatures", rel.keyFeatures.size >= 3)
            assertTrue("${rel.versionTag} needs architectureMilestone", rel.architectureMilestone.isNotBlank())
        }

        val bpDefault = com.example.model.BluePulseUiState()
        assertEquals(com.example.model.BluePulseStage.IDLE, bpDefault.stage)
        assertEquals(com.example.model.BluePulseLanguage.HINGLISH_AUTO, bpDefault.language)
        assertTrue(bpDefault.handsFreeLoop)
        assertTrue(bpDefault.autoSpeakReplies)
        assertTrue(bpDefault.turns.isNotEmpty())

        assertEquals(3, com.example.model.BluePulseLanguage.entries.size)
        assertEquals("hi-IN", com.example.model.BluePulseLanguage.HINDI.speechLocaleTag)
        assertEquals("en-US", com.example.model.BluePulseLanguage.ENGLISH.speechLocaleTag)
    }

    @Test
    fun `V25 SlideAiPolishMode and MindMap models resolve cleanly`() {
        assertEquals(3, com.example.model.SlideAiPolishMode.entries.size)
        assertTrue(com.example.model.SlideAiPolishMode.entries.all {
            it.displayName.isNotBlank() && it.shortHint.isNotBlank() && it.aiInstruction.isNotBlank()
        })

        val map = com.example.model.MindMapResult(
            topicTitle = "Operating Systems",
            centralSummary = "Core OS subsystems managing hardware and processes.",
            memoryHook = "PMFS: Process, Memory, File, Security",
            branches = listOf(
                com.example.model.MindMapBranch(
                    title = "Process Scheduling",
                    coreInsight = "CPU multitasking via ready queues and preemption.",
                    subNodes = listOf("Round Robin", "Priority Queue", "Context Switch")
                )
            )
        )
        val state: com.example.model.MindMapUiState = com.example.model.MindMapUiState.Success(map)
        assertTrue(state is com.example.model.MindMapUiState.Success)
        assertEquals("Operating Systems", (state as com.example.model.MindMapUiState.Success).map.topicTitle)
        assertEquals(3, state.map.branches.first().subNodes.size)
    }

    @Test
    fun `AurixAccountCodec upserts, deduplicates case-insensitively, caps at 8, and round-trips JSON safely`() {
        val codec = com.example.security.AurixAccountCodec
        var list = emptyList<com.example.security.SavedAurixAccount>()
        for (i in 1..10) {
            list = codec.upsertSorted(
                existing = list,
                incoming = com.example.security.SavedAurixAccount(
                    aurixId = "user$i@aurix.id",
                    displayName = "User $i",
                    workspace = "AURIX Core",
                    lastUsedAtMillis = i * 1000L
                )
            )
        }
        // Capped at 8 and sorted newest first
        assertEquals(8, list.size)
        assertEquals("user10@aurix.id", list.first().aurixId)
        assertEquals("user3@aurix.id", list.last().aurixId)

        // Case-insensitive upsert replaces old entry and bubbles to top
        val updated = codec.upsertSorted(
            existing = list,
            incoming = com.example.security.SavedAurixAccount(
                aurixId = "USER5@AURIX.ID",
                displayName = "Ayush Five",
                workspace = "Quantum Lab",
                linkedEmail = "ayush@gmail.com",
                lastUsedAtMillis = 99_000L
            )
        )
        assertEquals(8, updated.size)
        assertEquals("USER5@AURIX.ID", updated.first().aurixId)
        assertEquals("Ayush Five", updated.first().displayName)
        assertEquals("Quantum Lab", updated.first().workspace)
        assertEquals(1, updated.count { it.aurixId.equals("user5@aurix.id", ignoreCase = true) })

        val encoded = codec.encodeList(updated)
        val decoded = codec.decodeList(encoded)
        assertEquals(8, decoded.size)
        assertEquals("Ayush Five", decoded.first().displayName)
        assertEquals("ayush@gmail.com", decoded.first().linkedEmail)

        // Malformed / blank strings degrade cleanly
        assertTrue(codec.decodeList("").isEmpty())
        assertTrue(codec.decodeList("not-valid-json").isEmpty())

        // Merge local + cloud AURIX accounts (uninstall recovery)
        val merged = codec.mergeSorted(
            primary = listOf(
                com.example.security.SavedAurixAccount(
                    aurixId = "new@aurix.id",
                    displayName = "New Local",
                    lastUsedAtMillis = 50_000L
                )
            ),
            secondary = listOf(
                com.example.security.SavedAurixAccount(
                    aurixId = "cloud@aurix.id",
                    displayName = "Cloud Restored",
                    linkedEmail = "cyberpunk418893@gmail.com",
                    lastUsedAtMillis = 40_000L
                ),
                com.example.security.SavedAurixAccount(
                    aurixId = "NEW@AURIX.ID",
                    displayName = "",
                    linkedEmail = "ayush@gmail.com",
                    lastUsedAtMillis = 10_000L
                )
            )
        )
        assertEquals(2, merged.size)
        assertEquals("new@aurix.id", merged.first().aurixId)
        assertEquals("ayush@gmail.com", merged.first().linkedEmail)
        assertEquals("cloud@aurix.id", merged[1].aurixId)
    }
}
