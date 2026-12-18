package com.example

import android.Manifest
import android.content.Context
import android.content.Intent
import android.graphics.Color as AndroidColor
import android.os.Build
import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.fragment.app.FragmentActivity
import com.example.model.BluePulseCopilotAction
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.AutoFixHigh
import androidx.compose.material.icons.outlined.FolderCopy
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.FolderCopy
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.Timeline
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.AyzenixNotificationManager
import com.example.data.PptxExporter
import com.example.data.QuotaErrorSanitizer
import com.example.data.configureAppCheck
import com.example.model.DeckStatus
import com.example.model.PresentationDeck
import com.example.model.SlideThemeId
import com.example.security.ActiveVaultSession
import com.example.security.AurixAccountCodec
import com.example.security.AurixSsoPrefs
import com.example.security.DeepLinkValidator
import com.example.security.HardenedAuthVault
import com.example.security.SavedAurixAccount
import com.example.ui.components.AppEvolutionTimelineDialog
import com.example.ui.components.AyzenixDhakarLoadingOverlay
import com.example.ui.components.AyzenixQuotaPortalDialog
import com.example.ui.components.AyzenixUpdateAvailableDialog
import com.example.ui.components.AyzenixV5TourDialog
import com.example.ui.components.CompletionExportChooserDialog
import com.example.ui.components.DeveloperIntroDialog
import com.example.ui.components.ExportFormat
import com.example.ui.components.ExportProgressOverlay
import com.example.ui.components.SlideExportPreviewDialog
import com.example.ui.screens.AdminPanelScreen
import com.example.ui.screens.AiStudioScreen
import com.example.ui.screens.AiToolSection
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CreateDeckScreen
import com.example.ui.screens.DeckViewerScreen
import com.example.ui.screens.HackerTerminalScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.MyDecksScreen
import com.example.ui.screens.tools.LinuxTerminalPanel
import com.example.ui.screens.PendingDeckDraft
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.LogoutConfirmationDialog
import com.example.ui.screens.ThemeSelectionScreen
import com.example.ui.screens.signOutUser
import com.example.ui.theme.AyzenixAmbientBackdrop
import com.example.ui.theme.AyzenixDefaults
import com.example.ui.theme.AyzenixGlassMood
import com.example.ui.theme.AyzenixLogoWordmark
import com.example.ui.theme.CyberBorder
import com.example.ui.theme.CyberCard
import com.example.ui.theme.CyberObsidian
import com.example.ui.theme.CyberVoid
import com.example.ui.theme.HackerMatrixBright
import com.example.ui.theme.HackerMatrixDeep
import com.example.ui.theme.HackerMatrixGreen
import com.example.ui.theme.LocalAyzenixGlassMood
import com.example.ui.theme.LocalReduceMotionBackdrop
import com.example.ui.theme.NeonCrimson
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.SlideCraftTheme
import com.example.ui.theme.StudioGraphite
import com.example.ui.theme.StudioHairline
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.TextSecondaryDark
import com.example.ui.theme.ayzenixNeonBorder
import com.example.util.AppCrashShield
import com.example.ui.viewmodel.AiToolsEvent
import com.example.ui.viewmodel.AiToolsViewModel
import com.example.ui.viewmodel.MainEvent
import com.example.ui.viewmodel.MainViewModel
import com.example.ui.viewmodel.GenerationUiState
import com.example.ui.viewmodel.UiState
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.io.File

private const val UI_PREFS_NAME = "ayzenix_ui_prefs"
private const val PREF_GLASS_MOOD = "glass_mood"
private const val PREF_V30_THEME_MIGRATED = "v30_hypernova_sovereign_theme_migrated"
private const val PREF_FLASHMIND_V1_MIGRATED = "flashmind_atelier_v2_migrated"
private const val PREF_REDUCE_MOTION = "reduce_motion_backdrop"

enum class MainTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val tag: String
) {
    LINUX("Linux", Icons.Rounded.Terminal, Icons.Rounded.Terminal, "nav_linux"),
    CREATE("Create", Icons.Rounded.AutoAwesome, Icons.Outlined.AutoAwesome, "nav_create"),
    DECKS("Decks", Icons.Rounded.FolderCopy, Icons.Outlined.FolderCopy, "nav_decks"),
    HISTORY("History", Icons.Rounded.History, Icons.Outlined.History, "nav_history"),
    AI_STUDIO("Studio", Icons.Rounded.AutoFixHigh, Icons.Outlined.AutoFixHigh, "nav_ai_studio"),
    ADMIN("Admin", Icons.Rounded.AdminPanelSettings, Icons.Outlined.AdminPanelSettings, "nav_admin")
}

