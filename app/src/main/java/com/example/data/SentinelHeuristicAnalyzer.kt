package com.example.data

import com.example.model.ActivityCategory
import com.example.model.ActivitySeverity
import com.example.model.DeckStatus
import com.example.model.FcmDeviceRecord
import com.example.model.PresentationDeck
import com.example.model.PresenterProfile
import com.example.model.SupportPriority
import com.example.model.SupportTicket
import com.example.model.SupportTicketStatus
import com.example.model.UserActivityLog
import com.example.model.UserWatchSummary
import com.example.model.WatchRiskLevel

object SentinelHeuristicAnalyzer {
    private const val BURST_WINDOW_MS = 10L * 60L * 1000L
    private const val BURST_THRESHOLD = 5

    fun computeUserWatchSummaries(
        students: List<PresenterProfile>,
        allDecks: List<PresentationDeck>,
        activityLogs: List<UserActivityLog>,
        supportTickets: List<SupportTicket>,
        registeredDevices: List<FcmDeviceRecord>,
        nowMillis: Long = System.currentTimeMillis()
    ): List<UserWatchSummary> {
        val profileByUid = students.filter { it.userId.isNotBlank() }.associateBy { it.userId }
        val decksByUid = allDecks.filter { it.userId.isNotBlank() }.groupBy { it.userId }
        val logsByUid = activityLogs.filter { it.userId.isNotBlank() }.groupBy { it.userId }
        val ticketsByUid = supportTickets.filter { it.userId.isNotBlank() }.groupBy { it.userId }
        val devicesByUid = registeredDevices.filter { it.userId.isNotBlank() }.associateBy { it.userId }

        val allUids = buildSet {
            addAll(profileByUid.keys)
            addAll(decksByUid.keys)
            addAll(logsByUid.keys)
            addAll(ticketsByUid.keys)
            addAll(devicesByUid.keys)
        }

        return allUids.map { uid ->
            val profile = profileByUid[uid]
            val decks = decksByUid[uid].orEmpty()
            val logs = logsByUid[uid].orEmpty()
            val tickets = ticketsByUid[uid].orEmpty()
            val device = devicesByUid[uid]

            val displayName = profile?.studentName?.takeIf { it.isNotBlank() }
                ?: logs.firstOrNull { it.userName.isNotBlank() }?.userName
                ?: decks.firstOrNull { it.studentName.isNotBlank() }?.studentName
                ?: device?.displayName?.takeIf { it.isNotBlank() }
                ?: "User ${uid.take(6)}"

            val email = device?.email?.takeIf { it.isNotBlank() }
                ?: logs.firstOrNull { it.userEmail.isNotBlank() }?.userEmail
                ?: tickets.firstOrNull { it.userEmail.isNotBlank() }?.userEmail
                ?: ""

            val rollNumber = profile?.rollNumber?.takeIf { it.isNotBlank() }
                ?: decks.firstOrNull { it.rollNumber.isNotBlank() }?.rollNumber
                ?: "N/A"

            val draftCount = decks.count { it.resolvedStatus() == DeckStatus.DRAFT }
            val emptySlideDecks = decks.count { it.slides.isEmpty() }
            val errorLogs = logs.filter {
                it.resolvedCategory() == ActivityCategory.DECK_ERROR ||
                    it.resolvedSeverity() == ActivitySeverity.WARNING ||
                    it.resolvedSeverity() == ActivitySeverity.CRITICAL
            }
            val unreviewedAlerts = logs.filter {
                !it.reviewedByAdmin && it.resolvedSeverity() != ActivitySeverity.INFO
            }
            val openTickets = tickets.filter { it.resolvedStatus() != SupportTicketStatus.RESOLVED }
            val highOpenTickets = openTickets.count { it.resolvedPriority() == SupportPriority.HIGH }

            val recentWindowLogs = logs.filter { log ->
                val ts = log.createdAt?.toDate()?.time ?: 0L
                ts > 0L && (nowMillis - ts) <= BURST_WINDOW_MS
            }
            val hasRapidBurst = recentWindowLogs.size >= BURST_THRESHOLD ||
                logs.any { it.resolvedCategory() == ActivityCategory.BURST_ALERT && !it.reviewedByAdmin }

            val missingProfile = profile == null && decks.isNotEmpty()

            var riskScore = 0
            val reasons = mutableListOf<String>()

            if (unreviewedAlerts.any { it.resolvedSeverity() == ActivitySeverity.CRITICAL }) {
                riskScore += 45
                reasons += "Critical unreviewed alert in activity stream"
            }
            if (errorLogs.size >= 2) {
                riskScore += 30
                reasons += "${errorLogs.size} error/warning events recorded"
            } else if (errorLogs.size == 1) {
                riskScore += 15
                reasons += "1 error/warning event recorded"
            }
            if (hasRapidBurst) {
                riskScore += 35
                reasons += "Rapid activity burst (${recentWindowLogs.size} events in 10m)"
            }
            if (emptySlideDecks > 0) {
                riskScore += 25
                reasons += "$emptySlideDecks deck(s) missing slide data"
            }
            if (draftCount >= 2) {
                riskScore += 15
                reasons += "$draftCount incomplete DRAFT deck(s)"
            }
            if (missingProfile) {
                riskScore += 20
                reasons += "Missing /users directory profile"
            }
            if (highOpenTickets > 0) {
                riskScore += 20
                reasons += "$highOpenTickets high-priority open ticket(s)"
            } else if (openTickets.isNotEmpty()) {
                riskScore += 10
                reasons += "${openTickets.size} open support ticket(s)"
            }

            val riskLevel = when {
                riskScore >= 50 || unreviewedAlerts.any { it.resolvedSeverity() == ActivitySeverity.CRITICAL } -> WatchRiskLevel.FLAGGED
                riskScore >= 20 || unreviewedAlerts.isNotEmpty() -> WatchRiskLevel.WATCHLIST
                else -> WatchRiskLevel.NORMAL
            }

            val lastLogTs = logs.maxOfOrNull { it.updatedAt?.toDate()?.time ?: it.createdAt?.toDate()?.time ?: 0L } ?: 0L
            val lastDeckTs = decks.maxOfOrNull { it.updatedAt?.toDate()?.time ?: it.createdAt?.toDate()?.time ?: 0L } ?: 0L
            val lastDevTs = device?.updatedAt?.toDate()?.time ?: 0L
            val lastActivity = maxOf(lastLogTs, lastDeckTs, lastDevTs)

            UserWatchSummary(
                userId = uid,
                displayName = displayName,
                rollNumber = rollNumber,
                email = email,
                deckCount = decks.size,
                draftCount = draftCount,
                errorCount = errorLogs.size,
                openTicketCount = openTickets.size,
                recentLogCount = logs.size,
                unreviewedAlertCount = unreviewedAlerts.size,
                lastActivityMillis = lastActivity,
                hasProfileDoc = profile != null,
                hasFcmDevice = device != null,
                riskScore = riskScore.coerceAtMost(100),
                riskLevel = riskLevel,
                watchReasons = reasons
            )
        }.sortedWith(
            compareByDescending<UserWatchSummary> { it.riskScore }
                .thenByDescending { it.unreviewedAlertCount }
                .thenByDescending { it.lastActivityMillis }
        )
    }

