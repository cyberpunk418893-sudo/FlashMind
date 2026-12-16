package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.model.AdminSettings
import com.example.model.AdminUserRecord
import com.example.model.AutoBugFixReport
import com.example.model.AyzenixIdCardHelper
import com.example.model.DeckStatus
import com.example.model.PresentationDeck
import com.example.model.PresenterProfile
import com.example.model.SlideThemeId
import com.example.model.UserRole
import com.example.ui.components.AyzenixIdentityCardData
import com.example.ui.components.AyzenixOfficialIdentityCard
import com.example.ui.components.DeveloperIntroCompactCard
import com.example.ui.components.DeveloperIntroDialog
import com.example.ui.theme.AyzenixAmbientBackdrop
import com.example.ui.theme.AyzenixDefaults
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.EmeraldSoft
import com.example.ui.theme.HackerCharcoal
import com.example.ui.theme.HackerCharcoalBorder
import com.example.ui.theme.HackerCharcoalCard
import com.example.ui.theme.HackerCharcoalSurface
import com.example.ui.theme.HackerMatrixBright
import com.example.ui.theme.HackerMatrixDeep
import com.example.ui.theme.HackerMatrixGreen
import com.example.ui.theme.LocalAyzenixGlassMood
import com.example.ui.theme.NeonCrimson
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.PlasmaVioletSoft
import com.example.ui.theme.TextSecondaryDark
import com.example.ui.theme.ayzenixAnimatedGlassCard
import com.example.ui.viewmodel.UiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    userId: String,
    userEmail: String,
    userDisplayName: String,
    userRole: UserRole,
    adminSettings: AdminSettings,
    presenterProfile: PresenterProfile?,
    myDecksState: UiState<List<PresentationDeck>>,
    hasNotifPermission: Boolean,
    onBack: () -> Unit,
    onSaveProfile: (PresenterProfile) -> Unit,
    onOpenGlassThemePicker: () -> Unit,
    onOpenNotificationCenter: () -> Unit,
    onOpenSupportDesk: () -> Unit,
    onOpenAdminPanel: (() -> Unit)? = null,
    onOpenHackerTerminal: (() -> Unit)? = null,
    onRequestLogout: () -> Unit,
    currentAdminRecord: AdminUserRecord? = null,
    onShareIdentityCard: ((AyzenixIdentityCardData) -> Unit)? = null,
    onOpenAppUpdate: (() -> Unit)? = null,
    autoFixReport: AutoBugFixReport? = null,
    isRunningAutoFix: Boolean = false,
    onRunAutoBugFix: (() -> Unit)? = null
) {
    BackHandler(onBack = onBack)
    val mood = LocalAyzenixGlassMood.current
    val isHackerOwner = userRole.isOwner

    val shellContent: @Composable () -> Unit = {
        Box(modifier = Modifier.fillMaxSize()) {
            if (isHackerOwner) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    if (size.width <= 2f || size.height <= 2f) return@Canvas
                    val gridStep = 44f
                    var x = 0f
                    while (x < size.width) {
                        drawLine(
                            color = HackerMatrixGreen.copy(alpha = 0.055f),
                            start = Offset(x, 0f),
                            end = Offset(x, size.height),
                            strokeWidth = 1f
                        )
                        x += gridStep
                    }
                    var y = 0f
                    while (y < size.height) {
                        drawLine(
                            color = HackerMatrixGreen.copy(alpha = 0.045f),
                            start = Offset(0f, y),
                            end = Offset(size.width, y),
                            strokeWidth = 1f
                        )
                        y += gridStep
                    }
                }
            }
            Scaffold(
                containerColor = Color.Transparent,
                contentWindowInsets = WindowInsets.navigationBars,
                topBar = {
                    TopAppBar(
                        title = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = if (isHackerOwner) Icons.Rounded.Terminal else Icons.Rounded.Person,
                                    contentDescription = null,
                                    tint = if (isHackerOwner) HackerMatrixBright else mood.accentPrimary
                                )
                                Text(
                                    text = if (isHackerOwner) "ROOT PROFILE // CYBER-SEC" else "My Profile & Account",
                                    fontFamily = if (isHackerOwner) FontFamily.Monospace else FontFamily.Default,
                                    color = if (isHackerOwner) HackerMatrixBright else Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        },
                        navigationIcon = {
                            IconButton(
                                onClick = onBack,
                                modifier = Modifier.testTag("profile_back_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = "Back",
                                    tint = if (isHackerOwner) HackerMatrixGreen else Color.White
                                )
                            }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = if (isHackerOwner) HackerCharcoalSurface.copy(alpha = 0.94f) else mood.glassChromeTint
                        )
                    )
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    ProfileContent(
                        userId = userId,
                        userEmail = userEmail,
                        userDisplayName = userDisplayName,
                        userRole = userRole,
                        adminSettings = adminSettings,
                        presenterProfile = presenterProfile,
                        myDecksState = myDecksState,
                        hasNotifPermission = hasNotifPermission,
                        onSaveProfile = onSaveProfile,
                        onOpenGlassThemePicker = onOpenGlassThemePicker,
                        onOpenNotificationCenter = onOpenNotificationCenter,
                        onOpenSupportDesk = onOpenSupportDesk,
                        onOpenAdminPanel = onOpenAdminPanel,
                        onOpenHackerTerminal = onOpenHackerTerminal,
                        onRequestLogout = onRequestLogout,
                        currentAdminRecord = currentAdminRecord,
                        onShareIdentityCard = onShareIdentityCard,
                        onOpenAppUpdate = onOpenAppUpdate,
                        autoFixReport = autoFixReport,
                        isRunningAutoFix = isRunningAutoFix,
                        onRunAutoBugFix = onRunAutoBugFix,
                        modifier = Modifier
                            .widthIn(max = 760.dp)
                            .align(Alignment.TopCenter)
                    )
                }
            }
        }
    }

    if (isHackerOwner) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(HackerCharcoal)
        ) {
            shellContent()
        }
    } else {
        AyzenixAmbientBackdrop(modifier = Modifier.fillMaxSize()) {
            shellContent()
        }
    }
}

