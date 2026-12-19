package com.example.ui.screens

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Log
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material.icons.rounded.Login
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import com.example.BuildConfig
import com.example.data.SlideCraftRepository
import com.example.model.PresenterProfile
import com.example.security.ActiveVaultSession
import com.example.security.AurixAccountCodec
import com.example.security.AurixSsoPrefs
import com.example.security.GmailOtpRelay
import com.example.security.GoogleSignInErrorGuidance
import com.example.security.GoogleSignInHelper
import com.example.security.GoogleSignInOutcome
import com.example.security.HardenedAuthVault
import com.example.security.HardenedAuthVaultEngine
import com.example.security.SavedAurixAccount
import com.example.security.SecurityUrlSanitizer
import com.example.ui.components.AurixSsoAccountSheet
import com.example.ui.components.AyzenixAnimatedLogo
import com.example.ui.components.FirstRunAdminClaimDialog
import com.example.ui.components.GmailOtpRelayConfigDialog
import com.example.ui.components.UserRegisterVaultCard
import com.example.ui.components.UserSignInVaultCard
import com.example.ui.theme.AyzenixAmbientBackdrop
import com.example.ui.theme.AyzenixDefaults
import com.example.ui.theme.AyzenixLogoWordmark
import com.example.ui.theme.LocalAyzenixGlassMood
import com.example.ui.theme.MidnightInk
import com.example.util.findActivity
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.Firebase
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

private val registrationSyncScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

