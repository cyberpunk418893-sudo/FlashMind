package com.example.ui.components

import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.fragment.app.FragmentActivity
import com.example.security.ActiveVaultSession
import com.example.security.BiometricVaultGate
import com.example.security.HardenedAuthVaultEngine
import com.example.security.OtpFormatHelper
import com.example.security.VaultAuthResult
import com.example.ui.theme.AyzenixDefaults
import com.example.ui.theme.HackerMatrixGreen
import com.example.ui.theme.LocalAyzenixGlassMood
import com.example.ui.theme.MidnightInk
import com.example.util.findActivity

/**
 * First-run modal to claim the Owner's Admin ID & Password when not already pre-configured via Secrets.
 * Once claimed, Admin logs in directly on the unified Sign In panel alongside regular users.
 */
@Composable
fun FirstRunAdminClaimDialog(
    context: Context,
    vaultEngine: HardenedAuthVaultEngine,
    onClaimed: (ActiveVaultSession) -> Unit,
    onDismiss: () -> Unit
) {
    val mood = LocalAyzenixGlassMood.current
    val textFieldColors = AyzenixDefaults.cyberTextFieldColors()

    var adminId by rememberSaveable { mutableStateOf("") }
    var displayName by rememberSaveable { mutableStateOf("Root Admin") }
    var adminEmail by rememberSaveable { mutableStateOf("") }
    var adminPhone by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var confirmPassword by rememberSaveable { mutableStateOf("") }
    var totpSecret by rememberSaveable { mutableStateOf(HardenedAuthVaultEngine.generateBase32Secret()) }
    var totpCode by rememberSaveable { mutableStateOf("") }
    var localError by remember { mutableStateOf<String?>(null) }
    var isSubmitting by remember { mutableStateOf(false) }

    val pwCheck = remember(password, adminId) {
        HardenedAuthVaultEngine.validatePasswordPolicy(
            password = password,
            accountId = adminId,
            isAdmin = true
        )
    }

    Dialog(
        onDismissRequest = { if (!isSubmitting) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            color = AyzenixDefaults.dialogContainerColor(),
            shape = RoundedCornerShape(24.dp),
            border = BorderStroke(1.dp, mood.accentPrimary.copy(alpha = 0.28f)),
            shadowElevation = 16.dp,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 440.dp)
                .padding(horizontal = 16.dp, vertical = 24.dp)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.AdminPanelSettings, contentDescription = null, tint = mood.accentPrimary)
                    Text(
                        text = "Setup Owner Admin ID",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 460.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Set your Owner Admin ID & Sovereign Password (10+ chars). Afterward, log in from the same main Sign In screen.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFCBD5E1)
                    )

                    if (!localError.isNullOrBlank()) {
                        Text(
                            text = localError!!,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFFFCA5A5),
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    OutlinedTextField(
                        value = adminId,
                        onValueChange = { adminId = it },
                        label = { Text("Admin ID *") },
                        placeholder = { Text("e.g. ayush.root") },
                        singleLine = true,
                        colors = textFieldColors,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_setup_id_input")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = displayName,
                            onValueChange = { displayName = it },
                            label = { Text("Name") },
                            singleLine = true,
                            colors = textFieldColors,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = adminEmail,
                            onValueChange = { adminEmail = it },
                            label = { Text("Gmail (Optional)") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                            colors = textFieldColors,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        )
                    }

                    HardenedPasswordField(
                        value = password,
                        onValueChange = { password = it },
                        label = "Admin Password (10+ chars) *",
                        placeholder = "A-Z, a-z, 0-9 & symbol",
                        testTag = "admin_setup_password_input"
                    )
                    PasswordStrengthMeter(validation = pwCheck, isAdmin = true)

                    HardenedPasswordField(
                        value = confirmPassword,
                        onValueChange = { confirmPassword = it },
                        label = "Confirm Admin Password *",
                        placeholder = "Re-enter password",
                        testTag = "admin_setup_confirm_password_input"
                    )

                    AuthenticatorQrSetupCard(
                        accountLabel = adminId.ifBlank { "admin" },
                        secretBase32 = totpSecret,
                        otpInput = totpCode,
                        onOtpInputChange = { totpCode = it },
                        onRegenerateSecret = { totpSecret = HardenedAuthVaultEngine.generateBase32Secret() },
                        accent = HackerMatrixGreen,
                        otpTag = "admin_setup_totp_input"
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = onDismiss,
                        enabled = !isSubmitting,
                        modifier = Modifier.height(48.dp)
                    ) {
                        Text("Cancel")
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            localError = null
                            if (password != confirmPassword) {
                                localError = "Admin passwords do not match."
                                return@Button
                            }
                            if (!HardenedAuthVaultEngine.verifyTotpCode(totpSecret, totpCode)) {
                                localError = "Add the 2FA key to your Authenticator app and enter the 6-digit code."
                                return@Button
                            }
                            val normalizedPhone = if (adminPhone.isNotBlank()) {
                                OtpFormatHelper.normalizePhoneE164(adminPhone)
                            } else ""
                            val finalizeInit: () -> Unit = {
                                when (
                                    val res = vaultEngine.initializeAdminVault(
                                        adminId = adminId,
                                        displayName = displayName,
                                        adminEmail = adminEmail,
                                        adminPhone = normalizedPhone,
                                        password = password,
                                        totpSecretBase32 = totpSecret
                                    )
                                ) {
                                    is VaultAuthResult.Success -> {
                                        isSubmitting = false
                                        onClaimed(res.session)
                                    }
                                    is VaultAuthResult.Failure -> {
                                        isSubmitting = false
                                        localError = res.message
                                    }
                                }
                            }
                            isSubmitting = true
                            val act = context.findActivity() as? FragmentActivity
                            if (act != null) {
                                BiometricVaultGate.authenticateVaultPortal(
                                    activity = act,
                                    title = "LOCK OWNER ADMIN ID",
                                    subtitle = "Confirm device fingerprint or PIN",
                                    onSuccess = finalizeInit,
                                    onError = { bioErr ->
                                        isSubmitting = false
                                        localError = bioErr
                                    }
                                )
                            } else {
                                finalizeInit()
                            }
                        },
                        enabled = !isSubmitting,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = HackerMatrixGreen,
                            contentColor = MidnightInk
                        ),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("admin_setup_submit_button")
                    ) {
                        if (isSubmitting) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), color = MidnightInk, strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Rounded.Fingerprint, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Save Admin ID", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}
