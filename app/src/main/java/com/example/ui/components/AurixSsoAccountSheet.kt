package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AddCircleOutline
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.security.SavedAurixAccount
import com.example.security.SecurityUrlSanitizer
import com.example.ui.theme.AyzenixDefaults
import com.example.ui.theme.LocalAyzenixGlassMood
import com.example.ui.theme.MidnightInk

private val AURIX_AVATAR_PALETTE = listOf(
    Color(0xFF00F0FF),
    Color(0xFF818CF8),
    Color(0xFF34D399),
    Color(0xFFF59E0B),
    Color(0xFFF472B6),
    Color(0xFF38BDF8)
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AurixSsoAccountSheet(
    savedAccounts: List<SavedAurixAccount>,
    ssoDomain: String,
    configuredPortalUrl: String,
    isLoading: Boolean,
    sheetError: String?,
    cloudRestoreNotice: String? = null,
    fallbackLocalAccount: SavedAurixAccount?,
    onDismiss: () -> Unit,
    onSelectAccountToLogin: (SavedAurixAccount) -> Unit,
    onCreateAndLoginAccount: (displayName: String, rawHandle: String, workspace: String) -> Unit,
    onRemoveSavedAccount: (String) -> Unit,
    onRestoreFromCloud: () -> Unit = {},
    onLaunchExternalPortal: (rawHandle: String, workspace: String, portalUrl: String) -> Unit,
    onContinueLocalAurixSession: (SavedAurixAccount) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val activeMood = LocalAyzenixGlassMood.current
    val textFieldColors = AyzenixDefaults.cyberTextFieldColors()

    var createMode by rememberSaveable {
        mutableStateOf(savedAccounts.isEmpty())
    }
    var fullName by rememberSaveable { mutableStateOf("") }
    var rawHandle by rememberSaveable { mutableStateOf("") }
    var workspace by rememberSaveable { mutableStateOf("AURIX Core") }
    var localValidationError by remember { mutableStateOf<String?>(null) }
    var showExternalPortal by rememberSaveable(configuredPortalUrl) {
        mutableStateOf(configuredPortalUrl.isNotBlank())
    }
    var portalUrl by rememberSaveable(configuredPortalUrl) { mutableStateOf(configuredPortalUrl) }

    ModalBottomSheet(
        onDismissRequest = { if (!isLoading) onDismiss() },
        sheetState = sheetState,
        containerColor = Color(0xFF0B1120),
        contentColor = Color.White,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Top AURIX Header (Google Account Chooser style)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (createMode && savedAccounts.isNotEmpty()) {
                    IconButton(
                        onClick = {
                            createMode = false
                            localValidationError = null
                        },
                        modifier = Modifier.testTag("aurix_sheet_back_to_list")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back to saved AURIX accounts",
                            tint = Color.White
                        )
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(13.dp))
                            .background(
                                Brush.linearGradient(
                                    listOf(Color(0xFF082038), Color(0xFF1A2248))
                                )
                            )
                            .border(1.2.dp, Color(0xFF00F0FF).copy(alpha = 0.55f), RoundedCornerShape(13.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Hub,
                            contentDescription = null,
                            tint = Color(0xFF00F0FF),
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (createMode) "Create your AURIX ID" else "Choose an AURIX account",
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = if (createMode) {
                            "New AURIX SSO identity • @$ssoDomain"
                        } else {
                            "1-tap sign in to continue to FlashMind"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFF93C5FD)
                    )
                }

                IconButton(
                    onClick = { if (!isLoading) onDismiss() },
                    modifier = Modifier.testTag("aurix_sheet_close_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close AURIX chooser",
                        tint = Color(0xFF94A3B8)
                    )
                }
            }

            HorizontalDivider(color = Color.White.copy(alpha = 0.1f))

            val activeError = localValidationError ?: sheetError
            AnimatedVisibility(visible = activeError != null) {
                if (activeError != null) {
                    Surface(
                        color = Color(0xFF3D131E),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, Color(0xFFFB7185).copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = activeError,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFFEE2E2)
                            )
                            if (fallbackLocalAccount != null) {
                                OutlinedButton(
                                    onClick = { onContinueLocalAurixSession(fallbackLocalAccount) },
                                    border = BorderStroke(1.dp, Color(0xFF00F0FF).copy(alpha = 0.65f)),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("aurix_local_workspace_fallback_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.VerifiedUser,
                                        contentDescription = null,
                                        tint = Color(0xFF00F0FF),
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Continue locally as ${fallbackLocalAccount.aurixId}",
                                        color = Color(0xFF00F0FF),
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }

            AnimatedVisibility(visible = !cloudRestoreNotice.isNullOrBlank()) {
                if (!cloudRestoreNotice.isNullOrBlank()) {
                    Surface(
                        color = Color(0xFF062C28),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, Color(0xFF34D399).copy(alpha = 0.55f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CloudSync,
                                contentDescription = null,
                                tint = Color(0xFF34D399),
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = cloudRestoreNotice,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFD1FAE5),
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            AnimatedContent(
                targetState = createMode,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "aurix_sheet_mode"
            ) { isCreating ->
                if (!isCreating) {
                    // SAVED AURIX ACCOUNTS CHOOSER (just like Google One-Tap!)
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        savedAccounts.forEachIndexed { idx, acc ->
                            val avatarColor = AURIX_AVATAR_PALETTE[acc.avatarColorIndex.coerceIn(0, AURIX_AVATAR_PALETTE.lastIndex)]
                            val initials = acc.displayName
                                .trim()
                                .split(Regex("\\s+"))
                                .filter { it.isNotBlank() }
                                .take(2)
                                .mapNotNull { it.firstOrNull()?.uppercaseChar() }
                                .joinToString("")
                                .ifBlank { "A" }

                            Surface(
                                color = Color(0xFF121A2E),
                                shape = RoundedCornerShape(18.dp),
                                border = BorderStroke(1.dp, avatarColor.copy(alpha = 0.35f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable(enabled = !isLoading) {
                                        localValidationError = null
                                        onSelectAccountToLogin(acc)
                                    }
                                    .testTag("aurix_saved_account_$idx")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(CircleShape)
                                            .background(avatarColor.copy(alpha = 0.18f))
                                            .border(1.5.dp, avatarColor, CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = initials,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = avatarColor,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = acc.displayName,
                                                style = MaterialTheme.typography.titleMedium,
                                                color = Color.White,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f, fill = false)
                                            )
                                            Surface(
                                                color = avatarColor.copy(alpha = 0.16f),
                                                shape = CircleShape
                                            ) {
                                                Text(
                                                    text = "AURIX",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = avatarColor,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    fontSize = 10.sp,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                        Text(
                                            text = acc.aurixId,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = Color(0xFF93C5FD),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = buildString {
                                                append(acc.workspace.ifBlank { "AURIX Core" })
                                                if (acc.linkedEmail.isNotBlank()) {
                                                    append(" • ")
                                                    append(acc.linkedEmail)
                                                }
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color(0xFF94A3B8),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    if (isLoading) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(20.dp),
                                            color = avatarColor,
                                            strokeWidth = 2.dp
                                        )
                                    } else {
                                        IconButton(
                                            onClick = { onRemoveSavedAccount(acc.aurixId) },
                                            modifier = Modifier.testTag("aurix_remove_account_$idx")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.DeleteOutline,
                                                contentDescription = "Remove ${acc.aurixId}",
                                                tint = Color(0xFF64748B)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // "Add / Create another AURIX ID" row
                        Surface(
                            color = Color.White.copy(alpha = 0.04f),
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(enabled = !isLoading) {
                                    localValidationError = null
                                    createMode = true
                                }
                                .testTag("aurix_add_another_account_row")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFF00F0FF).copy(alpha = 0.14f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.AddCircleOutline,
                                        contentDescription = null,
                                        tint = Color(0xFF00F0FF),
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Create or use another AURIX ID",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "Mint a new @$ssoDomain identity in 1 step",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color(0xFF94A3B8)
                                    )
                                }
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                    contentDescription = null,
                                    tint = Color(0xFF00F0FF),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                } else {
                    // CREATE NEW AURIX ID FORM
                    val previewHandle = remember(rawHandle, ssoDomain) {
                        SecurityUrlSanitizer.normalizeAurixHandle(rawHandle, ssoDomain)
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        OutlinedTextField(
                            value = fullName,
                            onValueChange = {
                                fullName = it
                                localValidationError = null
                            },
                            label = { Text("Full Name *") },
                            placeholder = { Text("e.g. Ayush Kumar") },
                            leadingIcon = {
                                Icon(Icons.Rounded.Person, contentDescription = null, tint = Color(0xFF00F0FF))
                            },
                            singleLine = true,
                            colors = textFieldColors,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("aurix_create_name_input")
                        )

                        OutlinedTextField(
                            value = rawHandle,
                            onValueChange = {
                                rawHandle = it
                                localValidationError = null
                            },
                            label = { Text("Create AURIX Username / ID *") },
                            placeholder = { Text("e.g. ayush or AURIX-001") },
                            leadingIcon = {
                                Icon(Icons.Rounded.Key, contentDescription = null, tint = Color(0xFF00F0FF))
                            },
                            singleLine = true,
                            colors = textFieldColors,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("aurix_create_handle_input")
                        )

                        if (previewHandle.isNotBlank()) {
                            Surface(
                                color = Color(0xFF00F0FF).copy(alpha = 0.1f),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, Color(0xFF00F0FF).copy(alpha = 0.35f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Badge,
                                        contentDescription = null,
                                        tint = Color(0xFF00F0FF),
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "Your AURIX ID: $previewHandle",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Color(0xFF00F0FF),
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        OutlinedTextField(
                            value = workspace,
                            onValueChange = { workspace = it },
                            label = { Text("Workspace / Organization") },
                            placeholder = { Text("AURIX Core") },
                            singleLine = true,
                            colors = textFieldColors,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("aurix_create_workspace_input")
                        )

                        Button(
                            onClick = {
                                val normalized = SecurityUrlSanitizer.normalizeAurixHandle(rawHandle, ssoDomain)
                                if (fullName.trim().length < 2) {
                                    localValidationError = "Please enter your Full Name to create an AURIX ID."
                                    return@Button
                                }
                                if (normalized.isBlank()) {
                                    localValidationError = "Please choose an AURIX username (e.g. ayush)."
                                    return@Button
                                }
                                localValidationError = null
                                onCreateAndLoginAccount(
                                    fullName.trim(),
                                    normalized,
                                    workspace.trim().ifBlank { "AURIX Core" }
                                )
                            },
                            enabled = !isLoading,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFF00F0FF),
                                contentColor = MidnightInk
                            ),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .testTag("aurix_create_and_login_button")
                        ) {
                            if (isLoading) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    color = MidnightInk,
                                    strokeWidth = 2.5.dp
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.PersonAdd,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Create AURIX ID & Login",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }

                        TextButton(
                            onClick = { showExternalPortal = !showExternalPortal },
                            modifier = Modifier
                                .align(Alignment.CenterHorizontally)
                                .testTag("aurix_toggle_external_portal")
                        ) {
                            Text(
                                text = if (showExternalPortal) {
                                    "Hide External AURIX Web Portal"
                                } else {
                                    "Use Custom AURIX Web SSO Server"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = activeMood.accentPrimary
                            )
                        }

                        AnimatedVisibility(visible = showExternalPortal) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = portalUrl,
                                    onValueChange = { portalUrl = it },
                                    label = { Text("HTTPS AURIX SSO Portal URL") },
                                    placeholder = { Text("https://sso.$ssoDomain/authorize") },
                                    singleLine = true,
                                    colors = textFieldColors,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("aurix_portal_url_input")
                                )
                                OutlinedButton(
                                    onClick = {
                                        onLaunchExternalPortal(
                                            rawHandle.ifBlank { fullName.trim().ifBlank { "member" } },
                                            workspace,
                                            portalUrl
                                        )
                                    },
                                    enabled = !isLoading,
                                    border = BorderStroke(1.dp, activeMood.accentSecondary.copy(alpha = 0.65f)),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("aurix_external_portal_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.OpenInNew,
                                        contentDescription = null,
                                        tint = activeMood.accentSecondary,
                                        modifier = Modifier.size(17.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Launch AURIX Web SSO Portal",
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Uninstall Recovery & Multi-Device Cloud Backup Card
            Surface(
                color = Color(0xFF0E172A),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, Color(0xFF38BDF8).copy(alpha = 0.30f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CloudSync,
                            contentDescription = null,
                            tint = Color(0xFF38BDF8),
                            modifier = Modifier.size(17.dp)
                        )
                        Text(
                            text = "App Uninstall Recovery (Cloud Backup)",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = "Reinstalled app or switched phones? Your saved AURIX IDs, decks & drafts stay safe in Google Cloud. Restore them in 1 tap:",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFF94A3B8)
                    )
                    OutlinedButton(
                        onClick = {
                            localValidationError = null
                            onRestoreFromCloud()
                        },
                        enabled = !isLoading,
                        border = BorderStroke(1.dp, Color(0xFF00F0FF).copy(alpha = 0.55f)),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("aurix_restore_cloud_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CloudDownload,
                            contentDescription = null,
                            tint = Color(0xFF00F0FF),
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Restore Saved AURIX IDs from Cloud",
                            color = Color(0xFF00F0FF),
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}