@Composable
fun AuthScreen(
    onAuthSuccess: () -> Unit,
    onEnterPreviewMode: () -> Unit = {},
    onEnterAurixLocalMode: (SavedAurixAccount) -> Unit = {},
    onVaultAuthSuccess: (ActiveVaultSession) -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) {
        runCatching { CredentialManager.create(context) }.getOrNull()
    }
    val vaultEngine = remember(context) { HardenedAuthVault.engine(context) }
    val gmailRelay = remember(context) { GmailOtpRelay.engine(context) }

    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var showAddGoogleAccountAction by remember { mutableStateOf(false) }
    var showGmailRelayDialog by rememberSaveable { mutableStateOf(false) }
    var showAdminClaimDialog by rememberSaveable { mutableStateOf(false) }
    var relayUrlState by remember { mutableStateOf(gmailRelay.getRelayWebhookUrl()) }

    val configuredAdminPasscode = remember {
        HardenedAuthVaultEngine.resolveConfiguredAdminSecret(
            runCatching { BuildConfig.FLASHMIND_ADMIN_PASSCODE }.getOrDefault("")
        )
    }
    val showFirstRunAdminClaim = remember(vaultEngine, configuredAdminPasscode) {
        !vaultEngine.hasAdminVault() && configuredAdminPasscode.isBlank()
    }

    // 0 = Unified Sign In (Users + Admin), 1 = Register New ID
    var authMode by rememberSaveable { mutableIntStateOf(0) }
    var fullName by rememberSaveable { mutableStateOf("") }
    var rollNumber by rememberSaveable { mutableStateOf("") }
    var course by rememberSaveable { mutableStateOf("") }

    val cachedSsoConfig = remember(context) { AurixSsoPrefs.loadCachedSsoConfig(context) }
    var savedAurixAccounts by remember(context) {
        mutableStateOf(AurixSsoPrefs.loadSavedAccounts(context))
    }
    var showAurixSsoSheet by rememberSaveable { mutableStateOf(false) }
    var aurixSheetError by remember { mutableStateOf<String?>(null) }
    var aurixRestoreNotice by remember { mutableStateOf<String?>(null) }
    var aurixFallbackLocalAccount by remember { mutableStateOf<SavedAurixAccount?>(null) }

    LaunchedEffect(credentialManager) {
        val existingUser = runCatching { Firebase.auth.currentUser }.getOrNull()
        if (existingUser != null) {
            onAuthSuccess()
        }
    }

    val activeMood = LocalAyzenixGlassMood.current
    val goldAccent = activeMood.accentPrimary

    AyzenixAmbientBackdrop(
        modifier = Modifier
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 20.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 440.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // 1. Sleek Executive Brand Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    AyzenixAnimatedLogo(
                        size = 46.dp,
                        showHudBrackets = false,
                        coreAccentOverride = activeMood.accentPrimary,
                        secondaryAccentOverride = activeMood.accentSecondary,
                        contentDescription = "FlashMind logo"
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        AyzenixLogoWordmark(style = MaterialTheme.typography.headlineSmall)
                        Text(
                            text = "Beyond Limits. Built in a Flash.",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color(0xFF9EA5B8),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // 2. Centered Frosted Glass Auth Console
                Surface(
                    color = activeMood.glassTint.copy(alpha = 0.94f),
                    shape = RoundedCornerShape(24.dp),
                    border = AyzenixDefaults.subtleBorder(0.28f),
                    shadowElevation = 12.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        // Crisp 2-Tab Pill Switcher (Sign In / Register)
                        Surface(
                            color = activeMood.backdropBaseStart.copy(alpha = 0.85f),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("auth_mode_toggle")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(4.dp),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                AuthModeTabPill(
                                    label = "Sign In",
                                    icon = Icons.Rounded.Login,
                                    selected = authMode == 0,
                                    accent = goldAccent,
                                    onClick = {
                                        authMode = 0
                                        errorMessage = null
                                        showAddGoogleAccountAction = false
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("auth_tab_login")
                                )
                                AuthModeTabPill(
                                    label = "Register",
                                    icon = Icons.Rounded.PersonAdd,
                                    selected = authMode == 1,
                                    accent = activeMood.accentSecondary,
                                    onClick = {
                                        authMode = 1
                                        errorMessage = null
                                        showAddGoogleAccountAction = false
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("auth_tab_register")
                                )
                            }
                        }

                        val currentError = errorMessage
                        AnimatedVisibility(visible = currentError != null) {
                            if (currentError != null) {
                                Surface(
                                    color = Color(0xFF3D131E),
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, Color(0xFFFCA5A5).copy(alpha = 0.25f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("auth_error_banner")
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = currentError,
                                            color = Color(0xFFFEE2E2),
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                        if (showAddGoogleAccountAction) {
                                            OutlinedButton(
                                                onClick = {
                                                    GoogleSignInHelper.openAddGoogleAccountSettings(context)
                                                },
                                                shape = RoundedCornerShape(10.dp),
                                                border = BorderStroke(1.dp, Color(0xFFFCA5A5).copy(alpha = 0.45f)),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(48.dp)
                                                    .testTag("auth_add_google_account_button")
                                            ) {
                                                Text(
                                                    text = "Add / Check Google Account",
                                                    color = Color(0xFFFEE2E2),
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }
                                        Button(
                                            onClick = { runCatching { onEnterPreviewMode() } },
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = Color(0xFF00F0FF),
                                                contentColor = Color(0xFF040816)
                                            ),
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(48.dp)
                                                .testTag("auth_bypass_to_guest_button")
                                        ) {
                                            Text("Continue as Guest", fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }

                        AnimatedContent(
                            targetState = authMode,
                            transitionSpec = { fadeIn() togetherWith fadeOut() },
                            label = "auth_mode_content"
                        ) { mode ->
                            if (mode == 0) {
                                UserSignInVaultCard(
                                    context = context,
                                    scope = scope,
                                    vaultEngine = vaultEngine,
                                    gmailRelay = gmailRelay,
                                    relayConfigured = relayUrlState.isNotBlank(),
                                    isLoading = isLoading,
                                    onLoadingChange = { isLoading = it },
                                    onError = { msg ->
                                        errorMessage = msg
                                        showAddGoogleAccountAction = false
                                    },
                                    onOpenRelayConfig = { showGmailRelayDialog = true },
                                    onVaultAuthenticated = onVaultAuthSuccess,
                                    onFirebasePhoneAuthenticated = onAuthSuccess
                                )
                            } else {
                                UserRegisterVaultCard(
                                    context = context,
                                    scope = scope,
                                    vaultEngine = vaultEngine,
                                    gmailRelay = gmailRelay,
                                    relayConfigured = relayUrlState.isNotBlank(),
                                    fullName = fullName,
                                    onFullNameChange = { fullName = it },
                                    rollNumber = rollNumber,
                                    onRollNumberChange = { rollNumber = it },
                                    course = course,
                                    onCourseChange = { course = it },
                                    isLoading = isLoading,
                                    onLoadingChange = { isLoading = it },
                                    onError = { msg ->
                                        errorMessage = msg
                                        showAddGoogleAccountAction = false
                                    },
                                    onOpenRelayConfig = { showGmailRelayDialog = true },
                                    onVaultRegistered = onVaultAuthSuccess
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            HorizontalDivider(
                                modifier = Modifier.weight(1f),
                                color = Color.White.copy(alpha = 0.12f)
                            )
                            Text(
                                text = "or continue with",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFF9EA5B8),
                                fontWeight = FontWeight.Medium
                            )
                            HorizontalDivider(
                                modifier = Modifier.weight(1f),
                                color = Color.White.copy(alpha = 0.12f)
                            )
                        }

                        // Compact Side-by-Side SSO Row (Google + AURIX)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = {
                                    if (authMode == 1 && (fullName.isBlank() || rollNumber.isBlank())) {
                                        errorMessage = "Please enter your Full Name and Roll Number to register."
                                        showAddGoogleAccountAction = false
                                        return@Button
                                    }
                                    val cm = credentialManager
                                    if (cm == null) {
                                        errorMessage = "Google Credential Manager unavailable. Sign in with User ID/OTP or Explore as Guest."
                                        showAddGoogleAccountAction = true
                                        return@Button
                                    }
                                    isLoading = true
                                    errorMessage = null
                                    showAddGoogleAccountAction = false
                                    val shouldSaveProfile = authMode == 1 && fullName.isNotBlank() && rollNumber.isNotBlank()
                                    val capturedName = fullName.trim()
                                    val capturedRoll = rollNumber.trim()
                                    val capturedCourse = course.trim()
                                    onGoogleSignInClicked(
                                        context = context,
                                        credentialManager = cm,
                                        onAuthSuccess = {
                                            if (shouldSaveProfile) {
                                                val uid = runCatching { Firebase.auth.currentUser?.uid }.getOrNull()
                                                if (!uid.isNullOrBlank()) {
                                                    val appCtx = context.applicationContext ?: context
                                                    registrationSyncScope.launch {
                                                        runCatching {
                                                            SlideCraftRepository(appCtx).savePresenterProfile(
                                                                PresenterProfile(
                                                                    userId = uid,
                                                                    studentName = capturedName,
                                                                    rollNumber = capturedRoll,
                                                                    course = capturedCourse
                                                                )
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                            isLoading = false
                                            showAddGoogleAccountAction = false
                                            onAuthSuccess()
                                        },
                                        onAuthErrorGuidance = { guidance ->
                                            isLoading = false
                                            errorMessage = guidance.message
                                            showAddGoogleAccountAction = guidance.showAddGoogleAccountAction
                                        },
                                        scope = scope,
                                        onAuthCancelled = { guidance ->
                                            isLoading = false
                                            errorMessage = guidance.message
                                            showAddGoogleAccountAction = guidance.showAddGoogleAccountAction
                                        }
                                    )
                                },
                                enabled = !isLoading,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color.White,
                                    contentColor = MidnightInk
                                ),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("google_sign_in_button")
                            ) {
                                if (isLoading) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        color = MidnightInk,
                                        strokeWidth = 2.dp
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Rounded.VerifiedUser,
                                        contentDescription = null,
                                        modifier = Modifier.size(17.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Google",
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1
                                    )
                                }
                            }

                            if (cachedSsoConfig.enabled) {
                                OutlinedButton(
                                    onClick = {
                                        if (authMode == 1 && (fullName.isBlank() || rollNumber.isBlank())) {
                                            errorMessage = "Please enter your Full Name and Roll Number to register."
                                            showAddGoogleAccountAction = false
                                            return@OutlinedButton
                                        }
                                        errorMessage = null
                                        showAddGoogleAccountAction = false
                                        aurixSheetError = null
                                        aurixRestoreNotice = null
                                        aurixFallbackLocalAccount = null
                                        savedAurixAccounts = AurixSsoPrefs.loadSavedAccounts(context)
                                        showAurixSsoSheet = true
                                    },
                                    enabled = !isLoading,
                                    border = BorderStroke(1.dp, Color(0xFF00F0FF).copy(alpha = 0.55f)),
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        containerColor = Color(0xFF0A1426),
                                        contentColor = Color.White
                                    ),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("aurix_sso_login_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Hub,
                                        contentDescription = null,
                                        tint = Color(0xFF00F0FF),
                                        modifier = Modifier.size(17.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "AURIX SSO",
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1
                                    )
                                }
                            }
                        }

                        OutlinedButton(
                            onClick = {
                                runCatching { onEnterPreviewMode() }.onFailure { err ->
                                    Log.e("Auth", "Failed to enter guest preview mode", err)
                                    errorMessage = err.localizedMessage ?: "Unable to open Guest Mode right now."
                                }
                            },
                            enabled = !isLoading,
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = Color.White.copy(alpha = 0.03f),
                                contentColor = Color.White
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("guest_preview_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Explore,
                                contentDescription = null,
                                tint = activeMood.accentSecondary,
                                modifier = Modifier.size(17.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Explore as Guest",
                                fontWeight = FontWeight.SemiBold
                            )
                            Spacer(modifier = Modifier.weight(1f))
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = null,
                                tint = activeMood.accentSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                        }

                        if (showFirstRunAdminClaim) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.Center
                            ) {
                                TextButton(
                                    onClick = { showAdminClaimDialog = true },
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("open_admin_claim_dialog_button")
                                ) {
                                    Text(
                                        text = "First run? Setup Owner Admin ID",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color(0xFF9EA5B8)
                                    )
                                }
                            }
                        }
                    }
                }

                Text(
                    text = "FlashMind v${BuildConfig.VERSION_NAME} • Build ${BuildConfig.FLASHMIND_BUILD_ID} • Ayush",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFF7D859B),
                    textAlign = TextAlign.Center
                )
            }
        }
    }

    if (showAdminClaimDialog) {
        FirstRunAdminClaimDialog(
            context = context,
            vaultEngine = vaultEngine,
            onClaimed = { session ->
                showAdminClaimDialog = false
                onVaultAuthSuccess(session)
            },
            onDismiss = { showAdminClaimDialog = false }
        )
    }

    if (showGmailRelayDialog) {
        GmailOtpRelayConfigDialog(
            initialUrl = relayUrlState,
            onSaveUrl = { raw ->
                if (raw.isBlank()) {
                    gmailRelay.clearRelayWebhookUrl()
                    relayUrlState = ""
                    showGmailRelayDialog = false
                } else if (gmailRelay.saveRelayWebhookUrl(raw)) {
                    relayUrlState = gmailRelay.getRelayWebhookUrl()
                    errorMessage = null
                    showGmailRelayDialog = false
                } else {
                    errorMessage = "Enter a valid HTTPS URL (starting with https://) for the Gmail OTP mailer."
                }
            },
            onDismiss = { showGmailRelayDialog = false }
        )
    }

    if (showAurixSsoSheet) {
        AurixSsoAccountSheet(
            savedAccounts = savedAurixAccounts,
            ssoDomain = cachedSsoConfig.domain,
            configuredPortalUrl = cachedSsoConfig.portalUrl,
            isLoading = isLoading,
            sheetError = aurixSheetError,
            cloudRestoreNotice = aurixRestoreNotice,
            fallbackLocalAccount = aurixFallbackLocalAccount,
            onDismiss = {
                if (!isLoading) {
                    showAurixSsoSheet = false
                    aurixSheetError = null
                    aurixRestoreNotice = null
                    aurixFallbackLocalAccount = null
                }
            },
            onSelectAccountToLogin = { chosenAccount ->
                val touched = chosenAccount.copy(lastUsedAtMillis = System.currentTimeMillis())
                savedAurixAccounts = AurixSsoPrefs.upsertSavedAccount(context, touched)
                aurixSheetError = null
                aurixFallbackLocalAccount = null
                isLoading = true
                AurixSsoPrefs.savePendingSsoSession(
                    context = context,
                    handle = touched.aurixId,
                    workspace = touched.workspace
                )
                performAurixOneTapSignIn(
                    context = context,
                    credentialManager = credentialManager,
                    aurixAccount = touched,
                    registerStudentMode = authMode == 1 && fullName.isNotBlank() && rollNumber.isNotBlank(),
                    studentNameInput = fullName.trim(),
                    rollNumberInput = rollNumber.trim(),
                    courseInput = course.trim(),
                    scope = scope,
                    onAuthSuccess = { updatedAccount ->
                        savedAurixAccounts = AurixSsoPrefs.upsertSavedAccount(context, updatedAccount)
                        isLoading = false
                        showAurixSsoSheet = false
                        onAuthSuccess()
                    },
                    onAuthCancelled = { isLoading = false },
                    onShowLocalFallback = { reason, fallbackAcc ->
                        isLoading = false
                        aurixFallbackLocalAccount = fallbackAcc
                        aurixSheetError = "$reason You can continue locally with your AURIX ID below."
                    }
                )
            },
            onCreateAndLoginAccount = { displayNameInput, normalizedHandle, workspaceInput ->
                val createdAccount = SavedAurixAccount(
                    aurixId = normalizedHandle,
                    displayName = displayNameInput,
                    workspace = workspaceInput,
                    rollNumber = if (authMode == 1) rollNumber.trim() else "",
                    lastUsedAtMillis = System.currentTimeMillis()
                )
                savedAurixAccounts = AurixSsoPrefs.upsertSavedAccount(context, createdAccount)
                aurixSheetError = null
                aurixFallbackLocalAccount = null
                isLoading = true
                AurixSsoPrefs.savePendingSsoSession(
                    context = context,
                    handle = createdAccount.aurixId,
                    workspace = createdAccount.workspace
                )
                performAurixOneTapSignIn(
                    context = context,
                    credentialManager = credentialManager,
                    aurixAccount = createdAccount,
                    registerStudentMode = authMode == 1 && fullName.isNotBlank() && rollNumber.isNotBlank(),
                    studentNameInput = fullName.trim().ifBlank { displayNameInput },
                    rollNumberInput = rollNumber.trim(),
                    courseInput = course.trim(),
                    scope = scope,
                    onAuthSuccess = { updatedAccount ->
                        savedAurixAccounts = AurixSsoPrefs.upsertSavedAccount(context, updatedAccount)
                        isLoading = false
                        showAurixSsoSheet = false
                        onAuthSuccess()
                    },
                    onAuthCancelled = { isLoading = false },
                    onShowLocalFallback = { reason, fallbackAcc ->
                        isLoading = false
                        aurixFallbackLocalAccount = fallbackAcc
                        aurixSheetError = "$reason You can continue locally with your AURIX ID below."
                    }
                )
            },
            onRemoveSavedAccount = { aurixId ->
                savedAurixAccounts = AurixSsoPrefs.removeSavedAccount(context, aurixId)
            },
            onRestoreFromCloud = {
                aurixSheetError = null
                aurixRestoreNotice = null
                aurixFallbackLocalAccount = null
                isLoading = true
                restoreAurixAccountsFromCloud(
                    context = context,
                    credentialManager = credentialManager,
                    scope = scope,
                    onRestored = { mergedList, email ->
                        savedAurixAccounts = mergedList
                        isLoading = false
                        if (mergedList.isNotEmpty()) {
                            showAurixSsoSheet = false
                            onAuthSuccess()
                        } else {
                            aurixRestoreNotice = "Connected to $email — no saved AURIX IDs yet."
                        }
                    },
                    onCancelled = { isLoading = false },
                    onError = { msg ->
                        isLoading = false
                        aurixSheetError = msg
                    }
                )
            },
            onLaunchExternalPortal = { handleInput, workspaceInput, portalUrlInput ->
                val normalizedHandle = SecurityUrlSanitizer.normalizeAurixHandle(
                    raw = handleInput,
                    defaultDomain = cachedSsoConfig.domain
                ).ifBlank { "member@${cachedSsoConfig.domain}" }
                val cleanWs = workspaceInput.trim().ifBlank { "AURIX Core" }.take(80)
                val csrfState = AurixSsoPrefs.generateCsrfState()
                val launchUrl = SecurityUrlSanitizer.buildAurixSsoLaunchUrl(
                    portalUrl = portalUrlInput,
                    aurixHandle = normalizedHandle,
                    state = csrfState
                )
                if (launchUrl.isBlank()) {
                    aurixSheetError = "Please enter a valid HTTPS AURIX Web SSO portal URL."
                    return@AurixSsoAccountSheet
                }
                AurixSsoPrefs.savePendingSsoSession(
                    context = context,
                    handle = normalizedHandle,
                    workspace = cleanWs,
                    csrfState = csrfState
                )
                showAurixSsoSheet = false
                runCatching {
                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(launchUrl)).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    context.startActivity(intent)
                }.onFailure {
                    errorMessage = "Could not open browser for external AURIX Web SSO portal."
                }
            },
            onContinueLocalAurixSession = { localAcc ->
                val touched = localAcc.copy(lastUsedAtMillis = System.currentTimeMillis())
                savedAurixAccounts = AurixSsoPrefs.upsertSavedAccount(context, touched)
                showAurixSsoSheet = false
                aurixSheetError = null
                aurixFallbackLocalAccount = null
                onEnterAurixLocalMode(touched)
            }
        )
    }
}

@Composable
private fun AuthModeTabPill(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = if (selected) accent else Color.Transparent,
        shape = RoundedCornerShape(11.dp),
        modifier = modifier
            .height(48.dp)
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) MidnightInk else Color(0xFF9EA5B8),
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) MidnightInk else Color.White,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@SuppressLint("DiscouragedApi")
internal fun resolveWebClientId(context: Context): String {
    val fromRes = try {
        val resId = context.resources.getIdentifier("default_web_client_id", "string", context.packageName)
        if (resId != 0) context.getString(resId) else null
    } catch (_: Throwable) {
        null
    }.orEmpty().trim()
    return if (fromRes.isNotBlank() && !fromRes.contains("placeholder", ignoreCase = true)) {
        fromRes
    } else {
        ""
    }
}

fun attemptAutoSignIn(
    context: Context,
    credentialManager: CredentialManager,
    onAuthSuccess: () -> Unit,
    onUnauthenticated: () -> Unit,
    scope: CoroutineScope
) {
    val existingUser = runCatching { Firebase.auth.currentUser }.getOrNull()
    if (existingUser != null) {
        onAuthSuccess()
        return
    }
    val clientId = resolveWebClientId(context)
    if (clientId.isBlank()) {
        onUnauthenticated()
        return
    }
    val activity = context.findActivity()
    if (activity == null) {
        onUnauthenticated()
        return
    }
    val googleIdOption = GetGoogleIdOption.Builder()
        .setFilterByAuthorizedAccounts(true)
        .setServerClientId(clientId)
        .setAutoSelectEnabled(false)
        .build()
    val request = GetCredentialRequest.Builder()
        .addCredentialOption(googleIdOption)
        .build()

    scope.launch {
        try {
            val cred = credentialManager.getCredential(activity, request).credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                runCatching { onAuthSuccess() }
            } else {
                onUnauthenticated()
            }
        } catch (t: Throwable) {
            if (t is kotlinx.coroutines.CancellationException) throw t
            onUnauthenticated()
        }
    }
}

