package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.PersonAdd
import android.content.Intent
import android.net.Uri
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SupervisorAccount
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.R
import com.example.model.AdminInvite
import com.example.model.AdminSettings
import com.example.model.AdminUserRecord
import com.example.model.AyzenixIdCardHelper
import com.example.model.BroadcastAnnouncement
import com.example.model.ClassroomShare
import com.example.model.CuratedTemplate
import com.example.model.DeckStatus
import com.example.model.DownloadStats
import com.example.model.FcmDeviceRecord
import com.example.model.PhotoStyle
import com.example.model.PresentationDeck
import com.example.model.PresenterProfile
import com.example.model.WebsiteDownloadEvent
import com.example.model.SlideThemeId
import com.example.model.StudySession
import com.example.model.StudySessionStatus
import com.example.model.SupportTicket
import com.example.model.SupportTicketStatus
import com.example.model.ActivitySeverity
import com.example.model.AiSentinelScanResult
import com.example.model.AutoBugFixReport
import com.example.model.UserActivityLog
import com.example.model.UserRole
import com.example.model.UserWatchSummary
import com.example.ui.components.AssignIdCardNumberDialog
import com.example.ui.components.AyzenixIdentityCardData
import com.example.ui.components.AyzenixIdentityCardDialog
import com.example.ui.screens.tools.SupportAdminQueueSection
import com.example.ui.screens.tools.SupportReplyDialog
import com.example.ui.theme.AyzenixAmbientBackdrop
import com.example.ui.theme.AyzenixDefaults
import com.example.ui.theme.CyberBorder
import com.example.ui.theme.CyberCard
import com.example.ui.theme.CyberVoid
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.EmeraldSoft
import com.example.ui.theme.HackerCharcoal
import com.example.ui.theme.HackerCharcoalBorder
import com.example.ui.theme.HackerMatrixBright
import com.example.ui.theme.HackerMatrixDeep
import com.example.ui.theme.HackerMatrixGreen
import com.example.ui.theme.LocalAyzenixGlassMood
import com.example.ui.theme.NeonCrimson
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.PlasmaViolet
import com.example.ui.theme.PlasmaVioletSoft
import com.example.ui.theme.TextSecondaryDark
import com.example.ui.theme.ayzenixAnimatedGlassCard
import com.example.ui.theme.ayzenixNeonBorder
import com.example.ui.viewmodel.UiState
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminPanelScreen(
    userRole: UserRole,
    userEmail: String,
    userId: String,
    adminSettings: AdminSettings,
    presenterProfile: PresenterProfile?,
    allDecksState: UiState<List<PresentationDeck>>,
    myDecksState: UiState<List<PresentationDeck>>,
    curatedTemplates: List<CuratedTemplate>,
    adminsList: List<AdminUserRecord>,
    adminInvites: List<AdminInvite>,
    isExporting: Boolean,
    onSaveAdminSettings: (AdminSettings) -> Unit,
    onSaveCuratedTemplate: (CuratedTemplate) -> Unit,
    onDeleteCuratedTemplate: (String) -> Unit,
    onModerateDeck: (String, DeckStatus, String) -> Unit,
    onDeleteDeck: (String) -> Unit,
    onOpenDeck: (PresentationDeck) -> Unit,
    onExportDeck: (PresentationDeck) -> Unit,
    onSavePresenterProfile: (PresenterProfile) -> Unit,
    onCreateAdminInvite: (email: String, displayName: String, role: UserRole, customIdCardNumber: String) -> Unit,
    onAppointAdminDirectly: (uid: String, email: String, displayName: String, role: UserRole, customIdCardNumber: String) -> Unit,
    onRevokeAdmin: (adminUid: String) -> Unit,
    onDeleteAdminInvite: (inviteId: String) -> Unit,
    supportTickets: List<SupportTicket> = emptyList(),
    isSubmittingSupport: Boolean = false,
    onReplyToSupportTicket: (ticketId: String, status: SupportTicketStatus, replyText: String) -> Unit = { _, _, _ -> },
    onDeleteSupportTicket: (String) -> Unit = {},
    userDisplayName: String = "",
    hasNotifPermission: Boolean = true,
    onOpenGlassThemePicker: () -> Unit = {},
    onOpenNotificationCenter: () -> Unit = {},
    onOpenSupportDesk: () -> Unit = {},
    onOpenHackerTerminal: (() -> Unit)? = null,
    onRequestLogout: () -> Unit = {},
    currentAdminRecord: AdminUserRecord? = null,
    onUpdateAdminIdCardNumber: (uid: String, idCardNumber: String) -> Unit = { _, _ -> },
    onUpdateInviteIdCardNumber: (inviteId: String, idCardNumber: String) -> Unit = { _, _ -> },
    onShareIdentityCard: ((AyzenixIdentityCardData) -> Unit)? = null,
    onSendBroadcast: ((title: String, message: String, audience: String, priority: String, joinCode: String) -> Unit)? = null,
    onOpenAppUpdate: (() -> Unit)? = null,
    studentsList: List<PresenterProfile> = emptyList(),
    classroomShares: List<ClassroomShare> = emptyList(),
    registeredDevices: List<FcmDeviceRecord> = emptyList(),
    studySessions: List<StudySession> = emptyList(),
    broadcasts: List<BroadcastAnnouncement> = emptyList(),
    onSaveStudentProfileAdmin: (PresenterProfile) -> Unit = {},
    onDeleteStudentProfileAdmin: (String) -> Unit = {},
    onDeleteBroadcast: (String) -> Unit = {},
    onToggleClassroomShareActive: (String, Boolean) -> Unit = { _, _ -> },
    onDeleteClassroomShare: (String) -> Unit = {},
    onPreviewClassroomShare: (ClassroomShare) -> Unit = {},
    onSetStudySessionStatus: (String, StudySessionStatus) -> Unit = { _, _ -> },
    onDeleteStudySession: (String) -> Unit = {},
    onDeleteRegisteredDevice: (String) -> Unit = {},
    userWatchSummaries: List<UserWatchSummary> = emptyList(),
    userActivityLogs: List<UserActivityLog> = emptyList(),
    aiSentinelScanResult: AiSentinelScanResult? = null,
    isScanningAiSentinel: Boolean = false,
    aiAdminChatReply: String = "",
    isAskingAiAdmin: Boolean = false,
    autoFixReport: AutoBugFixReport? = null,
    isRunningAutoFix: Boolean = false,
    onScanUsersWithAi: () -> Unit = {},
    onAskAiAdmin: (String) -> Unit = {},
    onRunAutoBugFix: (Boolean) -> Unit = {},
    onMarkActivityLogReviewed: (String) -> Unit = {},
    onClearUserAlerts: (String) -> Unit = {},
    onAutoProvisionProfile: (UserWatchSummary) -> Unit = {},
    onSendSentinelWarning: (String, String) -> Unit = { _, _ -> },
    ownershipTransferState: com.example.security.OwnershipTransferState = com.example.security.OwnershipTransferState(),
    conductClockTickMs: Long = System.currentTimeMillis(),
    downloadStats: DownloadStats = DownloadStats(),
    downloadEvents: List<WebsiteDownloadEvent> = emptyList(),
    onDeleteDownloadEvent: (String) -> Unit = {}
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var submissionsSearchQuery by remember { mutableStateOf("") }
    var supportFilter by remember { mutableStateOf("ALL") }
    var replyingTicket by remember { mutableStateOf<SupportTicket?>(null) }

    val availableTabs = remember(userRole) {
        when (userRole) {
            UserRole.OWNER -> listOf(
                "Students",
                "AI Admin",
                "Submissions",
                "Support",
                "Broadcasts",
                "Live & QRs",
                "Devices",
                "Defaults",
                "Templates",
                "Team",
                "Profile"
            )
            UserRole.ADMIN -> listOf(
                "Students",
                "AI Admin",
                "Submissions",
                "Support",
                "Live & QRs",
                "Templates",
                "Team",
                "Profile"
            )
            UserRole.SUB_ADMIN -> listOf("AI Admin", "Submissions", "Support", "Templates", "Profile")
            UserRole.MODERATOR -> listOf("AI Admin", "Submissions", "Support", "Profile")
            UserRole.EDITOR -> listOf("Templates", "Profile")
            UserRole.STUDENT -> emptyList()
        }
    }
    LaunchedEffect(availableTabs.size) {
        if (selectedTab >= availableTabs.size) selectedTab = 0
    }

    AyzenixAmbientBackdrop {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp)
                .align(Alignment.TopCenter)
        ) {
            // AYZENIX Animated Frosted Glass Role & Control Header Card
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
                    .ayzenixAnimatedGlassCard(shape = RoundedCornerShape(20.dp), borderAlpha = 0.85f)
                    .padding(16.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    com.example.ui.components.AyzenixAnimatedLogo(
                        size = 54.dp,
                        showHudBrackets = true,
                        contentDescription = "AYZENIX logo"
                    )
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = when (userRole) {
                                    UserRole.OWNER -> "Hacker Root Command"
                                    UserRole.ADMIN -> "Admin Studio"
                                    UserRole.SUB_ADMIN -> "Sub-Admin Desk"
                                    UserRole.MODERATOR -> "Moderator Desk"
                                    UserRole.EDITOR -> "Template Curator"
                                    UserRole.STUDENT -> "Presenter Settings"
                                },
                                style = MaterialTheme.typography.titleLarge,
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                            Surface(
                                color = when (userRole) {
                                    UserRole.OWNER -> HackerMatrixDeep
                                    UserRole.ADMIN -> PlasmaVioletSoft
                                    UserRole.SUB_ADMIN -> NeonCyan.copy(alpha = 0.18f)
                                    UserRole.MODERATOR, UserRole.EDITOR -> NeonCrimson.copy(alpha = 0.18f)
                                    UserRole.STUDENT -> Color.White.copy(alpha = 0.14f)
                                },
                                shape = CircleShape,
                                border = if (userRole.isOwner) BorderStroke(1.dp, HackerMatrixGreen.copy(alpha = 0.75f)) else null
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    if (userRole.isOwner) {
                                        Icon(
                                            imageVector = Icons.Rounded.Terminal,
                                            contentDescription = null,
                                            tint = HackerMatrixGreen,
                                            modifier = Modifier.size(12.dp)
                                        )
                                    }
                                    Text(
                                        text = userRole.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = when (userRole) {
                                            UserRole.OWNER -> HackerMatrixGreen
                                            UserRole.ADMIN, UserRole.SUB_ADMIN -> NeonCyan
                                            UserRole.MODERATOR, UserRole.EDITOR -> NeonCrimson
                                            UserRole.STUDENT -> Color.White
                                        },
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            }
                        }
                        Text(
                            text = userEmail.ifBlank { "Authenticated Account" },
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondaryDark,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (userRole.isOwner && onOpenHackerTerminal != null) {
                        Surface(
                            color = HackerCharcoal,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.2.dp, HackerMatrixBright.copy(alpha = 0.85f)),
                            modifier = Modifier
                                .clickable(onClick = onOpenHackerTerminal)
                                .testTag("admin_launch_hacker_terminal_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Terminal,
                                    contentDescription = "Launch Hacker Terminal Mode",
                                    tint = HackerMatrixBright,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "TERMINAL",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = HackerMatrixBright,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                    }
                }
            }

            if (ownershipTransferState.isActive && ownershipTransferState.suspendedUntilMs > conductClockTickMs) {
                val isActing = userEmail.trim().lowercase() == ownershipTransferState.actingOwnerEmail.trim().lowercase() ||
                    (ownershipTransferState.actingOwnerUid.isNotBlank() && userId == ownershipTransferState.actingOwnerUid)
                Surface(
                    color = if (isActing) Color(0xFF0A281A) else NeonCrimson.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, if (isActing) HackerMatrixGreen else NeonCrimson.copy(alpha = 0.7f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = if (isActing) {
                                "ACTING FULL OWNER (48H CONDUCT TRANSFER)"
                            } else {
                                "SABAK MODE ACTIVE: OWNERSHIP TRANSFERRED FOR 2 DAYS"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            color = if (isActing) HackerMatrixBright else NeonCrimson,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = if (isActing) {
                                "Temporary full Root Ownership granted to you for 48 hours due to Owner Conduct Guard."
                            } else {
                                "Temporary Full Owner: ${ownershipTransferState.actingOwnerName} (${ownershipTransferState.actingOwnerEmail})"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White
                        )
                        Text(
                            text = "Time Remaining: ${ownershipTransferState.formattedCountdown(conductClockTickMs)} • Strikes: ${ownershipTransferState.strikeCount}",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color(0xFFFACC15),
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            if (!userRole.hasAdminAccess) {
                ProfileContent(
                    userId = userId,
                    userEmail = userEmail,
                    userDisplayName = userDisplayName,
                    userRole = userRole,
                    adminSettings = adminSettings,
                    presenterProfile = presenterProfile,
                    myDecksState = myDecksState,
                    hasNotifPermission = hasNotifPermission,
                    onSaveProfile = onSavePresenterProfile,
                    onOpenGlassThemePicker = onOpenGlassThemePicker,
                    onOpenNotificationCenter = onOpenNotificationCenter,
                    onOpenSupportDesk = onOpenSupportDesk,
                    onRequestLogout = onRequestLogout,
                    currentAdminRecord = currentAdminRecord,
                    onShareIdentityCard = onShareIdentityCard,
                    onOpenAppUpdate = onOpenAppUpdate,
                    autoFixReport = autoFixReport,
                    isRunningAutoFix = isRunningAutoFix,
                    onRunAutoBugFix = { onRunAutoBugFix(false) }
                )
            } else {
                // Staff Permission Scope Notice Banner (shown for non-Owner team roles)
                if (!userRole.isOwner) {
                    Surface(
                        color = PlasmaVioletSoft.copy(alpha = 0.85f),
                        shape = RoundedCornerShape(14.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, PlasmaViolet.copy(alpha = 0.55f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .padding(bottom = 8.dp)
                            .testTag("half_control_notice")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Shield,
                                contentDescription = null,
                                tint = NeonCyan,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "${userRole.controlPercentage}% Control • ${userRole.scopeDescription}",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFFE0E7FF)
                            )
                        }
                    }
                }

                val allDecksList = remember(allDecksState) {
                    (allDecksState as? UiState.Success)?.data.orEmpty()
                }
                val openSupportCount = remember(supportTickets) {
                    supportTickets.count { it.resolvedStatus() != SupportTicketStatus.RESOLVED }
                }

                val watchedAlertCount = remember(userActivityLogs) {
                    userActivityLogs.count { !it.reviewedByAdmin && it.resolvedSeverity() != ActivitySeverity.INFO }
                }

                FirebaseLiveSummaryStrip(
                    availableTabs = availableTabs,
                    selectedTabTitle = availableTabs.getOrNull(selectedTab),
                    studentsCount = studentsList.size,
                    decksCount = allDecksList.size,
                    openTicketsCount = openSupportCount,
                    broadcastsCount = broadcasts.size,
                    sharesAndClassesCount = classroomShares.size + studySessions.size,
                    devicesCount = registeredDevices.size,
                    watchedAlertCount = watchedAlertCount,
                    onJumpToTab = { tabKey ->
                        val targetIdx = availableTabs.indexOf(tabKey)
                        if (targetIdx >= 0) selectedTab = targetIdx
                    }
                )

                PrimaryScrollableTabRow(
                    selectedTabIndex = selectedTab.coerceIn(0, (availableTabs.size - 1).coerceAtLeast(0)),
                    containerColor = LocalAyzenixGlassMood.current.glassChromeTint,
                    contentColor = LocalAyzenixGlassMood.current.accentPrimary,
                    edgePadding = 16.dp
                ) {
                    availableTabs.forEachIndexed { index, title ->
                        val tabTag = when (title) {
                            "Students" -> "admin_tab_students"
                            "AI Admin" -> "admin_tab_ai_sentinel"
                            "Submissions" -> "admin_tab_submissions"
                            "Support" -> "admin_tab_support"
                            "Broadcasts" -> "admin_tab_broadcasts"
                            "Live & QRs" -> "admin_tab_live_qrs"
                            "Devices" -> "admin_tab_devices"
                            "Defaults" -> "admin_tab_defaults"
                            "Templates" -> "admin_tab_templates"
                            "Profile" -> "admin_tab_profile"
                            else -> "admin_tab_manage_admins"
                        }
                        val tabDisplay = when {
                            title == "Students" && studentsList.isNotEmpty() -> "Students (${studentsList.size})"
                            title == "AI Admin" && watchedAlertCount > 0 -> "AI Admin ($watchedAlertCount)"
                            title == "Support" && openSupportCount > 0 -> "Support ($openSupportCount)"
                            title == "Broadcasts" && broadcasts.isNotEmpty() -> "Broadcasts (${broadcasts.size})"
                            title == "Devices" && (downloadStats.totalDownloads > 0L || registeredDevices.isNotEmpty()) ->
                                "Downloads & Devices (${downloadStats.totalDownloads}/${registeredDevices.size})"
                            else -> title
                        }
                        Tab(
                            selected = selectedTab == index,
                            onClick = { selectedTab = index },
                            text = {
                                Text(
                                    text = tabDisplay,
                                    fontWeight = if (selectedTab == index) FontWeight.Bold else FontWeight.Medium
                                )
                            },
                            modifier = Modifier.testTag(tabTag)
                        )
                    }
                }

                when (availableTabs.getOrNull(selectedTab)) {
                    "Students" -> AdminStudentsDirectoryTab(
                        currentUserRole = userRole,
                        currentUserId = userId,
                        adminSettings = adminSettings,
                        students = studentsList,
                        allDecks = allDecksList,
                        adminsList = adminsList,
                        onSaveStudentProfile = onSaveStudentProfileAdmin,
                        onDeleteStudentProfile = onDeleteStudentProfileAdmin,
                        onAppointAdminDirectly = onAppointAdminDirectly,
                        onInspectStudentDecks = { query ->
                            submissionsSearchQuery = query
                            val subIdx = availableTabs.indexOf("Submissions")
                            if (subIdx >= 0) selectedTab = subIdx
                        },
                        onShareIdentityCard = onShareIdentityCard
                    )
                    "AI Admin" -> AdminAiSentinelTab(
                        currentUserRole = userRole,
                        userWatchSummaries = userWatchSummaries,
                        activityLogs = userActivityLogs,
                        aiSentinelScanResult = aiSentinelScanResult,
                        isScanningAiSentinel = isScanningAiSentinel,
                        aiAdminChatReply = aiAdminChatReply,
                        isAskingAiAdmin = isAskingAiAdmin,
                        autoFixReport = autoFixReport,
                        isRunningAutoFix = isRunningAutoFix,
                        onScanUsersWithAi = onScanUsersWithAi,
                        onAskAiAdmin = onAskAiAdmin,
                        onRunAutoBugFix = onRunAutoBugFix,
                        onMarkLogReviewed = onMarkActivityLogReviewed,
                        onClearUserAlerts = onClearUserAlerts,
                        onInspectUserDecks = { query ->
                            submissionsSearchQuery = query
                            val subIdx = availableTabs.indexOf("Submissions")
                            if (subIdx >= 0) selectedTab = subIdx
                        },
                        onAutoCreateProfile = onAutoProvisionProfile,
                        onSendWarningNotice = onSendSentinelWarning
                    )
                    "Submissions" -> AdminSubmissionsTab(
                        canDeleteDecks = userRole.canDeleteAnyDeck,
                        canFeatureDecks = userRole.canFeatureDecks,
                        allDecksState = allDecksState,
                        templateCount = curatedTemplates.size,
                        isExporting = isExporting,
                        searchQuery = submissionsSearchQuery,
                        onSearchQueryChange = { submissionsSearchQuery = it },
                        onModerateDeck = onModerateDeck,
                        onDeleteDeck = onDeleteDeck,
                        onOpenDeck = onOpenDeck,
                        onExportDeck = onExportDeck
                    )
                    "Support" -> Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(16.dp)
                    ) {
                        SupportAdminQueueSection(
                            tickets = supportTickets,
                            filterStatus = supportFilter,
                            onSelectFilter = { supportFilter = it },
                            onReplyClick = { replyingTicket = it },
                            onDeleteClick = onDeleteSupportTicket
                        )
                    }
                    "Broadcasts" -> AdminBroadcastsTab(
                        broadcasts = broadcasts,
                        onSendBroadcast = onSendBroadcast,
                        onDeleteBroadcast = onDeleteBroadcast
                    )
                    "Live & QRs" -> AdminLiveAndQrTab(
                        currentUserRole = userRole,
                        currentUserId = userId,
                        classroomShares = classroomShares,
                        studySessions = studySessions,
                        onToggleShareActive = onToggleClassroomShareActive,
                        onDeleteShare = onDeleteClassroomShare,
                        onPreviewClassroomShare = onPreviewClassroomShare,
                        onSetStudySessionStatus = onSetStudySessionStatus,
                        onDeleteStudySession = onDeleteStudySession
                    )
                    "Devices" -> AdminRegisteredDevicesTab(
                        devices = registeredDevices,
                        currentUserId = userId,
                        onDeleteDevice = onDeleteRegisteredDevice,
                        downloadStats = downloadStats,
                        downloadEvents = downloadEvents,
                        onDeleteDownloadEvent = onDeleteDownloadEvent
                    )
                    "Defaults" -> AdminDefaultsTab(
                        adminSettings = adminSettings,
                        onSaveAdminSettings = onSaveAdminSettings,
                        onSendBroadcast = onSendBroadcast
                    )
                    "Templates" -> AdminTemplatesTab(
                        isOwner = userRole.isOwner,
                        currentUserId = userId,
                        curatedTemplates = curatedTemplates,
                        onSaveCuratedTemplate = onSaveCuratedTemplate,
                        onDeleteCuratedTemplate = onDeleteCuratedTemplate
                    )
                    "Team" -> TeamRoleManagementTab(
                        currentUserRole = userRole,
                        currentUserId = userId,
                        adminSettings = adminSettings,
                        allDecksState = allDecksState,
                        adminsList = adminsList,
                        adminInvites = adminInvites,
                        onCreateAdminInvite = onCreateAdminInvite,
                        onAppointAdminDirectly = onAppointAdminDirectly,
                        onUpdateAdminIdCardNumber = onUpdateAdminIdCardNumber,
                        onUpdateInviteIdCardNumber = onUpdateInviteIdCardNumber,
                        onShareIdentityCard = onShareIdentityCard,
                        onRevokeAdmin = onRevokeAdmin,
                        onDeleteAdminInvite = onDeleteAdminInvite
                    )
                    "Profile" -> ProfileContent(
                        userId = userId,
                        userEmail = userEmail,
                        userDisplayName = userDisplayName,
                        userRole = userRole,
                        adminSettings = adminSettings,
                        presenterProfile = presenterProfile,
                        myDecksState = myDecksState,
                        hasNotifPermission = hasNotifPermission,
                        onSaveProfile = onSavePresenterProfile,
                        onOpenGlassThemePicker = onOpenGlassThemePicker,
                        onOpenNotificationCenter = onOpenNotificationCenter,
                        onOpenSupportDesk = onOpenSupportDesk,
                        onOpenHackerTerminal = onOpenHackerTerminal,
                        onRequestLogout = onRequestLogout,
                        currentAdminRecord = currentAdminRecord,
                        onShareIdentityCard = onShareIdentityCard,
                        onOpenAppUpdate = onOpenAppUpdate,
                        autoFixReport = autoFixReport,
                        isRunningAutoFix = isRunningAutoFix,
                        onRunAutoBugFix = { onRunAutoBugFix(userRole.isOwner) }
                    )
                }
            }
        }
    }

    replyingTicket?.let { ticket ->
        SupportReplyDialog(
            ticket = ticket,
            isSubmitting = isSubmittingSupport,
            onDismiss = { replyingTicket = null },
            onConfirmReply = { status, reply ->
                onReplyToSupportTicket(ticket.id, status, reply)
                replyingTicket = null
            }
        )
    }
}

@Composable
private fun TeamRoleManagementTab(
    currentUserRole: UserRole,
    currentUserId: String,
    adminSettings: AdminSettings,
    allDecksState: UiState<List<PresentationDeck>>,
    adminsList: List<AdminUserRecord>,
    adminInvites: List<AdminInvite>,
    onCreateAdminInvite: (email: String, displayName: String, role: UserRole, customIdCardNumber: String) -> Unit,
    onAppointAdminDirectly: (uid: String, email: String, displayName: String, role: UserRole, customIdCardNumber: String) -> Unit,
    onUpdateAdminIdCardNumber: (uid: String, idCardNumber: String) -> Unit,
    onUpdateInviteIdCardNumber: (inviteId: String, idCardNumber: String) -> Unit,
    onShareIdentityCard: ((AyzenixIdentityCardData) -> Unit)?,
    onRevokeAdmin: (adminUid: String) -> Unit,
    onDeleteAdminInvite: (inviteId: String) -> Unit
) {
    val assignableRoles = remember(currentUserRole) { currentUserRole.assignableRoles() }
    var selectedTargetRole by remember(assignableRoles) {
        mutableStateOf(assignableRoles.firstOrNull() ?: UserRole.SUB_ADMIN)
    }
    var inviteEmail by remember { mutableStateOf("") }
    var inviteName by remember { mutableStateOf("") }
    var inviteIdCardNumber by remember { mutableStateOf("") }
    var directUid by remember { mutableStateOf("") }
    var directEmail by remember { mutableStateOf("") }
    var directName by remember { mutableStateOf("") }
    var directIdCardNumber by remember { mutableStateOf("") }
    var previewCardData by remember { mutableStateOf<AyzenixIdentityCardData?>(null) }
    var editingAdminMember by remember { mutableStateOf<AdminUserRecord?>(null) }
    var editingInvite by remember { mutableStateOf<AdminInvite?>(null) }
    val textFieldColors = AyzenixDefaults.cyberTextFieldColors()

    previewCardData?.let { cardData ->
        val matchingAdmin = adminsList.firstOrNull { it.uid == cardData.uid }
        val canEditThisCard = matchingAdmin != null && currentUserRole.canRevoke(matchingAdmin.resolvedRole())
        AyzenixIdentityCardDialog(
            data = cardData,
            onShareCardPng = onShareIdentityCard,
            onEditIdCardNumber = if (canEditThisCard) {
                {
                    previewCardData = null
                    editingAdminMember = matchingAdmin
                }
            } else null,
            onDismiss = { previewCardData = null }
        )
    }

    editingAdminMember?.let { member ->
        AssignIdCardNumberDialog(
            memberName = member.displayName.ifBlank { member.email },
            memberRole = member.resolvedRole(),
            currentIdCardNumber = member.resolvedIdCardNumber(),
            seed = member.uid.ifBlank { member.email },
            onDismiss = { editingAdminMember = null },
            onConfirmAssign = { assignedId ->
                onUpdateAdminIdCardNumber(member.uid, assignedId)
                editingAdminMember = null
            }
        )
    }

    editingInvite?.let { invite ->
        AssignIdCardNumberDialog(
            memberName = invite.displayName.ifBlank { invite.email },
            memberRole = invite.resolvedRole(),
            currentIdCardNumber = invite.resolvedIdCardNumber(),
            seed = invite.email.ifBlank { invite.id },
            onDismiss = { editingInvite = null },
            onConfirmAssign = { assignedId ->
                onUpdateInviteIdCardNumber(invite.id, assignedId)
                editingInvite = null
            }
        )
    }

    val existingAdminUids = remember(adminsList, currentUserId) {
        adminsList.map { it.uid }.toSet() + currentUserId
    }

    val creatorCandidates = remember(allDecksState, existingAdminUids) {
        val decks = (allDecksState as? UiState.Success)?.data.orEmpty()
        decks
            .filter { it.userId.isNotBlank() && it.userId !in existingAdminUids }
            .groupBy { it.userId }
            .map { (uid, userDecks) ->
                val latest = userDecks.first()
                Triple(uid, latest.studentName.ifBlank { "Student" }, userDecks.size)
            }
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Apex Chain of Command Card: HACKER ROLE at Tier 0 Top
        item {
            Card(
                colors = AyzenixDefaults.cardColors(HackerMatrixDeep.copy(alpha = 0.55f)),
                border = BorderStroke(1.2.dp, HackerMatrixGreen.copy(alpha = 0.65f)),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Terminal,
                            contentDescription = null,
                            tint = HackerMatrixGreen,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "Chain of Command (Top -> Bottom)",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = HackerMatrixGreen
                        )
                    }

                    UserRole.entries.forEach { tier ->
                        val isApex = tier == UserRole.OWNER
                        val isYou = tier == currentUserRole
                        Surface(
                            color = if (isApex) HackerMatrixDeep else CyberVoid.copy(alpha = 0.55f),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(
                                width = if (isApex) 1.2.dp else 0.8.dp,
                                color = if (isApex) HackerMatrixGreen.copy(alpha = 0.85f) else CyberBorder
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(
                                        text = if (isApex) "TOP TIER" else "TIER ${tier.hierarchyRank}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isApex) HackerMatrixGreen else TextSecondaryDark,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                    Text(
                                        text = tier.shortBadge,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (isApex) HackerMatrixGreen else Color.White,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Surface(
                                    color = if (isYou) HackerMatrixGreen.copy(alpha = 0.20f) else Color.White.copy(alpha = 0.08f),
                                    shape = CircleShape
                                ) {
                                    Text(
                                        text = when {
                                            isApex && isYou -> "YOU • UNREVOCABLE ROOT"
                                            isApex -> "OWNER ROOT • 100%"
                                            isYou -> "YOU • ${tier.controlPercentage}%"
                                            else -> "${tier.controlPercentage}% CONTROL"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isApex) HackerMatrixGreen else TextSecondaryDark,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 0. Select Target Role Tier (Owner: Half-Admin/Sub-Admin/Moderator/Editor; Admin: Sub-Admin/Moderator/Editor)
        item {
            Card(
                colors = AyzenixDefaults.cardColors(),
                border = AyzenixDefaults.subtleBorder(0.6f),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = if (currentUserRole.isOwner) "1. Select Staff Role Tier" else "1. Appoint Lower-Tier Role (Half of Your Control)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = NeonCyan
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        assignableRoles.forEach { roleOption ->
                            FilterChip(
                                selected = selectedTargetRole == roleOption,
                                onClick = { selectedTargetRole = roleOption },
                                label = { Text(roleOption.shortBadge, fontWeight = FontWeight.SemiBold) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = NeonCyan.copy(alpha = 0.22f),
                                    selectedLabelColor = NeonCyan
                                ),
                                modifier = Modifier.testTag("role_chip_${roleOption.firestoreRole}")
                            )
                        }
                    }
                    Surface(
                        color = CyberVoid.copy(alpha = 0.65f),
                        shape = RoundedCornerShape(12.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, CyberBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = selectedTargetRole.scopeDescription,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondaryDark,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
            }
        }

        // 1. Invite Selected Role by Email
        item {
            Card(
                colors = AyzenixDefaults.cardColors(),
                border = AyzenixDefaults.subtleBorder(0.6f),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.PersonAdd, contentDescription = null, tint = NeonCyan)
                        Text(
                            text = "Invite ${selectedTargetRole.shortBadge} by Email",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = "When this Google account logs into AYZENIX, they automatically receive ${selectedTargetRole.shortBadge} permissions.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondaryDark
                    )
                    OutlinedTextField(
                        value = inviteEmail,
                        onValueChange = { inviteEmail = it },
                        label = { Text("Member Google Email *") },
                        placeholder = { Text("sub_admin@gmail.com") },
                        singleLine = true,
                        colors = textFieldColors,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_invite_email_input")
                    )
                    OutlinedTextField(
                        value = inviteName,
                        onValueChange = { inviteName = it },
                        label = { Text("Display Name (Optional)") },
                        placeholder = { Text("e.g. Lab Sub-Admin") },
                        singleLine = true,
                        colors = textFieldColors,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_invite_name_input")
                    )
                    OutlinedTextField(
                        value = inviteIdCardNumber,
                        onValueChange = { inviteIdCardNumber = it.uppercase().take(24) },
                        label = { Text("Official ID Card Number (Optional)") },
                        placeholder = {
                            Text(
                                AyzenixIdCardHelper.generateDeterministic(
                                    selectedTargetRole,
                                    inviteEmail.ifBlank { "member" }
                                )
                            )
                        },
                        trailingIcon = {
                            IconButton(
                                onClick = {
                                    inviteIdCardNumber = AyzenixIdCardHelper.generateDeterministic(
                                        selectedTargetRole,
                                        inviteEmail.ifBlank { "${selectedTargetRole.name}_${System.currentTimeMillis() % 1000}" }
                                    )
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = "Auto-generate ID Card Number",
                                    tint = NeonCyan
                                )
                            }
                        },
                        singleLine = true,
                        colors = textFieldColors,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_invite_id_card_input")
                    )
                    Button(
                        onClick = {
                            onCreateAdminInvite(inviteEmail, inviteName, selectedTargetRole, inviteIdCardNumber)
                            inviteEmail = ""
                            inviteName = ""
                            inviteIdCardNumber = ""
                        },
                        enabled = inviteEmail.trim().contains("@") &&
                            (inviteIdCardNumber.isBlank() || AyzenixIdCardHelper.isValidCustomFormat(inviteIdCardNumber)),
                        colors = AyzenixDefaults.primaryCtaColors(),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("create_admin_invite_button")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Send ${selectedTargetRole.shortBadge} Invite + ID Card", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // 2. Choose Member directly from Active App Creators
        item {
            Card(
                colors = AyzenixDefaults.cardColors(),
                border = AyzenixDefaults.subtleBorder(0.4f),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.SupervisorAccount, contentDescription = null, tint = NeonCrimson)
                        Text(
                            text = "Appoint from Active Creators",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    if (creatorCandidates.isEmpty()) {
                        Text(
                            text = "No additional non-staff deck creators found yet. You can also appoint directly by User UID below.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondaryDark
                        )
                    } else {
                        creatorCandidates.forEach { (uid, name, count) ->
                            Surface(
                                color = CyberVoid.copy(alpha = 0.55f),
                                shape = RoundedCornerShape(14.dp),
                                border = androidx.compose.foundation.BorderStroke(1.dp, CyberBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = name,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "$count decks • UID: ${uid.take(12)}...",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TextSecondaryDark
                                        )
                                    }
                                    Button(
                                        onClick = {
                                            onAppointAdminDirectly(uid, "", name, selectedTargetRole, "")
                                        },
                                        colors = AyzenixDefaults.crimsonCtaColors(),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.testTag("appoint_creator_button_$uid")
                                    ) {
                                        Text(
                                            text = "Make ${selectedTargetRole.shortBadge.substringAfter(' ')}",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Manual Direct UID Appointment
                    Text(
                        text = "Or Appoint ${selectedTargetRole.shortBadge} Directly by User UID",
                        style = MaterialTheme.typography.labelLarge,
                        color = NeonCyan
                    )
                    OutlinedTextField(
                        value = directUid,
                        onValueChange = { directUid = it },
                        label = { Text("User UID *") },
                        placeholder = { Text("Paste Firebase UID from user profile") },
                        singleLine = true,
                        colors = textFieldColors,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("direct_admin_uid_input")
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = directName,
                            onValueChange = { directName = it },
                            label = { Text("Name") },
                            singleLine = true,
                            colors = textFieldColors,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = directEmail,
                            onValueChange = { directEmail = it },
                            label = { Text("Email (Optional)") },
                            singleLine = true,
                            colors = textFieldColors,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1.2f)
                        )
                    }
                    OutlinedTextField(
                        value = directIdCardNumber,
                        onValueChange = { directIdCardNumber = it.uppercase().take(24) },
                        label = { Text("Assign ID Card Number (Optional)") },
                        placeholder = {
                            Text(
                                AyzenixIdCardHelper.generateDeterministic(
                                    selectedTargetRole,
                                    directUid.ifBlank { "uid" }
                                )
                            )
                        },
                        trailingIcon = {
                            IconButton(
                                onClick = {
                                    directIdCardNumber = AyzenixIdCardHelper.generateDeterministic(
                                        selectedTargetRole,
                                        directUid.ifBlank { "${selectedTargetRole.name}_${System.currentTimeMillis() % 1000}" }
                                    )
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = "Auto-generate ID Card Number",
                                    tint = NeonCyan
                                )
                            }
                        },
                        singleLine = true,
                        colors = textFieldColors,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("direct_admin_id_card_input")
                    )
                    OutlinedButton(
                        onClick = {
                            onAppointAdminDirectly(directUid, directEmail, directName, selectedTargetRole, directIdCardNumber)
                            directUid = ""
                            directEmail = ""
                            directName = ""
                            directIdCardNumber = ""
                        },
                        enabled = directUid.trim().length >= 3 &&
                            (directIdCardNumber.isBlank() || AyzenixIdCardHelper.isValidCustomFormat(directIdCardNumber)),
                        border = AyzenixDefaults.subtleBorder(0.6f),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("appoint_uid_button")
                    ) {
                        Icon(Icons.Rounded.Security, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Appoint ${selectedTargetRole.shortBadge} + Issue ID Card", color = Color.White)
                    }
                }
            }
        }

        // 3. Active Root & Team Members List
        item {
            val primaryAdminCount = adminsList.count { it.resolvedRole() == UserRole.ADMIN }
            val otherStaffCount = adminsList.size - primaryAdminCount
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Active Root & Staff Team (${adminsList.size + 1})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = NeonCyan
                )
                Text(
                    text = "Main Owner: 1 (100% Hacker Root) • Primary Admin: $primaryAdminCount (50%) • Staff: $otherStaffCount",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondaryDark
                )
            }
        }

        item {
            Card(
                colors = AyzenixDefaults.cardColors(HackerMatrixDeep.copy(alpha = 0.72f)),
                border = BorderStroke(1.2.dp, HackerMatrixGreen.copy(alpha = 0.85f)),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Terminal,
                        contentDescription = null,
                        tint = HackerMatrixGreen,
                        modifier = Modifier.size(22.dp)
                    )
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Ayush (Owner)",
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Surface(
                                color = HackerMatrixGreen.copy(alpha = 0.20f),
                                shape = CircleShape,
                                border = BorderStroke(1.dp, HackerMatrixGreen.copy(alpha = 0.65f))
                            ) {
                                Text(
                                    text = UserRole.OWNER.shortBadge,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = HackerMatrixGreen,
                                    fontWeight = FontWeight.ExtraBold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Text(
                            text = "Tier 0 Supreme Root • Above all Admins & Staff",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondaryDark
                        )
                        Text(
                            text = "ID #: ${AyzenixIdCardHelper.OWNER_ID_CARD_NUMBER}",
                            style = MaterialTheme.typography.labelMedium,
                            color = HackerMatrixBright,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                    IconButton(
                        onClick = {
                            previewCardData = AyzenixIdentityCardData(
                                fullName = "Ayush (Owner)",
                                email = "cyberpunk418893@gmail.com",
                                role = UserRole.OWNER,
                                idCardNumber = AyzenixIdCardHelper.OWNER_ID_CARD_NUMBER,
                                uid = if (currentUserRole.isOwner) currentUserId else "OWNER-ROOT",
                                department = adminSettings.defaultDepartment,
                                institution = adminSettings.institutionName
                            )
                        },
                        modifier = Modifier.testTag("view_owner_id_card_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Badge,
                            contentDescription = "View Owner ID Card",
                            tint = HackerMatrixBright
                        )
                    }
                }
            }
        }

        val hasPrimaryAdmin = adminsList.any { it.resolvedRole() == UserRole.ADMIN }
        if (!hasPrimaryAdmin && currentUserRole.isOwner) {
            item {
                Card(
                    colors = AyzenixDefaults.cardColors(CyberVoid.copy(alpha = 0.85f)),
                    border = BorderStroke(1.1.dp, NeonCyan.copy(alpha = 0.72f)),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("primary_admin_slot_card")
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AdminPanelSettings,
                            contentDescription = null,
                            tint = NeonCyan,
                            modifier = Modifier.size(22.dp)
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "1st Primary Admin Slot",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = Color.White,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Surface(
                                    color = NeonCyan.copy(alpha = 0.16f),
                                    shape = CircleShape,
                                    border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.55f))
                                ) {
                                    Text(
                                        text = UserRole.ADMIN.shortBadge,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = NeonCyan,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Text(
                                text = "Tier 1 right below Owner • Invite via verified Google Email or UID (ID #: AYZ-ADM-0001 Ready).",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondaryDark
                            )
                        }
                        OutlinedButton(
                            onClick = {
                                selectedTargetRole = UserRole.ADMIN
                                if (inviteIdCardNumber.isBlank()) {
                                    inviteIdCardNumber = "AYZ-ADM-0001"
                                }
                                if (directIdCardNumber.isBlank()) {
                                    directIdCardNumber = "AYZ-ADM-0001"
                                }
                            },
                            border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.75f)),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier.testTag("select_primary_admin_role_button")
                        ) {
                            Text(
                                text = "Appoint",
                                style = MaterialTheme.typography.labelMedium,
                                color = NeonCyan,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        if (adminsList.isEmpty()) {
            item {
                Surface(
                    color = CyberCard,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "No additional team members appointed yet. Use Invite by Email or Direct UID above to add your 1st 50% Admin.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondaryDark,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        } else {
            itemsIndexed(adminsList, key = { index, item -> "admin_${index}_${item.uid}" }) { _, member ->
                val memberRole = member.resolvedRole()
                val memberIdCard = member.resolvedIdCardNumber()
                val canRevokeThis = currentUserRole.canRevoke(memberRole)
                Card(
                    colors = AyzenixDefaults.cardColors(),
                    border = AyzenixDefaults.subtleBorder(0.45f),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = member.displayName.ifBlank { member.email },
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Surface(color = PlasmaVioletSoft, shape = CircleShape) {
                                    Text(
                                        text = memberRole.shortBadge,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = NeonCyan,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Text(
                                text = member.email,
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondaryDark
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Surface(
                                    color = NeonCyan.copy(alpha = 0.14f),
                                    shape = RoundedCornerShape(8.dp),
                                    border = BorderStroke(0.8.dp, NeonCyan.copy(alpha = 0.45f))
                                ) {
                                    Text(
                                        text = "ID #: $memberIdCard",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = NeonCyan,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                    )
                                }
                                Text(
                                    text = "UID: ${member.uid.take(10)}...",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondaryDark.copy(alpha = 0.75f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = {
                                    previewCardData = AyzenixIdentityCardData(
                                        fullName = member.displayName.ifBlank { member.email.substringBefore("@") },
                                        email = member.email,
                                        role = memberRole,
                                        idCardNumber = memberIdCard,
                                        uid = member.uid,
                                        department = adminSettings.defaultDepartment,
                                        institution = adminSettings.institutionName
                                    )
                                },
                                modifier = Modifier.testTag("view_id_card_${member.uid}")
                            ) {
                                Icon(
                                    Icons.Rounded.Badge,
                                    contentDescription = "View ID Card",
                                    tint = NeonCyan
                                )
                            }
                            if (canRevokeThis) {
                                IconButton(
                                    onClick = { editingAdminMember = member },
                                    modifier = Modifier.testTag("edit_id_card_${member.uid}")
                                ) {
                                    Icon(
                                        Icons.Rounded.Edit,
                                        contentDescription = "Assign ID Card Number",
                                        tint = EmeraldAccent
                                    )
                                }
                                IconButton(
                                    onClick = { onRevokeAdmin(member.uid) },
                                    modifier = Modifier.testTag("revoke_admin_${member.uid}")
                                ) {
                                    Icon(
                                        Icons.Rounded.DeleteOutline,
                                        contentDescription = "Revoke team role",
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 4. Pending Email Invites
        if (adminInvites.isNotEmpty()) {
            item {
                Text(
                    text = "Pending Team Email Invites (${adminInvites.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = NeonCrimson
                )
            }
            itemsIndexed(adminInvites, key = { index, item -> "invite_${index}_${item.id}" }) { _, invite ->
                val inviteRole = invite.resolvedRole()
                val inviteIdCard = invite.resolvedIdCardNumber()
                val canCancelInvite = currentUserRole.canRevoke(inviteRole)
                Card(
                    colors = AyzenixDefaults.cardColors(),
                    border = androidx.compose.foundation.BorderStroke(1.dp, NeonCrimson.copy(alpha = 0.4f)),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = invite.displayName.ifBlank { invite.email },
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Surface(color = NeonCrimson.copy(alpha = 0.16f), shape = CircleShape) {
                                    Text(
                                        text = inviteRole.shortBadge,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = NeonCrimson,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Text(
                                text = "${invite.email} • Auto-activates on Google Sign-In",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondaryDark
                            )
                            Surface(
                                color = NeonCrimson.copy(alpha = 0.12f),
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(0.8.dp, NeonCrimson.copy(alpha = 0.4f))
                            ) {
                                Text(
                                    text = "Issued ID #: $inviteIdCard",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = {
                                    previewCardData = AyzenixIdentityCardData(
                                        fullName = invite.displayName.ifBlank { invite.email.substringBefore("@") },
                                        email = invite.email,
                                        role = inviteRole,
                                        idCardNumber = inviteIdCard,
                                        uid = invite.id,
                                        department = adminSettings.defaultDepartment,
                                        institution = adminSettings.institutionName
                                    )
                                }
                            ) {
                                Icon(
                                    Icons.Rounded.Badge,
                                    contentDescription = "Preview Invited ID Card",
                                    tint = NeonCyan
                                )
                            }
                            if (canCancelInvite) {
                                IconButton(onClick = { editingInvite = invite }) {
                                    Icon(
                                        Icons.Rounded.Edit,
                                        contentDescription = "Edit Invite ID Card Number",
                                        tint = EmeraldAccent
                                    )
                                }
                                IconButton(onClick = { onDeleteAdminInvite(invite.id) }) {
                                    Icon(
                                        Icons.Rounded.DeleteOutline,
                                        contentDescription = "Cancel invite",
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminSubmissionsTab(
    canDeleteDecks: Boolean,
    canFeatureDecks: Boolean,
    allDecksState: UiState<List<PresentationDeck>>,
    templateCount: Int,
    isExporting: Boolean,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    onModerateDeck: (String, DeckStatus, String) -> Unit,
    onDeleteDeck: (String) -> Unit,
    onOpenDeck: (PresentationDeck) -> Unit,
    onExportDeck: (PresentationDeck) -> Unit
) {
    var moderatingDeck by remember { mutableStateOf<PresentationDeck?>(null) }

    when (allDecksState) {
        is UiState.Loading -> {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = NeonCyan)
            }
        }
        is UiState.Error -> {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                modifier = Modifier.padding(16.dp)
            ) {
                Text(
                    text = allDecksState.message,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.padding(16.dp)
                )
            }
        }
        is UiState.Success -> {
            val decks = allDecksState.data
            val approvedCount = decks.count {
                it.resolvedStatus() == DeckStatus.APPROVED || it.resolvedStatus() == DeckStatus.FEATURED
            }
            val totalSlides = decks.sumOf { it.slides.size }

            val filtered = remember(decks, searchQuery) {
                if (searchQuery.isBlank()) decks
                else {
                    val q = searchQuery.trim().lowercase()
                    decks.filter {
                        it.topic.lowercase().contains(q) ||
                            it.studentName.lowercase().contains(q) ||
                            it.rollNumber.lowercase().contains(q)
                    }
                }
            }

            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        StatMiniCard("Decks", decks.size.toString(), Modifier.weight(1f))
                        StatMiniCard("Slides", totalSlides.toString(), Modifier.weight(1f))
                        StatMiniCard("Approved", approvedCount.toString(), Modifier.weight(1f))
                        StatMiniCard("Templates", templateCount.toString(), Modifier.weight(1f))
                    }
                }

                item {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = onSearchQueryChange,
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        placeholder = { Text("Filter by Roll No., Student Name, or Topic...") },
                        singleLine = true,
                        colors = AyzenixDefaults.cyberTextFieldColors(),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                if (filtered.isEmpty()) {
                    item {
                        Card(
                            colors = AyzenixDefaults.cardColors(),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "No student presentations found yet.",
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.padding(20.dp)
                            )
                        }
                    }
                } else {
                    itemsIndexed(filtered, key = { index, item -> "admindeck_${index}_${item.id}" }) { _, deck ->
                        Card(
                            colors = AyzenixDefaults.cardColors(),
                            border = AyzenixDefaults.subtleBorder(0.35f),
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = deck.topic,
                                            style = MaterialTheme.typography.titleMedium,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${deck.studentName} • Roll: ${deck.rollNumber}" +
                                                if (deck.course.isNotBlank()) " • ${deck.course}" else "",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = TextSecondaryDark
                                        )
                                        Text(
                                            text = "${deck.slides.size} slides • ${deck.resolvedTheme().displayName}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = NeonCyan
                                        )
                                    }
                                    StatusBadge(status = deck.resolvedStatus())
                                }

                                if (deck.adminNote.isNotBlank()) {
                                    Text(
                                        text = "Review Note: ${deck.adminNote}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = NeonCrimson
                                    )
                                }

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedButton(onClick = { onOpenDeck(deck) }) {
                                        Icon(Icons.Rounded.Visibility, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Preview")
                                    }
                                    OutlinedButton(
                                        onClick = { onExportDeck(deck) },
                                        enabled = !isExporting
                                    ) {
                                        Icon(Icons.Rounded.FileDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("PPTX")
                                    }
                                    Button(
                                        onClick = { moderatingDeck = deck },
                                        colors = AyzenixDefaults.primaryCtaColors()
                                    ) {
                                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Review", fontWeight = FontWeight.Bold)
                                    }
                                    if (canDeleteDecks) {
                                        IconButton(
                                            onClick = { onDeleteDeck(deck.id) },
                                            modifier = Modifier.testTag("owner_delete_deck_${deck.id}")
                                        ) {
                                            Icon(
                                                Icons.Rounded.DeleteOutline,
                                                contentDescription = "Delete deck",
                                                tint = MaterialTheme.colorScheme.error
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    moderatingDeck?.let { deck ->
        ModerateDeckDialog(
            deck = deck,
            canFeatureDecks = canFeatureDecks,
            onDismiss = { moderatingDeck = null },
            onApply = { status, note ->
                onModerateDeck(deck.id, status, note)
                moderatingDeck = null
            }
        )
    }
}

@Composable
private fun ModerateDeckDialog(
    deck: PresentationDeck,
    canFeatureDecks: Boolean,
    onDismiss: () -> Unit,
    onApply: (DeckStatus, String) -> Unit
) {
    var selectedStatus by remember {
        mutableStateOf(
            if (!canFeatureDecks && deck.resolvedStatus() == DeckStatus.FEATURED) DeckStatus.APPROVED
            else deck.resolvedStatus()
        )
    }
    var note by remember { mutableStateOf(deck.adminNote) }

    val allowedStatuses = if (canFeatureDecks) {
        listOf(DeckStatus.GENERATED, DeckStatus.APPROVED, DeckStatus.FEATURED)
    } else {
        listOf(DeckStatus.GENERATED, DeckStatus.APPROVED)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CyberCard,
        title = { Text("Moderate Submission") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "${deck.studentName} (${deck.rollNumber})\n${deck.topic}",
                    style = MaterialTheme.typography.bodyMedium
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    allowedStatuses.forEach { st ->
                        FilterChip(
                            selected = selectedStatus == st,
                            onClick = { selectedStatus = st },
                            label = { Text(st.label) }
                        )
                    }
                }
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Admin Feedback / Grade Note") },
                    minLines = 2,
                    maxLines = 4,
                    colors = AyzenixDefaults.cyberTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onApply(selectedStatus, note) },
                colors = AyzenixDefaults.primaryCtaColors()
            ) {
                Text("Save Decision", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
private fun AdminDefaultsTab(
    adminSettings: AdminSettings,
    onSaveAdminSettings: (AdminSettings) -> Unit,
    onSendBroadcast: ((title: String, message: String, audience: String, priority: String, joinCode: String) -> Unit)? = null
) {
    var brandName by remember { mutableStateOf(adminSettings.brandName) }
    var brandTagline by remember { mutableStateOf(adminSettings.brandTagline) }
    var customApiKey by remember { mutableStateOf(adminSettings.customApiKey) }
    var customSupportPhone by remember { mutableStateOf(adminSettings.customSupportPhone) }
    var institution by remember { mutableStateOf(adminSettings.institutionName) }
    var department by remember { mutableStateOf(adminSettings.defaultDepartment) }
    var watermark by remember { mutableStateOf(adminSettings.footerWatermark) }
    var themeId by remember { mutableStateOf(adminSettings.defaultThemeId) }
    var photoStyleId by remember { mutableStateOf(adminSettings.photoRealismStyle) }
    var slideCount by remember { mutableFloatStateOf(adminSettings.defaultSlideCount.toFloat().coerceIn(4f, 10f)) }
    var publicTemplates by remember { mutableStateOf(adminSettings.publicTemplatesEnabled) }
    var supportInstagram by remember { mutableStateOf(adminSettings.supportInstagramUrl) }
    var supportWhatsApp by remember { mutableStateOf(adminSettings.supportWhatsAppUrl) }
    var supportFacebook by remember { mutableStateOf(adminSettings.supportFacebookUrl) }
    var latestVersionCodeText by remember {
        mutableStateOf(
            if (adminSettings.latestVersionCode > 0L) adminSettings.latestVersionCode.toString()
            else (BuildConfig.VERSION_CODE + 1).toString()
        )
    }
    var latestVersionName by remember {
        mutableStateOf(adminSettings.latestVersionName)
    }
    var updateApkUrl by remember { mutableStateOf(adminSettings.updateApkUrl) }
    var updateChangelog by remember { mutableStateOf(adminSettings.updateChangelog) }
    var forceUpdate by remember { mutableStateOf(adminSettings.forceUpdate) }
    var aurixSsoEnabled by remember { mutableStateOf(adminSettings.aurixSsoEnabled) }
    var aurixSsoDomain by remember { mutableStateOf(adminSettings.aurixSsoDomain) }
    var aurixSsoPortalUrl by remember { mutableStateOf(adminSettings.aurixSsoPortalUrl) }
    var notifyUsersOnPublish by remember { mutableStateOf(true) }
    var otaValidationError by remember { mutableStateOf<String?>(null) }
    val context = LocalContext.current
    var githubRepoSlug by remember(adminSettings.updateApkUrl) {
        val detected = if (adminSettings.updateApkUrl.contains("github.com/")) {
            adminSettings.updateApkUrl.substringAfter("github.com/").substringBefore("/releases").substringBefore("/archive").trim('/')
        } else if (adminSettings.updateApkUrl.contains(".github.io/")) {
            val user = adminSettings.updateApkUrl.substringAfter("://").substringBefore(".github.io")
            val repo = adminSettings.updateApkUrl.substringAfter(".github.io/").substringBefore("/").substringBefore("?")
            if (user.isNotBlank() && repo.isNotBlank()) "$user/$repo" else ""
        } else ""
        mutableStateOf(detected.ifBlank { "cyberpunk418893/flashmind" })
    }
    var privateWebsiteDomain by remember(adminSettings.updateApkUrl) {
        val detectedSite = if (adminSettings.updateApkUrl.startsWith("https://") &&
            !adminSettings.updateApkUrl.contains("github.com/") &&
            !adminSettings.updateApkUrl.contains("drive.google.com/")
        ) {
            adminSettings.updateApkUrl.substringBeforeLast("/").trimEnd('/')
        } else {
            "https://flashmind.vercel.app"
        }
        mutableStateOf(detectedSite)
    }
    val textFieldColors = AyzenixDefaults.cyberTextFieldColors()

    LaunchedEffect(adminSettings) {
        brandName = adminSettings.brandName
        brandTagline = adminSettings.brandTagline
        customApiKey = adminSettings.customApiKey
        customSupportPhone = adminSettings.customSupportPhone
        institution = adminSettings.institutionName
        department = adminSettings.defaultDepartment
        watermark = adminSettings.footerWatermark
        themeId = adminSettings.defaultThemeId
        photoStyleId = adminSettings.photoRealismStyle
        slideCount = adminSettings.defaultSlideCount.toFloat().coerceIn(4f, 10f)
        publicTemplates = adminSettings.publicTemplatesEnabled
        supportInstagram = adminSettings.supportInstagramUrl
        supportWhatsApp = adminSettings.supportWhatsAppUrl
        supportFacebook = adminSettings.supportFacebookUrl
        if (adminSettings.latestVersionCode > 0L) {
            latestVersionCodeText = adminSettings.latestVersionCode.toString()
        }
        latestVersionName = adminSettings.latestVersionName
        updateApkUrl = adminSettings.updateApkUrl
        updateChangelog = adminSettings.updateChangelog
        forceUpdate = adminSettings.forceUpdate
        aurixSsoEnabled = adminSettings.aurixSsoEnabled
        aurixSsoDomain = adminSettings.aurixSsoDomain
        aurixSsoPortalUrl = adminSettings.aurixSsoPortalUrl
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // White-Label & BYOK API Gateway (v7.0)
        Card(
            colors = AyzenixDefaults.cardColors(Color(0xFF071B20)),
            border = BorderStroke(1.2.dp, HackerMatrixGreen.copy(alpha = 0.65f)),
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("white_label_byok_card")
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Security,
                        contentDescription = null,
                        tint = HackerMatrixGreen,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "White-Label & BYOK API Gateway (v30.0.0)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = HackerMatrixBright
                    )
                }
                Text(
                    text = "Sell & Rebrand in 1-Click: Set the client's app brand and their own Gemini API key so 100% of their AI usage bills to their account with ₹0 cost to you.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFFCBD5E1)
                )
                OutlinedTextField(
                    value = brandName,
                    onValueChange = { brandName = it },
                    label = { Text("App Brand Name (e.g. AYZENIX)") },
                    singleLine = true,
                    colors = textFieldColors,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = brandTagline,
                    onValueChange = { brandTagline = it },
                    label = { Text("Brand Slogan / Tagline") },
                    singleLine = true,
                    colors = textFieldColors,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = customApiKey,
                    onValueChange = { customApiKey = it },
                    label = { Text("Client Gemini API Key (BYOK)") },
                    placeholder = { Text("Leave blank to use Ayzenix Server Engine") },
                    singleLine = true,
                    colors = textFieldColors,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = customSupportPhone,
                    onValueChange = { if (it.length <= 15) customSupportPhone = it },
                    label = { Text("Client Support WhatsApp (with country code)") },
                    placeholder = { Text("917631452816") },
                    singleLine = true,
                    colors = textFieldColors,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        Card(
            colors = AyzenixDefaults.cardColors(Color(0xFF0A1426)),
            border = BorderStroke(1.2.dp, NeonCyan.copy(alpha = 0.5f)),
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("admin_aurix_sso_card")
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
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "AURIX Single Sign-On (SSO)",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = NeonCyan
                        )
                        Text(
                            text = "Shows 'Login with AURIX' SSO button right above Google Sign-In.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFCBD5E1)
                        )
                    }
                    Switch(
                        checked = aurixSsoEnabled,
                        onCheckedChange = { aurixSsoEnabled = it },
                        modifier = Modifier.testTag("admin_aurix_sso_switch")
                    )
                }
                OutlinedTextField(
                    value = aurixSsoDomain,
                    onValueChange = { aurixSsoDomain = it },
                    label = { Text("AURIX Identity Domain") },
                    placeholder = { Text("aurix.id") },
                    singleLine = true,
                    colors = textFieldColors,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_aurix_domain_input")
                )
                OutlinedTextField(
                    value = aurixSsoPortalUrl,
                    onValueChange = { aurixSsoPortalUrl = it },
                    label = { Text("External AURIX Web SSO URL (HTTPS Optional)") },
                    placeholder = { Text("https://sso.aurix.id/authorize") },
                    singleLine = true,
                    colors = textFieldColors,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_aurix_portal_url_input")
                )
            }
        }

        Card(
            colors = AyzenixDefaults.cardColors(),
            border = AyzenixDefaults.subtleBorder(0.4f),
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Institutional Branding Defaults", style = MaterialTheme.typography.titleMedium)
                OutlinedTextField(
                    value = institution,
                    onValueChange = { institution = it },
                    label = { Text("College / Institution Name") },
                    singleLine = true,
                    colors = textFieldColors,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = department,
                    onValueChange = { department = it },
                    label = { Text("Default Department / Course") },
                    singleLine = true,
                    colors = textFieldColors,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = watermark,
                    onValueChange = { watermark = it },
                    label = { Text("PPTX & PDF Footer Watermark") },
                    singleLine = true,
                    colors = textFieldColors,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // Owner-Only Official App Customer Support Social Links
        Card(
            colors = AyzenixDefaults.cardColors(Color(0xFF0A1D2B)),
            border = BorderStroke(1.2.dp, NeonCyan.copy(alpha = 0.6f)),
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("owner_support_social_links_card")
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Official Customer Support Links (Owner Only)",
                    style = MaterialTheme.typography.titleMedium,
                    color = NeonCyan,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Only you (Owner) can change these links. Every new or existing user automatically sees them live in Feedback & Customer Support.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondaryDark
                )
                OutlinedTextField(
                    value = supportInstagram,
                    onValueChange = { if (it.length <= 250) supportInstagram = it },
                    label = { Text("Official Instagram Link or @username") },
                    placeholder = { Text("https://instagram.com/ayzenix.official or @ayzenix") },
                    singleLine = true,
                    colors = textFieldColors,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("owner_support_instagram_input")
                )
                OutlinedTextField(
                    value = supportWhatsApp,
                    onValueChange = { if (it.length <= 250) supportWhatsApp = it },
                    label = { Text("Official WhatsApp Number or Link") },
                    placeholder = { Text("+91 7631452816 or https://wa.me/917631452816") },
                    singleLine = true,
                    colors = textFieldColors,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("owner_support_whatsapp_input")
                )
                OutlinedTextField(
                    value = supportFacebook,
                    onValueChange = { if (it.length <= 250) supportFacebook = it },
                    label = { Text("Official Facebook Page Link") },
                    placeholder = { Text("https://facebook.com/ayzenix.official") },
                    singleLine = true,
                    colors = textFieldColors,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("owner_support_facebook_input")
                )
            }
        }

        // Owner Wireless App Update Publisher (No USB Cable Needed)
        Card(
            colors = AyzenixDefaults.cardColors(Color(0xFF0A1B14)),
            border = BorderStroke(1.3.dp, HackerMatrixGreen.copy(alpha = 0.72f)),
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("owner_wireless_update_card")
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SystemUpdate,
                        contentDescription = null,
                        tint = HackerMatrixBright
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Wireless App Update Center (No USB)",
                            style = MaterialTheme.typography.titleMedium,
                            color = HackerMatrixBright,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Installed Now: v${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE})",
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = FontFamily.Monospace,
                            color = HackerMatrixGreen
                        )
                    }
                }
                Text(
                    text = "Settings, templates, broadcasts, team roles & ID cards already update live without any cable. For a new APK build, paste its HTTPS download link below & tap Publish — users automatically see the update popup inside the app!",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondaryDark
                )

                if (adminSettings.latestVersionCode > 0L && adminSettings.resolvedUpdateHttpsUrl().isNotBlank()) {
                    Surface(
                        color = HackerMatrixDeep,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, HackerMatrixGreen.copy(alpha = 0.6f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "LIVE OTA RELEASE: ${adminSettings.resolvedLatestVersionLabel()} -> ${adminSettings.resolvedUpdateHttpsUrl()}",
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = FontFamily.Monospace,
                            color = HackerMatrixBright,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = latestVersionCodeText,
                        onValueChange = { input ->
                            latestVersionCodeText = input.filter { it.isDigit() }.take(6)
                            otaValidationError = null
                        },
                        label = { Text("New Build Code") },
                        placeholder = { Text("${BuildConfig.VERSION_CODE + 1}") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        colors = textFieldColors,
                        modifier = Modifier
                            .weight(0.45f)
                            .testTag("owner_ota_version_code_input")
                    )
                    OutlinedTextField(
                        value = latestVersionName,
                        onValueChange = {
                            if (it.length <= 32) latestVersionName = it
                            otaValidationError = null
                        },
                        label = { Text("Version Name") },
                        placeholder = { Text("e.g. 5.2.0") },
                        singleLine = true,
                        colors = textFieldColors,
                        modifier = Modifier
                            .weight(0.55f)
                            .testTag("owner_ota_version_name_input")
                    )
                }

                OutlinedTextField(
                    value = updateApkUrl,
                    onValueChange = {
                        if (it.length <= 400) updateApkUrl = it
                        otaValidationError = null
                    },
                    label = { Text("HTTPS APK / Release Download Link") },
                    placeholder = { Text("https://drive.google.com/... or https://github.com/.../releases") },
                    singleLine = true,
                    colors = textFieldColors,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("owner_ota_url_input")
                )

                // Private Repo & Official Website Auto-Link Box
                Surface(
                    color = Color(0xFF071828),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.Hub, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(18.dp))
                            Text(
                                text = "Private Repo & Website Direct Sync",
                                style = MaterialTheme.typography.titleSmall,
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            text = "Keep your GitHub repo 100% PRIVATE! Connect your Private repo to Vercel/Netlify (serves only docs/). Whenever you push, your website APK updates automatically:",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondaryDark
                        )
                        OutlinedTextField(
                            value = privateWebsiteDomain,
                            onValueChange = { privateWebsiteDomain = it.trim() },
                            label = { Text("Private Website Base URL (Vercel / Custom Domain)") },
                            placeholder = { Text("e.g. https://flashmind.vercel.app") },
                            singleLine = true,
                            colors = textFieldColors,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("owner_private_website_url_input")
                        )
                        OutlinedTextField(
                            value = githubRepoSlug,
                            onValueChange = { githubRepoSlug = it.trim() },
                            label = { Text("Private GitHub Repo (username/repo)") },
                            placeholder = { Text("e.g. cyberpunk418893/flashmind") },
                            singleLine = true,
                            colors = textFieldColors,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("owner_github_repo_slug_input")
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                onClick = {
                                    val base = privateWebsiteDomain.trim().trimEnd('/')
                                    val normalized = if (base.startsWith("https://", ignoreCase = true)) {
                                        base
                                    } else if (base.isNotBlank()) {
                                        "https://${base.removePrefix("http://")}"
                                    } else ""
                                    if (normalized.isNotBlank()) {
                                        updateApkUrl = "$normalized/FlashMind.apk"
                                        otaValidationError = null
                                    } else {
                                        otaValidationError = "Enter your Vercel/Netlify/Custom Website domain first."
                                    }
                                },
                                color = HackerMatrixDeep,
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, HackerMatrixGreen.copy(alpha = 0.6f)),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = "🔒 Link Private Site APK",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = HackerMatrixBright,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
                                    textAlign = TextAlign.Center
                                )
                            }
                            Surface(
                                onClick = {
                                    val clean = githubRepoSlug.trim()
                                        .removePrefix("https://github.com/")
                                        .removePrefix("http://github.com/")
                                        .trim('/')
                                    if (clean.isNotBlank() && clean.contains("/")) {
                                        updateApkUrl = "https://github.com/$clean/releases/latest/download/FlashMind.apk"
                                        otaValidationError = null
                                    } else {
                                        otaValidationError = "Enter your GitHub repo in 'username/repo' format."
                                    }
                                },
                                color = Color.White.copy(alpha = 0.06f),
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.15f)),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = "⚡ GitHub Release Link",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                        val cleanSlug = githubRepoSlug.trim()
                            .removePrefix("https://github.com/")
                            .removePrefix("http://github.com/")
                            .trim('/')
                        val siteBase = privateWebsiteDomain.trim().trimEnd('/').let {
                            if (it.startsWith("https://", ignoreCase = true)) it else if (it.isNotBlank()) "https://${it.removePrefix("http://")}" else ""
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (cleanSlug.isNotBlank() && cleanSlug.contains("/")) {
                                val actionsUrl = "https://github.com/$cleanSlug/actions"
                                TextButton(
                                    onClick = {
                                        runCatching {
                                            context.startActivity(
                                                Intent(Intent.ACTION_VIEW, Uri.parse(actionsUrl)).apply {
                                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                                }
                                            )
                                        }
                                    },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Open Build Logs", style = MaterialTheme.typography.labelSmall, color = NeonCyan)
                                }
                            }
                            if (siteBase.isNotBlank()) {
                                TextButton(
                                    onClick = {
                                        runCatching {
                                            context.startActivity(
                                                Intent(Intent.ACTION_VIEW, Uri.parse(siteBase)).apply {
                                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                                }
                                            )
                                        }
                                    },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Open Live Website", style = MaterialTheme.typography.labelSmall, color = Color(0xFFFACC15))
                                }
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = updateChangelog,
                    onValueChange = { if (it.length <= 600) updateChangelog = it },
                    label = { Text("What's New / Update Notes") },
                    placeholder = { Text("e.g. Faster AI slides, new Cyber UI & bug fixes") },
                    minLines = 2,
                    maxLines = 4,
                    colors = textFieldColors,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("owner_ota_changelog_input")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Require Update (Hide Later button)", style = MaterialTheme.typography.labelLarge)
                        Text(
                            text = "Prompts regular users until they tap Download Update",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondaryDark
                        )
                    }
                    Switch(checked = forceUpdate, onCheckedChange = { forceUpdate = it })
                }

                if (onSendBroadcast != null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Also Send Push Broadcast Alert", style = MaterialTheme.typography.labelLarge)
                            Text(
                                text = "Notifies all students immediately about this update",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondaryDark
                            )
                        }
                        Switch(checked = notifyUsersOnPublish, onCheckedChange = { notifyUsersOnPublish = it })
                    }
                }

                otaValidationError?.let { err ->
                    Text(
                        text = err,
                        style = MaterialTheme.typography.labelSmall,
                        color = NeonCrimson
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = {
                            val parsedCode = latestVersionCodeText.trim().toLongOrNull() ?: 0L
                            val candidate = AdminSettings(
                                brandName = brandName.trim().ifBlank { "FlashMind" },
                                brandTagline = brandTagline.trim().ifBlank { "Beyond Limits. Built in a Flash." },
                                customApiKey = customApiKey.trim(),
                                customSupportPhone = customSupportPhone.trim().filter { it.isDigit() }.ifBlank { "917631452816" },
                                institutionName = institution,
                                defaultDepartment = department,
                                defaultThemeId = themeId,
                                defaultSlideCount = slideCount.roundToInt().toLong(),
                                photoRealismStyle = photoStyleId,
                                footerWatermark = watermark,
                                publicTemplatesEnabled = publicTemplates,
                                supportInstagramUrl = supportInstagram,
                                supportWhatsAppUrl = supportWhatsApp,
                                supportFacebookUrl = supportFacebook,
                                latestVersionCode = parsedCode,
                                latestVersionName = latestVersionName.trim(),
                                updateApkUrl = updateApkUrl.trim(),
                                updateChangelog = updateChangelog.trim(),
                                forceUpdate = forceUpdate,
                                aurixSsoEnabled = aurixSsoEnabled,
                                aurixSsoDomain = aurixSsoDomain.trim().lowercase().ifBlank { "aurix.id" },
                                aurixSsoPortalUrl = com.example.security.SecurityUrlSanitizer.sanitizeHttpsUrl(aurixSsoPortalUrl, 300)
                            )
                            val validUrl = candidate.resolvedUpdateHttpsUrl()
                            when {
                                parsedCode <= 0L -> {
                                    otaValidationError = "Enter a valid Build Code (e.g. ${BuildConfig.VERSION_CODE + 1})."
                                }
                                validUrl.isBlank() -> {
                                    otaValidationError = "Enter a valid HTTPS link (https://drive.google.com/... or https://github.com/...)."
                                }
                                else -> {
                                    otaValidationError = null
                                    onSaveAdminSettings(candidate.copy(updateApkUrl = validUrl))
                                    if (notifyUsersOnPublish && onSendBroadcast != null) {
                                        val releaseLabel = candidate.resolvedLatestVersionLabel()
                                        onSendBroadcast(
                                            "New Update Available: $releaseLabel",
                                            candidate.updateChangelog.ifBlank {
                                                "Tap Update inside AYZENIX to download $releaseLabel wirelessly — no computer needed!"
                                            },
                                            "ALL_STUDENTS",
                                            "URGENT",
                                            ""
                                        )
                                    }
                                }
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = HackerMatrixGreen,
                            contentColor = HackerCharcoal
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("publish_wireless_update_button")
                    ) {
                        Icon(Icons.Rounded.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Publish Update Notice", fontWeight = FontWeight.ExtraBold)
                    }

                    if (adminSettings.latestVersionCode > 0L || adminSettings.updateApkUrl.isNotBlank()) {
                        OutlinedButton(
                            onClick = {
                                latestVersionCodeText = "${BuildConfig.VERSION_CODE}"
                                latestVersionName = ""
                                updateApkUrl = ""
                                updateChangelog = ""
                                forceUpdate = false
                                otaValidationError = null
                                onSaveAdminSettings(
                                    AdminSettings(
                                        brandName = brandName.trim().ifBlank { "FlashMind" },
                                        brandTagline = brandTagline.trim().ifBlank { "Beyond Limits. Built in a Flash." },
                                        customApiKey = customApiKey.trim(),
                                        customSupportPhone = customSupportPhone.trim().filter { it.isDigit() }.ifBlank { "917631452816" },
                                        institutionName = institution,
                                        defaultDepartment = department,
                                        defaultThemeId = themeId,
                                        defaultSlideCount = slideCount.roundToInt().toLong(),
                                        photoRealismStyle = photoStyleId,
                                        footerWatermark = watermark,
                                        publicTemplatesEnabled = publicTemplates,
                                        supportInstagramUrl = supportInstagram,
                                        supportWhatsAppUrl = supportWhatsApp,
                                        supportFacebookUrl = supportFacebook,
                                        latestVersionCode = 0L,
                                        latestVersionName = "",
                                        updateApkUrl = "",
                                        updateChangelog = "",
                                        forceUpdate = false,
                                        aurixSsoEnabled = aurixSsoEnabled,
                                        aurixSsoDomain = aurixSsoDomain.trim().lowercase().ifBlank { "aurix.id" },
                                        aurixSsoPortalUrl = com.example.security.SecurityUrlSanitizer.sanitizeHttpsUrl(aurixSsoPortalUrl, 300)
                                    )
                                )
                            },
                            border = BorderStroke(1.dp, NeonCrimson.copy(alpha = 0.6f)),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.height(50.dp)
                        ) {
                            Text("Clear", color = NeonCrimson)
                        }
                    }
                }
            }
        }

        Card(
            colors = AyzenixDefaults.cardColors(),
            border = AyzenixDefaults.subtleBorder(0.4f),
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("AI Slide & Photo Generation Defaults", style = MaterialTheme.typography.titleMedium)

                Text("Default Slide Theme", style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SlideThemeId.entries.forEach { t ->
                        FilterChip(
                            selected = t.name == themeId,
                            onClick = { themeId = t.name },
                            label = { Text(t.displayName) }
                        )
                    }
                }

                Text("Default Photo Realism Style", style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PhotoStyle.entries.forEach { p ->
                        FilterChip(
                            selected = p.name == photoStyleId,
                            onClick = { photoStyleId = p.name },
                            label = { Text(p.displayName) }
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Default Slide Count", style = MaterialTheme.typography.labelLarge)
                    Text("${slideCount.roundToInt()} Slides", color = NeonCyan, fontWeight = FontWeight.Bold)
                }
                Slider(
                    value = slideCount,
                    onValueChange = { slideCount = it },
                    valueRange = 4f..10f,
                    steps = 5,
                    colors = SliderDefaults.colors(
                        thumbColor = NeonCyan,
                        activeTrackColor = NeonCyan,
                        inactiveTrackColor = CyberBorder
                    )
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Show Curated Topic Templates", style = MaterialTheme.typography.labelLarge)
                        Text(
                            text = "Displays admin topic presets on Create PPT screen",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondaryDark
                        )
                    }
                    Switch(checked = publicTemplates, onCheckedChange = { publicTemplates = it })
                }

                Button(
                    onClick = {
                        val candidateOtaUrl = AdminSettings(updateApkUrl = updateApkUrl).resolvedUpdateHttpsUrl()
                        val preservedCode = if (candidateOtaUrl.isNotBlank()) {
                            latestVersionCodeText.trim().toLongOrNull() ?: adminSettings.latestVersionCode
                        } else {
                            adminSettings.latestVersionCode
                        }
                        val preservedUrl = candidateOtaUrl.ifBlank { adminSettings.resolvedUpdateHttpsUrl() }
                        onSaveAdminSettings(
                            AdminSettings(
                                brandName = brandName.trim().ifBlank { "FlashMind" },
                                brandTagline = brandTagline.trim().ifBlank { "Beyond Limits. Built in a Flash." },
                                customApiKey = customApiKey.trim(),
                                customSupportPhone = customSupportPhone.trim().filter { it.isDigit() }.ifBlank { "917631452816" },
                                institutionName = institution,
                                defaultDepartment = department,
                                defaultThemeId = themeId,
                                defaultSlideCount = slideCount.roundToInt().toLong(),
                                photoRealismStyle = photoStyleId,
                                footerWatermark = watermark,
                                publicTemplatesEnabled = publicTemplates,
                                supportInstagramUrl = supportInstagram,
                                supportWhatsAppUrl = supportWhatsApp,
                                supportFacebookUrl = supportFacebook,
                                latestVersionCode = preservedCode,
                                latestVersionName = latestVersionName.ifBlank { adminSettings.latestVersionName },
                                updateApkUrl = preservedUrl,
                                updateChangelog = updateChangelog.ifBlank { adminSettings.updateChangelog },
                                forceUpdate = forceUpdate,
                                aurixSsoEnabled = aurixSsoEnabled,
                                aurixSsoDomain = aurixSsoDomain.trim().lowercase().ifBlank { "aurix.id" },
                                aurixSsoPortalUrl = com.example.security.SecurityUrlSanitizer.sanitizeHttpsUrl(aurixSsoPortalUrl, 300)
                            )
                        )
                    },
                    colors = AyzenixDefaults.primaryCtaColors(),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("save_admin_defaults_button")
                ) {
                    Icon(Icons.Rounded.Save, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Save Global Owner Settings", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun AdminTemplatesTab(
    isOwner: Boolean,
    currentUserId: String,
    curatedTemplates: List<CuratedTemplate>,
    onSaveCuratedTemplate: (CuratedTemplate) -> Unit,
    onDeleteCuratedTemplate: (String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Computer Science") }
    var description by remember { mutableStateOf("") }
    var themeId by remember { mutableStateOf(SlideThemeId.ROYAL_INDIGO.name) }
    var slidesFloat by remember { mutableFloatStateOf(6f) }
    val textFieldColors = AyzenixDefaults.cyberTextFieldColors()

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                colors = AyzenixDefaults.cardColors(),
                border = AyzenixDefaults.subtleBorder(0.45f),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Add Curated Topic Template", style = MaterialTheme.typography.titleMedium)
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("Topic Title") },
                        placeholder = { Text("e.g., Generative AI in Education") },
                        singleLine = true,
                        colors = textFieldColors,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = category,
                        onValueChange = { category = it },
                        label = { Text("Category / Subject") },
                        singleLine = true,
                        colors = textFieldColors,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = description,
                        onValueChange = { description = it },
                        label = { Text("Short Description") },
                        colors = textFieldColors,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SlideThemeId.entries.forEach { t ->
                            FilterChip(
                                selected = t.name == themeId,
                                onClick = { themeId = t.name },
                                label = { Text(t.displayName) }
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Recommended Slides", style = MaterialTheme.typography.labelLarge)
                        Text("${slidesFloat.roundToInt()} Slides", color = NeonCyan)
                    }
                    Slider(
                        value = slidesFloat,
                        onValueChange = { slidesFloat = it },
                        valueRange = 4f..10f,
                        steps = 5,
                        colors = SliderDefaults.colors(
                            thumbColor = NeonCyan,
                            activeTrackColor = NeonCyan,
                            inactiveTrackColor = CyberBorder
                        )
                    )
                    Button(
                        onClick = {
                            onSaveCuratedTemplate(
                                CuratedTemplate(
                                    title = title,
                                    category = category,
                                    description = description,
                                    suggestedSlideCount = slidesFloat.roundToInt().toLong(),
                                    recommendedThemeId = themeId
                                )
                            )
                            title = ""
                            description = ""
                        },
                        enabled = title.isNotBlank() && category.isNotBlank(),
                        colors = AyzenixDefaults.primaryCtaColors(),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Publish Template", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        itemsIndexed(curatedTemplates, key = { index, item -> "admintmpl_${index}_${item.id}" }) { _, tmpl ->
            val canDeleteThisTemplate = isOwner || tmpl.createdBy == currentUserId
            Card(
                colors = AyzenixDefaults.cardColors(),
                border = AyzenixDefaults.subtleBorder(0.35f),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = tmpl.category.uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            color = NeonCyan
                        )
                        Text(text = tmpl.title, style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = "${tmpl.suggestedSlideCount} slides • ${tmpl.resolvedTheme().displayName}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondaryDark
                        )
                    }
                    if (canDeleteThisTemplate) {
                        IconButton(onClick = { onDeleteCuratedTemplate(tmpl.id) }) {
                            Icon(
                                Icons.Rounded.DeleteOutline,
                                contentDescription = "Delete template",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun StatMiniCard(label: String, value: String, modifier: Modifier = Modifier) {
    Card(
        colors = AyzenixDefaults.cardColors(),
        border = AyzenixDefaults.subtleBorder(0.4f),
        shape = RoundedCornerShape(14.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium,
                color = NeonCyan,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondaryDark,
                maxLines = 1
            )
        }
    }
}
