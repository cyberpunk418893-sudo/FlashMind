package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.ActivitySeverity
import com.example.model.AiSentinelScanResult
import com.example.model.AutoBugFixReport
import com.example.model.BugFixSeverity
import com.example.model.UserActivityLog
import com.example.model.UserRole
import com.example.model.UserWatchSummary
import com.example.model.WatchRiskLevel
import com.example.ui.theme.AyzenixDefaults
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.HackerMatrixGreen
import com.example.ui.theme.NeonCrimson
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.PlasmaViolet
import com.example.ui.theme.StarAmber
import com.example.ui.theme.StudioElevated
import com.example.ui.theme.StudioHairline
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.TextSecondaryDark
import com.google.firebase.Timestamp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private fun formatSentinelTime(ts: Timestamp?): String {
    if (ts == null) return "Just now"
    return runCatching {
        SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault()).format(ts.toDate())
    }.getOrElse { "Synced" }
}

private fun formatMillisTime(ms: Long): String {
    if (ms <= 0L) return "No recent trace"
    return runCatching {
        SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault()).format(Date(ms))
    }.getOrElse { "Synced" }
}

@Composable
internal fun AdminAiSentinelTab(
    currentUserRole: UserRole,
    userWatchSummaries: List<UserWatchSummary>,
    activityLogs: List<UserActivityLog>,
    aiSentinelScanResult: AiSentinelScanResult?,
    isScanningAiSentinel: Boolean,
    aiAdminChatReply: String,
    isAskingAiAdmin: Boolean,
    autoFixReport: AutoBugFixReport?,
    isRunningAutoFix: Boolean,
    onScanUsersWithAi: () -> Unit,
    onAskAiAdmin: (String) -> Unit,
    onRunAutoBugFix: (Boolean) -> Unit,
    onMarkLogReviewed: (String) -> Unit,
    onClearUserAlerts: (String) -> Unit,
    onInspectUserDecks: (String) -> Unit,
    onAutoCreateProfile: (UserWatchSummary) -> Unit,
    onSendWarningNotice: (targetName: String, message: String) -> Unit
) {
    var userFilter by remember { mutableStateOf("ALL") }
    var logFilter by remember { mutableStateOf("ALL") }
    var questionInput by remember { mutableStateOf("") }

    val flaggedCount = remember(userWatchSummaries) {
        userWatchSummaries.count { it.riskLevel == WatchRiskLevel.FLAGGED }
    }
    val watchCount = remember(userWatchSummaries) {
        userWatchSummaries.count { it.riskLevel == WatchRiskLevel.WATCHLIST }
    }
    val unreviewedAlerts = remember(activityLogs) {
        activityLogs.count { !it.reviewedByAdmin && it.resolvedSeverity() != ActivitySeverity.INFO }
    }

    val filteredUsers = remember(userWatchSummaries, userFilter) {
        when (userFilter) {
            "FLAGGED" -> userWatchSummaries.filter { it.riskLevel == WatchRiskLevel.FLAGGED }
            "WATCH" -> userWatchSummaries.filter { it.riskLevel != WatchRiskLevel.NORMAL }
            "NO_PROFILE" -> userWatchSummaries.filter { !it.hasProfileDoc }
            else -> userWatchSummaries
        }
    }

    val filteredLogs = remember(activityLogs, logFilter) {
        when (logFilter) {
            "ALERTS" -> activityLogs.filter { it.resolvedSeverity() != ActivitySeverity.INFO }
            "UNREVIEWED" -> activityLogs.filter { !it.reviewedByAdmin }
            else -> activityLogs
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("admin_ai_sentinel_list"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Live AI Watchdog Radar Card
        item {
            Card(
                colors = AyzenixDefaults.cardColors(StudioSurface),
                border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.5f)),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Security,
                            contentDescription = "AI Admin Sentinel",
                            tint = NeonCyan,
                            modifier = Modifier.size(26.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "AI Admin • Active User Watchdog",
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Monitors live app usage, deck errors, burst rates, open tickets & auto-heals data.",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondaryDark
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SentinelMetricPill("Monitored", "${userWatchSummaries.size}", NeonCyan, Modifier.weight(1f))
                        SentinelMetricPill(
                            "Flagged",
                            "$flaggedCount",
                            if (flaggedCount > 0) NeonCrimson else EmeraldAccent,
                            Modifier.weight(1f)
                        )
                        SentinelMetricPill(
                            "Watch",
                            "$watchCount",
                            if (watchCount > 0) StarAmber else EmeraldAccent,
                            Modifier.weight(1f)
                        )
                        SentinelMetricPill(
                            "Alerts",
                            "$unreviewedAlerts",
                            if (unreviewedAlerts > 0) NeonCrimson else HackerMatrixGreen,
                            Modifier.weight(1f)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = onScanUsersWithAi,
                            enabled = !isScanningAiSentinel,
                            colors = AyzenixDefaults.primaryCtaColors(),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("scan_users_ai_button")
                        ) {
                            if (isScanningAiSentinel) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Scanning...", maxLines = 1)
                            } else {
                                Icon(Icons.Rounded.Psychology, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("AI Scan Users", fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }

                        OutlinedButton(
                            onClick = { onRunAutoBugFix(currentUserRole.isOwner) },
                            enabled = !isRunningAutoFix,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, EmeraldAccent.copy(alpha = 0.7f)),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("admin_autofix_button")
                        ) {
                            if (isRunningAutoFix) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                    color = EmeraldAccent
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Fixing...", color = EmeraldAccent, maxLines = 1)
                            } else {
                                Icon(Icons.Rounded.Build, contentDescription = null, tint = EmeraldAccent, modifier = Modifier.size(17.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Auto Bug Fix", color = EmeraldAccent, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }
        }

        // 2. Ask AI Admin Copilot Box
        item {
            Card(
                colors = AyzenixDefaults.cardColors(StudioSurface),
                border = BorderStroke(1.dp, StudioHairline),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Ask AI Admin Copilot",
                        style = MaterialTheme.typography.titleSmall,
                        color = PlasmaViolet,
                        fontWeight = FontWeight.Bold
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(
                            "Kaun sabse zyada active hai?",
                            "Errors aur stuck drafts batao",
                            "Flagged users ka summary do"
                        ).forEachIndexed { idx, prompt ->
                            Surface(
                                color = StudioElevated,
                                shape = CircleShape,
                                border = BorderStroke(1.dp, PlasmaViolet.copy(alpha = 0.4f)),
                                modifier = Modifier
                                    .heightIn(min = 40.dp)
                                    .clickable(enabled = !isAskingAiAdmin) {
                                        questionInput = prompt
                                        onAskAiAdmin(prompt)
                                    }
                                    .testTag("ai_admin_quick_prompt_$idx")
                            ) {
                                Text(
                                    text = prompt,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                                )
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = questionInput,
                            onValueChange = { questionInput = it },
                            placeholder = { Text("Ask AI Admin about any user or error...") },
                            singleLine = true,
                            colors = AyzenixDefaults.cyberTextFieldColors(),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("ask_ai_admin_input")
                        )
                        Surface(
                            color = PlasmaViolet,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .size(52.dp)
                                .clickable(enabled = !isAskingAiAdmin && questionInput.isNotBlank()) {
                                    onAskAiAdmin(questionInput)
                                }
                                .testTag("ask_ai_admin_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                if (isAskingAiAdmin) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp,
                                        color = Color.White
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.Send,
                                        contentDescription = "Ask AI Admin",
                                        tint = Color.White
                                    )
                                }
                            }
                        }
                    }
                    if (aiAdminChatReply.isNotBlank()) {
                        Surface(
                            color = StudioElevated,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, PlasmaViolet.copy(alpha = 0.45f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("ai_admin_reply_box")
                        ) {
                            Text(
                                text = aiAdminChatReply,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                }
            }
        }

        // 3. AI Sentinel Scan Result Card (if generated)
        if (aiSentinelScanResult != null) {
            item {
                val badgeColor = when (aiSentinelScanResult.overallStatus) {
                    "ACTION_REQUIRED" -> NeonCrimson
                    "WATCH_RECOMMENDED" -> StarAmber
                    else -> EmeraldAccent
                }
                Card(
                    colors = AyzenixDefaults.cardColors(StudioSurface),
                    border = BorderStroke(1.dp, badgeColor.copy(alpha = 0.6f)),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("ai_sentinel_report_card")
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "AI Sentinel Briefing",
                                style = MaterialTheme.typography.titleSmall,
                                color = badgeColor,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = formatMillisTime(aiSentinelScanResult.generatedAtMillis),
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondaryDark
                            )
                        }
                        Text(
                            text = aiSentinelScanResult.headlineSummary,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White
                        )
                        aiSentinelScanResult.recommendations.forEach { rec ->
                            Text(
                                text = "• $rec",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondaryDark
                            )
                        }
                        aiSentinelScanResult.flaggedUsers.forEach { flag ->
                            Surface(
                                color = StudioElevated,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${flag.displayName} [${flag.riskLevel}]",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "${flag.reason} • ${flag.recommendedAction}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TextSecondaryDark
                                        )
                                    }
                                    if (flag.displayName.isNotBlank()) {
                                        TextButton(
                                            onClick = { onInspectUserDecks(flag.displayName) }
                                        ) {
                                            Text("Inspect")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 4. Auto Bug Fix & System Doctor Panel
        if (autoFixReport != null || isRunningAutoFix) {
            item {
                AutoBugFixPanelCard(
                    report = autoFixReport,
                    isRunning = isRunningAutoFix,
                    onRunAutoBugFix = { onRunAutoBugFix(currentUserRole.isOwner) }
                )
            }
        }

        // 5. Monitored Users Watchlist Section
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "User Watchlist (${filteredUsers.size})",
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        "ALL" to "All (${userWatchSummaries.size})",
                        "FLAGGED" to "Flagged ($flaggedCount)",
                        "WATCH" to "Alerts (${flaggedCount + watchCount})",
                        "NO_PROFILE" to "Missing Profile"
                    ).forEach { (key, label) ->
                        FilterChip(
                            selected = userFilter == key,
                            onClick = { userFilter = key },
                            label = { Text(label) },
                            modifier = Modifier.testTag("sentinel_user_filter_$key")
                        )
                    }
                }
            }
        }

        if (filteredUsers.isEmpty()) {
            item {
                Card(
                    colors = AyzenixDefaults.cardColors(StudioSurface),
                    border = BorderStroke(1.dp, StudioHairline),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "No users match this filter yet.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondaryDark,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        } else {
            items(filteredUsers, key = { "watch_${it.userId}" }) { user ->
                val riskColor = when (user.riskLevel) {
                    WatchRiskLevel.FLAGGED -> NeonCrimson
                    WatchRiskLevel.WATCHLIST -> StarAmber
                    WatchRiskLevel.NORMAL -> EmeraldAccent
                }
                Card(
                    colors = AyzenixDefaults.cardColors(StudioSurface),
                    border = BorderStroke(
                        width = if (user.riskLevel == WatchRiskLevel.FLAGGED) 1.2.dp else 1.dp,
                        color = riskColor.copy(alpha = if (user.riskLevel == WatchRiskLevel.NORMAL) 0.3f else 0.7f)
                    ),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("sentinel_user_card_${user.userId}")
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = user.displayName,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = listOfNotNull(
                                        user.rollNumber.takeIf { it != "N/A" }?.let { "Roll: $it" },
                                        user.email.takeIf { it.isNotBlank() },
                                        "UID: ${user.userId.take(8)}..."
                                    ).joinToString(" • "),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondaryDark,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Surface(
                                color = riskColor.copy(alpha = 0.16f),
                                shape = CircleShape,
                                border = BorderStroke(1.dp, riskColor.copy(alpha = 0.55f))
                            ) {
                                Text(
                                    text = "${user.riskLevel.label.uppercase()} ${user.riskScore}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = riskColor,
                                    fontWeight = FontWeight.ExtraBold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }

                        Text(
                            text = "Decks: ${user.deckCount} (Drafts: ${user.draftCount}) • Errors: ${user.errorCount} • Open Tickets: ${user.openTicketCount} • Last: ${formatMillisTime(user.lastActivityMillis)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = NeonCyan
                        )

                        if (user.watchReasons.isNotEmpty()) {
                            Surface(
                                color = riskColor.copy(alpha = 0.10f),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = user.watchReasons.joinToString(" • "),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (user.deckCount > 0) {
                                OutlinedButton(
                                    onClick = { onInspectUserDecks(user.displayName) },
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("inspect_user_decks_${user.userId}")
                                ) {
                                    Icon(Icons.Rounded.Visibility, contentDescription = null, modifier = Modifier.size(15.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Inspect Decks")
                                }
                            }
                            if (!user.hasProfileDoc && currentUserRole.isOwner) {
                                OutlinedButton(
                                    onClick = { onAutoCreateProfile(user) },
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, EmeraldAccent.copy(alpha = 0.65f)),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("sync_missing_profile_${user.userId}")
                                ) {
                                    Icon(Icons.Rounded.PersonAdd, contentDescription = null, tint = EmeraldAccent, modifier = Modifier.size(15.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Auto-Sync Profile", color = EmeraldAccent)
                                }
                            }
                            if (user.unreviewedAlertCount > 0) {
                                OutlinedButton(
                                    onClick = { onClearUserAlerts(user.userId) },
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("clear_user_alerts_${user.userId}")
                                ) {
                                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = EmeraldAccent, modifier = Modifier.size(15.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Clear Alerts (${user.unreviewedAlertCount})")
                                }
                            }
                            if (currentUserRole.isOwner && user.riskLevel != WatchRiskLevel.NORMAL) {
                                OutlinedButton(
                                    onClick = {
                                        onSendWarningNotice(
                                            user.displayName,
                                            user.watchReasons.joinToString(", ").ifBlank { "Account health check required." }
                                        )
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, StarAmber.copy(alpha = 0.65f)),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("warn_user_${user.userId}")
                                ) {
                                    Icon(Icons.Rounded.NotificationsActive, contentDescription = null, tint = StarAmber, modifier = Modifier.size(15.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Notify", color = StarAmber)
                                }
                            }
                        }
                    }
                }
            }
        }

        // 6. Live Activity & Error Stream
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Live Activity Stream (${filteredLogs.size})",
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        "ALL" to "All (${activityLogs.size})",
                        "ALERTS" to "Warnings & Errors",
                        "UNREVIEWED" to "Unreviewed"
                    ).forEach { (key, label) ->
                        FilterChip(
                            selected = logFilter == key,
                            onClick = { logFilter = key },
                            label = { Text(label) },
                            modifier = Modifier.testTag("sentinel_log_filter_$key")
                        )
                    }
                }
            }
        }

        if (filteredLogs.isEmpty()) {
            item {
                Card(
                    colors = AyzenixDefaults.cardColors(StudioSurface),
                    border = BorderStroke(1.dp, StudioHairline),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "No activity logs recorded yet. User deck actions, errors, support tickets, and auto-fixes stream here live.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondaryDark,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        } else {
            items(filteredLogs.take(40), key = { "log_${it.id.ifBlank { it.hashCode() }}" }) { log ->
                val sev = log.resolvedSeverity()
                val sevColor = when (sev) {
                    ActivitySeverity.CRITICAL -> NeonCrimson
                    ActivitySeverity.WARNING -> StarAmber
                    ActivitySeverity.WATCH -> NeonCyan
                    ActivitySeverity.INFO -> EmeraldAccent
                }
                Card(
                    colors = AyzenixDefaults.cardColors(StudioSurface),
                    border = BorderStroke(1.dp, if (log.reviewedByAdmin) StudioHairline else sevColor.copy(alpha = 0.5f)),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("sentinel_log_card_${log.id}")
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = if (sev == ActivitySeverity.INFO) Icons.Rounded.AutoAwesome else Icons.Rounded.WarningAmber,
                            contentDescription = sev.label,
                            tint = sevColor,
                            modifier = Modifier.size(20.dp)
                        )
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "${log.userName} • ${log.actionTitle}",
                                style = MaterialTheme.typography.labelLarge,
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (log.detail.isNotBlank()) {
                                Text(
                                    text = log.detail,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondaryDark,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                text = "${log.resolvedCategory().label} • ${sev.label} • ${formatSentinelTime(log.createdAt)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = sevColor
                            )
                        }
                        if (!log.reviewedByAdmin && log.id.isNotBlank()) {
                            IconButton(
                                onClick = { onMarkLogReviewed(log.id) },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("mark_log_reviewed_${log.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = "Mark log reviewed",
                                    tint = EmeraldAccent
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun AutoBugFixPanelCard(
    report: AutoBugFixReport?,
    isRunning: Boolean,
    onRunAutoBugFix: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        colors = AyzenixDefaults.cardColors(StudioSurface),
        border = BorderStroke(1.dp, EmeraldAccent.copy(alpha = 0.55f)),
        shape = RoundedCornerShape(18.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("auto_bug_fix_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.Build, contentDescription = null, tint = EmeraldAccent)
                    Column {
                        Text(
                            text = "Auto Bug Fix & System Doctor",
                            style = MaterialTheme.typography.titleSmall,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = report?.summaryText
                                ?: "Auto-repairs deck metadata, stuck drafts, broken cache & profile sync.",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondaryDark
                        )
                    }
                }
                Button(
                    onClick = onRunAutoBugFix,
                    enabled = !isRunning,
                    colors = AyzenixDefaults.primaryCtaColors(),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("run_auto_bug_fix_button")
                ) {
                    if (isRunning) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    } else {
                        Text("Scan & Fix", fontWeight = FontWeight.Bold)
                    }
                }
            }

            report?.findings?.forEach { finding ->
                val color = when (finding.status) {
                    BugFixSeverity.HEALTHY -> EmeraldAccent
                    BugFixSeverity.FIXED -> NeonCyan
                    BugFixSeverity.NEEDS_ATTENTION -> StarAmber
                }
                Surface(
                    color = StudioElevated,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, color.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = finding.title,
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = finding.status.label.uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                color = color,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            text = finding.summary,
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondaryDark
                        )
                    }
                }
            }

            if (report != null && report.aiAdvice.isNotBlank()) {
                Surface(
                    color = PlasmaViolet.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, PlasmaViolet.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "AI Diagnostic: ${report.aiAdvice}",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun SentinelMetricPill(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = StudioElevated,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                color = accent,
                fontWeight = FontWeight.ExtraBold
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondaryDark,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
