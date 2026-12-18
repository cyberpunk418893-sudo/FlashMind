package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.security.GmailOtpRelayEngine
import com.example.security.HardenedAuthVaultEngine
import com.example.security.PasswordStrengthTier
import com.example.security.PasswordValidationResult
import com.example.ui.theme.AyzenixDefaults
import com.example.ui.theme.LocalAyzenixGlassMood
import com.example.ui.theme.MidnightInk

enum class SecondFactorChannel(val label: String, val icon: ImageVector) {
    AUTHENTICATOR_TOTP("Authenticator", Icons.Rounded.QrCode2),
    MOBILE_SMS_OTP("Mobile OTP", Icons.Rounded.PhoneAndroid),
    GMAIL_OTP("Gmail OTP", Icons.Rounded.Email)
}

@Composable
fun PasswordStrengthMeter(
    validation: PasswordValidationResult,
    isAdmin: Boolean,
    modifier: Modifier = Modifier
) {
    val barColor = when (validation.tier) {
        PasswordStrengthTier.WEAK -> Color(0xFFEF4444)
        PasswordStrengthTier.FAIR -> Color(0xFFF59E0B)
        PasswordStrengthTier.STRONG -> Color(0xFF10B981)
        PasswordStrengthTier.SOVEREIGN -> Color(0xFF00F0FF)
    }
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (isAdmin) "Admin Vault Strength" else "Password Security",
                style = MaterialTheme.typography.labelSmall,
                color = Color(0xFF9EA5B8)
            )
            Text(
                text = "${validation.tier.label} • PBKDF2-120k",
                style = MaterialTheme.typography.labelSmall,
                color = barColor,
                fontWeight = FontWeight.Bold
            )
        }
        LinearProgressIndicator(
            progress = { (validation.score / 100f).coerceIn(0.06f, 1f) },
            color = barColor,
            trackColor = Color.White.copy(alpha = 0.08f),
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(CircleShape)
        )
        if (validation.missingRules.isNotEmpty()) {
            Text(
                text = "Required: ${validation.missingRules.joinToString(" • ")}",
                style = MaterialTheme.typography.labelSmall,
                color = Color(0xFFFCA5A5)
            )
        }
    }
}

