package com.example.ui.screens

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Log
import com.example.util.findActivity
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material.icons.rounded.Login
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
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
import com.example.R
import com.example.data.SlideCraftRepository
import com.example.model.PresenterProfile
import com.example.security.AurixAccountCodec
import com.example.security.AurixSsoPrefs
import com.example.security.GoogleSignInErrorGuidance
import com.example.security.GoogleSignInHelper
import com.example.security.GoogleSignInOutcome
import com.example.security.SavedAurixAccount
import com.example.security.SecurityUrlSanitizer
import com.example.ui.components.AurixSsoAccountSheet
import com.example.ui.theme.AyzenixAmbientBackdrop
import com.example.ui.theme.AyzenixDefaults
import com.example.ui.theme.AyzenixLogoWordmark
import com.example.ui.theme.LocalAyzenixGlassMood
import com.example.ui.theme.MidnightInk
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
    onEnterAurixLocalMode: (SavedAurixAccount) -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) {
        runCatching { CredentialManager.create(context) }.getOrNull()
    }

    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var showAddGoogleAccountAction by remember { mutableStateOf(false) }

    // 0 = Quick Sign In, 1 = Student Registration (with live ID Card Preview)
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

    val textFieldColors = AyzenixDefaults.cyberTextFieldColors()
    val activeMood = LocalAyzenixGlassMood.current
    val goldAccent = activeMood.accentPrimary

    AyzenixAmbientBackdrop(
        modifier = Modifier
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 18.dp)
                .widthIn(max = 560.dp)
                .align(Alignment.Center),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // 1. Asymmetric Editorial Hero Block
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AyzenixLogoWordmark(style = MaterialTheme.typography.headlineMedium)
                        Surface(
                            color = goldAccent.copy(alpha = 0.14f),
                            shape = CircleShape,
                            border = BorderStroke(1.dp, goldAccent.copy(alpha = 0.35f))
                        ) {
                            Text(
                                text = "STUDIO",
                                style = MaterialTheme.typography.labelSmall,
                                color = goldAccent,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Text(
                        text = "Ideas to Cinema\nDecks in a Flash.",
                        style = MaterialTheme.typography.displayLarge.copy(
                            fontSize = 31.sp,
                            lineHeight = 36.sp
                        ),
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = "Beyond Limits. Built in a Flash.",
                        style = MaterialTheme.typography.titleSmall,
                        color = activeMood.accentSecondary,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                com.example.ui.components.AyzenixAnimatedLogo(
                    size = 76.dp,
                    showHudBrackets = false,
                    coreAccentOverride = activeMood.accentPrimary,
                    secondaryAccentOverride = activeMood.accentSecondary,
                    contentDescription = "FlashMind animated crest"
                )
            }

            // 2. Matte Architectural Entry Console
            Surface(
                color = activeMood.glassTint,
                shape = RoundedCornerShape(26.dp),
                border = AyzenixDefaults.subtleBorder(0.32f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Clean Segmented Switcher
                    Surface(
                        color = activeMood.backdropBaseStart.copy(alpha = 0.85f),
                        shape = RoundedCornerShape(16.dp),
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
                                subLabel = "Google Sync",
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
                                label = "Student ID",
                                subLabel = "New Profile",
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

                    AnimatedContent(
                        targetState = authMode,
                        transitionSpec = { fadeIn() togetherWith fadeOut() },
                        label = "auth_mode_content"
                    ) { mode ->
                        if (mode == 0) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Color.White.copy(alpha = 0.03f))
                                    .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(14.dp))
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(goldAccent.copy(alpha = 0.14f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CloudSync,
                                        contentDescription = null,
                                        tint = goldAccent,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Cloud Workspace Sync",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "Decks, auto-saved drafts, live classrooms & Voice Orb.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color(0xFF9EA5B8)
                                    )
                                }
                            }
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Surface(
                                    color = activeMood.backdropBaseStart.copy(alpha = 0.85f),
                                    shape = RoundedCornerShape(16.dp),
                                    border = BorderStroke(1.dp, activeMood.accentSecondary.copy(alpha = 0.30f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(40.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(activeMood.accentSecondary.copy(alpha = 0.14f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Badge,
                                                contentDescription = null,
                                                tint = activeMood.accentSecondary,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = fullName.ifBlank { "Your Presenter Name" },
                                                style = MaterialTheme.typography.titleSmall,
                                                color = Color.White,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = buildString {
                                                    append("ID: ")
                                                    append(rollNumber.ifBlank { "CS-2026-042" })
                                                    if (course.isNotBlank()) {
                                                        append(" • ")
                                                        append(course)
                                                    }
                                                },
                                                style = MaterialTheme.typography.labelSmall,
                                                color = activeMood.accentSecondary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Surface(
                                            color = goldAccent.copy(alpha = 0.14f),
                                            shape = CircleShape
                                        ) {
                                            Text(
                                                text = "PASS",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = goldAccent,
                                                fontWeight = FontWeight.ExtraBold,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                            )
                                        }
                                    }
                                }

                                OutlinedTextField(
                                    value = fullName,
                                    onValueChange = { fullName = it },
                                    label = { Text("Full Name *") },
                                    placeholder = { Text("e.g. Ayush Kumar") },
                                    singleLine = true,
                                    colors = textFieldColors,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("register_name_input")
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    OutlinedTextField(
                                        value = rollNumber,
                                        onValueChange = { rollNumber = it },
                                        label = { Text("Roll No / ID *") },
                                        placeholder = { Text("CS-2026-042") },
                                        singleLine = true,
                                        colors = textFieldColors,
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("register_roll_input")
                                    )
                                    OutlinedTextField(
                                        value = course,
                                        onValueChange = { course = it },
                                        label = { Text("Course / Class") },
                                        placeholder = { Text("B.Tech CSE") },
                                        leadingIcon = {
                                            Icon(Icons.Rounded.School, contentDescription = null, modifier = Modifier.size(16.dp))
                                        },
                                        singleLine = true,
                                        colors = textFieldColors,
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("register_course_input")
                                    )
                                }
                            }
                        }
                    }

                    val currentError = errorMessage
                    AnimatedVisibility(visible = currentError != null) {
                        if (currentError != null) {
                            Surface(
                                color = Color(0xFF3D131E),
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, Color(0xFFFCA5A5).copy(alpha = 0.25f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("auth_error_banner")
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text(
                                        text = currentError,
                                        color = Color(0xFFFEE2E2),
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                    if (showAddGoogleAccountAction) {
                                        androidx.compose.material3.OutlinedButton(
                                            onClick = {
                                                GoogleSignInHelper.openAddGoogleAccountSettings(context)
                                            },
                                            shape = RoundedCornerShape(12.dp),
                                            border = BorderStroke(1.dp, Color(0xFFFCA5A5).copy(alpha = 0.45f)),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(48.dp)
                                                .testTag("auth_add_google_account_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.PersonAdd,
                                                contentDescription = "Open Google Account Settings",
                                                tint = Color(0xFFFEE2E2),
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = "Add / Check Google Account",
                                                color = Color(0xFFFEE2E2),
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (cachedSsoConfig.enabled) {
                        val primarySavedAurix = savedAurixAccounts.firstOrNull()
                        Surface(
                            color = Color(0xFF0A1426),
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(
                                width = 1.5.dp,
                                brush = Brush.horizontalGradient(
                                    listOf(
                                        Color(0xFF00F0FF).copy(alpha = 0.85f),
                                        Color(0xFF818CF8).copy(alpha = 0.85f)
                                    )
                                )
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(60.dp)
                                .clickable(enabled = !isLoading) {
                                    if (authMode == 1 && (fullName.isBlank() || rollNumber.isBlank())) {
                                        errorMessage = "Please enter your Full Name and Roll Number to register."
                                        showAddGoogleAccountAction = false
                                        return@clickable
                                    }
                                    errorMessage = null
                                    showAddGoogleAccountAction = false
                                    aurixSheetError = null
                                    aurixRestoreNotice = null
                                    aurixFallbackLocalAccount = null
                                    savedAurixAccounts = AurixSsoPrefs.loadSavedAccounts(context)
                                    showAurixSsoSheet = true
                                }
                                .testTag("aurix_sso_login_button")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.horizontalGradient(
                                            listOf(
                                                Color(0xFF081426),
                                                Color(0xFF141D3D)
                                            )
                                        )
                                    )
                                    .padding(horizontal = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(Color(0xFF00F0FF).copy(alpha = 0.16f))
                                        .border(
                                            1.dp,
                                            Color(0xFF00F0FF).copy(alpha = 0.45f),
                                            RoundedCornerShape(10.dp)
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Hub,
                                        contentDescription = null,
                                        tint = Color(0xFF00F0FF),
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (authMode == 1) {
                                            "Register with AURIX ID"
                                        } else {
                                            "Login with AURIX"
                                        },
                                        style = MaterialTheme.typography.titleMedium,
                                        color = Color.White,
                                        fontWeight = FontWeight.ExtraBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = when {
                                            savedAurixAccounts.size > 1 ->
                                                "${savedAurixAccounts.size} AURIX IDs saved • Tap to pick & login"
                                            primarySavedAurix != null ->
                                                "1-tap picker • ${primarySavedAurix.aurixId}"
                                            else ->
                                                "Create AURIX ID & 1-tap login • @${cachedSsoConfig.domain}"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color(0xFF93C5FD),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Surface(
                                    color = Color(0xFF00F0FF).copy(alpha = 0.16f),
                                    shape = RoundedCornerShape(999.dp),
                                    border = BorderStroke(
                                        1.dp,
                                        Color(0xFF00F0FF).copy(alpha = 0.45f)
                                    )
                                ) {
                                    Text(
                                        text = if (savedAurixAccounts.isNotEmpty()) "1-TAP" else "SSO",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color(0xFF00F0FF),
                                        fontWeight = FontWeight.ExtraBold,
                                        letterSpacing = 0.9.sp,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                    )
                                }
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
                                text = "OR USE GOOGLE",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFF9EA5B8),
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.8.sp
                            )
                            HorizontalDivider(
                                modifier = Modifier.weight(1f),
                                color = Color.White.copy(alpha = 0.12f)
                            )
                        }
                    }

                    Button(
                        onClick = {
                            if (authMode == 1 && (fullName.isBlank() || rollNumber.isBlank())) {
                                errorMessage = "Please enter your Full Name and Roll Number to register."
                                showAddGoogleAccountAction = false
                                return@Button
                            }
                            val cm = credentialManager
                            if (cm == null) {
                                errorMessage = "Google Credential Manager is unavailable on this device. You can add a Google account in Settings or explore in Guest Mode."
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
                            containerColor = goldAccent,
                            contentColor = MidnightInk
                        ),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("google_sign_in_button")
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                color = MidnightInk,
                                strokeWidth = 2.5.dp
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.VerifiedUser,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (authMode == 1) "Register ID & Link Google" else "Continue with Google",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Surface(
                        color = Color.White.copy(alpha = 0.04f),
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = !isLoading) {
                                runCatching { onEnterPreviewMode() }.onFailure { err ->
                                    Log.e("Auth", "Failed to enter guest preview mode", err)
                                    errorMessage = err.localizedMessage ?: "Unable to open Guest Mode right now."
                                }
                            }
                            .testTag("guest_preview_button")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 13.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(activeMood.accentSecondary.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Explore,
                                    contentDescription = null,
                                    tint = activeMood.accentSecondary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Explore as Guest",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Try the Spatial Studio, Voice AI & templates without signing in",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFF9EA5B8),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = "Open Guest Mode",
                                tint = activeMood.accentSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            // 3. Sleek Horizontal Capability Showcase
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "CAPABILITIES",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFF9EA5B8),
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.2.sp
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    BentoFeatureCard(
                        icon = Icons.Rounded.AutoAwesome,
                        title = "Instant 16:9 Decks",
                        subtitle = "Mind-Stream & Spark topic to full slides.",
                        accent = goldAccent,
                        modifier = Modifier.width(172.dp)
                    )
                    BentoFeatureCard(
                        icon = Icons.Rounded.GraphicEq,
                        title = "Telemetry & Holo",
                        subtitle = "3D spatial tilt & live speech pacing HUD.",
                        accent = activeMood.accentSecondary,
                        modifier = Modifier.width(172.dp)
                    )
                    BentoFeatureCard(
                        icon = Icons.Rounded.CameraAlt,
                        title = "DSLR Real Photos",
                        subtitle = "Tailored realistic visuals on slides.",
                        accent = Color(0xFF818CF8),
                        modifier = Modifier.width(172.dp)
                    )
                    BentoFeatureCard(
                        icon = Icons.Rounded.FileDownload,
                        title = "PPTX, PDF & HTML",
                        subtitle = "Export crisp decks ready for any stage.",
                        accent = Color(0xFFFB7185),
                        modifier = Modifier.width(172.dp)
                    )
                }
            }

            Text(
                text = "Crafted by Ayush (Class 9th)  •  Beyond Limits. Built in a Flash.",
                style = MaterialTheme.typography.labelSmall,
                color = Color(0xFF7D859B),
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp, bottom = 8.dp)
            )
        }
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
                    onAuthCancelled = {
                        isLoading = false
                    },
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
                    onAuthCancelled = {
                        isLoading = false
                    },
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
                            aurixRestoreNotice = "Connected to $email — no saved AURIX IDs yet. Create one above to back it up!"
                        }
                    },
                    onCancelled = {
                        isLoading = false
                    },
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
    subLabel: String,
    icon: ImageVector,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = if (selected) accent else Color.Transparent,
        shape = RoundedCornerShape(13.dp),
        modifier = modifier.clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) MidnightInk else Color(0xFF9EA5B8),
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Column {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (selected) MidnightInk else Color.White,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
                Text(
                    text = subLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (selected) MidnightInk.copy(alpha = 0.72f) else Color(0xFF7D859B),
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun BentoFeatureCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = Color(0xFF151821).copy(alpha = 0.92f),
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(17.dp)
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = Color.White,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFF9EA5B8),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private const val PRODUCTION_WEB_CLIENT_ID = "619830380244-r1mgo6h9cbjm8r8gvtnf3rr7vfo2knvu.apps.googleusercontent.com"

internal fun resolveWebClientId(context: Context): String {
    val fromRes = try {
        context.getString(R.string.default_web_client_id)
    } catch (_: Throwable) {
        null
    }
    return if (!fromRes.isNullOrBlank() && !fromRes.contains("placeholder")) {
        fromRes
    } else {
        PRODUCTION_WEB_CLIENT_ID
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
        val clientId = resolveWebClientId(context)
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
            is GoogleSignInOutcome.Cancelled -> {
                onAuthCancelled(outcome.guidance)
            }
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

    if (credentialManager == null) {
        onShowLocalFallback("Cloud credential sync unavailable on this device.", aurixAccount)
        return
    }
    val clientId = resolveWebClientId(context)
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
            is GoogleSignInOutcome.Cancelled -> {
                onAuthCancelled()
            }
            is GoogleSignInOutcome.Failure -> {
                onShowLocalFallback(outcome.guidance.message.take(160), aurixAccount)
            }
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
    if (credentialManager == null) {
        onError("Google Credential Manager is unavailable on this device.")
        return
    }
    val clientId = resolveWebClientId(context)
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