fun onGoogleSignInClicked(
    context: Context,
    credentialManager: CredentialManager,
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit = {},
    scope: CoroutineScope,
    onAuthCancelled: (GoogleSignInErrorGuidance) -> Unit = {},
    onAuthErrorGuidance: (GoogleSignInErrorGuidance) -> Unit = { onAuthError(it.message) }
) {
    val clientId = resolveWebClientId(context)
    if (clientId.isBlank()) {
        val guidance = GoogleSignInErrorGuidance(
            message = "Google OAuth client ID is not configured in google-services. Sign in above or Explore as Guest."
        )
        onAuthError(guidance.message)
        onAuthErrorGuidance(guidance)
        return
    }
    val activity = context.findActivity()
    if (activity == null) {
        val guidance = GoogleSignInErrorGuidance(
            message = "Unable to find an active screen for Google Sign-In. Please reopen the app."
        )
        onAuthError(guidance.message)
        onAuthErrorGuidance(guidance)
        return
    }
    scope.launch {
        when (
            val outcome = GoogleSignInHelper.signInWithGoogle(
                activity = activity,
                credentialManager = credentialManager,
                serverClientId = clientId,
                preferSilentAuthorizedFirst = false
            )
        ) {
            is GoogleSignInOutcome.Success -> {
                runCatching { onAuthSuccess() }.onFailure { navErr ->
                    Log.e("Auth", "Navigation callback error after Google Sign-In", navErr)
                    val guidance = GoogleSignInErrorGuidance(
                        message = "Signed in, but failed to open workspace. Please reopen the app."
                    )
                    onAuthError(guidance.message)
                    onAuthErrorGuidance(guidance)
                }
            }
            is GoogleSignInOutcome.Cancelled -> onAuthCancelled(outcome.guidance)
            is GoogleSignInOutcome.Failure -> {
                onAuthError(outcome.guidance.message)
                onAuthErrorGuidance(outcome.guidance)
            }
        }
    }
}

