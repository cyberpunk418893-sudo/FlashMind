package com.example.ui.components

import android.content.Context
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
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
import androidx.fragment.app.FragmentActivity
import com.example.BuildConfig
import com.example.security.ActiveVaultSession
import com.example.security.BiometricVaultGate
import com.example.security.GmailOtpRelayEngine
import com.example.security.GmailOtpSendOutcome
import com.example.security.GmailOtpVerifyOutcome
import com.example.security.HardenedAuthVaultEngine
import com.example.security.OtpFormatHelper
import com.example.security.PhoneOtpHelper
import com.example.security.PhoneOtpSendResult
import com.example.security.VaultAuthResult
import com.example.ui.theme.AyzenixDefaults
import com.example.ui.theme.LocalAyzenixGlassMood
import com.example.ui.theme.MidnightInk
import com.example.util.findActivity
import com.google.firebase.auth.PhoneAuthProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun UserSignInVaultCard(
    context: Context,
    scope: CoroutineScope,
    vaultEngine: HardenedAuthVaultEngine,
    gmailRelay: GmailOtpRelayEngine,
    relayConfigured: Boolean,
    isLoading: Boolean,
    onLoadingChange: (Boolean) -> Unit,
    onError: (String?) -> Unit,
    onOpenRelayConfig: () -> Unit,
    onVaultAuthenticated: (ActiveVaultSession) -> Unit,
    onFirebasePhoneAuthenticated: () -> Unit
) {
    val activeMood = LocalAyzenixGlassMood.current
    val textFieldColors = AyzenixDefaults.cyberTextFieldColors()

    var usePasswordlessSms by rememberSaveable { mutableStateOf(false) }
    var accountIdInput by rememberSaveable { mutableStateOf("") }
    var passwordInput by rememberSaveable { mutableStateOf("") }
    var loginChannel by rememberSaveable { mutableStateOf(SecondFactorChannel.AUTHENTICATOR_TOTP) }
    var loginOtpCode by rememberSaveable { mutableStateOf("") }
    var loginEmail by rememberSaveable { mutableStateOf("") }
    var loginPhone by rememberSaveable { mutableStateOf("") }
    var smsVerificationId by rememberSaveable { mutableStateOf<String?>(null) }
    var smsResendToken by remember { mutableStateOf<PhoneAuthProvider.ForceResendingToken?>(null) }
    var smsAutoVerified by remember { mutableStateOf(false) }
    var gmailOtpHint by remember { mutableStateOf<String?>(null) }
    var smsOtpHint by remember { mutableStateOf<String?>(null) }
    var isSendingOtp by remember { mutableStateOf(false) }
    var lockoutRemainingSec by remember { mutableLongStateOf(0L) }

    LaunchedEffect(accountIdInput) {
        val contact = vaultEngine.findAnyContactById(accountIdInput)
        if (contact != null) {
            if (loginEmail.isBlank() && contact.first.isNotBlank()) loginEmail = contact.first
            if (loginPhone.isBlank() && contact.second.isNotBlank()) loginPhone = contact.second
        }
    }

    LaunchedEffect(accountIdInput, lockoutRemainingSec) {
        val initial = vaultEngine.getUnifiedLockoutRemainingSeconds(accountIdInput)
        if (initial > 0L) lockoutRemainingSec = initial
        while (lockoutRemainingSec > 0L) {
            delay(1_000L)
            lockoutRemainingSec = vaultEngine.getUnifiedLockoutRemainingSeconds(accountIdInput)
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (!usePasswordlessSms) {
            if (lockoutRemainingSec > 0L) {
                Surface(
                    color = Color(0xFF450A0A),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, Color(0xFFF87171).copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Brute-Force Shield: Locked for ${lockoutRemainingSec}s.",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color(0xFFFEE2E2),
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            OutlinedTextField(
                value = accountIdInput,
                onValueChange = { accountIdInput = it },
                label = { Text("User / Admin ID *") },
                placeholder = { Text("Enter ID") },
                singleLine = true,
                leadingIcon = {
                    Icon(Icons.Rounded.Person, contentDescription = null, modifier = Modifier.size(18.dp))
                },
                colors = textFieldColors,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("login_user_id_input")
            )

            HardenedPasswordField(
                value = passwordInput,
                onValueChange = { passwordInput = it },
                label = "Password *",
                placeholder = "Enter password",
                testTag = "login_password_input"
            )

            ChannelSelectorRow(
                selectedChannel = loginChannel,
                onSelectChannel = {
                    loginChannel = it
                    loginOtpCode = ""
                    onError(null)
                },
                accent = activeMood.accentPrimary,
                tagPrefix = "login_2fa"
            )

            when (loginChannel) {
                SecondFactorChannel.AUTHENTICATOR_TOTP -> {
                    OutlinedTextField(
                        value = loginOtpCode,
                        onValueChange = { raw -> loginOtpCode = raw.filter { it.isDigit() }.take(6) },
                        label = { Text("6-Digit 2FA Code") },
                        placeholder = { Text("From Authenticator app") },
                        singleLine = true,
                        leadingIcon = {
                            Icon(Icons.Rounded.Key, contentDescription = null, modifier = Modifier.size(18.dp))
                        },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        colors = textFieldColors,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("login_otp_input")
                    )
                }

                SecondFactorChannel.GMAIL_OTP -> {
                    GmailOtpActionBox(
                        email = loginEmail,
                        onEmailChange = { loginEmail = it },
                        otpCode = loginOtpCode,
                        onOtpCodeChange = { loginOtpCode = it },
                        otpSentHint = gmailOtpHint,
                        isSending = isSendingOtp,
                        relayConfigured = relayConfigured,
                        onSendGmailOtp = {
                            onError(null)
                            isSendingOtp = true
                            scope.launch {
                                when (val res = gmailRelay.sendRealGmailOtp(loginEmail, accountRoleLabel = "ACCOUNT")) {
                                    is GmailOtpSendOutcome.Sent -> {
                                        gmailOtpHint = "OTP sent to ${res.maskedEmail} (valid 5 min)."
                                    }
                                    is GmailOtpSendOutcome.MissingRelayConfiguration -> {
                                        onError(res.message)
                                        onOpenRelayConfig()
                                    }
                                    is GmailOtpSendOutcome.Failed -> {
                                        onError(res.message)
                                    }
                                }
                                isSendingOtp = false
                            }
                        },
                        onConfigureRelay = onOpenRelayConfig,
                        accent = activeMood.accentPrimary,
                        emailTag = "login_gmail_input",
                        otpTag = "login_otp_input",
                        sendButtonTag = "login_send_gmail_otp_button"
                    )
                }

                SecondFactorChannel.MOBILE_SMS_OTP -> {
                    MobileSmsOtpActionBox(
                        phoneNumber = loginPhone,
                        onPhoneChange = { loginPhone = it },
                        smsCode = loginOtpCode,
                        onSmsCodeChange = { loginOtpCode = it },
                        smsSentHint = smsOtpHint,
                        isSending = isSendingOtp,
                        onSendSmsOtp = {
                            val act = context.findActivity()
                            if (act == null) {
                                onError("Active window unavailable for SMS verification.")
                                return@MobileSmsOtpActionBox
                            }
                            onError(null)
                            isSendingOtp = true
                            PhoneOtpHelper.sendSmsOtp(act, loginPhone, smsResendToken) { result ->
                                isSendingOtp = false
                                when (result) {
                                    is PhoneOtpSendResult.CodeSent -> {
                                        smsVerificationId = result.verificationId
                                        smsResendToken = result.resendToken
                                        smsOtpHint = "Real SMS OTP sent to mobile."
                                    }
                                    is PhoneOtpSendResult.AutoVerified -> {
                                        smsAutoVerified = true
                                        smsOtpHint = "Mobile verified automatically."
                                    }
                                    is PhoneOtpSendResult.Failed -> onError(result.message)
                                }
                            }
                        },
                        accent = activeMood.accentPrimary,
                        phoneTag = "login_phone_input",
                        otpTag = "login_otp_input",
                        sendButtonTag = "login_send_sms_otp_button"
                    )
                }
            }

            Button(
                onClick = {
                    onError(null)
                    if (accountIdInput.isBlank() || passwordInput.isBlank()) {
                        onError("Enter both ID and Password.")
                        return@Button
                    }
                    onLoadingChange(true)
                    scope.launch {
                        val externalVerified = when (loginChannel) {
                            SecondFactorChannel.AUTHENTICATOR_TOTP -> false
                            SecondFactorChannel.GMAIL_OTP -> {
                                when (val v = gmailRelay.verifyGmailOtp(loginEmail, loginOtpCode)) {
                                    is GmailOtpVerifyOutcome.Verified -> true
                                    is GmailOtpVerifyOutcome.Failed -> {
                                        onLoadingChange(false)
                                        onError(v.message)
                                        return@launch
                                    }
                                }
                            }
                            SecondFactorChannel.MOBILE_SMS_OTP -> {
                                if (smsAutoVerified) {
                                    true
                                } else {
                                    val vid = smsVerificationId
                                    if (vid.isNullOrBlank()) {
                                        onLoadingChange(false)
                                        onError("Tap Send Real SMS OTP first.")
                                        return@launch
                                    }
                                    val smsRes = PhoneOtpHelper.verifySmsOtpCode(vid, loginOtpCode)
                                    if (smsRes.isFailure) {
                                        onLoadingChange(false)
                                        onError(smsRes.exceptionOrNull()?.localizedMessage ?: "Invalid SMS OTP.")
                                        return@launch
                                    }
                                    true
                                }
                            }
                        }

                        val configuredAdminId = HardenedAuthVaultEngine.resolveConfiguredAdminSecret(
                            runCatching { BuildConfig.FLASHMIND_ADMIN_ID }.getOrDefault("")
                        )
                        val configuredAdminPasscode = HardenedAuthVaultEngine.resolveConfiguredAdminSecret(
                            runCatching { BuildConfig.FLASHMIND_ADMIN_PASSCODE }.getOrDefault("")
                        )

                        when (
                            val authRes = vaultEngine.authenticateUnified(
                                accountId = accountIdInput,
                                password = passwordInput,
                                totpCode = if (loginChannel == SecondFactorChannel.AUTHENTICATOR_TOTP) loginOtpCode else "",
                                externalOtpVerified = externalVerified,
                                configuredAdminId = configuredAdminId,
                                configuredAdminPasscode = configuredAdminPasscode,
                                authLabel = loginChannel.label
                            )
                        ) {
                            is VaultAuthResult.Failure -> {
                                onLoadingChange(false)
                                if (authRes.lockedRemainingSeconds > 0L) {
                                    lockoutRemainingSec = authRes.lockedRemainingSeconds
                                }
                                onError(authRes.message)
                            }
                            is VaultAuthResult.Success -> {
                                if (authRes.session.isAdmin) {
                                    val fragmentActivity = context.findActivity() as? FragmentActivity
                                    if (fragmentActivity != null) {
                                        BiometricVaultGate.authenticateVaultPortal(
                                            activity = fragmentActivity,
                                            title = "VERIFY ADMIN IDENTITY",
                                            subtitle = "Confirm device fingerprint or PIN",
                                            onSuccess = {
                                                onLoadingChange(false)
                                                onVaultAuthenticated(authRes.session)
                                            },
                                            onError = { bioErr ->
                                                vaultEngine.clearActiveSession()
                                                onLoadingChange(false)
                                                onError(bioErr)
                                            }
                                        )
                                    } else {
                                        onLoadingChange(false)
                                        onVaultAuthenticated(authRes.session)
                                    }
                                } else {
                                    onLoadingChange(false)
                                    onVaultAuthenticated(authRes.session)
                                }
                            }
                        }
                    }
                },
                enabled = !isLoading && lockoutRemainingSec == 0L,
                colors = ButtonDefaults.buttonColors(
                    containerColor = activeMood.accentPrimary,
                    contentColor = MidnightInk
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("login_vault_submit_button")
            ) {
                if (isLoading) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), color = MidnightInk, strokeWidth = 2.dp)
                } else {
                    Icon(Icons.Rounded.VerifiedUser, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Sign In", fontWeight = FontWeight.ExtraBold)
                }
            }
        } else {
            MobileSmsOtpActionBox(
                phoneNumber = loginPhone,
                onPhoneChange = { loginPhone = it },
                smsCode = loginOtpCode,
                onSmsCodeChange = { loginOtpCode = it },
                smsSentHint = smsOtpHint,
                isSending = isSendingOtp,
                onSendSmsOtp = {
                    val act = context.findActivity()
                    if (act == null) {
                        onError("Active window unavailable for SMS verification.")
                        return@MobileSmsOtpActionBox
                    }
                    onError(null)
                    isSendingOtp = true
                    PhoneOtpHelper.sendSmsOtp(act, loginPhone, smsResendToken) { result ->
                        isSendingOtp = false
                        when (result) {
                            is PhoneOtpSendResult.CodeSent -> {
                                smsVerificationId = result.verificationId
                                smsResendToken = result.resendToken
                                smsOtpHint = "Real SMS OTP sent via Firebase Auth."
                            }
                            is PhoneOtpSendResult.AutoVerified -> onFirebasePhoneAuthenticated()
                            is PhoneOtpSendResult.Failed -> onError(result.message)
                        }
                    }
                },
                accent = activeMood.accentSecondary,
                phoneTag = "direct_sms_phone_input",
                otpTag = "direct_sms_otp_input",
                sendButtonTag = "direct_sms_send_button"
            )

            Button(
                onClick = {
                    val vid = smsVerificationId
                    if (vid.isNullOrBlank()) {
                        onError("Tap Send Real SMS OTP first.")
                        return@Button
                    }
                    onError(null)
                    onLoadingChange(true)
                    scope.launch {
                        val res = PhoneOtpHelper.verifySmsOtpCode(vid, loginOtpCode)
                        onLoadingChange(false)
                        if (res.isSuccess) {
                            onFirebasePhoneAuthenticated()
                        } else {
                            onError(res.exceptionOrNull()?.localizedMessage ?: "Invalid SMS OTP code.")
                        }
                    }
                },
                enabled = !isLoading,
                colors = ButtonDefaults.buttonColors(
                    containerColor = activeMood.accentSecondary,
                    contentColor = MidnightInk
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("direct_sms_verify_button")
            ) {
                if (isLoading) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), color = MidnightInk, strokeWidth = 2.dp)
                } else {
                    Icon(Icons.Rounded.PhoneAndroid, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Verify SMS OTP", fontWeight = FontWeight.ExtraBold)
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center
        ) {
            TextButton(
                onClick = {
                    usePasswordlessSms = !usePasswordlessSms
                    onError(null)
                },
                modifier = Modifier
                    .height(48.dp)
                    .testTag("login_track_mobile_otp")
            ) {
                Text(
                    text = if (usePasswordlessSms) "Back to ID & Password" else "Sign in with Phone SMS only",
                    style = MaterialTheme.typography.labelMedium,
                    color = activeMood.accentSecondary,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
fun UserRegisterVaultCard(
    context: Context,
    scope: CoroutineScope,
    vaultEngine: HardenedAuthVaultEngine,
    gmailRelay: GmailOtpRelayEngine,
    relayConfigured: Boolean,
    fullName: String,
    onFullNameChange: (String) -> Unit,
    rollNumber: String,
    onRollNumberChange: (String) -> Unit,
    course: String,
    onCourseChange: (String) -> Unit,
    isLoading: Boolean,
    onLoadingChange: (Boolean) -> Unit,
    onError: (String?) -> Unit,
    onOpenRelayConfig: () -> Unit,
    onVaultRegistered: (ActiveVaultSession) -> Unit
) {
    val activeMood = LocalAyzenixGlassMood.current
    val textFieldColors = AyzenixDefaults.cyberTextFieldColors()

    var regUserId by rememberSaveable { mutableStateOf("") }
    var regEmail by rememberSaveable { mutableStateOf("") }
    var regPhone by rememberSaveable { mutableStateOf("") }
    var regPassword by rememberSaveable { mutableStateOf("") }
    var regConfirmPassword by rememberSaveable { mutableStateOf("") }
    var regChannel by rememberSaveable { mutableStateOf(SecondFactorChannel.AUTHENTICATOR_TOTP) }
    var totpSecret by rememberSaveable { mutableStateOf(HardenedAuthVaultEngine.generateBase32Secret()) }
    var regOtpCode by rememberSaveable { mutableStateOf("") }
    var smsVerificationId by rememberSaveable { mutableStateOf<String?>(null) }
    var smsResendToken by remember { mutableStateOf<PhoneAuthProvider.ForceResendingToken?>(null) }
    var smsAutoVerified by remember { mutableStateOf(false) }
    var gmailOtpHint by remember { mutableStateOf<String?>(null) }
    var smsOtpHint by remember { mutableStateOf<String?>(null) }
    var isSendingOtp by remember { mutableStateOf(false) }

    val pwValidation = remember(regPassword, regUserId) {
        HardenedAuthVaultEngine.validatePasswordPolicy(
            password = regPassword,
            accountId = regUserId,
            isAdmin = false
        )
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = fullName,
                onValueChange = onFullNameChange,
                label = { Text("Full Name *") },
                placeholder = { Text("Ayush Kumar") },
                singleLine = true,
                colors = textFieldColors,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag("register_name_input")
            )
            OutlinedTextField(
                value = rollNumber,
                onValueChange = onRollNumberChange,
                label = { Text("Roll No *") },
                placeholder = { Text("CS-042") },
                singleLine = true,
                colors = textFieldColors,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .weight(0.85f)
                    .testTag("register_roll_input")
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = regUserId,
                onValueChange = { regUserId = it },
                label = { Text("User ID *") },
                placeholder = { Text("ayush.2026") },
                singleLine = true,
                leadingIcon = {
                    Icon(Icons.Rounded.Badge, contentDescription = null, modifier = Modifier.size(16.dp))
                },
                colors = textFieldColors,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag("register_user_id_input")
            )
            OutlinedTextField(
                value = course,
                onValueChange = onCourseChange,
                label = { Text("Course") },
                placeholder = { Text("B.Tech") },
                leadingIcon = {
                    Icon(Icons.Rounded.School, contentDescription = null, modifier = Modifier.size(16.dp))
                },
                singleLine = true,
                colors = textFieldColors,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .weight(0.85f)
                    .testTag("register_course_input")
            )
        }

        HardenedPasswordField(
            value = regPassword,
            onValueChange = { regPassword = it },
            label = "Strong Password *",
            placeholder = "8+ chars: A-Z, a-z, 0-9 & symbol",
            testTag = "register_password_input"
        )
        AnimatedVisibility(visible = regPassword.isNotEmpty()) {
            PasswordStrengthMeter(validation = pwValidation, isAdmin = false)
        }

        HardenedPasswordField(
            value = regConfirmPassword,
            onValueChange = { regConfirmPassword = it },
            label = "Confirm Password *",
            placeholder = "Re-enter password",
            testTag = "register_confirm_password_input"
        )

        ChannelSelectorRow(
            selectedChannel = regChannel,
            onSelectChannel = {
                regChannel = it
                regOtpCode = ""
                onError(null)
            },
            accent = activeMood.accentSecondary,
            tagPrefix = "register_2fa"
        )

        when (regChannel) {
            SecondFactorChannel.AUTHENTICATOR_TOTP -> {
                AuthenticatorQrSetupCard(
                    accountLabel = regUserId.ifBlank { rollNumber.ifBlank { "student" } },
                    secretBase32 = totpSecret,
                    otpInput = regOtpCode,
                    onOtpInputChange = { regOtpCode = it },
                    onRegenerateSecret = { totpSecret = HardenedAuthVaultEngine.generateBase32Secret() },
                    accent = activeMood.accentSecondary,
                    otpTag = "register_otp_input"
                )
            }

            SecondFactorChannel.GMAIL_OTP -> {
                GmailOtpActionBox(
                    email = regEmail,
                    onEmailChange = { regEmail = it },
                    otpCode = regOtpCode,
                    onOtpCodeChange = { regOtpCode = it },
                    otpSentHint = gmailOtpHint,
                    isSending = isSendingOtp,
                    relayConfigured = relayConfigured,
                    onSendGmailOtp = {
                        onError(null)
                        isSendingOtp = true
                        scope.launch {
                            when (val res = gmailRelay.sendRealGmailOtp(regEmail, accountRoleLabel = "USER")) {
                                is GmailOtpSendOutcome.Sent -> {
                                    gmailOtpHint = "OTP sent to ${res.maskedEmail} (valid 5 min)."
                                }
                                is GmailOtpSendOutcome.MissingRelayConfiguration -> {
                                    onError(res.message)
                                    onOpenRelayConfig()
                                }
                                is GmailOtpSendOutcome.Failed -> {
                                    onError(res.message)
                                }
                            }
                            isSendingOtp = false
                        }
                    },
                    onConfigureRelay = onOpenRelayConfig,
                    accent = activeMood.accentSecondary,
                    emailTag = "register_gmail_input",
                    otpTag = "register_otp_input",
                    sendButtonTag = "register_send_gmail_otp_button"
                )
            }

            SecondFactorChannel.MOBILE_SMS_OTP -> {
                MobileSmsOtpActionBox(
                    phoneNumber = regPhone,
                    onPhoneChange = { regPhone = it },
                    smsCode = regOtpCode,
                    onSmsCodeChange = { regOtpCode = it },
                    smsSentHint = smsOtpHint,
                    isSending = isSendingOtp,
                    onSendSmsOtp = {
                        val act = context.findActivity()
                        if (act == null) {
                            onError("Active window unavailable for SMS verification.")
                            return@MobileSmsOtpActionBox
                        }
                        onError(null)
                        isSendingOtp = true
                        PhoneOtpHelper.sendSmsOtp(act, regPhone, smsResendToken) { result ->
                            isSendingOtp = false
                            when (result) {
                                is PhoneOtpSendResult.CodeSent -> {
                                    smsVerificationId = result.verificationId
                                    smsResendToken = result.resendToken
                                    smsOtpHint = "Real SMS OTP sent to mobile."
                                }
                                is PhoneOtpSendResult.AutoVerified -> {
                                    smsAutoVerified = true
                                    smsOtpHint = "Mobile verified automatically."
                                }
                                is PhoneOtpSendResult.Failed -> onError(result.message)
                            }
                        }
                    },
                    accent = activeMood.accentSecondary,
                    phoneTag = "register_phone_input",
                    otpTag = "register_otp_input",
                    sendButtonTag = "register_send_sms_otp_button"
                )
            }
        }

        Button(
            onClick = {
                onError(null)
                if (fullName.isBlank() || rollNumber.isBlank()) {
                    onError("Please enter Full Name and Roll Number.")
                    return@Button
                }
                if (regPassword != regConfirmPassword) {
                    onError("Passwords do not match.")
                    return@Button
                }
                onLoadingChange(true)
                scope.launch {
                    when (regChannel) {
                        SecondFactorChannel.AUTHENTICATOR_TOTP -> {
                            if (!HardenedAuthVaultEngine.verifyTotpCode(totpSecret, regOtpCode)) {
                                onLoadingChange(false)
                                onError("Enter the 6-digit Authenticator code matching the 2FA key.")
                                return@launch
                            }
                        }
                        SecondFactorChannel.GMAIL_OTP -> {
                            when (val v = gmailRelay.verifyGmailOtp(regEmail, regOtpCode)) {
                                is GmailOtpVerifyOutcome.Verified -> {}
                                is GmailOtpVerifyOutcome.Failed -> {
                                    onLoadingChange(false)
                                    onError(v.message)
                                    return@launch
                                }
                            }
                        }
                        SecondFactorChannel.MOBILE_SMS_OTP -> {
                            if (!smsAutoVerified) {
                                val vid = smsVerificationId
                                if (vid.isNullOrBlank()) {
                                    onLoadingChange(false)
                                    onError("Tap Send Real SMS OTP first.")
                                    return@launch
                                }
                                val smsRes = PhoneOtpHelper.verifySmsOtpCode(vid, regOtpCode)
                                if (smsRes.isFailure) {
                                    onLoadingChange(false)
                                    onError(smsRes.exceptionOrNull()?.localizedMessage ?: "Invalid SMS OTP.")
                                    return@launch
                                }
                            }
                        }
                    }

                    val normalizedPhone = if (regPhone.isNotBlank()) OtpFormatHelper.normalizePhoneE164(regPhone) else ""
                    when (
                        val regRes = vaultEngine.registerUser(
                            userId = regUserId,
                            displayName = fullName,
                            rollNumber = rollNumber,
                            course = course,
                            email = regEmail,
                            phoneE164 = normalizedPhone,
                            password = regPassword,
                            totpSecretBase32 = totpSecret,
                            twoFactorMethod = regChannel.label
                        )
                    ) {
                        is VaultAuthResult.Failure -> {
                            onLoadingChange(false)
                            onError(regRes.message)
                        }
                        is VaultAuthResult.Success -> {
                            onLoadingChange(false)
                            onVaultRegistered(regRes.session)
                        }
                    }
                }
            },
            enabled = !isLoading,
            colors = ButtonDefaults.buttonColors(
                containerColor = activeMood.accentSecondary,
                contentColor = MidnightInk
            ),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .testTag("register_vault_submit_button")
        ) {
            if (isLoading) {
                CircularProgressIndicator(modifier = Modifier.size(20.dp), color = MidnightInk, strokeWidth = 2.dp)
            } else {
                Icon(Icons.Rounded.Shield, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Verify OTP & Register", fontWeight = FontWeight.ExtraBold)
            }
        }
    }
}
