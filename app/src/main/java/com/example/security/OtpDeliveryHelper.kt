package com.example.security

import android.app.Activity
import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.FirebaseException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.PhoneAuthCredential
import com.google.firebase.auth.PhoneAuthOptions
import com.google.firebase.auth.PhoneAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.concurrent.TimeUnit

private const val TAG = "FlashMindOtp"

object OtpFormatHelper {
    private val EMAIL_REGEX = Regex("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,63}$")
    private val E164_REGEX = Regex("^\\+[1-9][0-9]{7,14}$")

    fun isValidEmail(raw: String): Boolean = EMAIL_REGEX.matches(raw.trim())

    /**
     * Normalizes mobile numbers to E.164 format.
     * Supports explicit '+' E.164 numbers as well as 10-digit Indian numbers (auto-prefixed with +91).
     */
    fun normalizePhoneE164(raw: String, defaultCountryPrefix: String = "+91"): String {
        val cleaned = raw.trim().replace(Regex("[\\s()-]"), "")
        if (cleaned.isBlank()) return ""
        val normalized = when {
            cleaned.startsWith("+") -> cleaned
            cleaned.startsWith("00") && cleaned.length > 4 -> "+" + cleaned.substring(2)
            cleaned.length == 10 && cleaned.all { it.isDigit() } -> "$defaultCountryPrefix$cleaned"
            cleaned.length == 11 && cleaned.startsWith("0") && cleaned.drop(1).all { it.isDigit() } ->
                "$defaultCountryPrefix${cleaned.drop(1)}"
            else -> "+$cleaned"
        }
        return if (E164_REGEX.matches(normalized)) normalized else ""
    }
}

sealed interface PhoneOtpSendResult {
    data class CodeSent(
        val verificationId: String,
        val resendToken: PhoneAuthProvider.ForceResendingToken?
    ) : PhoneOtpSendResult

    data class AutoVerified(val user: FirebaseUser?) : PhoneOtpSendResult
    data class Failed(val message: String) : PhoneOtpSendResult
}

object PhoneOtpHelper {

    fun sendSmsOtp(
        activity: Activity,
        rawPhone: String,
        resendToken: PhoneAuthProvider.ForceResendingToken? = null,
        onResult: (PhoneOtpSendResult) -> Unit
    ) {
        val phoneE164 = OtpFormatHelper.normalizePhoneE164(rawPhone)
        if (phoneE164.isBlank()) {
            onResult(
                PhoneOtpSendResult.Failed(
                    "Enter a valid 10-digit mobile number or full international number (e.g. +9198XXXXXXXX)."
                )
            )
            return
        }

        val firebaseAuth = runCatching { Firebase.auth }.getOrNull()
        if (firebaseAuth == null) {
            onResult(PhoneOtpSendResult.Failed("Firebase Phone Auth is unavailable on this build."))
            return
        }

        val callbacks = object : PhoneAuthProvider.OnVerificationStateChangedCallbacks() {
            override fun onVerificationCompleted(credential: PhoneAuthCredential) {
                firebaseAuth.signInWithCredential(credential)
                    .addOnSuccessListener { result ->
                        onResult(PhoneOtpSendResult.AutoVerified(result.user ?: firebaseAuth.currentUser))
                    }
                    .addOnFailureListener { err ->
                        onResult(PhoneOtpSendResult.Failed(classifyPhoneError(err)))
                    }
            }

            override fun onVerificationFailed(e: FirebaseException) {
                Log.w(TAG, "Phone OTP verification failed: ${e.message}", e)
                onResult(PhoneOtpSendResult.Failed(classifyPhoneError(e)))
            }

            override fun onCodeSent(
                verificationId: String,
                token: PhoneAuthProvider.ForceResendingToken
            ) {
                onResult(PhoneOtpSendResult.CodeSent(verificationId, token))
            }
        }

        runCatching {
            val builder = PhoneAuthOptions.newBuilder(firebaseAuth)
                .setPhoneNumber(phoneE164)
                .setTimeout(60L, TimeUnit.SECONDS)
                .setActivity(activity)
                .setCallbacks(callbacks)
            if (resendToken != null) {
                builder.setForceResendingToken(resendToken)
            }
            PhoneAuthProvider.verifyPhoneNumber(builder.build())
        }.onFailure { err ->
            onResult(PhoneOtpSendResult.Failed(classifyPhoneError(err)))
        }
    }