fun signOutUser(
    credentialManager: CredentialManager?,
    scope: CoroutineScope,
    onSignOutComplete: () -> Unit = {}
) {
    scope.launch {
        withContext(NonCancellable) {
            try {
                credentialManager?.clearCredentialState(ClearCredentialStateRequest())
            } catch (t: Throwable) {
                Log.w("Auth", "Failed to clear credential state: ${t.message}")
            } finally {
                runCatching { Firebase.auth.signOut() }
                onSignOutComplete()
            }
        }
    }
}

private fun performAurixOneTapSignIn(
    context: Context,
    credentialManager: CredentialManager?,
    aurixAccount: SavedAurixAccount,
    registerStudentMode: Boolean,
    studentNameInput: String,
    rollNumberInput: String,
    courseInput: String,
    scope: CoroutineScope,
    onAuthSuccess: (SavedAurixAccount) -> Unit,
    onAuthCancelled: () -> Unit,
    onShowLocalFallback: (reason: String, account: SavedAurixAccount) -> Unit
) {
    val existingUser = runCatching { Firebase.auth.currentUser }.getOrNull()
    if (existingUser != null) {
        syncAurixProfileToCloud(
            context = context,
            uid = existingUser.uid,
            aurixAccount = aurixAccount,
            registerStudentMode = registerStudentMode,
            studentNameInput = studentNameInput,
            rollNumberInput = rollNumberInput,
            courseInput = courseInput
        )
        onAuthSuccess(
            aurixAccount.copy(
                linkedEmail = existingUser.email.orEmpty().ifBlank { aurixAccount.linkedEmail },
                lastUsedAtMillis = System.currentTimeMillis()
            )
        )
        return
    }

    val clientId = resolveWebClientId(context)
    if (credentialManager == null || clientId.isBlank()) {
        onShowLocalFallback("Cloud credential sync unavailable on this device.", aurixAccount)
        return
    }
    val activity = context.findActivity()
    if (activity == null) {
        onShowLocalFallback("Could not attach Android sign-in window.", aurixAccount)
        return
    }

    scope.launch {
        when (
            val outcome = GoogleSignInHelper.signInWithGoogle(
                activity = activity,
                credentialManager = credentialManager,
                serverClientId = clientId,
                preferSilentAuthorizedFirst = true
            )
        ) {
            is GoogleSignInOutcome.Success -> {
                val authedUser = outcome.user ?: runCatching { Firebase.auth.currentUser }.getOrNull()
                val uid = authedUser?.uid
                if (!uid.isNullOrBlank()) {
                    syncAurixProfileToCloud(
                        context = context,
                        uid = uid,
                        aurixAccount = aurixAccount,
                        registerStudentMode = registerStudentMode,
                        studentNameInput = studentNameInput,
                        rollNumberInput = rollNumberInput,
                        courseInput = courseInput
                    )
                }
                onAuthSuccess(
                    aurixAccount.copy(
                        linkedEmail = authedUser?.email.orEmpty().ifBlank { aurixAccount.linkedEmail },
                        lastUsedAtMillis = System.currentTimeMillis()
                    )
                )
            }
            is GoogleSignInOutcome.Cancelled -> onAuthCancelled()
            is GoogleSignInOutcome.Failure -> onShowLocalFallback(outcome.guidance.message.take(160), aurixAccount)
        }
    }
}