@Composable
fun HardenedPasswordField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String,
    testTag: String,
    modifier: Modifier = Modifier
) {
    var visible by remember { mutableStateOf(false) }
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        placeholder = { Text(placeholder) },
        singleLine = true,
        leadingIcon = {
            Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
        },
        trailingIcon = {
            IconButton(
                onClick = { visible = !visible },
                modifier = Modifier.testTag("${testTag}_toggle")
            ) {
                Icon(
                    imageVector = if (visible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                    contentDescription = if (visible) "Hide password" else "Show password"
                )
            }
        },
        visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
        colors = AyzenixDefaults.cyberTextFieldColors(),
        shape = RoundedCornerShape(14.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag(testTag)
    )
}

@Composable
fun ChannelSelectorRow(
    selectedChannel: SecondFactorChannel,
    onSelectChannel: (SecondFactorChannel) -> Unit,
    accent: Color,
    tagPrefix: String,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        SecondFactorChannel.entries.forEach { channel ->
            val selected = channel == selectedChannel
            Surface(
                color = if (selected) accent.copy(alpha = 0.20f) else Color.White.copy(alpha = 0.04f),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(
                    width = if (selected) 1.4.dp else 1.dp,
                    color = if (selected) accent else Color.White.copy(alpha = 0.12f)
                ),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .clickable { onSelectChannel(channel) }
                    .testTag("${tagPrefix}_${channel.name.lowercase()}")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = channel.icon,
                        contentDescription = channel.label,
                        tint = if (selected) accent else Color(0xFF9EA5B8),
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = channel.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (selected) Color.White else Color(0xFF9EA5B8),
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
fun AuthenticatorQrSetupCard(
    accountLabel: String,
    secretBase32: String,
    otpInput: String,
    onOtpInputChange: (String) -> Unit,
    onRegenerateSecret: () -> Unit,
    accent: Color,
    otpTag: String,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var copiedSecret by remember { mutableStateOf(false) }
    val otpUri = remember(accountLabel, secretBase32) {
        HardenedAuthVaultEngine.buildOtpAuthUri(
            accountLabel = accountLabel.ifBlank { "flashmind_user" },
            base32Secret = secretBase32
        )
    }
    val qrBitmap = remember(otpUri) {
        HardenedAuthVaultEngine.renderQrBitmap(otpUri, sizePx = 280)?.asImageBitmap()
    }

    Surface(
        color = Color(0xFF0A1220),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Rounded.QrCode2, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                    Text(
                        text = "Authenticator 2FA Setup (RFC 6238)",
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                }
                IconButton(
                    onClick = {
                        copiedSecret = false
                        onRegenerateSecret()
                    }
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = "Generate new 2FA secret",
                        tint = accent
                    )
                }
            }

            Text(
                text = "Scan QR or copy the Base32 key into Google Authenticator / Aegis, then enter the live 6-digit code:",
                style = MaterialTheme.typography.labelSmall,
                color = Color(0xFF9EA5B8)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (qrBitmap != null) {
                    Box(
                        modifier = Modifier
                            .size(92.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color.White)
                            .padding(4.dp)
                    ) {
                        Image(
                            bitmap = qrBitmap,
                            contentDescription = "2FA Authenticator QR code",
                            modifier = Modifier.size(84.dp)
                        )
                    }
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "Secret Key:",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFF9EA5B8)
                    )
                    Text(
                        text = secretBase32,
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                        color = accent,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    OutlinedButton(
                        onClick = {
                            runCatching {
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                cm?.setPrimaryClip(ClipData.newPlainText("FlashMind 2FA Key", secretBase32))
                                copiedSecret = true
                            }
                        },
                        border = BorderStroke(1.dp, accent.copy(alpha = 0.4f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (copiedSecret) "Copied Key" else "Copy 2FA Key")
                    }
                }
            }

            OutlinedTextField(
                value = otpInput,
                onValueChange = { raw -> onOtpInputChange(raw.filter { it.isDigit() }.take(6)) },
                label = { Text("Enter 6-digit Authenticator Code *") },
                placeholder = { Text("123456") },
                singleLine = true,
                leadingIcon = {
                    Icon(Icons.Rounded.Key, contentDescription = null, modifier = Modifier.size(18.dp))
                },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                colors = AyzenixDefaults.cyberTextFieldColors(),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag(otpTag)
            )
        }
    }
}

@Composable
fun GmailOtpActionBox(
    email: String,
    onEmailChange: (String) -> Unit,
    otpCode: String,
    onOtpCodeChange: (String) -> Unit,
    otpSentHint: String?,
    isSending: Boolean,
    relayConfigured: Boolean,
    onSendGmailOtp: () -> Unit,
    onConfigureRelay: () -> Unit,
    accent: Color,
    emailTag: String,
    otpTag: String,
    sendButtonTag: String
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            value = email,
            onValueChange = onEmailChange,
            label = { Text("Real Gmail Address *") },
            placeholder = { Text("yourname@gmail.com") },
            singleLine = true,
            leadingIcon = {
                Icon(Icons.Rounded.Email, contentDescription = null, modifier = Modifier.size(18.dp))
            },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
            colors = AyzenixDefaults.cyberTextFieldColors(),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag(emailTag)
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = onSendGmailOtp,
                enabled = !isSending,
                colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = MidnightInk),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag(sendButtonTag)
            ) {
                if (isSending) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), color = MidnightInk, strokeWidth = 2.dp)
                } else {
                    Text(if (otpSentHint != null) "Resend Gmail OTP" else "Send Gmail OTP", fontWeight = FontWeight.Bold)
                }
            }
            OutlinedButton(
                onClick = onConfigureRelay,
                border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("${sendButtonTag}_config_relay")
            ) {
                Text(if (relayConfigured) "Relay Ready" else "Setup Mailer")
            }
        }

        if (!otpSentHint.isNullOrBlank()) {
            Text(
                text = otpSentHint,
                style = MaterialTheme.typography.labelSmall,
                color = Color(0xFF86EFAC)
            )
        }

        OutlinedTextField(
            value = otpCode,
            onValueChange = { raw -> onOtpCodeChange(raw.filter { it.isDigit() }.take(6)) },
            label = { Text("6-Digit Gmail OTP *") },
            placeholder = { Text("Check your Gmail inbox") },
            singleLine = true,
            leadingIcon = {
                Icon(Icons.Rounded.Shield, contentDescription = null, modifier = Modifier.size(18.dp))
            },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            colors = AyzenixDefaults.cyberTextFieldColors(),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag(otpTag)
        )
    }
}