    fun buildAiContextSnapshot(
        summaries: List<UserWatchSummary>,
        recentLogs: List<UserActivityLog>,
        maxUsers: Int = 20,
        maxLogs: Int = 25
    ): String = buildString {
        appendLine("TOTAL_MONITORED_USERS: ${summaries.size}")
        appendLine("FLAGGED_USERS: ${summaries.count { it.riskLevel == WatchRiskLevel.FLAGGED }}")
        appendLine("WATCHLIST_USERS: ${summaries.count { it.riskLevel == WatchRiskLevel.WATCHLIST }}")
        appendLine("UNREVIEWED_ALERTS: ${recentLogs.count { !it.reviewedByAdmin && it.resolvedSeverity() != ActivitySeverity.INFO }}")
        appendLine("--- USER RISK SUMMARIES ---")
        summaries.take(maxUsers).forEach { u ->
            appendLine(
                "- uid=${u.userId} | name=${u.displayName} | roll=${u.rollNumber} | risk=${u.riskLevel.name}(${u.riskScore}) | decks=${u.deckCount} (drafts=${u.draftCount}) | errors=${u.errorCount} | openTickets=${u.openTicketCount} | hasProfile=${u.hasProfileDoc} | reasons=${u.watchReasons.joinToString("; ").ifBlank { "none" }}"
            )
        }
        appendLine("--- RECENT ACTIVITY LOGS ---")
        recentLogs.take(maxLogs).forEach { log ->
            appendLine(
                "- [${log.severity}/${log.category}] user=${log.userName} (${log.userId.take(8)}) action=\"${log.actionTitle}\" detail=\"${log.detail.take(120)}\" reviewed=${log.reviewedByAdmin}"
            )
        }
    }
}