private fun syncAurixProfileToCloud(
    context: Context,
    uid: String,
    aurixAccount: SavedAurixAccount,
    registerStudentMode: Boolean,
    studentNameInput: String,
    rollNumberInput: String,
    courseInput: String
) {
    val appCtx = context.applicationContext ?: context
    val updatedAccounts = AurixSsoPrefs.upsertSavedAccount(appCtx, aurixAccount)
    val backupPayload = AurixAccountCodec.encodeList(updatedAccounts).take(4000)
    registrationSyncScope.launch {
        runCatching {
            val repo = SlideCraftRepository(appCtx)
            val resolvedName = studentNameInput.ifBlank { aurixAccount.displayName }.ifBlank { "AURIX User" }
            if (registerStudentMode && rollNumberInput.isNotBlank()) {
                repo.savePresenterProfile(
                    PresenterProfile(
                        userId = uid,
                        studentName = resolvedName,
                        rollNumber = rollNumberInput,
                        course = courseInput,
                        institution = aurixAccount.workspace,
                        ssoProvider = "AURIX_SSO",
                        aurixSsoId = aurixAccount.aurixId,
                        aurixWorkspace = aurixAccount.workspace,
                        aurixAccountsBackup = backupPayload
                    )
                )
            } else {
                repo.bindAurixSsoIdentity(
                    aurixSsoId = aurixAccount.aurixId,
                    aurixWorkspace = aurixAccount.workspace,
                    fallbackName = resolvedName,
                    aurixAccountsBackup = backupPayload
                )
            }
        }
    }
}

