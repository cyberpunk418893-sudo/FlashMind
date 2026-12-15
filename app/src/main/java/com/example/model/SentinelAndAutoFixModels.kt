package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties

enum class ActivitySeverity(val label: String) {
    INFO("Normal"),
    WATCH("Watch"),
    WARNING("Warning"),
    CRITICAL("Alert")
}

enum class ActivityCategory(val label: String) {
    SESSION("Session"),
    DECK_CREATE("Deck Create"),
    DECK_ERROR("Deck Error"),
    AI_STUDIO("AI Studio"),
    EXPORT("Export"),
    CLASSROOM("Live / QR"),
    SUPPORT("Support"),
    AUTO_FIX("Auto Fix"),
    BURST_ALERT("Burst Flag"),
    ADMIN_ACTION("Admin Action")
}

@Keep
@IgnoreExtraProperties
data class UserActivityLog(
    @DocumentId val id: String = "",
    val userId: String = "",
    val userName: String = "",
    val userEmail: String = "",
    val category: String = ActivityCategory.SESSION.name,
    val severity: String = ActivitySeverity.INFO.name,
    val actionTitle: String = "",
    val detail: String = "",
    val targetId: String = "",
    val reviewedByAdmin: Boolean = false,
    val adminResolutionNote: String = "",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    fun resolvedSeverity(): ActivitySeverity =
        ActivitySeverity.entries.firstOrNull { it.name.equals(severity, ignoreCase = true) }
            ?: ActivitySeverity.INFO

    fun resolvedCategory(): ActivityCategory =
        ActivityCategory.entries.firstOrNull { it.name.equals(category, ignoreCase = true) }
            ?: ActivityCategory.SESSION
}

enum class WatchRiskLevel(val label: String) {
    NORMAL("Normal"),
    WATCHLIST("Watchlist"),
    FLAGGED("Flagged")
}

data class UserWatchSummary(
    val userId: String,
    val displayName: String,
    val rollNumber: String,
    val email: String,
    val deckCount: Int,
    val draftCount: Int,
    val errorCount: Int,
    val openTicketCount: Int,
    val recentLogCount: Int,
    val unreviewedAlertCount: Int,
    val lastActivityMillis: Long,
    val hasProfileDoc: Boolean,
    val hasFcmDevice: Boolean,
    val riskScore: Int,
    val riskLevel: WatchRiskLevel,
    val watchReasons: List<String>
)

data class AiSentinelUserFlag(
    val userId: String,
    val displayName: String,
    val riskLevel: String,
    val reason: String,
    val recommendedAction: String
)

data class AiSentinelScanResult(
    val headlineSummary: String,
    val overallStatus: String,
    val anomalousCount: Int,
    val recommendations: List<String>,
    val flaggedUsers: List<AiSentinelUserFlag>,
    val generatedAtMillis: Long = System.currentTimeMillis()
)

enum class BugFixSeverity(val label: String) {
    HEALTHY("Healthy"),
    FIXED("Repaired"),
    NEEDS_ATTENTION("Needs Review")
}

data class BugFixFinding(
    val id: String,
    val title: String,
    val subsystem: String,
    val status: BugFixSeverity,
    val summary: String,
    val repairedCount: Int = 0
)

data class AutoBugFixReport(
    val scannedAtMillis: Long = System.currentTimeMillis(),
    val totalIssuesFound: Int,
    val totalRepaired: Int,
    val findings: List<BugFixFinding>,
    val summaryText: String,
    val aiAdvice: String = ""
)