@Composable
fun MobileSmsOtpActionBox(
    phoneNumber: String,
    onPhoneChange: (String) -> Unit,
    smsCode: String,
    onSmsCodeChange: (String) -> Unit,
    smsSentHint: String?,
    isSending: Boolean,
    onSendSmsOtp: () -> Unit,
    accent: Color,
    phoneTag: String,
    otpTag: String,
    sendButtonTag: String
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            value = phoneNumber,
            onValueChange = onPhoneChange,
            label = { Text("Mobile Number (SMS OTP) *") },
            placeholder = { Text("+9198XXXXXXXX or 10-digit number") },
            singleLine = true,
            leadingIcon = {
                Icon(Icons.Rounded.PhoneAndroid, contentDescription = null, modifier = Modifier.size(18.dp))
            },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
            colors = AyzenixDefaults.cyberTextFieldColors(),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag(phoneTag)
        )

        Button(
            onClick = onSendSmsOtp,
            enabled = !isSending,
            colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = MidnightInk),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag(sendButtonTag)
        ) {
            if (isSending) {
                CircularProgressIndicator(modifier = Modifier.size(18.dp), color = MidnightInk, strokeWidth = 2.dp)
            } else {
                Text(if (smsSentHint != null) "Resend Real SMS OTP" else "Send Real SMS OTP", fontWeight = FontWeight.Bold)
            }
        }

        if (!smsSentHint.isNullOrBlank()) {
            Text(
                text = smsSentHint,
                style = MaterialTheme.typography.labelSmall,
                color = Color(0xFF86EFAC)
            )
        }

        OutlinedTextField(
            value = smsCode,
            onValueChange = { raw -> onSmsCodeChange(raw.filter { it.isDigit() }.take(6)) },
            label = { Text("6-Digit SMS OTP Code *") },
            placeholder = { Text("Enter SMS code") },
            singleLine = true,
            leadingIcon = {
                Icon(Icons.Rounded.Key, contentDescription = null, modifier = Modifier.size(18.dp))
            },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            colors = AyzenixDefaults.cyberTextFieldColors(),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag(otpTag)
        )
    }
}

@Composable
fun GmailOtpRelayConfigDialog(
    initialUrl: String,
    onSaveUrl: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val mood = LocalAyzenixGlassMood.current
    var urlInput by remember(initialUrl) { mutableStateOf(initialUrl) }
    var copiedScript by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = AyzenixDefaults.dialogContainerColor(),
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Rounded.Email, contentDescription = null, tint = mood.accentPrimary)
                Text("Real Gmail OTP Relay Setup", fontWeight = FontWeight.Bold)
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "For real OTP emails in Gmail without fake codes, paste your HTTPS mailer endpoint (e.g. a free Google Apps Script Web App deployed from script.google.com).",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFFCBD5E1)
                )
                OutlinedTextField(
                    value = urlInput,
                    onValueChange = { urlInput = it },
                    label = { Text("HTTPS Mailer Webhook URL *") },
                    placeholder = { Text("https://script.google.com/macros/s/.../exec") },
                    singleLine = true,
                    colors = AyzenixDefaults.cyberTextFieldColors(),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("gmail_relay_url_input")
                )
                OutlinedButton(
                    onClick = {
                        runCatching {
                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                            cm?.setPrimaryClip(
                                ClipData.newPlainText("Apps Script Mailer", GmailOtpRelayEngine.GOOGLE_APPS_SCRIPT_TEMPLATE)
                            )
                            copiedScript = true
                        }
                    },
                    border = BorderStroke(1.dp, mood.accentSecondary.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (copiedScript) "Apps Script Copied!" else "Copy Google Apps Script Mailer Code")
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSaveUrl(urlInput) },
                modifier = Modifier
                    .height(48.dp)
                    .testTag("gmail_relay_save_button")
            ) {
                Text("Save HTTPS Relay", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.height(48.dp)
            ) {
                Text("Close")
            }
        }
    )
}