class MainActivity : FragmentActivity() {
    private var incomingDeepLinkUri by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        runCatching { AppCrashShield.install(applicationContext ?: this) }
        super.onCreate(savedInstanceState)
        incomingDeepLinkUri = intent?.dataString
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        )

        // Ensure Firebase & notification channels exist early & wire Firebase App Check before Compose UI
        runCatching {
            val appCtx = applicationContext ?: this
            if (com.google.firebase.FirebaseApp.getApps(appCtx).isEmpty()) {
                com.google.firebase.FirebaseApp.initializeApp(appCtx)
            }
        }
        runCatching { AyzenixNotificationManager.ensureChannels(this) }
        runCatching { configureAppCheck(this, intent) }

        setContent {
            val prefs = remember { getSharedPreferences(UI_PREFS_NAME, Context.MODE_PRIVATE) }
            var glassMood by remember {
                val initialMood = if (!prefs.getBoolean(PREF_FLASHMIND_V1_MIGRATED, false)) {
                    prefs.edit()
                        .putString(PREF_GLASS_MOOD, AyzenixGlassMood.FLASHMIND_NOVA.name)
                        .putBoolean(PREF_V30_THEME_MIGRATED, true)
                        .putBoolean(PREF_FLASHMIND_V1_MIGRATED, true)
                        .apply()
                    AyzenixGlassMood.FLASHMIND_NOVA
                } else {
                    AyzenixGlassMood.fromRaw(prefs.getString(PREF_GLASS_MOOD, null))
                }
                mutableStateOf(initialMood)
            }
            var reduceMotionBackdrop by remember {
                mutableStateOf(prefs.getBoolean(PREF_REDUCE_MOTION, false))
            }
            CompositionLocalProvider(LocalReduceMotionBackdrop provides reduceMotionBackdrop) {
                SlideCraftTheme(glassMood = glassMood) {
                    Surface(modifier = Modifier.fillMaxSize(), color = Color.Transparent) {
                        AppContent(
                            incomingDeepLinkUri = incomingDeepLinkUri,
                            onConsumeDeepLinkUri = { incomingDeepLinkUri = null },
                            onSelectGlassMood = { selected ->
                                glassMood = selected
                                prefs.edit().putString(PREF_GLASS_MOOD, selected.name).apply()
                            },
                            reduceMotionBackdrop = reduceMotionBackdrop,
                            onToggleReduceMotion = { reduced ->
                                reduceMotionBackdrop = reduced
                                prefs.edit().putBoolean(PREF_REDUCE_MOTION, reduced).apply()
                            }
                        )
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        incomingDeepLinkUri = intent.dataString
        if (intent.hasExtra("FIREBASE_APPCHECK_DEBUG_TOKEN")) {
            runCatching { configureAppCheck(this, intent) }
        }
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        if (level >= TRIM_MEMORY_RUNNING_LOW) {
            runCatching {
                com.example.data.AiPresentationGenerator.trimMemoryCache(
                    aggressive = level >= TRIM_MEMORY_COMPLETE
                )
            }
        }
    }
}

@Composable
fun AppContent(
    incomingDeepLinkUri: String? = null,
    onConsumeDeepLinkUri: () -> Unit = {},
    onSelectGlassMood: (AyzenixGlassMood) -> Unit = {},
    reduceMotionBackdrop: Boolean = false,
    onToggleReduceMotion: (Boolean) -> Unit = {}
) {
    val context = LocalContext.current
    var isAppInitializing by remember { mutableStateOf(true) }
    LaunchedEffect(Unit) {
        delay(1300L)
        isAppInitializing = false
    }

    if (isAppInitializing) {
        AyzenixDhakarLoadingOverlay(statusLine = "IGNITING FLASHMIND ENGINE...")
        return
    }

    var pendingCrashSnapshot by remember(context) {
        mutableStateOf(AppCrashShield.readLastCrashReport(context))
    }
    var crashCopiedToast by remember { mutableStateOf(false) }
    var aiDiagnosisResult by remember { mutableStateOf<com.example.ai.AiDiagnosticResult?>(null) }
    var isAnalyzingCrash by remember { mutableStateOf(false) }

    LaunchedEffect(pendingCrashSnapshot) {
        val snapshot = pendingCrashSnapshot ?: return@LaunchedEffect
        isAnalyzingCrash = true
        val result = com.example.ai.FlashMindAiDoctor.diagnoseCrash(context, snapshot.summary)
        aiDiagnosisResult = result
        isAnalyzingCrash = false
    }

    pendingCrashSnapshot?.let { crash ->
        AlertDialog(
            onDismissRequest = {
                AppCrashShield.clearLastCrashReport(context)
                pendingCrashSnapshot = null
            },
            containerColor = CyberCard,
            titleContentColor = Color.White,
            textContentColor = Color(0xFFE2E8F0),
            icon = {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = "AI Self-Healing Doctor",
                    tint = NeonCyan
                )
            },
            title = {
                Text(
                    text = "AI Auto-Fix & Crash Doctor",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "FlashMind AI detected a previous crash and analyzed the root cause:",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFCBD5E1)
                    )
                    Surface(
                        color = CyberVoid,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.30f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = NeonCyan,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = if (isAnalyzingCrash) "AI Doctor Analyzing Crash..." else "AI Diagnosis & Auto-Fix:",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = NeonCyan,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Text(
                                text = aiDiagnosisResult?.rootCauseSummary ?: crash.summary.take(220),
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFFFDE68A)
                            )
                            if (aiDiagnosisResult != null) {
                                Text(
                                    text = "Action: ${aiDiagnosisResult?.suggestedFixAction}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFF86EFAC),
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                    if (crashCopiedToast) {
                        Text(
                            text = "Crash log & AI diagnosis copied to clipboard.",
                            style = MaterialTheme.typography.labelSmall,
                            color = NeonCyan
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        AppCrashShield.clearLastCrashReport(context)
                        pendingCrashSnapshot = null
                    },
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("crash_shield_dismiss_button")
                ) {
                    Text("Auto-Fix & Continue")
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = {
                        runCatching {
                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? android.content.ClipboardManager
                            val payload = buildString {
                                appendLine("Crash Summary: ${crash.summary}")
                                appendLine("AI Diagnosis: ${aiDiagnosisResult?.rootCauseSummary}")
                                appendLine("Suggested Fix: ${aiDiagnosisResult?.suggestedFixAction}")
                            }
                            cm?.setPrimaryClip(android.content.ClipData.newPlainText("FlashMind AI Doctor Report", payload))
                            crashCopiedToast = true
                        }
                    },
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("crash_shield_copy_button")
                ) {
                    Text("Copy Report")
                }
            }
        )
    }

    val firebaseAuth = remember(context) {
        runCatching {
            val appCtx = context.applicationContext ?: context
            if (com.google.firebase.FirebaseApp.getApps(appCtx).isEmpty()) {
                com.google.firebase.FirebaseApp.initializeApp(appCtx)
            }
            Firebase.auth
        }.getOrNull()
    }
    var currentUser by remember { mutableStateOf(runCatching { firebaseAuth?.currentUser }.getOrNull()) }

    DisposableEffect(firebaseAuth) {
        if (firebaseAuth == null) return@DisposableEffect onDispose {}
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        firebaseAuth.addAuthStateListener(listener)
        onDispose { firebaseAuth.removeAuthStateListener(listener) }
    }

    var isInPreviewMode by rememberSaveable { mutableStateOf(false) }
    var previewAurixDisplayName by rememberSaveable { mutableStateOf("") }
    var previewAurixHandle by rememberSaveable { mutableStateOf("") }
    var previewAurixWorkspace by rememberSaveable { mutableStateOf("") }
    var activeVaultSession by remember(context) {
        mutableStateOf(HardenedAuthVault.readActiveSession(context))
    }

    LaunchedEffect(incomingDeepLinkUri, firebaseAuth) {
        val rawUri = incomingDeepLinkUri ?: return@LaunchedEffect
        val expectedState = AurixSsoPrefs.peekPendingCsrfState(context)
        val callback = DeepLinkValidator.extractAurixSsoCallback(rawUri, expectedState)
        if (callback != null && firebaseAuth != null) {
            AurixSsoPrefs.savePendingSsoSession(
                context = context,
                handle = callback.aurixHandle.ifBlank { "member@aurix.id" },
                workspace = callback.workspace.ifBlank { "AURIX Core" }
            )
            runCatching {
                firebaseAuth.signInWithCustomToken(callback.token).await()
            }
            onConsumeDeepLinkUri()
        }
    }

    val user = currentUser
    val vault = activeVaultSession
    if (user == null && vault == null && !isInPreviewMode) {
        AuthScreen(
            onAuthSuccess = {
                currentUser = runCatching { firebaseAuth?.currentUser }.getOrNull()
            },
            onEnterPreviewMode = {
                previewAurixDisplayName = ""
                previewAurixHandle = ""
                previewAurixWorkspace = ""
                isInPreviewMode = true
            },
            onEnterAurixLocalMode = { aurixAccount ->
                previewAurixDisplayName = aurixAccount.displayName
                previewAurixHandle = aurixAccount.aurixId
                previewAurixWorkspace = aurixAccount.workspace
                isInPreviewMode = true
            },
            onVaultAuthSuccess = { session ->
                activeVaultSession = session
                isInPreviewMode = false
            }
        )
    } else {
        val isGuestOrLocalOnly = user == null
        val uid = when {
            user != null -> user.uid
            vault != null -> "vault_${vault.normalizedId}"
            previewAurixHandle.isNotBlank() ->
                "aurix_local_${previewAurixHandle.lowercase().replace(Regex("[^a-z0-9]"), "_").take(32)}"
            else -> "preview_explorer_guest"
        }
        val displayName = when {
            user?.displayName?.isNotBlank() == true -> user.displayName!!
            vault != null -> vault.displayName
            user != null -> user.phoneNumber?.takeIf { it.isNotBlank() } ?: "FlashMind Creator"
            else -> previewAurixDisplayName.ifBlank { "Preview Explorer" }
        }
        val email = when {
            user?.email?.isNotBlank() == true -> user.email!!
            user?.phoneNumber?.isNotBlank() == true -> user.phoneNumber!!
            vault != null -> vault.emailOrPhone.ifBlank { "${vault.userId}@vault.flashmind.local" }
            user != null -> "creator@flashmind.app"
            else -> previewAurixHandle.ifBlank { "preview@flashmind.demo" }
        }

        key(uid, vault?.isAdmin ?: false) {
            MainWorkspace(
                currentUserId = uid,
                userDisplayName = displayName,
                userEmail = email,
                isGuestPreview = isGuestOrLocalOnly,
                vaultAdminAccess = vault?.isAdmin == true,
                guestAurixHandle = if (isGuestOrLocalOnly && vault == null) previewAurixHandle else "",
                guestAurixWorkspace = if (isGuestOrLocalOnly && vault == null) previewAurixWorkspace else "",
                incomingDeepLinkUri = incomingDeepLinkUri,
                onConsumeDeepLinkUri = onConsumeDeepLinkUri,
                onSelectGlassMood = onSelectGlassMood,
                reduceMotionBackdrop = reduceMotionBackdrop,
                onToggleReduceMotion = onToggleReduceMotion,
                onExitPreviewMode = {
                    HardenedAuthVault.clearActiveSession(context)
                    activeVaultSession = null
                    isInPreviewMode = false
                    previewAurixDisplayName = ""
                    previewAurixHandle = ""
                    previewAurixWorkspace = ""
                }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MainWorkspace(
    currentUserId: String,
    userDisplayName: String,
    userEmail: String,
    isGuestPreview: Boolean = false,
    vaultAdminAccess: Boolean = false,
    guestAurixHandle: String = "",
    guestAurixWorkspace: String = "",
    incomingDeepLinkUri: String? = null,
    onConsumeDeepLinkUri: () -> Unit = {},
    onSelectGlassMood: (AyzenixGlassMood) -> Unit,
    reduceMotionBackdrop: Boolean,
    onToggleReduceMotion: (Boolean) -> Unit,
    onExitPreviewMode: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val haptics = LocalHapticFeedback.current
    val credentialManager = remember(context) {
        runCatching { CredentialManager.create(context) }.getOrNull()
    }
    val snackbarHostState = remember { SnackbarHostState() }

    val viewModel: MainViewModel = viewModel(
        key = "${currentUserId}_$vaultAdminAccess",
        factory = MainViewModel.provideFactory(
            currentUserId = currentUserId,
            currentUserEmail = userEmail,
            currentUserDisplayName = userDisplayName,
            isGuestPreview = isGuestPreview,
            guestAurixHandle = guestAurixHandle,
            guestAurixWorkspace = guestAurixWorkspace,
            vaultAdminAccess = vaultAdminAccess
        )
    )

    val userRole by viewModel.userRole.collectAsStateWithLifecycle()
    val ownershipTransferState by viewModel.ownershipTransferState.collectAsStateWithLifecycle()
    val currentAdminRecord by viewModel.currentAdminRecord.collectAsStateWithLifecycle()
    val isAdmin by viewModel.isAdmin.collectAsStateWithLifecycle()
    val adminSettings by viewModel.adminSettings.collectAsStateWithLifecycle()
    val presenterProfile by viewModel.presenterProfile.collectAsStateWithLifecycle()
    val myDecksState by viewModel.myDecksState.collectAsStateWithLifecycle()
    val prefillTopic by viewModel.prefillTopic.collectAsStateWithLifecycle()
    val curatedTemplates by viewModel.curatedTemplates.collectAsStateWithLifecycle()
    val generationState by viewModel.generationState.collectAsStateWithLifecycle()
    val activeDeckId by viewModel.activeDeckId.collectAsStateWithLifecycle()
    val isRegeneratingPhoto by viewModel.isRegeneratingPhoto.collectAsStateWithLifecycle()
    val isRestylingTheme by viewModel.isRestylingTheme.collectAsStateWithLifecycle()
    val isExporting by viewModel.isExporting.collectAsStateWithLifecycle()
    val exportProgress by viewModel.exportProgress.collectAsStateWithLifecycle()
    val presentationDraft by viewModel.presentationDraft.collectAsStateWithLifecycle()
    val autoSaveState by viewModel.autoSaveState.collectAsStateWithLifecycle()
    val resumeSession by viewModel.resumeSession.collectAsStateWithLifecycle()
    val resumeTargetSlide by viewModel.resumeTargetSlide.collectAsStateWithLifecycle()
    val isSavingSessionMetadata by viewModel.isSavingSessionMetadata.collectAsStateWithLifecycle()
    val recordingSlideIndex by viewModel.recordingSlideIndex.collectAsStateWithLifecycle()
    val recordingElapsedSec by viewModel.recordingElapsedSec.collectAsStateWithLifecycle()
    val audioSyncProgress by viewModel.audioSyncProgress.collectAsStateWithLifecycle()
    val playbackState by viewModel.playbackState.collectAsStateWithLifecycle()
    val refiningDeckSlide by viewModel.refiningDeckSlide.collectAsStateWithLifecycle()
    val offlineSelectedDeck by viewModel.offlineSelectedDeck.collectAsStateWithLifecycle()
    val previewSharedDeck by viewModel.previewSharedDeck.collectAsStateWithLifecycle()

    var currentTab by rememberSaveable { mutableStateOf(MainTab.CREATE) }
    var requestedAiToolSection by remember { mutableStateOf<AiToolSection?>(null) }
    var requestedChatVoiceOrbTrigger by remember { mutableStateOf(0) }
    var pendingSafSource by remember { mutableStateOf<Pair<File, String>?>(null) }
    var completionExportDeckId by remember { mutableStateOf<String?>(null) }
    var completionPreviewTarget by remember { mutableStateOf<Pair<PresentationDeck, ExportFormat>?>(null) }

    // Pre-generation Design Theme + Layout Template Selection Screen state
    var pendingThemeDraft by remember { mutableStateOf<Pair<PendingDeckDraft, Boolean>?>(null) }
    var externalPickedTheme by remember { mutableStateOf<SlideThemeId?>(null) }
    var externalPickedLayout by remember { mutableStateOf<com.example.model.PresentationLayoutTemplate?>(null) }

    // Notification Center & Glass Mood Dialog state
    var hasNotifPermission by remember {
        mutableStateOf(AyzenixNotificationManager.hasNotificationPermission(context))
    }
    var showNotificationCenter by remember { mutableStateOf(false) }
    var showGlassMoodPicker by remember { mutableStateOf(false) }
    var showTopMenu by remember { mutableStateOf(false) }
    var showProfileModal by rememberSaveable { mutableStateOf(false) }
    var showHackerTerminal by rememberSaveable { mutableStateOf(false) }
    var showLogoutConfirm by remember { mutableStateOf(false) }
    var showQuotaHubPortal by rememberSaveable { mutableStateOf(false) }
    var activeConductViolationDialog by remember { mutableStateOf<com.example.security.OwnershipTransferState?>(null) }
    var conductClockTickMs by remember { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(ownershipTransferState.isActive, ownershipTransferState.suspendedUntilMs) {
        while (ownershipTransferState.isActive && ownershipTransferState.suspendedUntilMs > System.currentTimeMillis()) {
            conductClockTickMs = System.currentTimeMillis()
            kotlinx.coroutines.delay(1_000L)
        }
        if (ownershipTransferState.isActive) {
            viewModel.refreshConductTransferState()
        }
    }
    val uiPrefs = remember(context) { context.getSharedPreferences(UI_PREFS_NAME, Context.MODE_PRIVATE) }
    var showDeveloperIntro by rememberSaveable {
        mutableStateOf(!uiPrefs.getBoolean("ayzenix_intro_shown", false))
    }
    val markIntroShown: () -> Unit = {
        uiPrefs.edit().putBoolean("ayzenix_intro_shown", true).apply()
        showDeveloperIntro = false
    }
    var showV5TourDialog by rememberSaveable { mutableStateOf(false) }
    var showAppEvolutionDialog by rememberSaveable { mutableStateOf(false) }
    var dismissedUpdateBuildCode by rememberSaveable { mutableStateOf<Long?>(null) }
    var manualUpdateDialogRequested by remember { mutableStateOf(false) }
    val hasAvailableUpdate = remember(adminSettings) {
        adminSettings.isUpdateAvailableFor(BuildConfig.VERSION_CODE)
    }
    val openAppUpdateAction: () -> Unit = {
        if (hasAvailableUpdate) {
            dismissedUpdateBuildCode = null
            manualUpdateDialogRequested = true
        } else {
            scope.launch {
                snackbarHostState.showSnackbar(
                    "FlashMind v${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE}) is up to date!"
                )
            }
        }
    }
    val activeGlassMood = LocalAyzenixGlassMood.current
    val profileInitial = remember(presenterProfile, userDisplayName, userEmail) {
        val raw = presenterProfile?.studentName?.takeIf { it.isNotBlank() }
            ?: userDisplayName.takeIf { it.isNotBlank() }
            ?: userEmail.ifBlank { "A" }
        raw.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "A"
    }

    suspend fun showQuotaAwareMessage(rawMsg: String) {
        val clean = QuotaErrorSanitizer.sanitizeRawMessage(rawMsg) ?: rawMsg
        if (QuotaErrorSanitizer.containsPortalOrQuotaHint(clean)) {
            val result = snackbarHostState.showSnackbar(
                message = clean,
                actionLabel = "Open Website",
                duration = SnackbarDuration.Long
            )
            if (result == SnackbarResult.ActionPerformed) {
                showQuotaHubPortal = true
            }
        } else {
            snackbarHostState.showSnackbar(clean)
        }
    }

    LaunchedEffect(adminSettings.aurixSsoEnabled, adminSettings.aurixSsoDomain, adminSettings.aurixSsoPortalUrl) {
        if (!isGuestPreview) {
            AurixSsoPrefs.cacheServerSsoConfig(
                context = context,
                enabled = adminSettings.aurixSsoEnabled,
                domain = adminSettings.aurixSsoDomain,
                portalUrl = adminSettings.resolvedAurixSsoHttpsUrl()
            )
        }
    }

    LaunchedEffect(currentUserId, isGuestPreview) {
        if (!isGuestPreview) {
            val pendingSso = AurixSsoPrefs.consumePendingSsoSession(context)
            if (pendingSso != null && pendingSso.handle.isNotBlank()) {
                viewModel.bindAurixSsoIdentity(
                    aurixHandle = pendingSso.handle,
                    aurixWorkspace = pendingSso.workspace
                )
            }
        }
    }

    LaunchedEffect(presenterProfile, userDisplayName, userEmail, isGuestPreview) {
        if (isGuestPreview) return@LaunchedEffect
        val profile = presenterProfile ?: return@LaunchedEffect
        val cloudList = buildList {
            addAll(AurixAccountCodec.decodeList(profile.aurixAccountsBackup))
            val boundAurixId = profile.aurixSsoId.trim()
            if (boundAurixId.isNotBlank()) {
                add(
                    SavedAurixAccount(
                        aurixId = boundAurixId,
                        displayName = profile.studentName.ifBlank { userDisplayName },
                        workspace = profile.aurixWorkspace.ifBlank { "AURIX Core" },
                        linkedEmail = userEmail,
                        rollNumber = profile.rollNumber
                    )
                )
            }
        }
        val merged = if (cloudList.isNotEmpty()) {
            AurixSsoPrefs.mergeAndSaveAccounts(context, cloudList)
        } else {
            AurixSsoPrefs.loadSavedAccounts(context)
        }
        val encodedMerged = AurixAccountCodec.encodeList(merged).take(4000)
        if (encodedMerged.isNotBlank() && encodedMerged != profile.aurixAccountsBackup) {
            viewModel.syncAurixAccountsBackup(encodedMerged)
        }
    }

    LaunchedEffect(incomingDeepLinkUri) {
        val uri = incomingDeepLinkUri ?: return@LaunchedEffect
        if (DeepLinkValidator.isQuotaHubDeepLink(uri)) {
            showQuotaHubPortal = true
        } else {
            val joinCode = DeepLinkValidator.extractClassroomJoinCode(uri)
            if (joinCode != null) {
                currentTab = MainTab.DECKS
                snackbarHostState.showSnackbar("Join Code detected: $joinCode — open Classroom Join on Decks tab.")
            }
        }
        onConsumeDeepLinkUri()
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotifPermission = granted
        if (granted) {
            AyzenixNotificationManager.notifyCustomAlert(
                context = context,
                title = "FlashMind Alerts Enabled",
                message = "You will now receive notifications here when slides finish generating, export to PPTX/PDF, or get approved."
            )
        } else {
            scope.launch {
                snackbarHostState.showSnackbar("Notification permission denied. Enable it anytime from Notification Center or Settings.")
            }
        }
    }

    LaunchedEffect(currentUserId, showDeveloperIntro) {
        if (!showDeveloperIntro &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !AyzenixNotificationManager.hasNotificationPermission(context)
        ) {
            kotlinx.coroutines.delay(900L)
            runCatching {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    val safPptxLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument(PptxExporter.MIME_PPTX)
    ) { destUri ->
        val pending = pendingSafSource
        pendingSafSource = null
        if (destUri != null && pending != null) {
            viewModel.saveExportedFileToSafUri(pending.first, destUri, pending.second)
        }
    }

    val safPdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument(PptxExporter.MIME_PDF)
    ) { destUri ->
        val pending = pendingSafSource
        pendingSafSource = null
        if (destUri != null && pending != null) {
            viewModel.saveExportedFileToSafUri(pending.first, destUri, pending.second)
        }
    }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is MainEvent.ShowMessage -> {
                    showQuotaAwareMessage(event.message)
                }
                is MainEvent.OpenDeckViewer -> {
                    viewModel.selectDeck(event.deckId)
                }
                is MainEvent.PromptExportChoiceOnCompletion -> {
                    completionExportDeckId = event.deckId
                }
                is MainEvent.OwnershipTransferredForConduct -> {
                    activeConductViolationDialog = event.state
                    showHackerTerminal = false
                    snackbarHostState.showSnackbar(
                        "48h Sabak Lock: Full ownership transferred to ${event.state.actingOwnerName}!"
                    )
                }
                is MainEvent.SharePptx -> {
                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                        type = PptxExporter.MIME_PPTX
                        putExtra(Intent.EXTRA_STREAM, event.uri)
                        putExtra(Intent.EXTRA_SUBJECT, event.fileName)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    runCatching {
                        context.startActivity(Intent.createChooser(shareIntent, "Share or Open ${event.fileName}"))
                    }.onFailure {
                        scope.launch { snackbarHostState.showSnackbar("No compatible app found to open ${event.fileName}.") }
                    }
                }
                is MainEvent.SharePdf -> {
                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                        type = PptxExporter.MIME_PDF
                        putExtra(Intent.EXTRA_STREAM, event.uri)
                        putExtra(Intent.EXTRA_SUBJECT, event.fileName)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    runCatching {
                        context.startActivity(Intent.createChooser(shareIntent, "Share or Open ${event.fileName}"))
                    }.onFailure {
                        scope.launch { snackbarHostState.showSnackbar("No compatible app found to open ${event.fileName}.") }
                    }
                }
                is MainEvent.RequestSafSave -> {
                    pendingSafSource = event.sourceFile to event.suggestedFileName
                    val launched = runCatching {
                        if (event.mimeType == PptxExporter.MIME_PDF) {
                            safPdfLauncher.launch(event.suggestedFileName)
                        } else {
                            safPptxLauncher.launch(event.suggestedFileName)
                        }
                    }
                    if (launched.isFailure) {
                        pendingSafSource = null
                        scope.launch { snackbarHostState.showSnackbar("File picker is unavailable on this device.") }
                    }
                }
                is MainEvent.ShareImage -> {
                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "image/png"
                        putExtra(Intent.EXTRA_STREAM, event.uri)
                        putExtra(Intent.EXTRA_SUBJECT, event.fileName)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    runCatching {
                        context.startActivity(Intent.createChooser(shareIntent, "Share QR Card ${event.fileName}"))
                    }.onFailure {
                        scope.launch { snackbarHostState.showSnackbar("No compatible app found to share ${event.fileName}.") }
                    }
                }
            }
        }
    }

    // Resolve active deck with stable remember-keyed Firestore listener
    val myDecksList = (myDecksState as? UiState.Success)?.data.orEmpty()
    val decksById = remember(myDecksList) { myDecksList.associateBy { it.id } }
    val liveDeckFlow = remember(activeDeckId) {
        val id = activeDeckId
        if (id.isNullOrBlank()) kotlinx.coroutines.flow.flowOf(null) else viewModel.observeLiveDeck(id)
    }
    val localLiveDeck by liveDeckFlow.collectAsStateWithLifecycle(initialValue = null)

    val activeDeck = remember(activeDeckId, localLiveDeck, myDecksList, offlineSelectedDeck, previewSharedDeck) {
        val id = activeDeckId ?: return@remember null
        localLiveDeck
            ?: myDecksList.firstOrNull { it.id == id }
            ?: offlineSelectedDeck?.takeIf { it.id == id }
            ?: previewSharedDeck?.takeIf { it.id == id }
    }
    val activeDraftDeck = remember(myDecksList, presentationDraft) {
        val linkedId = presentationDraft?.activeDraftDeckId.orEmpty()
        if (linkedId.isNotBlank()) {
            myDecksList.firstOrNull { it.id == linkedId && it.resolvedStatus() == DeckStatus.DRAFT }
                ?: myDecksList.firstOrNull { it.resolvedStatus() == DeckStatus.DRAFT }
        } else {
            myDecksList.firstOrNull { it.resolvedStatus() == DeckStatus.DRAFT }
        }
    }

    // Global PPTX/PDF generation progress dialog overlays every screen & chooser
    ExportProgressOverlay(exportProgress = exportProgress)

    if (generationState is GenerationUiState.Generating) {
        val genState = generationState as GenerationUiState.Generating
        AyzenixDhakarLoadingOverlay(
            statusLine = genState.stageMessage.ifBlank { "Generating Presentation Matrix (${genState.completedSteps}/${genState.totalSteps})..." },
            subStatusLine = "Building holographic 16:9 slides & AI imagery"
        )
    }

    if (showQuotaHubPortal) {
        AyzenixQuotaPortalDialog(
            onDismiss = { showQuotaHubPortal = false },
            onSwitchToFlashLite = {
                scope.launch {
                    snackbarHostState.showSnackbar("Select Flash-Lite 3.5 in the AI Engine selector on Create tab.")
                }
            },
            onSwitchToAutoLadder = {
                scope.launch {
                    snackbarHostState.showSnackbar("Auto-Failover Ladder active across 4 FlashMind models.")
                }
            }
        )
    }

    if (showDeveloperIntro) {
        DeveloperIntroDialog(
            onDismiss = { markIntroShown() },
            onSkip = { markIntroShown() },
            onOpenSupport = {
                markIntroShown()
                requestedAiToolSection = AiToolSection.SUPPORT_FEEDBACK
                currentTab = MainTab.AI_STUDIO
            }
        )
    }

    if (showV5TourDialog) {
        AyzenixV5TourDialog(
            onDismiss = { showV5TourDialog = false },
            onOpenDeveloperIntro = { showDeveloperIntro = true },
            onOpenAppEvolution = { showAppEvolutionDialog = true },
            onOpenBluePulse = {
                requestedAiToolSection = AiToolSection.CHAT
                requestedChatVoiceOrbTrigger += 1
                currentTab = MainTab.AI_STUDIO
            }
        )
    }

    if (showAppEvolutionDialog) {
        AppEvolutionTimelineDialog(
            onDismiss = { showAppEvolutionDialog = false },
            onOpenBluePulse = {
                showAppEvolutionDialog = false
                requestedAiToolSection = AiToolSection.CHAT
                requestedChatVoiceOrbTrigger += 1
                currentTab = MainTab.AI_STUDIO
            }
        )
    }

    val shouldShowAutoUpdateDialog = !isGuestPreview &&
        hasAvailableUpdate &&
        dismissedUpdateBuildCode != adminSettings.latestVersionCode &&
        !showHackerTerminal
    if ((manualUpdateDialogRequested && hasAvailableUpdate) || shouldShowAutoUpdateDialog) {
        AyzenixUpdateAvailableDialog(
            adminSettings = adminSettings,
            isOwner = userRole.isOwner,
            onDismiss = {
                manualUpdateDialogRequested = false
                dismissedUpdateBuildCode = adminSettings.latestVersionCode
            },
            onLaunchStarted = {
                manualUpdateDialogRequested = false
                dismissedUpdateBuildCode = adminSettings.latestVersionCode
            }
        )
    }

    if (showGlassMoodPicker) {
        GlassMoodPickerDialog(
            selectedMood = activeGlassMood,
            reduceMotion = reduceMotionBackdrop,
            onToggleReduceMotion = onToggleReduceMotion,
            onSelectMood = { mood ->
                onSelectGlassMood(mood)
                showGlassMoodPicker = false
            },
            onDismiss = { showGlassMoodPicker = false }
        )
    }

    if (showNotificationCenter) {
        NotificationCenterDialog(
            hasPermission = hasNotifPermission,
            onRequestPermission = {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    runCatching {
                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                }
            },
            onSendNotification = { title, message ->
                viewModel.sendPanelNotification(title, message)
            },
            onDismiss = { showNotificationCenter = false }
        )
    }

    if (showLogoutConfirm) {
        LogoutConfirmationDialog(
            userEmail = userEmail,
            onConfirmLogout = {
                showLogoutConfirm = false
                showProfileModal = false
                HardenedAuthVault.clearActiveSession(context)
                if (isGuestPreview) {
                    onExitPreviewMode()
                } else {
                    signOutUser(credentialManager, scope) {
                        onExitPreviewMode()
                    }
                }
            },
            onDismiss = { showLogoutConfirm = false }
        )
    }

    if (showTopMenu) {
        V30WorkspaceCommandSheet(
            activeMood = activeGlassMood,
            isOwner = userRole.isOwner,
            isGuestPreview = isGuestPreview,
            hasNotifPermission = hasNotifPermission,
            userLabel = presenterProfile?.studentName?.ifBlank { null }
                ?: userDisplayName.ifBlank { userEmail.substringBefore("@").ifBlank { "Student" } },
            onDismiss = { showTopMenu = false },
            onOpenHackerAdmin = {
                showTopMenu = false
                currentTab = MainTab.ADMIN
            },
            onOpenHackerTerminal = {
                showTopMenu = false
                showHackerTerminal = true
            },
            onOpenProfile = {
                showTopMenu = false
                showProfileModal = true
            },
            onOpenGlassMood = {
                showTopMenu = false
                showGlassMoodPicker = true
            },
            onOpenNotifications = {
                showTopMenu = false
                showNotificationCenter = true
            },
            onOpenSupport = {
                showTopMenu = false
                requestedAiToolSection = AiToolSection.SUPPORT_FEEDBACK
                currentTab = MainTab.AI_STUDIO
            },
            onOpenBluePulse = {
                showTopMenu = false
                requestedAiToolSection = AiToolSection.CHAT
                requestedChatVoiceOrbTrigger += 1
                currentTab = MainTab.AI_STUDIO
            },
            onOpenEvolution = {
                showTopMenu = false
                showAppEvolutionDialog = true
            },
            onOpenWhatsNew = {
                showTopMenu = false
                showV5TourDialog = true
            },
            onOpenQuotaPortal = {
                showTopMenu = false
                showQuotaHubPortal = true
            },
            onOpenDeveloperIntro = {
                showTopMenu = false
                showDeveloperIntro = true
            },
            onSignOut = {
                showTopMenu = false
                if (isGuestPreview) {
                    onExitPreviewMode()
                } else {
                    showLogoutConfirm = true
                }
            }
        )
    }

    // Route 1: Dedicated Design Theme & Layout Template Selection Screen before generating
    pendingThemeDraft?.let { (draft, startGenerateOnConfirm) ->
        ThemeSelectionScreen(
            topic = draft.topic,
            studentName = draft.studentName,
            rollNumber = draft.rollNumber,
            course = draft.course,
            institution = draft.institution,
            slideCount = draft.slideCount,
            initialTheme = draft.theme,
            initialLayoutTemplate = draft.layoutTemplate,
            isGenerateActionPending = startGenerateOnConfirm,
            onBack = { pendingThemeDraft = null },
            onConfirmTheme = { chosenTheme, chosenLayout ->
                pendingThemeDraft = null
                externalPickedTheme = chosenTheme
                externalPickedLayout = chosenLayout
                if (startGenerateOnConfirm) {
                    viewModel.generatePresentation(
                        topic = draft.topic,
                        studentName = draft.studentName,
                        rollNumber = draft.rollNumber,
                        course = draft.course,
                        institution = draft.institution,
                        slideCount = draft.slideCount,
                        theme = chosenTheme,
                        photoStyle = draft.photoStyle,
                        layoutTemplate = chosenLayout,
                        aiEngine = draft.aiEngine,
                        presentationTone = draft.presentationTone
                    )
                }
            }
        )
        return
    }

    // Route 1.4: Owner-Only High-Tech Hacker Terminal Mode
    if (showHackerTerminal && userRole.isOwner && activeDeck == null) {
        val allDecksAdminState by viewModel.allDecksForAdminState.collectAsStateWithLifecycle()
        val adminsList by viewModel.adminsList.collectAsStateWithLifecycle()
        val allSupportTickets by viewModel.allSupportTickets.collectAsStateWithLifecycle()
        val registeredDeviceCount by viewModel.registeredDeviceCount.collectAsStateWithLifecycle()
        val watchSummaries by viewModel.userWatchSummaries.collectAsStateWithLifecycle()
        val sentinelLogs by viewModel.userActivityLogs.collectAsStateWithLifecycle()

        HackerTerminalScreen(
            userRole = userRole,
            userEmail = userEmail,
            userId = currentUserId,
            adminSettings = adminSettings,
            allDecksState = allDecksAdminState,
            curatedTemplates = curatedTemplates,
            adminsList = adminsList,
            supportTickets = allSupportTickets,
            registeredDeviceCount = registeredDeviceCount,
            onSaveAdminSettings = { settings -> viewModel.saveAdminSettings(settings) },
            onModerateDeck = { id, status, note -> viewModel.moderateDeck(id, status, note) },
            onSendBroadcast = { title, message, audience, priority, joinCode ->
                viewModel.sendOwnerBroadcast(title, message, audience, priority, joinCode)
            },
            onSelectGlassMood = onSelectGlassMood,
            onOpenAdminCenter = {
                showHackerTerminal = false
                currentTab = MainTab.ADMIN
            },
            onBack = { showHackerTerminal = false },
            flaggedUsersCount = watchSummaries.count { it.riskLevel == com.example.model.WatchRiskLevel.FLAGGED },
            unreviewedLogsCount = sentinelLogs.count { !it.reviewedByAdmin },
            onRunAutoBugFix = { viewModel.runAutoBugFix(includeAdminDirectorySync = true) },
            onScanUsersWithAi = { viewModel.scanUsersWithAiSentinel() }
        )
        return
    }

    // Route 1.5: Full Profile & Logout Screen (reachable from TopBar Profile Avatar or Menu)
    if (showProfileModal && activeDeck == null) {
        val profileAutoFixReport by viewModel.autoFixReport.collectAsStateWithLifecycle()
        val profileIsFixing by viewModel.isRunningAutoFix.collectAsStateWithLifecycle()
        ProfileScreen(
            userId = currentUserId,
            userEmail = userEmail,
            userDisplayName = userDisplayName,
            userRole = userRole,
            adminSettings = adminSettings,
            presenterProfile = presenterProfile,
            myDecksState = myDecksState,
            hasNotifPermission = hasNotifPermission,
            onBack = { showProfileModal = false },
            onSaveProfile = { profile -> viewModel.savePresenterProfile(profile) },
            onOpenGlassThemePicker = { showGlassMoodPicker = true },
            onOpenNotificationCenter = { showNotificationCenter = true },
            onOpenSupportDesk = {
                showProfileModal = false
                requestedAiToolSection = AiToolSection.SUPPORT_FEEDBACK
                currentTab = MainTab.AI_STUDIO
            },
            onOpenAdminPanel = if (userRole.hasAdminAccess) {
                {
                    showProfileModal = false
                    currentTab = MainTab.ADMIN
                }
            } else null,
            onOpenHackerTerminal = if (userRole.isOwner) {
                {
                    showProfileModal = false
                    showHackerTerminal = true
                }
            } else null,
            currentAdminRecord = currentAdminRecord,
            onShareIdentityCard = { cardData ->
                viewModel.shareIdentityCardPng(
                    fullName = cardData.fullName,
                    role = cardData.role,
                    idCardNumber = cardData.idCardNumber,
                    email = cardData.email,
                    institution = cardData.institution,
                    department = cardData.department,
                    uid = cardData.uid
                )
            },
            onOpenAppUpdate = openAppUpdateAction,
            autoFixReport = profileAutoFixReport,
            isRunningAutoFix = profileIsFixing,
            onRunAutoBugFix = { viewModel.runAutoBugFix(includeAdminDirectorySync = userRole.isOwner) },
            onRequestLogout = {
                if (isGuestPreview) {
                    showProfileModal = false
                    onExitPreviewMode()
                } else {
                    showLogoutConfirm = true
                }
            }
        )
        return
    }

    // Route 2: Active Deck Viewer
    if (activeDeck != null) {
        val targetSlideIdx = resumeTargetSlide?.takeIf { it.first == activeDeck.id }?.second ?: 0
        LaunchedEffect(activeDeck.id, resumeTargetSlide) {
            if (resumeTargetSlide?.first == activeDeck.id) {
                viewModel.consumeResumeTargetSlide(activeDeck.id)
            }
        }
        DeckViewerScreen(
            deck = activeDeck,
            isAdmin = isAdmin,
            isRegeneratingPhoto = isRegeneratingPhoto,
            isRestylingTheme = isRestylingTheme,
            isExporting = isExporting,
            exportProgress = exportProgress,
            initialSlideIndex = targetSlideIdx,
            isSavingSession = isSavingSessionMetadata,
            snackbarHostState = snackbarHostState,
            recordingSlideIndex = recordingSlideIndex,
            recordingElapsedSec = recordingElapsedSec,
            audioSyncProgress = audioSyncProgress,
            playbackState = playbackState,
            refiningSlideIndex = refiningDeckSlide?.takeIf { it.first == activeDeck.id }?.second,
            onBack = { viewModel.selectDeck(null) },
            onRegeneratePhoto = { idx -> viewModel.regenerateSlidePhoto(activeDeck, idx) },
            onAutoRefineSlide = { idx -> viewModel.autoRefineSlideLayout(activeDeck, idx) },
            onPolishSlideWithAi = { idx, mode -> viewModel.polishSlideWithAi(activeDeck, idx, mode) },
            onUpdateSlide = { idx, slide -> viewModel.updateSlide(activeDeck, idx, slide) },
            onSwitchTheme = { theme -> viewModel.updateDeckTheme(activeDeck, theme) },
            onAiRestyleTheme = { theme -> viewModel.restyleDeckWithAiTheme(activeDeck, theme) },
            onDownloadPptx = { viewModel.downloadDeckAsPptx(activeDeck) },
            onDownloadPdf = { viewModel.downloadDeckAsPdf(activeDeck) },
            onSharePptx = { viewModel.exportDeckToPptx(activeDeck) },
            onSharePdf = { viewModel.exportDeckToPdf(activeDeck) },
            onActiveSlideChanged = { idx ->
                viewModel.saveCurrentPresentationMetadata(
                    deck = activeDeck,
                    slideIndex = idx,
                    editingNote = "Viewing Slide ${idx + 1}",
                    showConfirmation = false
                )
            },
            onSaveSessionToResume = { idx ->
                viewModel.saveCurrentPresentationMetadata(
                    deck = activeDeck,
                    slideIndex = idx,
                    editingNote = "Saved at Slide ${idx + 1}",
                    showConfirmation = true
                )
            },
            onStartVoiceRecord = { idx -> viewModel.startSlideVoiceOver(activeDeck, idx) },
            onStopVoiceRecord = { idx -> viewModel.stopAndSaveSlideVoiceOver(activeDeck, idx) },
            onDeleteVoiceOver = { idx -> viewModel.deleteSlideVoiceOver(activeDeck, idx) },
            onGenerateSyncedAudio = { viewModel.generateSynchronizedPresentationAudio(activeDeck) },
            onPlayDeckSyncedAudio = { startIdx, src ->
                viewModel.playPresentationAudio(activeDeck, startIdx, src, continuousDeckMode = true)
            },
            onPlaySingleSlideAudio = { idx, src ->
                viewModel.playPresentationAudio(activeDeck, idx, src, continuousDeckMode = false)
            },
            onToggleAudioPause = { idx -> viewModel.togglePlaybackPause(activeDeck, idx) },
            onSeekAudioTo = { posMs -> viewModel.seekPlaybackTo(posMs) },
            onSwitchAudioSource = { src, idx -> viewModel.switchPlaybackSource(activeDeck, src, idx) },
            onStopAudioPlayback = { viewModel.stopDeckAudioPlayback() },
            onResumeDraft = if (activeDeck.resolvedStatus() == DeckStatus.DRAFT) {
                {
                    viewModel.resumeDraftGeneration(activeDeck)
                    viewModel.selectDeck(null)
                    currentTab = MainTab.CREATE
                }
            } else null
        )
        val completionDeck = completionExportDeckId?.let { cid ->
            if (activeDeck.id == cid) activeDeck else myDecksList.firstOrNull { it.id == cid }
        }
        if (completionDeck != null) {
            CompletionExportChooserDialog(
                deck = completionDeck,
                isExporting = isExporting,
                onDismiss = { completionExportDeckId = null },
                onPreviewSlides = { chosenFmt ->
                    completionPreviewTarget = completionDeck to chosenFmt
                },
                onDownloadFormat = { chosenFmt ->
                    if (chosenFmt == ExportFormat.PDF) {
                        viewModel.downloadDeckAsPdf(completionDeck)
                    } else {
                        viewModel.downloadDeckAsPptx(completionDeck)
                    }
                },
                onShareFormat = { chosenFmt ->
                    if (chosenFmt == ExportFormat.PDF) {
                        viewModel.exportDeckToPdf(completionDeck)
                    } else {
                        viewModel.exportDeckToPptx(completionDeck)
                    }
                }
            )
        }
        completionPreviewTarget?.let { (previewDeck, initialFmt) ->
            val livePreviewDeck = if (activeDeck.id == previewDeck.id) {
                activeDeck
            } else {
                myDecksList.firstOrNull { it.id == previewDeck.id } ?: previewDeck
            }
            SlideExportPreviewDialog(
                deck = livePreviewDeck,
                initialFormat = initialFmt,
                isExporting = isExporting,
                canEditSlide = !(!isAdmin && (livePreviewDeck.resolvedStatus() == DeckStatus.APPROVED || livePreviewDeck.resolvedStatus() == DeckStatus.FEATURED)),
                refiningSlideIndex = refiningDeckSlide?.takeIf { it.first == livePreviewDeck.id }?.second,
                onAutoRefineSlide = { idx -> viewModel.autoRefineSlideLayout(livePreviewDeck, idx) },
                onDismiss = { completionPreviewTarget = null },
                onConfirmDownload = { chosenFmt ->
                    if (chosenFmt == ExportFormat.PDF) viewModel.downloadDeckAsPdf(livePreviewDeck)
                    else viewModel.downloadDeckAsPptx(livePreviewDeck)
                },
                onShareExport = { chosenFmt ->
                    if (chosenFmt == ExportFormat.PDF) viewModel.exportDeckToPdf(livePreviewDeck)
                    else viewModel.exportDeckToPptx(livePreviewDeck)
                }
            )
        }
        return
    }

    AyzenixAmbientBackdrop(modifier = Modifier.fillMaxSize()) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useNavigationRail = maxWidth >= 600.dp

            Scaffold(
                snackbarHost = { SnackbarHost(snackbarHostState) },
                contentWindowInsets = WindowInsets.navigationBars,
                containerColor = Color.Transparent,
                topBar = {
                    val activeTabSubtitle = when (currentTab) {
                        MainTab.LINUX -> "AndroNix Linux"
                        MainTab.CREATE -> "Launchpad"
                        MainTab.DECKS -> "Library"
                        MainTab.HISTORY -> "Archive"
                        MainTab.AI_STUDIO -> "AI Hub"
                        MainTab.ADMIN -> if (userRole.isOwner) "Root" else if (userRole.hasAdminAccess) "Admin" else "Account"
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        activeGlassMood.backdropBaseStart.copy(alpha = 0.94f),
                                        activeGlassMood.backdropBaseStart.copy(alpha = 0.65f),
                                        Color.Transparent
                                    )
                                )
                            )
                            .statusBarsPadding()
                            .padding(top = 10.dp, start = 18.dp, end = 14.dp, bottom = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            com.example.ui.components.AyzenixAnimatedLogo(
                                size = 36.dp,
                                coreAccentOverride = activeGlassMood.accentPrimary,
                                secondaryAccentOverride = activeGlassMood.accentSecondary,
                                contentDescription = "FlashMind logo"
                            )
                            Column {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    AyzenixLogoWordmark(
                                        style = MaterialTheme.typography.titleLarge,
                                        brandName = adminSettings.brandName.ifBlank { "FlashMind" }
                                    )
                                    Surface(
                                        color = Color.White.copy(alpha = 0.06f),
                                        shape = CircleShape,
                                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f))
                                    ) {
                                        Text(
                                            text = activeTabSubtitle.uppercase(),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = activeGlassMood.accentSecondary,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = adminSettings.brandTagline.ifBlank { "Beyond Limits. Built in a Flash." },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondaryDark,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Surface(
                                onClick = {
                                    requestedAiToolSection = AiToolSection.CHAT
                                    requestedChatVoiceOrbTrigger += 1
                                    currentTab = MainTab.AI_STUDIO
                                },
                                color = activeGlassMood.accentPrimary.copy(alpha = 0.14f),
                                shape = CircleShape,
                                border = BorderStroke(1.dp, activeGlassMood.accentPrimary.copy(alpha = 0.36f)),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("topbar_blue_pulse_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.GraphicEq,
                                        contentDescription = "Blue Pulse Voice AI",
                                        tint = activeGlassMood.accentPrimary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = "Voice",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }

                            IconButton(
                                onClick = { showProfileModal = true },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("topbar_profile_button")
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (userRole.isOwner) HackerMatrixDeep else activeGlassMood.glassElevatedTint
                                        )
                                        .border(
                                            width = 1.5.dp,
                                            color = if (userRole.isOwner) HackerMatrixGreen else activeGlassMood.accentPrimary.copy(alpha = 0.72f),
                                            shape = CircleShape
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (userRole.isOwner) {
                                        Icon(
                                            imageVector = Icons.Rounded.Terminal,
                                            contentDescription = "HACKER ROLE Owner Profile",
                                            tint = HackerMatrixGreen,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    } else {
                                        Text(
                                            text = profileInitial,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }

                            IconButton(
                                onClick = { showTopMenu = true },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("topbar_workspace_menu_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.MoreVert,
                                    contentDescription = "Workspace & Account Menu",
                                    tint = Color.White
                                )
                            }
                        }
                    }
                },
                bottomBar = {
                    if (!useNavigationRail) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .windowInsetsPadding(WindowInsets.navigationBars)
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = activeGlassMood.glassElevatedTint.copy(alpha = 0.96f),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                                shadowElevation = 18.dp,
                                tonalElevation = 0.dp
                            ) {
                                Row(
                                    modifier = Modifier
                                        .horizontalScroll(rememberScrollState())
                                        .padding(horizontal = 8.dp, vertical = 6.dp),
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    MainTab.entries.forEach { tab ->
                                        val selected = currentTab == tab
                                        val tabLabel = when {
                                            tab == MainTab.ADMIN && userRole.isOwner -> "Hacker"
                                            tab == MainTab.ADMIN && !userRole.hasAdminAccess -> "Profile"
                                            else -> tab.label
                                        }
                                        val tabIcon = when {
                                            tab == MainTab.ADMIN && userRole.isOwner -> Icons.Rounded.Terminal
                                            tab == MainTab.ADMIN && !userRole.hasAdminAccess -> Icons.Rounded.Person
                                            selected -> tab.selectedIcon
                                            else -> tab.unselectedIcon
                                        }
                                        val activeTabAccent = if (tab == MainTab.ADMIN && userRole.isOwner) {
                                            HackerMatrixGreen
                                        } else {
                                            activeGlassMood.accentPrimary
                                        }
                                        Surface(
                                            onClick = {
                                                if (currentTab != tab) {
                                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    currentTab = tab
                                                }
                                            },
                                            shape = CircleShape,
                                            color = if (selected) activeTabAccent else Color.Transparent,
                                            modifier = Modifier
                                                .height(48.dp)
                                                .testTag(tab.tag)
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(
                                                    horizontal = if (selected) 16.dp else 13.dp,
                                                    vertical = 10.dp
                                                ),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Icon(
                                                    imageVector = tabIcon,
                                                    contentDescription = tabLabel,
                                                    tint = if (selected) CyberVoid else TextSecondaryDark,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                                if (selected) {
                                                    Text(
                                                        text = tabLabel,
                                                        style = MaterialTheme.typography.labelLarge,
                                                        color = CyberVoid,
                                                        fontWeight = FontWeight.ExtraBold,
                                                        maxLines = 1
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
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (useNavigationRail) {
                        NavigationRail(containerColor = activeGlassMood.glassChromeTint) {
                            Spacer(modifier = Modifier.weight(0.1f))
                            MainTab.entries.forEach { tab ->
                                val selected = currentTab == tab
                                val tabLabel = when {
                                    tab == MainTab.ADMIN && userRole.isOwner -> "Hacker"
                                    tab == MainTab.ADMIN && !userRole.hasAdminAccess -> "Profile"
                                    else -> tab.label
                                }
                                val tabIcon = when {
                                    tab == MainTab.ADMIN && userRole.isOwner -> Icons.Rounded.Terminal
                                    tab == MainTab.ADMIN && !userRole.hasAdminAccess -> Icons.Rounded.Person
                                    selected -> tab.selectedIcon
                                    else -> tab.unselectedIcon
                                }
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = {
                                        if (currentTab != tab) {
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            currentTab = tab
                                        }
                                    },
                                    icon = {
                                        Icon(
                                            imageVector = tabIcon,
                                            contentDescription = tabLabel
                                        )
                                    },
                                    label = { Text(tabLabel) },
                                    colors = NavigationRailItemDefaults.colors(
                                        selectedIconColor = activeGlassMood.accentPrimary,
                                        selectedTextColor = activeGlassMood.accentPrimary,
                                        indicatorColor = activeGlassMood.accentPrimary.copy(alpha = 0.20f),
                                        unselectedIconColor = TextSecondaryDark,
                                        unselectedTextColor = TextSecondaryDark
                                    ),
                                    modifier = Modifier.testTag(tab.tag)
                                )
                            }
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }

                    Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                        AnimatedContent(
                            targetState = currentTab,
                            transitionSpec = {
                                (fadeIn(tween(170)) + slideInVertically(tween(190)) { it / 36 })
                                    .togetherWith(fadeOut(tween(120)))
                            },
                            label = "main_tab_transition"
                        ) { targetTab ->
                            when (targetTab) {
                                MainTab.LINUX -> {
                                    LinuxTerminalPanel(
                                        onShowMessage = { msg ->
                                            scope.launch { snackbarHostState.showSnackbar(msg) }
                                        }
                                    )
                                }
                                MainTab.CREATE -> CreateDeckScreen(
                            adminSettings = adminSettings,
                            presenterProfile = presenterProfile,
                            curatedTemplates = curatedTemplates,
                            generationState = generationState,
                            defaultDisplayName = userDisplayName,
                            externalSelectedTheme = externalPickedTheme,
                            onConsumeExternalTheme = { externalPickedTheme = null },
                            externalSelectedLayout = externalPickedLayout,
                            onConsumeExternalLayout = { externalPickedLayout = null },
                            onOpenThemeSelector = { draft, generateAfter ->
                                pendingThemeDraft = draft to generateAfter
                            },
                            onGenerateClick = { topic, name, roll, course, inst, count, theme, photoStyle, layoutTemplate, engine, tone ->
                                viewModel.generatePresentation(
                                    topic = topic,
                                    studentName = name,
                                    rollNumber = roll,
                                    course = course,
                                    institution = inst,
                                    slideCount = count,
                                    theme = theme,
                                    photoStyle = photoStyle,
                                    layoutTemplate = layoutTemplate,
                                    aiEngine = engine,
                                    presentationTone = tone
                                )
                            },
                            onDismissError = { viewModel.resetGenerationError() },
                            prefillTopic = prefillTopic,
                            onConsumePrefillTopic = { viewModel.consumePrefillTopic() },
                            presentationDraft = presentationDraft,
                            activeDraftDeck = activeDraftDeck,
                            autoSaveState = autoSaveState,
                            onDraftFieldsChanged = { topic, name, roll, course, inst, count, theme, photoStyle ->
                                viewModel.onWorkingFormDraftChanged(
                                    topic = topic,
                                    studentName = name,
                                    rollNumber = roll,
                                    course = course,
                                    institution = inst,
                                    slideCount = count,
                                    theme = theme,
                                    photoStyle = photoStyle
                                )
                            },
                            onSaveDraftNow = { topic, name, roll, course, inst, count, theme, photoStyle ->
                                viewModel.saveDraftNow(
                                    topic = topic,
                                    studentName = name,
                                    rollNumber = roll,
                                    course = course,
                                    institution = inst,
                                    slideCount = count,
                                    theme = theme,
                                    photoStyle = photoStyle
                                )
                            },
                            onResumeDraftDeck = { deck -> viewModel.resumeDraftGeneration(deck) },
                            onOpenDraftDeck = { deck -> viewModel.selectDeck(deck.id) },
                            onDiscardDraft = { draftDeckId -> viewModel.discardDraftBackup(draftDeckId) },
                            resumeSession = resumeSession,
                            onResumeSessionClick = { session -> viewModel.resumeEditingFromSession(session) },
                            onClearResumeSession = { viewModel.clearResumeSession() },
                            onOpenOnlineStudy = {
                                requestedAiToolSection = AiToolSection.ONLINE_STUDY
                                currentTab = MainTab.AI_STUDIO
                            },
                            onOpenSupportDesk = {
                                requestedAiToolSection = AiToolSection.SUPPORT_FEEDBACK
                                currentTab = MainTab.AI_STUDIO
                            },
                            onOpenAiStudio = {
                                requestedAiToolSection = AiToolSection.CHAT
                                currentTab = MainTab.AI_STUDIO
                            },
                            onOpenMyDecks = {
                                currentTab = MainTab.DECKS
                            },
                            onOpenAppEvolution = {
                                showAppEvolutionDialog = true
                            },
                            totalDecksCount = myDecksList.size,
                            totalSlidesCount = myDecksList.sumOf { it.slides.size },
                            onSelectGlassMood = onSelectGlassMood,
                            userRole = userRole,
                            onOpenHackerCommand = { currentTab = MainTab.ADMIN }
                        )
                        MainTab.DECKS -> MyDecksScreen(
                            decksState = myDecksState,
                            isExporting = isExporting,
                            onOpenDeck = { deck -> viewModel.selectDeck(deck.id) },
                            onDownloadPptx = { deck -> viewModel.downloadDeckAsPptx(deck) },
                            onDownloadPdf = { deck -> viewModel.downloadDeckAsPdf(deck) },
                            onSharePptx = { deck -> viewModel.exportDeckToPptx(deck) },
                            onDeleteDeck = { id -> viewModel.deleteDeck(id) },
                            onCreateNewClick = { currentTab = MainTab.CREATE },
                            onResumeDraft = { deck ->
                                viewModel.resumeDraftGeneration(deck)
                                currentTab = MainTab.CREATE
                            },
                            isAdmin = isAdmin,
                            refiningDeckSlide = refiningDeckSlide,
                            onAutoRefineSlide = { deck, idx -> viewModel.autoRefineSlideLayout(deck, idx) }
                        )
                        MainTab.HISTORY -> {
                            val projectHistory by viewModel.projectHistory.collectAsStateWithLifecycle()
                            HistoryScreen(
                                historyEntries = projectHistory,
                                decksById = decksById,
                                onOpenDeck = { deck -> viewModel.selectDeck(deck.id) },
                                onOpenHistoryEntry = { entry -> viewModel.openHistoryDeck(entry) },
                                onReExportEntry = { entry, format -> viewModel.reExportHistoryEntry(entry, format) },
                                onReuseTopic = { topic ->
                                    viewModel.requestPrefillTopic(topic)
                                    currentTab = MainTab.CREATE
                                },
                                onDeleteHistoryEntry = { id, thumb -> viewModel.deleteHistoryEntry(id, thumb) },
                                onClearHistory = { viewModel.clearProjectHistory() },
                                onCreateNewClick = { currentTab = MainTab.CREATE }
                            )
                        }
                        MainTab.AI_STUDIO -> {
                            val aiToolsViewModel: AiToolsViewModel = viewModel(
                                key = "ai_tools_$currentUserId",
                                factory = AiToolsViewModel.provideFactory()
                            )
                            LaunchedEffect(aiToolsViewModel) {
                                aiToolsViewModel.events.collect { event ->
                                    when (event) {
                                        is AiToolsEvent.ShowMessage -> showQuotaAwareMessage(event.message)
                                        is AiToolsEvent.ShareImageUri -> {
                                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                                type = "image/png"
                                                putExtra(Intent.EXTRA_STREAM, event.uri)
                                                putExtra(Intent.EXTRA_SUBJECT, event.fileName)
                                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                            }
                                            runCatching {
                                                context.startActivity(Intent.createChooser(shareIntent, "Share ${event.fileName}"))
                                            }.onFailure {
                                                scope.launch { snackbarHostState.showSnackbar("No compatible app found to share ${event.fileName}.") }
                                            }
                                        }
                                        is AiToolsEvent.ExecuteCopilotCommand -> {
                                            val dec = event.decision
                                            when (dec.action) {
                                                BluePulseCopilotAction.CREATE_DECK -> {
                                                    viewModel.generateDeckDirectFromPrompt(dec.deckTopic, dec.slideCount, dec.themeHint)
                                                    scope.launch { snackbarHostState.showSnackbar("Blue Pulse: Generating '${dec.deckTopic}'...") }
                                                }
                                                BluePulseCopilotAction.OPEN_TAB -> {
                                                    when (dec.targetKey) {
                                                        "CREATE" -> currentTab = MainTab.CREATE
                                                        "DECKS" -> currentTab = MainTab.DECKS
                                                        "HISTORY" -> currentTab = MainTab.HISTORY
                                                        "AI_STUDIO" -> {
                                                            requestedAiToolSection = null
                                                            currentTab = MainTab.AI_STUDIO
                                                        }
                                                        "ADMIN" -> currentTab = MainTab.ADMIN
                                                    }
                                                    scope.launch { snackbarHostState.showSnackbar("Blue Pulse opened ${dec.targetKey} tab.") }
                                                }
                                                BluePulseCopilotAction.OPEN_TOOL -> {
                                                    val section = runCatching { AiToolSection.valueOf(dec.targetKey) }.getOrNull()
                                                        ?: AiToolSection.CHAT
                                                    requestedAiToolSection = section
                                                    if (dec.targetKey == "BLUE_PULSE") {
                                                        requestedChatVoiceOrbTrigger += 1
                                                    }
                                                    currentTab = MainTab.AI_STUDIO
                                                    scope.launch { snackbarHostState.showSnackbar("Blue Pulse opened ${section.label}.") }
                                                }
                                                BluePulseCopilotAction.ANSWER_ONLY -> {}
                                            }
                                        }
                                        is AiToolsEvent.ConductViolationDetected -> {
                                            viewModel.reportConductViolationFromTool(
                                                offendingText = event.offendingText,
                                                sourceFeature = event.sourceFeature
                                            )
                                        }
                                    }
                                }
                            }
                            val studySessions by viewModel.studySessions.collectAsStateWithLifecycle()
                            val activeStudySession by viewModel.activeStudySession.collectAsStateWithLifecycle()
                            val studyDoubts by viewModel.studyDoubts.collectAsStateWithLifecycle()
                            val studyParticipants by viewModel.studyParticipants.collectAsStateWithLifecycle()
                            val activeInAppStudyRoomId by viewModel.activeInAppStudyRoomId.collectAsStateWithLifecycle()
                            val isPublishingStudySession by viewModel.isPublishingStudySession.collectAsStateWithLifecycle()
                            val generatingRecapSessionId by viewModel.generatingRecapSessionId.collectAsStateWithLifecycle()
                            val mySupportTickets by viewModel.mySupportTickets.collectAsStateWithLifecycle()
                            val allSupportTickets by viewModel.allSupportTickets.collectAsStateWithLifecycle()
                            val isSubmittingSupport by viewModel.isSubmittingSupportTicket.collectAsStateWithLifecycle()

                            AiStudioScreen(
                                aiToolsViewModel = aiToolsViewModel,
                                onSendTopicToPpt = { topic ->
                                    viewModel.requestPrefillTopic(topic)
                                    currentTab = MainTab.CREATE
                                },
                                requestedSection = requestedAiToolSection,
                                onConsumeRequestedSection = { requestedAiToolSection = null },
                                openVoiceOrbTrigger = requestedChatVoiceOrbTrigger,
                                currentUserId = currentUserId,
                                isOwner = userRole.isOwner,
                                studySessions = studySessions,
                                activeStudySession = activeStudySession,
                                studyDoubts = studyDoubts,
                                studyParticipants = studyParticipants,
                                activeInAppStudyRoomId = activeInAppStudyRoomId,
                                myDecks = myDecksList,
                                isPublishingStudySession = isPublishingStudySession,
                                onSelectStudySession = viewModel::selectStudySession,
                                onStartLiveStudyClass = viewModel::startLiveStudyClass,
                                onUpdateLiveStudyClass = viewModel::updateLiveStudyClass,
                                onEndLiveStudyClass = viewModel::endLiveStudyClass,
                                onDeleteLiveStudyClass = viewModel::deleteLiveStudyClass,
                                onOpenInAppStudyRoom = viewModel::openInAppStudyRoom,
                                onCloseInAppStudyRoom = viewModel::closeInAppStudyRoom,
                                onUpdateStudyStage = { sid, cam, mic, mode, line, wb, slide ->
                                    viewModel.updateStudyStageState(
                                        sessionId = sid,
                                        cameraLive = cam,
                                        micLive = mic,
                                        liveStageMode = mode,
                                        liveTranscriptLine = line,
                                        whiteboardJson = wb,
                                        liveSlidePayloadJson = slide
                                    )
                                },
                                onPushStudyDeckSlide = viewModel::pushLiveDeckSlideToRoom,
                                onToggleStudyRaiseHand = viewModel::toggleRaiseHandInRoom,
                                onLowerStudentHand = viewModel::lowerStudentHandInRoom,
                                onPostStudyDoubt = viewModel::postStudyDoubt,
                                onAnswerStudyDoubt = viewModel::answerStudyDoubt,
                                generatingRecapSessionId = generatingRecapSessionId,
                                onOpenClassRecapPpt = viewModel::openClassRecapPpt,
                                onGenerateClassRecapPpt = viewModel::generateRecapPptForClass,
                                canManageSupport = userRole.canModerateDecks,
                                adminSettings = adminSettings,
                                mySupportTickets = mySupportTickets,
                                allSupportTickets = allSupportTickets,
                                isSubmittingSupport = isSubmittingSupport,
                                onSubmitSupportTicket = viewModel::submitSupportTicket,
                                onReplyToSupportTicket = viewModel::replyToSupportTicket,
                                onDeleteSupportTicket = viewModel::deleteSupportTicket,
                                onShowMessage = { msg ->
                                    scope.launch { showQuotaAwareMessage(msg) }
                                },
                                onOpenAppEvolution = { showAppEvolutionDialog = true }
                            )
                        }
                        MainTab.ADMIN -> {
                            val adminsList by viewModel.adminsList.collectAsStateWithLifecycle()
                            val adminInvites by viewModel.adminInvites.collectAsStateWithLifecycle()
                            val allDecksAdminState by viewModel.allDecksForAdminState.collectAsStateWithLifecycle()
                            val allSupportTickets by viewModel.allSupportTickets.collectAsStateWithLifecycle()
                            val isSubmittingSupport by viewModel.isSubmittingSupportTicket.collectAsStateWithLifecycle()
                            val allStudentsForAdmin by viewModel.allStudentsForAdmin.collectAsStateWithLifecycle()
                            val allClassroomShares by viewModel.allClassroomSharesForAdmin.collectAsStateWithLifecycle()
                            val registeredDevices by viewModel.registeredDevices.collectAsStateWithLifecycle()
                            val downloadStats by viewModel.downloadStats.collectAsStateWithLifecycle()
                            val downloadEvents by viewModel.downloadEvents.collectAsStateWithLifecycle()
                            val adminStudySessions by viewModel.studySessions.collectAsStateWithLifecycle()
                            val adminBroadcasts by viewModel.broadcasts.collectAsStateWithLifecycle()
                            val userWatchSummaries by viewModel.userWatchSummaries.collectAsStateWithLifecycle()
                            val userActivityLogs by viewModel.userActivityLogs.collectAsStateWithLifecycle()
                            val aiSentinelScanResult by viewModel.aiSentinelScanResult.collectAsStateWithLifecycle()
                            val isScanningAiSentinel by viewModel.isScanningAiSentinel.collectAsStateWithLifecycle()
                            val aiAdminChatReply by viewModel.aiAdminChatReply.collectAsStateWithLifecycle()
                            val isAskingAiAdmin by viewModel.isAskingAiAdmin.collectAsStateWithLifecycle()
                            val autoFixReport by viewModel.autoFixReport.collectAsStateWithLifecycle()
                            val isRunningAutoFix by viewModel.isRunningAutoFix.collectAsStateWithLifecycle()

                            AdminPanelScreen(
                                userRole = userRole,
                                userEmail = userEmail,
                                userId = currentUserId,
                                adminSettings = adminSettings,
                                presenterProfile = presenterProfile,
                                allDecksState = allDecksAdminState,
                                myDecksState = myDecksState,
                                curatedTemplates = curatedTemplates,
                                adminsList = adminsList,
                                adminInvites = adminInvites,
                                isExporting = isExporting,
                                onSaveAdminSettings = { settings -> viewModel.saveAdminSettings(settings) },
                                onSaveCuratedTemplate = { tmpl -> viewModel.saveCuratedTemplate(tmpl) },
                                onDeleteCuratedTemplate = { id -> viewModel.deleteCuratedTemplate(id) },
                                onModerateDeck = { id, status, note -> viewModel.moderateDeck(id, status, note) },
                                onDeleteDeck = { id -> viewModel.deleteDeck(id) },
                                onOpenDeck = { deck -> viewModel.selectDeck(deck.id) },
                                onExportDeck = { deck -> viewModel.exportDeckToPptx(deck) },
                                onSavePresenterProfile = { profile -> viewModel.savePresenterProfile(profile) },
                                onCreateAdminInvite = { email, name, role, customIdCard ->
                                    viewModel.createAdminInvite(email, name, role, customIdCard)
                                },
                                onAppointAdminDirectly = { uid, email, name, role, customIdCard ->
                                    viewModel.appointAdminDirectly(uid, email, name, role, customIdCard)
                                },
                                onRevokeAdmin = { adminUid -> viewModel.revokeAdmin(adminUid) },
                                onDeleteAdminInvite = { inviteId -> viewModel.deleteAdminInvite(inviteId) },
                                supportTickets = allSupportTickets,
                                isSubmittingSupport = isSubmittingSupport,
                                onReplyToSupportTicket = viewModel::replyToSupportTicket,
                                onDeleteSupportTicket = viewModel::deleteSupportTicket,
                                userDisplayName = userDisplayName,
                                hasNotifPermission = hasNotifPermission,
                                onOpenGlassThemePicker = { showGlassMoodPicker = true },
                                onOpenNotificationCenter = { showNotificationCenter = true },
                                onOpenSupportDesk = {
                                    requestedAiToolSection = AiToolSection.SUPPORT_FEEDBACK
                                    currentTab = MainTab.AI_STUDIO
                                },
                                onOpenHackerTerminal = if (userRole.isOwner) {
                                    { showHackerTerminal = true }
                                } else null,
                                currentAdminRecord = currentAdminRecord,
                                onUpdateAdminIdCardNumber = { uid, idCard ->
                                    viewModel.updateAdminIdCardNumber(uid, idCard)
                                },
                                onUpdateInviteIdCardNumber = { inviteId, idCard ->
                                    viewModel.updateInviteIdCardNumber(inviteId, idCard)
                                },
                                onShareIdentityCard = { cardData ->
                                    viewModel.shareIdentityCardPng(
                                        fullName = cardData.fullName,
                                        role = cardData.role,
                                        idCardNumber = cardData.idCardNumber,
                                        email = cardData.email,
                                        institution = cardData.institution,
                                        department = cardData.department,
                                        uid = cardData.uid
                                    )
                                },
                                onSendBroadcast = { title, message, audience, priority, joinCode ->
                                    viewModel.sendOwnerBroadcast(title, message, audience, priority, joinCode)
                                },
                                onOpenAppUpdate = openAppUpdateAction,
                                onRequestLogout = { showLogoutConfirm = true },
                                studentsList = allStudentsForAdmin,
                                classroomShares = allClassroomShares,
                                registeredDevices = registeredDevices,
                                studySessions = adminStudySessions,
                                broadcasts = adminBroadcasts,
                                onSaveStudentProfileAdmin = viewModel::adminUpdateStudentProfile,
                                onDeleteStudentProfileAdmin = viewModel::adminDeleteStudentProfile,
                                onDeleteBroadcast = viewModel::deleteBroadcast,
                                onToggleClassroomShareActive = viewModel::toggleClassroomShareActive,
                                onDeleteClassroomShare = viewModel::deleteClassroomShare,
                                onPreviewClassroomShare = viewModel::openJoinedSharePreview,
                                onSetStudySessionStatus = viewModel::setStudySessionStatus,
                                onDeleteStudySession = viewModel::deleteLiveStudyClass,
                                onDeleteRegisteredDevice = viewModel::deleteRegisteredDevice,
                                userWatchSummaries = userWatchSummaries,
                                userActivityLogs = userActivityLogs,
                                aiSentinelScanResult = aiSentinelScanResult,
                                isScanningAiSentinel = isScanningAiSentinel,
                                aiAdminChatReply = aiAdminChatReply,
                                isAskingAiAdmin = isAskingAiAdmin,
                                autoFixReport = autoFixReport,
                                isRunningAutoFix = isRunningAutoFix,
                                onScanUsersWithAi = viewModel::scanUsersWithAiSentinel,
                                onAskAiAdmin = viewModel::askAiAdmin,
                                onRunAutoBugFix = viewModel::runAutoBugFix,
                                onMarkActivityLogReviewed = { logId -> viewModel.markActivityLogReviewed(logId) },
                                onClearUserAlerts = viewModel::markAllUserLogsReviewed,
                                onAutoProvisionProfile = viewModel::autoProvisionMissingCreatorProfile,
                                onSendSentinelWarning = viewModel::sendSentinelWarningNotice,
                                ownershipTransferState = ownershipTransferState,
                                conductClockTickMs = conductClockTickMs,
                                downloadStats = downloadStats,
                                downloadEvents = downloadEvents,
                                onDeleteDownloadEvent = viewModel::deleteDownloadEvent
                            )
                        }
                            }
                        }
                    }
                }
            }
        }
    }

    activeConductViolationDialog?.let { lockState ->
        AlertDialog(
            onDismissRequest = { activeConductViolationDialog = null },
            containerColor = AyzenixDefaults.dialogContainerColor(),
            titleContentColor = NeonCrimson,
            textContentColor = Color.White,
            icon = {
                Icon(
                    Icons.Rounded.Warning,
                    contentDescription = "Conduct Penalty",
                    tint = NeonCrimson
                )
            },
            title = {
                Text(
                    "48-Hour Ownership Transferred!",
                    fontWeight = FontWeight.ExtraBold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = lockState.reason.ifBlank {
                            "Abusive language / gali detected. Full Root Ownership has been transferred for 2 days (48 hours) as a discipline lesson."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White
                    )
                    Surface(
                        color = NeonCrimson.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, NeonCrimson.copy(alpha = 0.45f))
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "Acting Full Owner: ${lockState.actingOwnerName} (${lockState.actingOwnerEmail})",
                                style = MaterialTheme.typography.labelLarge,
                                color = Color(0xFFFACC15),
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Time Remaining: ${lockState.formattedCountdown(conductClockTickMs)} • Strikes: ${lockState.strikeCount}",
                                style = MaterialTheme.typography.labelMedium,
                                color = NeonCyan
                            )
                        }
                    }
                    Text(
                        text = "Your account has been demoted to Creator (Student) mode until the 48-hour timer ends.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondaryDark
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = { activeConductViolationDialog = null },
                    colors = ButtonDefaults.buttonColors(containerColor = NeonCrimson)
                ) {
                    Text("Understood (Locked 48h)")
                }
            }
        )
    }
}

@Composable
private fun GlassMoodPickerDialog(
    selectedMood: AyzenixGlassMood,
    reduceMotion: Boolean,
    onToggleReduceMotion: (Boolean) -> Unit,
    onSelectMood: (AyzenixGlassMood) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = AyzenixDefaults.dialogContainerColor(),
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Rounded.Palette, contentDescription = null, tint = selectedMood.accentPrimary)
                Text("Animated Glass Theme")
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Choose a live translucent aurora & frosted glass mood for the entire app:",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondaryDark
                )
                Surface(
                    color = Color.White.copy(alpha = 0.06f),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Ultra-Smooth Battery Mode",
                                style = MaterialTheme.typography.labelLarge,
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Static aurora backdrop for max FPS & battery",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondaryDark
                            )
                        }
                        Switch(
                            checked = reduceMotion,
                            onCheckedChange = onToggleReduceMotion,
                            modifier = Modifier.testTag("reduce_motion_backdrop_switch")
                        )
                    }
                }
                AyzenixGlassMood.entries.forEach { mood ->
                    val isSelected = mood == selectedMood
                    Surface(
                        color = if (isSelected) mood.accentPrimary.copy(alpha = 0.18f) else Color.White.copy(alpha = 0.05f),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(
                            width = if (isSelected) 1.5.dp else 1.dp,
                            brush = Brush.linearGradient(
                                listOf(mood.orbPrimary.copy(alpha = 0.85f), mood.orbTertiary.copy(alpha = 0.85f))
                            )
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelectMood(mood) }
                            .testTag("glass_mood_${mood.name.lowercase()}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(
                                        Brush.linearGradient(
                                            listOf(mood.orbPrimary, mood.orbSecondary, mood.orbTertiary)
                                        )
                                    )
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = mood.displayName,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = mood.subtitle,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondaryDark
                                )
                            }
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = "Selected",
                                    tint = mood.accentPrimary
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Done", color = selectedMood.accentPrimary)
            }
        }
    )
}

