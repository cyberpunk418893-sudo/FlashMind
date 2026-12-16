package com.example.ui.components

import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.QrCodeGenerator
import com.example.model.AyzenixIdCardHelper
import com.example.model.UserRole
import com.example.ui.theme.AyzenixDefaults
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
import com.example.ui.theme.PlasmaViolet
import com.example.ui.theme.TextSecondaryDark
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class AyzenixIdentityCardData(
    val fullName: String,
    val email: String,
    val role: UserRole,
    val idCardNumber: String,
    val uid: String,
    val department: String = "",
    val institution: String = "AYZENIX Institute",
    val rollOrRef: String = ""
)

@Composable
fun AyzenixOfficialIdentityCard(
    data: AyzenixIdentityCardData,
    onShareCardPng: ((AyzenixIdentityCardData) -> Unit)? = null,
    onEditIdCardNumber: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val mood = LocalAyzenixGlassMood.current
    val clipboard = LocalClipboardManager.current
    var idCopied by remember(data.idCardNumber) { mutableStateOf(false) }

    val primaryAccent = when (data.role) {
        UserRole.OWNER -> HackerMatrixBright
        UserRole.ADMIN -> NeonCyan
        UserRole.SUB_ADMIN -> PlasmaViolet
        UserRole.MODERATOR, UserRole.EDITOR -> NeonCrimson
        UserRole.STUDENT -> mood.accentPrimary
    }
    val secondaryAccent = when (data.role) {
        UserRole.OWNER -> HackerMatrixGreen
        UserRole.ADMIN -> PlasmaViolet
        UserRole.SUB_ADMIN -> NeonCyan
        UserRole.MODERATOR, UserRole.EDITOR -> NeonCyan
        UserRole.STUDENT -> mood.accentSecondary
    }
    val cardTopBg = if (data.role.isOwner) HackerCharcoalSurface else Color(0xFF0C1222)
    val cardBottomBg = if (data.role.isOwner) HackerCharcoalCard else Color(0xFF131D36)
    val innerWellBg = if (data.role.isOwner) HackerCharcoal else Color(0xFF070B16)

    val qrPayload = remember(data.idCardNumber, data.role, data.fullName, data.uid) {
        "AYZENIX-ID|${data.idCardNumber}|${data.role.firestoreRole}|${data.fullName.take(28)}|${data.uid.take(16)}"
    }
    val qrBitmap by produceState<Bitmap?>(initialValue = null, key1 = qrPayload) {
        value = withContext(Dispatchers.Default) {
            runCatching {
                QrCodeGenerator.createQrBitmap(
                    payload = qrPayload,
                    sizePx = 360,
                    quietModules = 2
                )
            }.getOrNull()
        }
    }

    val initials = remember(data.fullName) {
        data.fullName.trim()
            .split(Regex("\\s+"))
            .filter { it.isNotBlank() }
            .take(2)
            .mapNotNull { it.firstOrNull()?.uppercaseChar() }
            .joinToString("")
            .ifBlank { "A" }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(Brush.linearGradient(listOf(cardTopBg, cardBottomBg)))
            .border(
                width = 1.5.dp,
                brush = Brush.linearGradient(listOf(primaryAccent, secondaryAccent)),
                shape = RoundedCornerShape(22.dp)
            )
    ) {
        // Subtle security grid lines across the badge canvas
        Canvas(modifier = Modifier.matchParentSize()) {
            if (size.width <= 2f || size.height <= 2f) return@Canvas
            val step = 34f
            var x = 0f
            while (x < size.width) {
                drawLine(
                    color = primaryAccent.copy(alpha = 0.045f),
                    start = Offset(x, 0f),
                    end = Offset(x, size.height),
                    strokeWidth = 1f
                )
                x += step
            }
            var y = 0f
            while (y < size.height) {
                drawLine(
                    color = secondaryAccent.copy(alpha = 0.035f),
                    start = Offset(0f, y),
                    end = Offset(size.width, y),
                    strokeWidth = 1f
                )
                y += step
            }
        }

        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Top holographic stripe & badge header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    AyzenixAnimatedLogo(
                        size = 34.dp,
                        coreAccentOverride = primaryAccent,
                        contentDescription = "AYZENIX Seal"
                    )
                    Column {
                        Text(
                            text = "AYZENIX DIGITAL ID CARD",
                            fontFamily = FontFamily.Monospace,
                            style = MaterialTheme.typography.labelMedium,
                            color = primaryAccent,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.8.sp
                        )
                        Text(
                            text = data.institution.ifBlank { "AYZENIX Institute" },
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondaryDark,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Surface(
                    color = if (data.role.isOwner) HackerMatrixDeep else primaryAccent.copy(alpha = 0.16f),
                    shape = CircleShape,
                    border = BorderStroke(1.dp, primaryAccent.copy(alpha = 0.75f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = if (data.role.isOwner) Icons.Rounded.Terminal else Icons.Rounded.Badge,
                            contentDescription = null,
                            tint = primaryAccent,
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            text = data.role.shortBadge,
                            fontFamily = FontFamily.Monospace,
                            style = MaterialTheme.typography.labelSmall,
                            color = primaryAccent,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }

            HorizontalDivider(color = primaryAccent.copy(alpha = 0.22f))

            // Middle: Holder details + Scannable QR Verification
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Avatar emblem
                Box(
                    modifier = Modifier
                        .size(54.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Brush.linearGradient(listOf(primaryAccent.copy(alpha = 0.28f), secondaryAccent.copy(alpha = 0.22f))))
                        .border(1.4.dp, primaryAccent.copy(alpha = 0.8f), RoundedCornerShape(14.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    if (data.role.isOwner) {
                        Icon(
                            imageVector = Icons.Rounded.Terminal,
                            contentDescription = "Root Avatar",
                            tint = primaryAccent,
                            modifier = Modifier.size(26.dp)
                        )
                    } else {
                        Text(
                            text = initials,
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = data.fullName.ifBlank { "AYZENIX Member" },
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (data.department.isNotBlank()) {
                        Text(
                            text = data.department,
                            style = MaterialTheme.typography.labelSmall,
                            color = primaryAccent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = data.email.ifBlank { "Verified Google Account" },
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondaryDark,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Mini QR seal
                Surface(
                    color = Color.White,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.2.dp, primaryAccent.copy(alpha = 0.65f)),
                    modifier = Modifier.size(72.dp)
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize().padding(4.dp)) {
                        val bmp = qrBitmap
                        if (bmp != null) {
                            Image(
                                bitmap = bmp.asImageBitmap(),
                                contentDescription = "Identity Card QR ${data.idCardNumber}",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            CircularProgressIndicator(
                                color = primaryAccent,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
            }

            // Highlighted Official ID Card Number Box + Copy
            Surface(
                color = innerWellBg,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(
                    width = 1.2.dp,
                    color = if (data.role.isOwner) HackerCharcoalBorder else primaryAccent.copy(alpha = 0.45f)
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "ID CARD NUMBER",
                            fontFamily = FontFamily.Monospace,
                            style = MaterialTheme.typography.labelSmall,
                            color = primaryAccent.copy(alpha = 0.85f),
                            letterSpacing = 0.9.sp
                        )
                        Text(
                            text = data.idCardNumber,
                            fontFamily = FontFamily.Monospace,
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 1.1.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.testTag("identity_card_number_text")
                        )
                    }

                    OutlinedButton(
                        onClick = {
                            clipboard.setText(AnnotatedString(data.idCardNumber))
                            idCopied = true
                        },
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, primaryAccent.copy(alpha = 0.6f)),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier.testTag("copy_id_card_number_button")
                    ) {
                        Icon(
                            imageVector = if (idCopied) Icons.Rounded.CheckCircle else Icons.Rounded.ContentCopy,
                            contentDescription = "Copy ID Card Number",
                            tint = primaryAccent,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = if (idCopied) "Copied" else "Copy ID",
                            fontFamily = FontFamily.Monospace,
                            style = MaterialTheme.typography.labelMedium,
                            color = primaryAccent,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // Clearance & Action Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.VerifiedUser,
                        contentDescription = null,
                        tint = primaryAccent,
                        modifier = Modifier.size(15.dp)
                    )
                    val clearanceLabel = if (data.role.isOwner) {
                        "TIER 0 • 100% ROOT SEAL"
                    } else if (data.role.hasAdminAccess) {
                        "TIER ${data.role.hierarchyRank} • ${data.role.controlPercentage}% CLEARANCE"
                    } else {
                        "VERIFIED CREATOR PASS"
                    }
                    Text(
                        text = clearanceLabel,
                        fontFamily = FontFamily.Monospace,
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondaryDark,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (onEditIdCardNumber != null) {
                        OutlinedButton(
                            onClick = onEditIdCardNumber,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, primaryAccent.copy(alpha = 0.65f)),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier.testTag("edit_id_card_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Edit,
                                contentDescription = "Edit ID Number",
                                tint = primaryAccent,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Edit ID",
                                style = MaterialTheme.typography.labelMedium,
                                color = primaryAccent,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    if (onShareCardPng != null) {
                        Button(
                            onClick = { onShareCardPng(data) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = primaryAccent,
                                contentColor = Color(0xFF060913)
                            ),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier.testTag("share_id_card_png_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Share,
                                contentDescription = "Share ID Card PNG",
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = "Share Card",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AyzenixIdentityCardDialog(
    data: AyzenixIdentityCardData,
    onShareCardPng: ((AyzenixIdentityCardData) -> Unit)? = null,
    onEditIdCardNumber: (() -> Unit)? = null,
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
                Icon(Icons.Rounded.Badge, contentDescription = null, tint = NeonCyan)
                Text(
                    text = "Official Digital ID Card",
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                AyzenixOfficialIdentityCard(
                    data = data,
                    onShareCardPng = onShareCardPng,
                    onEditIdCardNumber = onEditIdCardNumber
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", color = NeonCyan, fontWeight = FontWeight.Bold)
            }
        }
    )
}

@Composable
fun AssignIdCardNumberDialog(
    memberName: String,
    memberRole: UserRole,
    currentIdCardNumber: String,
    seed: String,
    onDismiss: () -> Unit,
    onConfirmAssign: (String) -> Unit
) {
    var draftId by remember(currentIdCardNumber) {
        mutableStateOf(currentIdCardNumber)
    }
    val isValid = remember(draftId) {
        AyzenixIdCardHelper.isValidCustomFormat(draftId)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = AyzenixDefaults.dialogContainerColor(),
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Rounded.Badge, contentDescription = null, tint = NeonCyan)
                Text("Assign ID Card Number")
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "$memberName (${memberRole.shortBadge})",
                    style = MaterialTheme.typography.titleSmall,
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
                OutlinedTextField(
                    value = draftId,
                    onValueChange = { draftId = it.uppercase().take(24) },
                    label = { Text("ID Card Number") },
                    placeholder = { Text("${AyzenixIdCardHelper.rolePrefix(memberRole)}-0007") },
                    singleLine = true,
                    colors = AyzenixDefaults.cyberTextFieldColors(),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("assign_id_card_input")
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "4-24 chars (A-Z, 0-9, -)",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isValid || draftId.isBlank()) TextSecondaryDark else MaterialTheme.colorScheme.error
                    )
                    TextButton(
                        onClick = {
                            draftId = AyzenixIdCardHelper.generateDeterministic(memberRole, seed)
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = NeonCyan,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Auto-ID", color = NeonCyan)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirmAssign(AyzenixIdCardHelper.normalize(draftId)) },
                enabled = isValid,
                colors = AyzenixDefaults.primaryCtaColors(),
                modifier = Modifier.testTag("confirm_assign_id_card_button")
            ) {
                Text("Save ID #", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = TextSecondaryDark)
            }
        }
    )
}