private fun restoreAurixAccountsFromCloud(
    context: Context,
    credentialManager: CredentialManager?,
    scope: CoroutineScope,
    onRestored: (merged: List<SavedAurixAccount>, email: String) -> Unit,
    onCancelled: () -> Unit,
    onError: (String) -> Unit
) {
    val clientId = resolveWebClientId(context)
    if (credentialManager == null || clientId.isBlank()) {
        onError("Google Credential Manager is unavailable on this device.")
        return
    }
    val activity = context.findActivity()
    if (activity == null) {
        onError("Unable to open Android sign-in window. Please reopen the app.")
        return
    }

    scope.launch {
        try {
            var authedUser = runCatching { Firebase.auth.currentUser }.getOrNull()
            if (authedUser == null) {
                when (
                    val outcome = GoogleSignInHelper.signInWithGoogle(
                        activity = activity,
                        credentialManager = credentialManager,
                        serverClientId = clientId,
                        preferSilentAuthorizedFirst = false
                    )
                ) {
                    is GoogleSignInOutcome.Success -> {
                        authedUser = outcome.user ?: runCatching { Firebase.auth.currentUser }.getOrNull()
                    }
                    is GoogleSignInOutcome.Cancelled -> {
                        onCancelled()
                        return@launch
                    }
                    is GoogleSignInOutcome.Failure -> {
                        onError(outcome.guidance.message)
                        return@launch
                    }
                }
            }
            val userEmail = authedUser?.email.orEmpty()
            val appCtx = context.applicationContext ?: context
            val repo = SlideCraftRepository(appCtx)
            val profile = withContext(Dispatchers.IO) {
                repo.fetchMyPresenterProfile().getOrNull()
            }
            val cloudAccounts = buildList {
                if (profile != null) {
                    addAll(AurixAccountCodec.decodeList(profile.aurixAccountsBackup))
                    if (profile.aurixSsoId.isNotBlank()) {
                        add(
                            SavedAurixAccount(
                                aurixId = profile.aurixSsoId,
                                displayName = profile.studentName.ifBlank { authedUser?.displayName ?: "AURIX User" },
                                workspace = profile.aurixWorkspace.ifBlank { "AURIX Core" },
                                linkedEmail = userEmail,
                                rollNumber = profile.rollNumber
                            )
                        )
                    }
                }
            }
            val merged = AurixSsoPrefs.mergeAndSaveAccounts(appCtx, cloudAccounts)
            onRestored(merged, userEmail.ifBlank { "Google Cloud" })
        } catch (t: Throwable) {
            if (t is kotlinx.coroutines.CancellationException) throw t
            Log.w("Auth", "AURIX cloud restore failed: ${t.message}")
            onError(GoogleSignInHelper.classifyError(t).message)
        }
    }
}