@Composable
fun ProfileContent(
    userId: String,
    userEmail: String,
    userDisplayName: String,
    userRole: UserRole,
    adminSettings: AdminSettings,
    presenterProfile: PresenterProfile?,
    myDecksState: UiState<List<PresentationDeck>>,
    hasNotifPermission: Boolean,
    onSaveProfile: (PresenterProfile) -> Unit,
    onOpenGlassThemePicker: () -> Unit,
    onOpenNotificationCenter: () -> Unit,
    onOpenSupportDesk: () -> Unit,
    onOpenAdminPanel: (() -> Unit)? = null,
    onOpenHackerTerminal: (() -> Unit)? = null,
    onRequestLogout: () -> Unit,
    currentAdminRecord: AdminUserRecord? = null,
    onShareIdentityCard: ((AyzenixIdentityCardData) -> Unit)? = null,
    onOpenAppUpdate: (() -> Unit)? = null,
    autoFixReport: AutoBugFixReport? = null,
    isRunningAutoFix: Boolean = false,
    onRunAutoBugFix: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val mood = LocalAyzenixGlassMood.current
    val isHackerOwner = userRole.isOwner
    val clipboard = LocalClipboardManager.current
    var uidCopied by remember { mutableStateOf(false) }
    var showDeveloperIntro by remember { mutableStateOf(false) }

    if (showDeveloperIntro) {
        DeveloperIntroDialog(
            onDismiss = { showDeveloperIntro = false },
            onOpenSupport = onOpenSupportDesk
        )
    }

    val resolvedInitialName = remember(presenterProfile, userDisplayName, userEmail) {
        presenterProfile?.studentName?.takeIf { it.isNotBlank() }
            ?: userDisplayName.takeIf { it.isNotBlank() }
            ?: userEmail.substringBefore("@").ifBlank { "FlashMind User" }
    }

    var name by remember(presenterProfile, userDisplayName) {
        mutableStateOf(presenterProfile?.studentName?.ifBlank { userDisplayName } ?: userDisplayName)
    }
    var roll by remember(presenterProfile) {
        mutableStateOf(presenterProfile?.rollNumber.orEmpty())
    }
    var course by remember(presenterProfile, adminSettings) {
        mutableStateOf(presenterProfile?.course?.ifBlank { adminSettings.defaultDepartment } ?: adminSettings.defaultDepartment)
    }
    var institution by remember(presenterProfile, adminSettings) {
        mutableStateOf(presenterProfile?.institution?.ifBlank { adminSettings.institutionName } ?: adminSettings.institutionName)
    }
    var themeId by remember(presenterProfile, adminSettings) {
        mutableStateOf(presenterProfile?.preferredThemeId ?: adminSettings.defaultThemeId)
    }
    var aurixHandle by remember(presenterProfile) {
        mutableStateOf(presenterProfile?.aurixSsoId.orEmpty())
    }
    var aurixWorkspace by remember(presenterProfile) {
        mutableStateOf(presenterProfile?.aurixWorkspace?.ifBlank { "AURIX Core" } ?: "AURIX Core")
    }

    val textFieldColors = if (isHackerOwner) {
        OutlinedTextFieldDefaults.colors(
            focusedBorderColor = HackerMatrixBright,
            unfocusedBorderColor = HackerCharcoalBorder,
            focusedTextColor = HackerMatrixBright,
            unfocusedTextColor = Color.White,
            focusedLabelColor = HackerMatrixGreen,
            unfocusedLabelColor = TextSecondaryDark,
            cursorColor = HackerMatrixBright,
            focusedContainerColor = HackerCharcoal,
            unfocusedContainerColor = HackerCharcoal
        )
    } else {
        AyzenixDefaults.cyberTextFieldColors()
    }
    val myDecks = (myDecksState as? UiState.Success)?.data.orEmpty()
    val myDeckCount = myDecks.size
    val totalSlides = myDecks.sumOf { it.slides.size }
    val approvedCount = myDecks.count {
        it.resolvedStatus() == DeckStatus.APPROVED || it.resolvedStatus() == DeckStatus.FEATURED
    }

    val initials = remember(resolvedInitialName) {
        resolvedInitialName
            .trim()
            .split(Regex("\\s+"))
            .filter { it.isNotBlank() }
            .take(2)
            .mapNotNull { it.firstOrNull()?.uppercaseChar() }
            .joinToString("")
            .ifBlank { "A" }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Account Identity Hero Card (Dark Charcoal & Neon Green Cyber-Security Skin for Owner)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .then(
                    if (isHackerOwner) {
                        Modifier
                            .clip(RoundedCornerShape(22.dp))
                            .background(
                                Brush.linearGradient(
                                    listOf(HackerCharcoalSurface, HackerCharcoalCard)
                                )
                            )
                            .border(
                                width = 1.4.dp,
                                brush = Brush.linearGradient(listOf(HackerMatrixBright, HackerMatrixGreen)),
                                shape = RoundedCornerShape(22.dp)
                            )
                    } else {
                        Modifier.ayzenixAnimatedGlassCard(shape = RoundedCornerShape(22.dp), borderAlpha = 0.8f)
                    }
                )
                .padding(18.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(CircleShape)
                            .background(
                                if (isHackerOwner) {
                                    Brush.linearGradient(listOf(HackerCharcoal, HackerMatrixDeep))
                                } else {
                                    Brush.linearGradient(
                                        listOf(mood.orbPrimary.copy(alpha = 0.85f), mood.orbSecondary.copy(alpha = 0.85f))
                                    )
                                }
                            )
                            .border(
                                width = 2.dp,
                                brush = if (isHackerOwner) {
                                    Brush.linearGradient(listOf(HackerMatrixBright, HackerMatrixGreen))
                                } else {
                                    Brush.linearGradient(listOf(mood.accentPrimary, mood.accentSecondary))
                                },
                                shape = CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isHackerOwner) {
                            Icon(
                                imageVector = Icons.Rounded.Terminal,
                                contentDescription = "Owner Hacker Avatar",
                                tint = HackerMatrixBright,
                                modifier = Modifier.size(30.dp)
                            )
                        } else {
                            Text(
                                text = initials,
                                style = MaterialTheme.typography.headlineSmall,
                                color = Color.White,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = resolvedInitialName,
                                style = MaterialTheme.typography.titleLarge,
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            Surface(
                                color = when (userRole) {
                                    UserRole.OWNER -> HackerMatrixDeep
                                    UserRole.ADMIN, UserRole.SUB_ADMIN -> PlasmaVioletSoft
                                    UserRole.MODERATOR, UserRole.EDITOR -> NeonCrimson.copy(alpha = 0.2f)
                                    UserRole.STUDENT -> mood.accentPrimary.copy(alpha = 0.18f)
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
                                        text = userRole.shortBadge,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = when (userRole) {
                                            UserRole.OWNER -> HackerMatrixGreen
                                            UserRole.ADMIN, UserRole.SUB_ADMIN -> NeonCyan
                                            UserRole.MODERATOR, UserRole.EDITOR -> NeonCrimson
                                            UserRole.STUDENT -> mood.accentPrimary
                                        },
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            }
                        }

                        Text(
                            text = userEmail.ifBlank { "Signed-in Google Account" },
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondaryDark,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )

                        if (roll.isNotBlank() || course.isNotBlank()) {
                            Text(
                                text = listOfNotNull(
                                    roll.takeIf { it.isNotBlank() }?.let { "ID: $it" },
                                    course.takeIf { it.isNotBlank() }
                                ).joinToString(" • "),
                                style = MaterialTheme.typography.labelSmall,
                                color = mood.accentPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        if (aurixHandle.isNotBlank()) {
                            Surface(
                                color = NeonCyan.copy(alpha = 0.14f),
                                shape = CircleShape,
                                border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.4f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Hub,
                                        contentDescription = null,
                                        tint = NeonCyan,
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Text(
                                        text = "AURIX SSO • $aurixHandle",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = NeonCyan,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }

                if (userRole.isOwner) {
                    Surface(
                        color = HackerCharcoal,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.2.dp, HackerMatrixGreen.copy(alpha = 0.72f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Security,
                                    contentDescription = null,
                                    tint = HackerMatrixBright,
                                    modifier = Modifier.size(20.dp)
                                )
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = "TIER 0 // HACKER ROLE • ID: ${AyzenixIdCardHelper.OWNER_ID_CARD_NUMBER}",
                                        fontFamily = FontFamily.Monospace,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = HackerMatrixBright,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                    Text(
                                        text = "LVL-99 Root Shell Active • Above Admin, Sub-Admin, Moderator & Editor.",
                                        fontFamily = FontFamily.Monospace,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = HackerMatrixGreen.copy(alpha = 0.8f)
                                    )
                                }
                            }
                            if (onOpenHackerTerminal != null) {
                                Button(
                                    onClick = onOpenHackerTerminal,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = HackerMatrixGreen,
                                        contentColor = HackerCharcoal
                                    ),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("profile_launch_hacker_terminal_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Terminal,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "LAUNCH HACKER TERMINAL MODE",
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            }
                        }
                    }
                }

                // UID Strip + Quick Copy
                Surface(
                    color = if (isHackerOwner) HackerCharcoal else Color.White.copy(alpha = 0.06f),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(
                        1.dp,
                        if (isHackerOwner) HackerCharcoalBorder else Color.White.copy(alpha = 0.12f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.VerifiedUser,
                            contentDescription = null,
                            tint = if (isHackerOwner) HackerMatrixGreen else mood.accentPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isHackerOwner) "ROOT_UID // VERIFIED" else "Account UID",
                                fontFamily = if (isHackerOwner) FontFamily.Monospace else FontFamily.Default,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isHackerOwner) HackerMatrixGreen else TextSecondaryDark
                            )
                            Text(
                                text = userId,
                                fontFamily = if (isHackerOwner) FontFamily.Monospace else FontFamily.Default,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (isHackerOwner) HackerMatrixBright else Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        OutlinedButton(
                            onClick = {
                                clipboard.setText(AnnotatedString(userId))
                                uidCopied = true
                            },
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(
                                1.dp,
                                if (isHackerOwner) HackerMatrixGreen.copy(alpha = 0.65f) else mood.accentPrimary.copy(alpha = 0.45f)
                            ),
                            modifier = Modifier.testTag("profile_copy_uid_button")
                        ) {
                            Icon(
                                imageVector = if (uidCopied) Icons.Rounded.CheckCircle else Icons.Rounded.ContentCopy,
                                contentDescription = null,
                                tint = when {
                                    uidCopied -> HackerMatrixBright
                                    isHackerOwner -> HackerMatrixGreen
                                    else -> mood.accentPrimary
                                },
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = if (uidCopied) "Copied" else "Copy",
                                fontFamily = if (isHackerOwner) FontFamily.Monospace else FontFamily.Default,
                                color = when {
                                    uidCopied -> HackerMatrixBright
                                    isHackerOwner -> HackerMatrixGreen
                                    else -> Color.White
                                }
                            )
                        }
                    }
                }
            }
        }

        // 1.5 Official Digital Identity Card with ID Card Number & Scannable QR
        val officialIdCardNumber = remember(userRole, currentAdminRecord, presenterProfile, userId, userEmail) {
            val explicit = currentAdminRecord?.idCardNumber?.takeIf { it.isNotBlank() }
                ?: presenterProfile?.idCardNumber?.takeIf { it.isNotBlank() }
            AyzenixIdCardHelper.resolve(
                role = userRole,
                explicit = explicit,
                seed = userId.ifBlank { userEmail }
            )
        }
        val identityCardData = remember(
            resolvedInitialName,
            userEmail,
            userRole,
            officialIdCardNumber,
            userId,
            course,
            institution,
            roll
        ) {
            AyzenixIdentityCardData(
                fullName = resolvedInitialName,
                email = userEmail,
                role = userRole,
                idCardNumber = officialIdCardNumber,
                uid = userId,
                department = course,
                institution = institution,
                rollOrRef = roll
            )
        }
        AyzenixOfficialIdentityCard(
            data = identityCardData,
            onShareCardPng = onShareIdentityCard
        )

        // 2. Quick Workspace Stats Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            ProfileStatPill(
                label = if (isHackerOwner) "DECKS" else "My Decks",
                value = myDeckCount.toString(),
                accent = if (isHackerOwner) HackerMatrixBright else mood.accentPrimary,
                isHackerStyle = isHackerOwner,
                modifier = Modifier.weight(1f)
            )
            ProfileStatPill(
                label = if (isHackerOwner) "SLIDES" else "Slides",
                value = totalSlides.toString(),
                accent = if (isHackerOwner) HackerMatrixGreen else mood.orbSecondary,
                isHackerStyle = isHackerOwner,
                modifier = Modifier.weight(1f)
            )
            ProfileStatPill(
                label = if (isHackerOwner) "APPROVED" else "Approved",
                value = approvedCount.toString(),
                accent = if (isHackerOwner) HackerMatrixBright else EmeraldAccent,
                isHackerStyle = isHackerOwner,
                modifier = Modifier.weight(1f)
            )
        }

        // 3. Complete Academic & Presenter Profile Form
        Card(
            colors = if (isHackerOwner) {
                CardDefaults.cardColors(containerColor = HackerCharcoalSurface)
            } else {
                AyzenixDefaults.cardColors()
            },
            border = if (isHackerOwner) {
                BorderStroke(1.dp, HackerCharcoalBorder)
            } else {
                AyzenixDefaults.subtleBorder(0.55f)
            },
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(11.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Badge,
                        contentDescription = null,
                        tint = mood.accentPrimary
                    )
                    Column {
                        Text(
                            text = "Personal & Presenter Details",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Auto-fills on every new PPT & PDF cover slide",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondaryDark
                        )
                    }
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Full Name") },
                    placeholder = { Text("e.g. Ayush Kumar") },
                    singleLine = true,
                    colors = textFieldColors,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("profile_name_input")
                )
                OutlinedTextField(
                    value = roll,
                    onValueChange = { roll = it },
                    label = { Text("Roll Number / Member ID") },
                    placeholder = { Text(if (userRole.hasAdminAccess) "e.g. FACULTY-01" else "e.g. CS-2026-042") },
                    singleLine = true,
                    colors = textFieldColors,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("profile_roll_input")
                )
                OutlinedTextField(
                    value = course,
                    onValueChange = { course = it },
                    label = { Text("Course / Department") },
                    singleLine = true,
                    colors = textFieldColors,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("profile_course_input")
                )
                OutlinedTextField(
                    value = institution,
                    onValueChange = { institution = it },
                    label = { Text("College / Organization") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.School,
                            contentDescription = null,
                            tint = mood.accentPrimary
                        )
                    },
                    singleLine = true,
                    colors = textFieldColors,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("profile_institution_input")
                )

                OutlinedTextField(
                    value = aurixHandle,
                    onValueChange = { aurixHandle = it },
                    label = { Text("AURIX SSO Handle (Optional)") },
                    placeholder = { Text("e.g. ayush@${adminSettings.aurixSsoDomain.ifBlank { "aurix.id" }}") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Key,
                            contentDescription = null,
                            tint = NeonCyan
                        )
                    },
                    singleLine = true,
                    colors = textFieldColors,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("profile_aurix_id_input")
                )

                Text(
                    text = "Preferred Slide Design Theme",
                    style = MaterialTheme.typography.labelLarge,
                    color = Color.White
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SlideThemeId.entries.forEach { t ->
                        FilterChip(
                            selected = t.name == themeId,
                            onClick = { themeId = t.name },
                            label = { Text(t.displayName) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = mood.accentPrimary.copy(alpha = 0.22f),
                                selectedLabelColor = mood.accentPrimary
                            )
                        )
                    }
                }

                Button(
                    onClick = {
                        val effectiveRoll = roll.trim().ifBlank {
                            if (userRole.hasAdminAccess) userRole.shortBadge else "001"
                        }
                        val normalizedAurix = com.example.security.SecurityUrlSanitizer.normalizeAurixHandle(
                            raw = aurixHandle,
                            defaultDomain = adminSettings.aurixSsoDomain.ifBlank { "aurix.id" }
                        )
                        onSaveProfile(
                            PresenterProfile(
                                userId = userId,
                                studentName = name.trim(),
                                rollNumber = effectiveRoll,
                                course = course.trim(),
                                institution = institution.trim(),
                                preferredThemeId = themeId,
                                idCardNumber = officialIdCardNumber,
                                ssoProvider = if (normalizedAurix.isNotBlank()) "AURIX_SSO" else "GOOGLE",
                                aurixSsoId = normalizedAurix,
                                aurixWorkspace = if (normalizedAurix.isNotBlank()) aurixWorkspace.trim().ifBlank { "AURIX Core" } else ""
                            )
                        )
                    },
                    enabled = name.isNotBlank() && (userRole.hasAdminAccess || roll.isNotBlank()),
                    colors = AyzenixDefaults.primaryCtaColors(),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("profile_save_button")
                ) {
                    Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Save Profile Changes", fontWeight = FontWeight.Bold)
                }
            }
        }

        // 4. App Preferences & Support Shortcuts
        Card(
            colors = AyzenixDefaults.cardColors(),
            border = AyzenixDefaults.subtleBorder(0.5f),
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(vertical = 8.dp)) {
                Text(
                    text = "Workspace & App Options",
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                )

                ProfileActionRow(
                    icon = Icons.Rounded.Palette,
                    iconTint = mood.accentPrimary,
                    title = "Animated Glass Theme",
                    subtitle = mood.displayName,
                    onClick = onOpenGlassThemePicker,
                    testTag = "profile_theme_mood_button"
                )
                HorizontalDivider(
                    color = Color.White.copy(alpha = 0.08f),
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
                ProfileActionRow(
                    icon = Icons.Rounded.NotificationsActive,
                    iconTint = if (hasNotifPermission) EmeraldAccent else NeonCrimson,
                    title = "Notification Panel Alerts",
                    subtitle = if (hasNotifPermission) "Active • Export & AI Alerts On" else "Permission needed • Tap to enable",
                    onClick = onOpenNotificationCenter,
                    testTag = "profile_notifications_button"
                )
                HorizontalDivider(
                    color = Color.White.copy(alpha = 0.08f),
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
                ProfileActionRow(
                    icon = Icons.Rounded.SupportAgent,
                    iconTint = mood.orbSecondary,
                    title = "Help, Feedback & Support",
                    subtitle = "Contact support, AI help & social links",
                    onClick = onOpenSupportDesk,
                    testTag = "profile_support_button"
                )
                val updateReady = remember(adminSettings) {
                    adminSettings.isUpdateAvailableFor(BuildConfig.VERSION_CODE)
                }
                if (onOpenAppUpdate != null || updateReady) {
                    HorizontalDivider(
                        color = Color.White.copy(alpha = 0.08f),
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                    ProfileActionRow(
                        icon = Icons.Rounded.SystemUpdate,
                        iconTint = if (updateReady) HackerMatrixBright else NeonCyan,
                        title = if (updateReady) {
                            "Update Available: ${adminSettings.resolvedLatestVersionLabel()}"
                        } else {
                            "App Version & Wireless Updates"
                        },
                        subtitle = if (updateReady) {
                            "Installed v${BuildConfig.VERSION_NAME} • Tap to download wirelessly"
                        } else {
                            "Installed v${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE}) • Up to date"
                        },
                        onClick = { onOpenAppUpdate?.invoke() },
                        testTag = "profile_app_update_button"
                    )
                }
                if (userRole.hasAdminAccess && onOpenAdminPanel != null) {
                    HorizontalDivider(
                        color = if (isHackerOwner) HackerCharcoalBorder else Color.White.copy(alpha = 0.08f),
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                    ProfileActionRow(
                        icon = if (userRole.isOwner) Icons.Rounded.AdminPanelSettings else Icons.Rounded.AdminPanelSettings,
                        iconTint = if (userRole.isOwner) HackerMatrixGreen else EmeraldAccent,
                        title = if (userRole.isOwner) "HACKER ROLE • Root Command Center" else "${userRole.label} Command Center",
                        subtitle = "Manage submissions, templates, defaults & team",
                        onClick = onOpenAdminPanel,
                        testTag = "profile_open_admin_button"
                    )
                }
                if (userRole.isOwner && onOpenHackerTerminal != null) {
                    HorizontalDivider(
                        color = HackerCharcoalBorder,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                    ProfileActionRow(
                        icon = Icons.Rounded.Terminal,
                        iconTint = HackerMatrixBright,
                        title = "Hacker Terminal Mode (Root Shell)",
                        subtitle = "Matrix FX console, telemetry & global system overrides",
                        onClick = onOpenHackerTerminal,
                        testTag = "profile_open_terminal_row"
                    )
                }
            }
        }

        if (!userRole.hasAdminAccess) {
            Surface(
                color = Color.White.copy(alpha = 0.05f),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.1f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(Icons.Rounded.Lock, contentDescription = null, tint = TextSecondaryDark)
                    Text(
                        text = "Global defaults and submission moderation are managed by the Owner or appointed staff.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondaryDark
                    )
                }
            }
        }

        if (onRunAutoBugFix != null) {
            AutoBugFixPanelCard(
                report = autoFixReport,
                isRunning = isRunningAutoFix,
                onRunAutoBugFix = onRunAutoBugFix
            )
        }

        // 4.5 Developer Introduction Spotlight (Ayush • Class 9th)
        DeveloperIntroCompactCard(
            onClick = { showDeveloperIntro = true }
        )

        // 5. Prominent Session & Logout Card
        Card(
            colors = AyzenixDefaults.cardColors(NeonCrimson.copy(alpha = 0.10f)),
            border = BorderStroke(1.dp, NeonCrimson.copy(alpha = 0.55f)),
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = "Account Session",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Logged in as ${userEmail.ifBlank { resolvedInitialName }}",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondaryDark,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Button(
                    onClick = onRequestLogout,
                    colors = AyzenixDefaults.crimsonCtaColors(),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("profile_logout_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Logout,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Logout / Sign Out",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
    }
}

@Composable
private fun ProfileStatPill(
    label: String,
    value: String,
    accent: Color,
    isHackerStyle: Boolean = false,
    modifier: Modifier = Modifier
) {
    Card(
        colors = if (isHackerStyle) {
            CardDefaults.cardColors(containerColor = HackerCharcoalSurface)
        } else {
            AyzenixDefaults.cardColors()
        },
        border = if (isHackerStyle) {
            BorderStroke(1.dp, HackerCharcoalBorder)
        } else {
            AyzenixDefaults.subtleBorder(0.45f)
        },
        shape = RoundedCornerShape(16.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall,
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

@Composable
private fun ProfileActionRow(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(iconTint.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(20.dp)
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = Color.White,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondaryDark,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = TextSecondaryDark
        )
    }
}

@Composable
fun LogoutConfirmationDialog(
    userEmail: String,
    onConfirmLogout: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = AyzenixDefaults.dialogContainerColor(),
        icon = {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.Logout,
                contentDescription = null,
                tint = NeonCrimson,
                modifier = Modifier.size(28.dp)
            )
        },
        title = {
            Text(
                text = "Logout from FlashMind?",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Text(
                text = if (userEmail.isNotBlank()) {
                    "You are signed in as $userEmail. Your cloud presentations and saved history will remain safe for when you log back in."
                } else {
                    "Your cloud presentations and saved history will remain safe for when you log back in."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondaryDark
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirmLogout,
                colors = ButtonDefaults.buttonColors(
                    containerColor = NeonCrimson,
                    contentColor = Color.White
                ),
                modifier = Modifier.testTag("confirm_logout_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.Logout,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Logout", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