@Composable
private fun NotificationCenterDialog(
    hasPermission: Boolean,
    onRequestPermission: () -> Unit,
    onSendNotification: (String, String) -> Unit,
    onDismiss: () -> Unit
) {
    var alertTitle by remember { mutableStateOf("FlashMind Presentation Alert") }
    var alertBody by remember { mutableStateOf("Your slides are ready to preview, present, and export as PPTX or PDF.") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = AyzenixDefaults.dialogContainerColor(),
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Rounded.NotificationsActive, contentDescription = null, tint = NeonCyan)
                Text("Notification Panel Alerts")
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Surface(
                    color = if (hasPermission) Color(0xFF064E3B) else Color(0xFF3D0D1D),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = if (hasPermission) {
                                "Active: Real Android system notifications trigger automatically on slide generation, PPTX/PDF download & deck approval."
                            } else {
                                "Permission Required: Allow notifications so FlashMind can alert your Android notification panel."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White
                        )
                        if (!hasPermission) {
                            Button(
                                onClick = onRequestPermission,
                                colors = AyzenixDefaults.crimsonCtaColors(),
                                modifier = Modifier.testTag("grant_notification_permission_button")
                            ) {
                                Text("Enable Notification Permission")
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = alertTitle,
                    onValueChange = { alertTitle = it },
                    label = { Text("Alert Title") },
                    singleLine = true,
                    colors = AyzenixDefaults.cyberTextFieldColors(),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = alertBody,
                    onValueChange = { alertBody = it },
                    label = { Text("Alert Message") },
                    minLines = 2,
                    maxLines = 3,
                    colors = AyzenixDefaults.cyberTextFieldColors(),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSendNotification(alertTitle, alertBody)
                    onDismiss()
                },
                enabled = hasPermission,
                colors = AyzenixDefaults.primaryCtaColors(),
                modifier = Modifier.testTag("test_notification_button")
            ) {
                Icon(Icons.Rounded.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Send to Panel", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            OutlinedButton(
                onClick = onDismiss,
                border = androidx.compose.foundation.BorderStroke(1.dp, CyberBorder)
            ) {
                Text("Close")
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun V30WorkspaceCommandSheet(
    activeMood: AyzenixGlassMood,
    isOwner: Boolean,
    isGuestPreview: Boolean,
    hasNotifPermission: Boolean,
    userLabel: String,
    onDismiss: () -> Unit,
    onOpenHackerAdmin: () -> Unit,
    onOpenHackerTerminal: () -> Unit,
    onOpenProfile: () -> Unit,
    onOpenGlassMood: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenSupport: () -> Unit,
    onOpenBluePulse: () -> Unit,
    onOpenEvolution: () -> Unit,
    onOpenWhatsNew: () -> Unit,
    onOpenQuotaPortal: () -> Unit,
    onOpenDeveloperIntro: () -> Unit,
    onSignOut: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = StudioGraphite,
        contentColor = Color.White,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Workspace Options",
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "$userLabel • FlashMind Studio",
                        style = MaterialTheme.typography.labelSmall,
                        color = activeMood.accentPrimary
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close Menu", tint = Color(0xFF94A3B8))
                }
            }

            if (isOwner) {
                Text(
                    text = "ROOT AUTHORITY",
                    style = MaterialTheme.typography.labelSmall,
                    color = HackerMatrixGreen,
                    fontWeight = FontWeight.ExtraBold
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    WorkspaceGridTile(
                        title = "HACKER ROOT",
                        subtitle = "Admin Command",
                        icon = Icons.Rounded.AdminPanelSettings,
                        accent = HackerMatrixGreen,
                        onClick = onOpenHackerAdmin,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("topbar_hacker_role_item")
                    )
                    WorkspaceGridTile(
                        title = "Terminal Mode",
                        subtitle = "Telemetry Shell",
                        icon = Icons.Rounded.Terminal,
                        accent = HackerMatrixBright,
                        onClick = onOpenHackerTerminal,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("topbar_hacker_terminal_button")
                    )
                }
            }

            Text(
                text = "ACCOUNT & APPEARANCE",
                style = MaterialTheme.typography.labelSmall,
                color = activeMood.accentPrimary,
                fontWeight = FontWeight.Bold
            )
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    WorkspaceGridTile(
                        title = "My Profile",
                        subtitle = "Student ID & Stats",
                        icon = Icons.Rounded.Person,
                        accent = activeMood.accentPrimary,
                        onClick = onOpenProfile,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("topbar_menu_profile_button")
                    )
                    WorkspaceGridTile(
                        title = "Glass Mood",
                        subtitle = activeMood.displayName,
                        icon = Icons.Rounded.Palette,
                        accent = activeMood.orbSecondary,
                        onClick = onOpenGlassMood,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    WorkspaceGridTile(
                        title = "Notifications",
                        subtitle = if (hasNotifPermission) "Alerts Active" else "Enable Alerts",
                        icon = Icons.Rounded.NotificationsActive,
                        accent = if (hasNotifPermission) activeMood.accentPrimary else NeonCrimson,
                        onClick = onOpenNotifications,
                        modifier = Modifier.weight(1f)
                    )
                    WorkspaceGridTile(
                        title = "Support Desk",
                        subtitle = "Help & Feedback",
                        icon = Icons.Rounded.SupportAgent,
                        accent = Color(0xFF10B981),
                        onClick = onOpenSupport,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("topbar_support_button")
                    )
                }
            }

            Text(
                text = "AI ENGINES, EVOLUTION & PORTALS",
                style = MaterialTheme.typography.labelSmall,
                color = activeMood.accentSecondary,
                fontWeight = FontWeight.Bold
            )
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    WorkspaceGridTile(
                        title = "Blue Pulse AI",
                        subtitle = "Voice Chat Tutor",
                        icon = Icons.Rounded.GraphicEq,
                        accent = Color(0xFF00F0FF),
                        onClick = onOpenBluePulse,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("topbar_menu_blue_pulse_button")
                    )
                    WorkspaceGridTile(
                        title = "App Evolution",
                        subtitle = "v1.0 -> v30.0.0",
                        icon = Icons.Rounded.Timeline,
                        accent = activeMood.accentSecondary,
                        onClick = onOpenEvolution,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("topbar_menu_evolution_button")
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    WorkspaceGridTile(
                        title = "What's New v30",
                        subtitle = "Release Highlights",
                        icon = Icons.Rounded.RocketLaunch,
                        accent = Color(0xFFFFE29A),
                        onClick = onOpenWhatsNew,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("topbar_v5_tour_button")
                    )
                    WorkspaceGridTile(
                        title = "Quota Hub",
                        subtitle = "Engine Web Portal",
                        icon = Icons.Rounded.Language,
                        accent = activeMood.accentPrimary,
                        onClick = onOpenQuotaPortal,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("topbar_quota_portal_button")
                    )
                }
                Surface(
                    color = Color.White.copy(alpha = 0.04f),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, activeMood.accentPrimary.copy(alpha = 0.25f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onOpenDeveloperIntro)
                        .testTag("topbar_developer_intro_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Rounded.Code, contentDescription = null, tint = activeMood.accentPrimary, modifier = Modifier.size(18.dp))
                        Text(
                            text = "Developer Intro • Ayush (Class 9th)",
                            style = MaterialTheme.typography.titleSmall,
                            color = Color.White,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, tint = Color(0xFF94A3B8), modifier = Modifier.size(16.dp))
                    }
                }
            }

            HorizontalDivider(color = Color.White.copy(alpha = 0.10f))

            OutlinedButton(
                onClick = onSignOut,
                border = BorderStroke(1.2.dp, NeonCrimson.copy(alpha = 0.65f)),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = NeonCrimson.copy(alpha = 0.10f),
                    contentColor = NeonCrimson
                ),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("sign_out_button")
            ) {
                Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (isGuestPreview) "Exit Preview & Sign In" else "Logout / Sign Out",
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun WorkspaceGridTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = StudioSurface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, StudioHairline),
        modifier = modifier.clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(accent.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFFB4C2DF),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
