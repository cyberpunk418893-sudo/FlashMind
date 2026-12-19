package com.example

import android.app.Application
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AppDatabase
import com.example.data.local.PresentationHistoryEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w360dp-h780dp-xhdpi")
class GuestModeAndAuthCrashTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun `clicking Explore as Guest opens home workspace and navigates all tabs without crashing`() {
        composeTestRule.mainClock.autoAdvance = false
        repeat(4) {
            composeTestRule.mainClock.advanceTimeBy(500L)
            composeTestRule.waitForIdle()
        }

        val guestNodes = composeTestRule.onAllNodesWithTag("guest_preview_button").fetchSemanticsNodes()
        assertTrue("Expected guest_preview_button on AuthScreen", guestNodes.isNotEmpty())

        composeTestRule.onAllNodesWithTag("guest_preview_button")[0]
            .performSemanticsAction(SemanticsActions.OnClick)

        composeTestRule.mainClock.advanceTimeBy(500L)
        composeTestRule.waitForIdle()
        composeTestRule.mainClock.advanceTimeBy(1500L)
        composeTestRule.waitForIdle()

        val skipNodes = composeTestRule.onAllNodesWithTag("developer_intro_skip_button").fetchSemanticsNodes()
        if (skipNodes.isNotEmpty()) {
            composeTestRule.onAllNodesWithTag("developer_intro_skip_button")[0]
                .performSemanticsAction(SemanticsActions.OnClick)
            composeTestRule.mainClock.advanceTimeBy(500L)
            composeTestRule.waitForIdle()
        }

        val topicInputs = composeTestRule.onAllNodesWithTag("topic_input").fetchSemanticsNodes()
        assertTrue("Expected Create/Home screen (topic_input) immediately on Guest Mode entry", topicInputs.isNotEmpty())

        val navTags = listOf(
            "nav_linux",
            "nav_create",
            "nav_decks",
            "nav_history",
            "nav_ai_studio",
            "nav_admin"
        )
        navTags.forEach { tag ->
            val nodes = composeTestRule.onAllNodesWithTag(tag).fetchSemanticsNodes()
            assertTrue("Expected $tag to be present in Guest Mode", nodes.isNotEmpty())
            composeTestRule.onAllNodesWithTag(tag)[0].performClick()
            composeTestRule.mainClock.advanceTimeBy(500L)
            composeTestRule.waitForIdle()
        }