    suspend fun verifySmsOtpCode(
        verificationId: String,
        smsCode: String
    ): Result<FirebaseUser?> {
        val cleanCode = smsCode.trim()
        if (cleanCode.length != 6 || !cleanCode.all { it.isDigit() }) {
            return Result.failure(IllegalArgumentException("Enter the 6-digit SMS OTP code."))
        }
        val firebaseAuth = runCatching { Firebase.auth }.getOrNull()
            ?: return Result.failure(IllegalStateException("Firebase Phone Auth is unavailable (missing app/google-services.json)."))
        return runCatching {
            val credential = PhoneAuthProvider.getCredential(verificationId, cleanCode)
            val result = firebaseAuth.signInWithCredential(credential).await()
            result.user ?: firebaseAuth.currentUser
        }
    }

    fun classifyPhoneError(throwable: Throwable): String {
        val raw = throwable.localizedMessage.orEmpty()
        val upper = raw.uppercase()
        val code = (throwable as? FirebaseAuthException)?.errorCode.orEmpty()
        return when {
            code == "ERROR_INVALID_PHONE_NUMBER" || upper.contains("INVALID_PHONE_NUMBER") ->
                "Invalid mobile number format. Include country code (e.g. +9198XXXXXXXX)."
            code == "ERROR_TOO_MANY_REQUESTS" || upper.contains("TOO_MANY_REQUESTS") || upper.contains("QUOTA") ->
                "SMS OTP limit reached temporarily for this number. Wait a few minutes or use Authenticator TOTP."
            upper.contains("APP_NOT_AUTHORIZED") || upper.contains("PLAY_INTEGRITY") || upper.contains("MISSING_CLIENT_IDENTIFIER") ->
                "Firebase Phone Auth requires Play Integrity / SHA-1 verification in Firebase Console -> Authentication -> Sign-in method -> Phone."
            upper.contains("NETWORK") ->
                "Network error while sending SMS OTP. Check your mobile data or Wi-Fi."
            else -> raw.ifBlank { "Unable to send SMS OTP right now." }
        }
    }
}

sealed interface GmailOtpSendOutcome {
    data class Sent(val maskedEmail: String, val expiresSeconds: Int) : GmailOtpSendOutcome
    data class MissingRelayConfiguration(val message: String) : GmailOtpSendOutcome
    data class Failed(val message: String) : GmailOtpSendOutcome
}

sealed interface GmailOtpVerifyOutcome {
    data object Verified : GmailOtpVerifyOutcome
    data class Failed(val message: String, val attemptsRemaining: Int) : GmailOtpVerifyOutcome
}

private data class PendingEmailOtpChallenge(
    val normalizedEmail: String,
    val saltBytes: ByteArray,
    val sha256Digest: ByteArray,
    val expiresAtMs: Long,
    val sentAtMs: Long,
    var attemptsLeft: Int
)

/**
 * Real HTTPS Gmail OTP relay client.
 * Never simulates OTP delivery in Toast/UI. Instead, dispatches real 6-digit OTPs through a
 * strict HTTPS relay endpoint (e.g., an owner-deployed Google Apps Script MailApp Web App),
 * tracks salted SHA-256 hashes in memory with a 5-minute TTL, 30s resend cooldown, and max 3 attempts.
 */
