package com.example.ai

import android.content.Context
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

private const val TAG = "FlashMindAiDoctor"

data class AiDiagnosticResult(
    val rootCauseSummary: String,
    val suggestedFixAction: String,
    val isAutoRecoverable: Boolean,
    val patchCodeSnippet: String
)

/**
 * AI-powered Self-Healing Doctor agent using Firebase AI Logic (Gemini).
 * Analyzes app crash logs and runtime exceptions in real time, diagnoses root causes,
 * and generates auto-repair suggestions or recovery strategies.
 */
object FlashMindAiDoctor {

    suspend fun diagnoseCrash(context: Context, crashStackTrace: String): AiDiagnosticResult = withContext(Dispatchers.IO) {
        val defaultResult = AiDiagnosticResult(
            rootCauseSummary = "Captured runtime exception during execution.",
            suggestedFixAction = "Clear local cache or restart app session.",
            isAutoRecoverable = true,
            patchCodeSnippet = "// Auto-recovery executed by FlashMind AI Doctor"
        )
        if (crashStackTrace.isBlank()) return@withContext defaultResult

        val prompt = """
            You are the autonomous AI Auto-Fix Doctor for FlashMind Sovereign Android App.
            Analyze the following crash stacktrace and provide a JSON response with keys:
            - rootCauseSummary (string, 1 short sentence explanation in Hinglish/English)
            - suggestedFixAction (string, 1 actionable step)
            - isAutoRecoverable (boolean)
            - patchCodeSnippet (string)

            Stacktrace:
            ${crashStackTrace.take(1500)}
        """.trimIndent()

        runCatching {
            val model = Firebase.ai.generativeModel("gemini-3.5-flash-lite")
            val response = model.generateContent(prompt)
            val rawText = response.text.orEmpty().trim()
            val jsonClean = rawText.substringAfter("```json").substringBefore("```").trim()
            val json = JSONObject(if (jsonClean.startsWith("{")) jsonClean else rawText.substringAfter("{").substringBeforeLast("}"))

            AiDiagnosticResult(
                rootCauseSummary = json.optString("rootCauseSummary", defaultResult.rootCauseSummary),
                suggestedFixAction = json.optString("suggestedFixAction", defaultResult.suggestedFixAction),
                isAutoRecoverable = json.optBoolean("isAutoRecoverable", true),
                patchCodeSnippet = json.optString("patchCodeSnippet", defaultResult.patchCodeSnippet)
            )
        }.getOrElse { err ->
            Log.w(TAG, "AI crash diagnosis fallback: ${err.message}")
            when {
                crashStackTrace.contains("NoCredentialException", ignoreCase = true) ||
                crashStackTrace.contains("GetCredential", ignoreCase = true) ->
                    AiDiagnosticResult(
                        rootCauseSummary = "Google Play Services credential provider timeout or account missing.",
                        suggestedFixAction = "Tap 'Add Google Account' in Settings or switch to Guest Mode.",
                        isAutoRecoverable = true,
                        patchCodeSnippet = "GoogleSignInHelper.openAddGoogleAccountSettings(context)"
                    )
                crashStackTrace.contains("PERMISSION_DENIED", ignoreCase = true) ||
                crashStackTrace.contains("Firestore", ignoreCase = true) ->
                    AiDiagnosticResult(
                        rootCauseSummary = "Firestore security rules or offline auth token expired.",
                        suggestedFixAction = "Sign out and re-login with Google or AURIX ID.",
                        isAutoRecoverable = true,
                        patchCodeSnippet = "Firebase.auth.signOut()"
                    )
                else -> defaultResult
            }
        }
    }
}