        val profileBtns = composeTestRule.onAllNodesWithTag("topbar_profile_button").fetchSemanticsNodes()
        if (profileBtns.isNotEmpty()) {
            composeTestRule.onAllNodesWithTag("topbar_profile_button")[0].performClick()
            composeTestRule.mainClock.advanceTimeBy(500L)
            composeTestRule.waitForIdle()

            val backBtns = composeTestRule.onAllNodesWithTag("profile_back_button").fetchSemanticsNodes()
            if (backBtns.isNotEmpty()) {
                composeTestRule.onAllNodesWithTag("profile_back_button")[0].performClick()
                composeTestRule.mainClock.advanceTimeBy(500L)
                composeTestRule.waitForIdle()
            }
        }
    }

    @Test
    fun `resolveWebClientId returns real OAuth client ID without placeholder`() {
        val context = ApplicationProvider.getApplicationContext<Application>()
        val clientId = com.example.ui.screens.resolveWebClientId(context)
        assertTrue("Expected non-placeholder OAuth client ID, got: $clientId", clientId.endsWith(".apps.googleusercontent.com") && !clientId.contains("placeholder"))
    }

    @Test
    fun `room AppDatabase DAO insert observe and delete work at runtime`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Application>()
        val dao = AppDatabase.getInstance(context).presentationHistoryDao()
        val entry = PresentationHistoryEntity(
            deckId = "test_guest_history_1",
            userId = "preview_explorer_guest",
            title = "Quantum Computing Basics",
            studentName = "Preview Explorer",
            rollNumber = "PREVIEW-01",
            themeName = "FlashMind Nova",
            slideCount = 5,
            createdAtMillis = 1_700_000_000_000L
        )
        dao.upsertHistory(entry)
        val loaded = dao.observeHistoryByUser("preview_explorer_guest").first()
        val match = loaded.firstOrNull { it.deckId == entry.deckId && it.title == entry.title }
        assertTrue("Expected inserted Room history item to be observed", match != null)
        dao.deleteById(match!!.id)
    }

    @Test
    fun `GoogleSignInHelper classifies credential, provider, cancellation, and developer errors cleanly`() {
        val cancelled = com.example.security.GoogleSignInHelper.classifyError(
            androidx.credentials.exceptions.GetCredentialCancellationException("User cancelled")
        )
        assertTrue(cancelled.isCancellation)
        assertTrue(cancelled.message.contains("cancelled", ignoreCase = true))

        val noCred = com.example.security.GoogleSignInHelper.classifyError(
            androidx.credentials.exceptions.NoCredentialException("No credentials available")
        )
        assertTrue(noCred.showAddGoogleAccountAction)
        assertTrue(noCred.message.contains("Google account", ignoreCase = true))

        val providerErr = com.example.security.GoogleSignInHelper.classifyError(
            androidx.credentials.exceptions.GetCredentialProviderConfigurationException("Provider missing")
        )
        assertTrue(providerErr.showAddGoogleAccountAction)
        assertTrue(providerErr.message.contains("Play Services", ignoreCase = true))

        val devErr = com.example.security.GoogleSignInHelper.classifyError(
            IllegalStateException("10: DEVELOPER_ERROR")
        )
        assertTrue(devErr.message.contains("SHA-1", ignoreCase = true))
    }

    @Test
    fun `AppCrashShield records reads and clears crash diagnostics safely`() {
        val context = ApplicationProvider.getApplicationContext<Application>()
        com.example.util.AppCrashShield.clearLastCrashReport(context)
        assertTrue(com.example.util.AppCrashShield.readLastCrashReport(context) == null)

        val err = IllegalStateException("Simulated OOM crash", IllegalArgumentException("Bad payload"))
        com.example.util.AppCrashShield.recordCrash(context, "main", err)

        val snapshot = com.example.util.AppCrashShield.readLastCrashReport(context)
        assertTrue("Expected persisted crash report", snapshot != null)
        assertTrue(snapshot!!.summary.contains("Simulated OOM crash"))
        assertTrue(snapshot.summary.contains("Caused by"))
        assertTrue(snapshot.summary.length <= 1800)

        com.example.util.AppCrashShield.clearLastCrashReport(context)
        assertTrue(com.example.util.AppCrashShield.readLastCrashReport(context) == null)
    }

    @Test
    fun `AiResponseFormatter handles markdown headings quotes bullets and numbers without unsafe assertions`() {
        val formatted = com.example.util.AiResponseFormatter.formatProfessionalPlainText(
            """
            # FlashMind Heading
            > Quoted Insight
            - First **bold** bullet
            1. First `code` step
            """.trimIndent()
        )
        assertTrue(formatted.contains("FLASHMIND HEADING"))
        assertTrue(formatted.contains("\"Quoted Insight\""))
        assertTrue(formatted.contains("• First bold bullet"))
        assertTrue(formatted.contains("1. First code step"))
    }

    @Test
    fun `AuthScreen renders compact unified Sign In and Register tabs without separate Admin tab`() {
        composeTestRule.mainClock.autoAdvance = false
        repeat(4) {
            composeTestRule.mainClock.advanceTimeBy(500L)
            composeTestRule.waitForIdle()
        }

        assertTrue(composeTestRule.onAllNodesWithTag("auth_tab_login").fetchSemanticsNodes().isNotEmpty())
        assertTrue(composeTestRule.onAllNodesWithTag("auth_tab_register").fetchSemanticsNodes().isNotEmpty())
        assertTrue(
            "Separate Admin tab must not exist",
            composeTestRule.onAllNodesWithTag("auth_tab_admin").fetchSemanticsNodes().isEmpty()
        )
        assertTrue(composeTestRule.onAllNodesWithTag("login_user_id_input").fetchSemanticsNodes().isNotEmpty())
        assertTrue(composeTestRule.onAllNodesWithTag("login_password_input").fetchSemanticsNodes().isNotEmpty())
        assertTrue(composeTestRule.onAllNodesWithTag("google_sign_in_button").fetchSemanticsNodes().isNotEmpty())
        assertTrue(composeTestRule.onAllNodesWithTag("guest_preview_button").fetchSemanticsNodes().isNotEmpty())

        composeTestRule.onAllNodesWithTag("auth_tab_register")[0].performSemanticsAction(SemanticsActions.OnClick)
        composeTestRule.mainClock.advanceTimeBy(400L)
        composeTestRule.waitForIdle()
        assertTrue(composeTestRule.onAllNodesWithTag("register_user_id_input").fetchSemanticsNodes().isNotEmpty())
        assertTrue(composeTestRule.onAllNodesWithTag("register_password_input").fetchSemanticsNodes().isNotEmpty())

        val claimButtons = composeTestRule.onAllNodesWithTag("open_admin_claim_dialog_button").fetchSemanticsNodes()
        if (claimButtons.isNotEmpty()) {
            composeTestRule.onAllNodesWithTag("open_admin_claim_dialog_button")[0]
                .performSemanticsAction(SemanticsActions.OnClick)
            composeTestRule.mainClock.advanceTimeBy(400L)
            composeTestRule.waitForIdle()
            assertTrue(composeTestRule.onAllNodesWithTag("admin_setup_id_input").fetchSemanticsNodes().isNotEmpty())
            assertTrue(composeTestRule.onAllNodesWithTag("admin_setup_password_input").fetchSemanticsNodes().isNotEmpty())
        }
    }

    @Test
    fun `SlideCraftRepository safely handles missing Firestore without crashing`() {
        val context = ApplicationProvider.getApplicationContext<Application>()
        val repo = com.example.data.SlideCraftRepository(
            rawDb = null,
            auth = null,
            appContext = context
        )
        org.junit.Assert.assertFalse(repo.hasFirestoreBackend)
        org.junit.Assert.assertFalse(repo.isCurrentUserOwner())
    }
}