class GmailOtpRelayEngine(
    private val prefs: SharedPreferences,
    private val cipher: VaultCipher = DeviceKeyStoreVaultCipher,
    private val clockMs: () -> Long = { System.currentTimeMillis() }
) {
    companion object {
        private const val KEY_RELAY_URL_ENC = "gmail_otp_relay_https_url_enc"
        private const val OTP_TTL_MS = 5 * 60 * 1000L
        private const val RESEND_COOLDOWN_MS = 30 * 1000L
        private const val MAX_ATTEMPTS = 3

        const val GOOGLE_APPS_SCRIPT_TEMPLATE = """function doPost(e) {
  var body = JSON.parse(e.postData.contents);
  var to = String(body.toEmail || "").trim();
  var otp = String(body.otp || "").trim();
  if (!to || otp.length !== 6) {
    return ContentService.createTextOutput(JSON.stringify({ ok: false }))
      .setMimeType(ContentService.MimeType.JSON);
  }
  MailApp.sendEmail({
    to: to,
    subject: "FlashMind Security OTP: " + otp,
    body: "Your FlashMind verification code is: " + otp + "\nValid for " + (body.expiresMinutes || 5) + " minutes. Do not share."
  });
  return ContentService.createTextOutput(JSON.stringify({ ok: true }))
    .setMimeType(ContentService.MimeType.JSON);
}"""
    }

    private var activeChallenge: PendingEmailOtpChallenge? = null

    fun saveRelayWebhookUrl(rawUrl: String): Boolean {
        val cleanHttps = SecurityUrlSanitizer.sanitizeExternalWebUrl(rawUrl, maxLength = 500)
        if (cleanHttps.isBlank()) return false
        val sealed = cipher.encrypt(cleanHttps) ?: return false
        prefs.edit().putString(KEY_RELAY_URL_ENC, sealed).apply()
        return true
    }

    fun clearRelayWebhookUrl() {
        prefs.edit().remove(KEY_RELAY_URL_ENC).apply()
    }

    fun getRelayWebhookUrl(): String {
        val enc = prefs.getString(KEY_RELAY_URL_ENC, "").orEmpty()
        if (enc.isBlank()) return ""
        return SecurityUrlSanitizer.sanitizeExternalWebUrl(cipher.decrypt(enc), maxLength = 500)
    }

    internal fun createChallengeForTest(email: String, fixedOtp: String) {
        val norm = email.trim().lowercase()
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        val now = clockMs()
        activeChallenge = PendingEmailOtpChallenge(
            normalizedEmail = norm,
            saltBytes = salt,
            sha256Digest = hashOtp(salt, fixedOtp),
            expiresAtMs = now + OTP_TTL_MS,
            sentAtMs = now,
            attemptsLeft = MAX_ATTEMPTS
        )
    }

    suspend fun sendRealGmailOtp(
        rawEmail: String,
        accountRoleLabel: String = "USER",
        overrideRelayUrl: String = ""
    ): GmailOtpSendOutcome {
        val email = rawEmail.trim().lowercase()
        if (!OtpFormatHelper.isValidEmail(email)) {
            return GmailOtpSendOutcome.Failed("Enter a valid Gmail / email address first.")
        }

        val relayUrl = SecurityUrlSanitizer.sanitizeExternalWebUrl(
            overrideRelayUrl.ifBlank { getRelayWebhookUrl() },
            maxLength = 500
        )
        if (relayUrl.isBlank()) {
            return GmailOtpSendOutcome.MissingRelayConfiguration(
                "Configure an HTTPS Gmail OTP Relay URL (such as a Google Apps Script Web App) so real OTP emails can be dispatched, or verify via Mobile SMS OTP / Authenticator TOTP."
            )
        }

        val now = clockMs()
        activeChallenge?.let { existing ->
            if (existing.normalizedEmail == email && (now - existing.sentAtMs) < RESEND_COOLDOWN_MS) {
                val waitSec = ((RESEND_COOLDOWN_MS - (now - existing.sentAtMs) + 999L) / 1000L).toInt()
                return GmailOtpSendOutcome.Failed("Please wait ${waitSec}s before requesting another Gmail OTP.")
            }
        }

        val otpInt = SecureRandom().nextInt(1_000_000)
        val otp = otpInt.toString().padStart(6, '0')
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        val digest = hashOtp(salt, otp)

        val payload = JSONObject().apply {
            put("toEmail", email)
            put("otp", otp)
            put("appName", "FlashMind")
            put("accountRole", accountRoleLabel)
            put("expiresMinutes", 5)
        }.toString()

        val sendResult = withContext(Dispatchers.IO) {
            postHttpsJson(relayUrl, payload)
        }

        return sendResult.fold(
            onSuccess = {
                activeChallenge = PendingEmailOtpChallenge(
                    normalizedEmail = email,
                    saltBytes = salt,
                    sha256Digest = digest,
                    expiresAtMs = now + OTP_TTL_MS,
                    sentAtMs = now,
                    attemptsLeft = MAX_ATTEMPTS
                )
                GmailOtpSendOutcome.Sent(
                    maskedEmail = maskEmail(email),
                    expiresSeconds = (OTP_TTL_MS / 1000L).toInt()
                )
            },
            onFailure = { err ->
                GmailOtpSendOutcome.Failed(
                    "Gmail OTP relay failed: ${err.localizedMessage ?: "HTTPS request error"}"
                )
            }
        )
    }

    fun verifyGmailOtp(rawEmail: String, enteredOtp: String): GmailOtpVerifyOutcome {
        val email = rawEmail.trim().lowercase()
        val code = enteredOtp.trim()
        val challenge = activeChallenge
            ?: return GmailOtpVerifyOutcome.Failed("No active Gmail OTP request. Tap Send Gmail OTP first.", 0)

        if (challenge.normalizedEmail != email) {
            return GmailOtpVerifyOutcome.Failed("OTP does not match this email address.", challenge.attemptsLeft)
        }

        val now = clockMs()
        if (now > challenge.expiresAtMs) {
            activeChallenge = null
            return GmailOtpVerifyOutcome.Failed("Gmail OTP expired (5-minute limit). Request a new OTP.", 0)
        }

        if (code.length != 6 || !code.all { it.isDigit() }) {
            return GmailOtpVerifyOutcome.Failed("Enter a valid 6-digit OTP code.", challenge.attemptsLeft)
        }

        val candidateDigest = hashOtp(challenge.saltBytes, code)
        if (MessageDigest.isEqual(candidateDigest, challenge.sha256Digest)) {
            activeChallenge = null
            return GmailOtpVerifyOutcome.Verified
        }

        challenge.attemptsLeft = (challenge.attemptsLeft - 1).coerceAtLeast(0)
        if (challenge.attemptsLeft <= 0) {
            activeChallenge = null
            return GmailOtpVerifyOutcome.Failed("Too many wrong OTP attempts. Code invalidated — request a new OTP.", 0)
        }
        return GmailOtpVerifyOutcome.Failed(
            message = "Incorrect Gmail OTP (${challenge.attemptsLeft} attempts remaining).",
            attemptsRemaining = challenge.attemptsLeft
        )
    }

    private fun postHttpsJson(httpsUrl: String, jsonBody: String): Result<Unit> = runCatching {
        val url = URL(httpsUrl)
        val conn = (url.openConnection() as? HttpURLConnection)
            ?: throw IllegalStateException("Unsupported connection type")
        conn.requestMethod = "POST"
        conn.connectTimeout = 12_000
        conn.readTimeout = 12_000
        conn.instanceFollowRedirects = true
        conn.doOutput = true
        conn.setRequestProperty("Content-Type", "application/json; charset=UTF-8")
        conn.setRequestProperty("Accept", "application/json")
        try {
            OutputStreamWriter(conn.outputStream, StandardCharsets.UTF_8).use { writer ->
                writer.write(jsonBody)
                writer.flush()
            }
            val status = conn.responseCode
            val responseText = runCatching {
                val stream = if (status in 200..299) conn.inputStream else conn.errorStream
                stream?.bufferedReader()?.use { it.readText() }.orEmpty()
            }.getOrDefault("")
            if (status !in 200..299) {
                throw IllegalStateException("HTTP $status")
            }
            if (responseText.trim().startsWith("{")) {
                val json = runCatching { JSONObject(responseText) }.getOrNull()
                if (json != null && json.has("ok") && !json.optBoolean("ok", true)) {
                    throw IllegalStateException("Relay rejected request")
                }
            }
        } finally {
            conn.disconnect()
        }
    }

    private fun hashOtp(salt: ByteArray, otp: String): ByteArray {
        val md = MessageDigest.getInstance("SHA-256")
        md.update(salt)
        md.update(otp.toByteArray(StandardCharsets.UTF_8))
        return md.digest()
    }

    private fun maskEmail(email: String): String {
        val parts = email.split("@")
        if (parts.size != 2) return email
        val name = parts[0]
        val maskedName = if (name.length <= 2) "${name.firstOrNull() ?: '*'}*" else "${name.take(2)}***${name.last()}"
        return "$maskedName@${parts[1]}"
    }
}

object GmailOtpRelay {
    private const val PREFS_NAME = "flashmind_gmail_otp_relay"

    fun engine(context: Context): GmailOtpRelayEngine {
        val appCtx = context.applicationContext ?: context
        val prefs = appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return GmailOtpRelayEngine(prefs, DeviceKeyStoreVaultCipher)
    }
}
