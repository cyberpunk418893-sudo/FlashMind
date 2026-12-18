package com.example.security

import android.content.Context
import android.content.SharedPreferences
import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import android.util.Base64
import com.google.zxing.BarcodeFormat
import com.google.zxing.qrcode.QRCodeWriter
import org.json.JSONArray
import org.json.JSONObject
import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.Mac
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

interface VaultCipher {
    fun encrypt(plaintext: String): String?
    fun decrypt(storedValue: String): String
}

object DeviceKeyStoreVaultCipher : VaultCipher {
    override fun encrypt(plaintext: String): String? = DeviceCryptoVault.encrypt(plaintext)
    override fun decrypt(storedValue: String): String = DeviceCryptoVault.decrypt(storedValue)
}

enum class PasswordStrengthTier(val label: String) {
    WEAK("Weak"),
    FAIR("Fair"),
    STRONG("Strong"),
    SOVEREIGN("Sovereign")
}

data class PasswordValidationResult(
    val isValid: Boolean,
    val score: Int,
    val tier: PasswordStrengthTier,
    val missingRules: List<String>
)

data class VaultAccountRecord(
    val userId: String,
    val normalizedId: String,
    val displayName: String,
    val rollNumber: String,
    val course: String,
    val email: String,
    val phoneE164: String,
    val passwordHashB64: String,
    val passwordSaltB64: String,
    val totpSecretBase32: String,
    val twoFactorMethod: String,
    val isAdmin: Boolean,
    val createdAtMs: Long
)

data class ActiveVaultSession(
    val userId: String,
    val normalizedId: String,
    val displayName: String,
    val emailOrPhone: String,
    val isAdmin: Boolean,
    val authMethodLabel: String,
    val authenticatedAtMs: Long
)

sealed interface VaultAuthResult {
    data class Success(val session: ActiveVaultSession) : VaultAuthResult
    data class Failure(
        val message: String,
        val attemptsRemaining: Int? = null,
        val lockedRemainingSeconds: Long = 0L
    ) : VaultAuthResult
}

data class LockoutStatus(
    val failCount: Int = 0,
    val lockedUntilMs: Long = 0L
) {
    fun remainingSeconds(nowMs: Long): Long {
        if (lockedUntilMs <= nowMs) return 0L
        return ((lockedUntilMs - nowMs) + 999L) / 1000L
    }
}

/**
 * Cryptographically hardened identity vault for FlashMind:
 * - PBKDF2WithHmacSHA256 (120,000 iterations, 32-byte random per-account salt, constant-time verify)
 * - AES-256-GCM at-rest encryption via AndroidKeyStore ([DeviceCryptoVault])
 * - Persistent escalating brute-force lockout protection
 * - RFC 6238 TOTP (HMAC-SHA1, 6-digit, 30s period with +/-1 step drift tolerance)
 * - Strict separation between Standard User Vault IDs and the Dedicated Admin ID Portal
 */
class HardenedAuthVaultEngine(
    private val prefs: SharedPreferences,
    private val cipher: VaultCipher = DeviceKeyStoreVaultCipher,
    private val clockMs: () -> Long = { System.currentTimeMillis() }
) {
    companion object {
        private const val PBKDF2_ALGORITHM = "PBKDF2WithHmacSHA256"
        private const val PBKDF2_ITERATIONS = 120_000
        private const val PBKDF2_KEY_BITS = 256
        private const val SALT_BYTES = 32
        private const val TOTP_PERIOD_SECONDS = 30L
        private const val TOTP_DIGITS = 6
        private const val BASE32_ALPHABET = "ABCDEFGHIJKLMNOPQRSTUVWXYZ234567"

        private const val KEY_USERS_ENC = "vault_users_v1_enc"
        private const val KEY_ADMIN_ENC = "vault_admin_v1_enc"
        private const val KEY_LOCKOUTS_ENC = "vault_lockouts_v1_enc"
        private const val KEY_ACTIVE_SESSION_ENC = "vault_active_session_v1_enc"

        private val USER_ID_REGEX = Regex("^[a-zA-Z0-9._-]{4,32}$")
        private val SPECIAL_CHAR_REGEX = Regex("[^A-Za-z0-9\\s]")

        fun normalizeId(raw: String): String = raw.trim().lowercase()

        fun isValidHandleFormat(raw: String): Boolean = USER_ID_REGEX.matches(raw.trim())

        fun validatePasswordPolicy(
            password: String,
            accountId: String = "",
            isAdmin: Boolean = false
        ): PasswordValidationResult {
            val minLen = if (isAdmin) 10 else 8
            val missing = mutableListOf<String>()
            if (password.length < minLen) missing += "At least $minLen characters"
            if (!password.any { it.isUpperCase() }) missing += "1 uppercase letter (A-Z)"
            if (!password.any { it.isLowerCase() }) missing += "1 lowercase letter (a-z)"
            if (!password.any { it.isDigit() }) missing += "1 digit (0-9)"
            if (!SPECIAL_CHAR_REGEX.containsMatchIn(password)) missing += "1 special symbol (@#\$%&*!)"
            if (password.any { it.isWhitespace() }) missing += "No spaces allowed"
            val cleanId = accountId.trim().lowercase()
            if (cleanId.length >= 3 && password.lowercase().contains(cleanId)) {
                missing += "Password must not contain your ID"
            }

            var score = 0
            if (password.length >= minLen) score += 25
            if (password.length >= minLen + 4) score += 15
            if (password.any { it.isUpperCase() }) score += 15
            if (password.any { it.isLowerCase() }) score += 15
            if (password.any { it.isDigit() }) score += 15
            if (SPECIAL_CHAR_REGEX.containsMatchIn(password)) score += 15
            if (password.any { it.isWhitespace() }) score = (score - 20).coerceAtLeast(0)
            if (cleanId.length >= 3 && password.lowercase().contains(cleanId)) {
                score = (score - 25).coerceAtLeast(0)
            }
            val finalScore = score.coerceIn(0, 100)
            val tier = when {
                missing.isEmpty() && finalScore >= 90 -> PasswordStrengthTier.SOVEREIGN
                missing.isEmpty() -> PasswordStrengthTier.STRONG
                finalScore >= 50 -> PasswordStrengthTier.FAIR
                else -> PasswordStrengthTier.WEAK
            }
            return PasswordValidationResult(
                isValid = missing.isEmpty(),
                score = finalScore,
                tier = tier,
                missingRules = missing
            )
        }

        fun generateBase32Secret(numBytes: Int = 20): String {
            val bytes = ByteArray(numBytes)
            SecureRandom().nextBytes(bytes)
            return encodeBase32(bytes)
        }

        fun encodeBase32(data: ByteArray): String {
            val out = StringBuilder((data.size * 8 + 4) / 5)
            var buffer = 0
            var bitsLeft = 0
            for (b in data) {
                buffer = (buffer shl 8) or (b.toInt() and 0xFF)
                bitsLeft += 8
                while (bitsLeft >= 5) {
                    val index = (buffer shr (bitsLeft - 5)) and 0x1F
                    out.append(BASE32_ALPHABET[index])
                    bitsLeft -= 5
                }
            }
            if (bitsLeft > 0) {
                val index = (buffer shl (5 - bitsLeft)) and 0x1F
                out.append(BASE32_ALPHABET[index])
            }
            return out.toString()
        }

        fun decodeBase32(secret: String): ByteArray {
            val clean = secret.trim().uppercase().replace("=", "").replace(" ", "")
            if (clean.isEmpty()) return ByteArray(0)
            val bytes = ArrayList<Byte>(clean.length * 5 / 8)
            var buffer = 0
            var bitsLeft = 0
            for (ch in clean) {
                val value = BASE32_ALPHABET.indexOf(ch)
                if (value < 0) continue
                buffer = (buffer shl 5) or value
                bitsLeft += 5
                if (bitsLeft >= 8) {
                    bytes.add(((buffer shr (bitsLeft - 8)) and 0xFF).toByte())
                    bitsLeft -= 8
                }
            }
            return bytes.toByteArray()
        }

        fun generateTotpCode(base32Secret: String, timeMillis: Long = System.currentTimeMillis()): String {
            val keyBytes = decodeBase32(base32Secret)
            if (keyBytes.isEmpty()) return ""
            val counter = (timeMillis / 1000L) / TOTP_PERIOD_SECONDS
            val counterBytes = ByteArray(8)
            var temp = counter
            for (i in 7 downTo 0) {
                counterBytes[i] = (temp and 0xFFL).toByte()
                temp = temp ushr 8
            }
            val mac = Mac.getInstance("HmacSHA1")
            mac.init(SecretKeySpec(keyBytes, "HmacSHA1"))
            val hash = mac.doFinal(counterBytes)
            val offset = hash[hash.size - 1].toInt() and 0x0F
            val binary = ((hash[offset].toInt() and 0x7F) shl 24) or
                ((hash[offset + 1].toInt() and 0xFF) shl 16) or
                ((hash[offset + 2].toInt() and 0xFF) shl 8) or
                (hash[offset + 3].toInt() and 0xFF)
            val otp = binary % 1_000_000
            return otp.toString().padStart(TOTP_DIGITS, '0')
        }

        fun verifyTotpCode(
            base32Secret: String,
            candidateCode: String,
            timeMillis: Long = System.currentTimeMillis(),
            allowedSkewSteps: Int = 1
        ): Boolean {
            val clean = candidateCode.trim()
            if (clean.length != TOTP_DIGITS || !clean.all { it.isDigit() }) return false
            val candidateBytes = clean.toByteArray(StandardCharsets.US_ASCII)
            for (stepOffset in -allowedSkewSteps..allowedSkewSteps) {
                val shiftedTime = timeMillis + stepOffset * TOTP_PERIOD_SECONDS * 1000L
                val expected = generateTotpCode(base32Secret, shiftedTime)
                if (expected.isNotEmpty() &&
                    MessageDigest.isEqual(candidateBytes, expected.toByteArray(StandardCharsets.US_ASCII))
                ) {
                    return true
                }
            }
            return false
        }

        fun buildOtpAuthUri(
            accountLabel: String,
            base32Secret: String,
            issuer: String = "FlashMind"
        ): String {
            val safeIssuer = issuer.replace(":", "").trim().ifBlank { "FlashMind" }
            val safeLabel = accountLabel.replace(":", "").trim().ifBlank { "user" }
            return "otpauth://totp/$safeIssuer:$safeLabel?secret=$base32Secret&issuer=$safeIssuer&digits=6&period=30"
        }

        fun renderQrBitmap(content: String, sizePx: Int = 360): Bitmap? {
            if (content.isBlank()) return null
            return runCatching {
                val matrix = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, sizePx, sizePx)
                val pixels = IntArray(sizePx * sizePx)
                for (y in 0 until sizePx) {
                    val rowOffset = y * sizePx
                    for (x in 0 until sizePx) {
                        pixels[rowOffset + x] = if (matrix.get(x, y)) AndroidColor.BLACK else AndroidColor.WHITE
                    }
                }
                Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888).apply {
                    setPixels(pixels, 0, sizePx, 0, 0, sizePx, sizePx)
                }
            }.getOrNull()
        }

        fun resolveConfiguredAdminSecret(raw: String): String {
            val cleaned = raw.trim().trim('"').trim()
            return if (
                cleaned.isBlank() ||
                cleaned.equals("UNCONFIGURED", ignoreCase = true) ||
                cleaned.equals("YOUR_ADMIN_ID", ignoreCase = true) ||
                cleaned.equals("YOUR_ADMIN_PASSCODE", ignoreCase = true)
            ) {
                ""
            } else {
                cleaned
            }
        }
    }

    fun hasAdminVault(): Boolean = loadAdminRecord() != null

    fun peekAdminIdHint(): String? = loadAdminRecord()?.userId

    fun peekAdminEmail(): String? = loadAdminRecord()?.email

    fun listRegisteredUserIds(): List<String> = loadUsers().map { it.userId }

    fun getLockoutStatus(accountKey: String): LockoutStatus {
        val all = loadLockouts()
        val entry = all[accountKey] ?: return LockoutStatus()
        val now = clockMs()
        return if (entry.lockedUntilMs > now) entry else LockoutStatus(failCount = entry.failCount, lockedUntilMs = 0L)
    }

    fun registerUser(
        userId: String,
        displayName: String,
        rollNumber: String,
        course: String,
        email: String,
        phoneE164: String,
        password: String,
        totpSecretBase32: String,
        twoFactorMethod: String
    ): VaultAuthResult {
        val cleanId = userId.trim()
        val normId = normalizeId(cleanId)
        if (!isValidHandleFormat(cleanId)) {
            return VaultAuthResult.Failure("User ID must be 4-32 chars (letters, digits, '.', '_', '-').")
        }
        val adminRecord = loadAdminRecord()
        if (adminRecord != null && adminRecord.normalizedId == normId) {
            return VaultAuthResult.Failure("That ID is reserved by the Admin Portal. Choose another User ID.")
        }
        val policy = validatePasswordPolicy(password, cleanId, isAdmin = false)
        if (!policy.isValid) {
            return VaultAuthResult.Failure("Weak password: ${policy.missingRules.first()}")
        }
        val existingUsers = loadUsers().toMutableList()
        if (existingUsers.any { it.normalizedId == normId }) {
            return VaultAuthResult.Failure("User ID '$cleanId' is already registered. Sign in instead.")
        }

        val salt = ByteArray(SALT_BYTES).also { SecureRandom().nextBytes(it) }
        val derivedHash = hashPassword(password, salt)
        val record = VaultAccountRecord(
            userId = cleanId,
            normalizedId = normId,
            displayName = displayName.trim().ifBlank { cleanId },
            rollNumber = rollNumber.trim(),
            course = course.trim(),
            email = email.trim().lowercase(),
            phoneE164 = phoneE164.trim(),
            passwordHashB64 = Base64.encodeToString(derivedHash, Base64.NO_WRAP),
            passwordSaltB64 = Base64.encodeToString(salt, Base64.NO_WRAP),
            totpSecretBase32 = totpSecretBase32.trim().uppercase(),
            twoFactorMethod = twoFactorMethod,
            isAdmin = false,
            createdAtMs = clockMs()
        )
        existingUsers.add(record)
        if (!saveUsers(existingUsers)) {
            return VaultAuthResult.Failure("Device KeyStore failed to seal credentials securely.")
        }
        val session = ActiveVaultSession(
            userId = record.userId,
            normalizedId = record.normalizedId,
            displayName = record.displayName,
            emailOrPhone = record.email.ifBlank { record.phoneE164 },
            isAdmin = false,
            authMethodLabel = "Hardened Vault ($twoFactorMethod)",
            authenticatedAtMs = clockMs()
        )
        saveActiveSession(session)
        return VaultAuthResult.Success(session)
    }

    fun authenticateUser(
        userId: String,
        password: String,
        totpCode: String = "",
        externalOtpVerified: Boolean = false,
        authLabel: String = "User ID + 2FA"
    ): VaultAuthResult {
        val cleanId = userId.trim()
        val normId = normalizeId(cleanId)
        val lockKey = "USER:$normId"
        val now = clockMs()

        val activeLock = getLockoutStatus(lockKey)
        val remSec = activeLock.remainingSeconds(now)
        if (remSec > 0L) {
            return VaultAuthResult.Failure(
                message = "Too many failed attempts. Locked for ${remSec}s to block brute-force.",
                lockedRemainingSeconds = remSec
            )
        }

        val user = loadUsers().firstOrNull { it.normalizedId == normId }
            ?: return recordFailureAndBuildResult(
                lockKey = lockKey,
                genericMessage = "Invalid User ID or password."
            )

        if (!verifyPassword(password, user.passwordSaltB64, user.passwordHashB64)) {
            return recordFailureAndBuildResult(
                lockKey = lockKey,
                genericMessage = "Invalid User ID or password."
            )
        }

        val secondFactorOk = externalOtpVerified || (
            user.totpSecretBase32.isNotBlank() &&
                verifyTotpCode(user.totpSecretBase32, totpCode, now)
            )
        if (!secondFactorOk) {
            return recordFailureAndBuildResult(
                lockKey = lockKey,
                genericMessage = "Enter a valid 6-digit Authenticator TOTP, Gmail OTP, or SMS OTP."
            )
        }

        clearLockout(lockKey)
        val session = ActiveVaultSession(
            userId = user.userId,
            normalizedId = user.normalizedId,
            displayName = user.displayName,
            emailOrPhone = user.email.ifBlank { user.phoneE164 },
            isAdmin = false,
            authMethodLabel = authLabel,
            authenticatedAtMs = now
        )
        saveActiveSession(session)
        return VaultAuthResult.Success(session)
    }

    fun findUserContactById(userId: String): Pair<String, String>? {
        val normId = normalizeId(userId)
        val record = loadUsers().firstOrNull { it.normalizedId == normId } ?: return null
        return record.email to record.phoneE164
    }

    fun initializeAdminVault(
        adminId: String,
        displayName: String,
        adminEmail: String,
        adminPhone: String,
        password: String,
        totpSecretBase32: String
    ): VaultAuthResult {
        if (hasAdminVault()) {
            return VaultAuthResult.Failure("Admin ID Vault is already claimed on this device. Sign in with your Admin ID.")
        }
        val cleanId = adminId.trim()
        val normId = normalizeId(cleanId)
        if (!isValidHandleFormat(cleanId)) {
            return VaultAuthResult.Failure("Admin ID must be 4-32 chars (letters, digits, '.', '_', '-').")
        }
        if (loadUsers().any { it.normalizedId == normId }) {
            return VaultAuthResult.Failure("That ID belongs to a standard User account. Choose a distinct Admin ID.")
        }
        val policy = validatePasswordPolicy(password, cleanId, isAdmin = true)
        if (!policy.isValid) {
            return VaultAuthResult.Failure("Admin Password too weak: ${policy.missingRules.first()}")
        }
        if (totpSecretBase32.isBlank()) {
            return VaultAuthResult.Failure("Admin 2FA TOTP secret must be generated first.")
        }

        val salt = ByteArray(SALT_BYTES).also { SecureRandom().nextBytes(it) }
        val hash = hashPassword(password, salt)
        val record = VaultAccountRecord(
            userId = cleanId,
            normalizedId = normId,
            displayName = displayName.trim().ifBlank { "Root Admin" },
            rollNumber = "ADMIN-ROOT",
            course = "Security Vault",
            email = adminEmail.trim().lowercase(),
            phoneE164 = adminPhone.trim(),
            passwordHashB64 = Base64.encodeToString(hash, Base64.NO_WRAP),
            passwordSaltB64 = Base64.encodeToString(salt, Base64.NO_WRAP),
            totpSecretBase32 = totpSecretBase32.trim().uppercase(),
            twoFactorMethod = "TOTP_AND_OTP",
            isAdmin = true,
            createdAtMs = clockMs()
        )
        if (!saveAdminRecord(record)) {
            return VaultAuthResult.Failure("Unable to encrypt Admin Vault in Android KeyStore.")
        }
        clearLockout("ADMIN:$normId")
        val session = ActiveVaultSession(
            userId = record.userId,
            normalizedId = record.normalizedId,
            displayName = record.displayName,
            emailOrPhone = record.email.ifBlank { record.phoneE164 },
            isAdmin = true,
            authMethodLabel = "Separate Admin ID Portal",
            authenticatedAtMs = clockMs()
        )
        saveActiveSession(session)
        return VaultAuthResult.Success(session)
    }

    fun authenticateAdmin(
        adminId: String,
        password: String,
        totpCode: String = "",
        externalOtpVerified: Boolean = false
    ): VaultAuthResult {
        val cleanId = adminId.trim()
        val normId = normalizeId(cleanId)
        val lockKey = "ADMIN:$normId"
        val now = clockMs()

        val activeLock = getLockoutStatus(lockKey)
        val remSec = activeLock.remainingSeconds(now)
        if (remSec > 0L) {
            return VaultAuthResult.Failure(
                message = "Admin Portal locked for ${remSec}s after repeated failed attempts.",
                lockedRemainingSeconds = remSec
            )
        }

        val admin = loadAdminRecord()
            ?: return VaultAuthResult.Failure("No Admin ID claimed yet. Initialize your Admin Vault first.")

        if (admin.normalizedId != normId || !verifyPassword(password, admin.passwordSaltB64, admin.passwordHashB64)) {
            return recordFailureAndBuildResult(
                lockKey = lockKey,
                genericMessage = "Invalid Admin ID or Admin Password."
            )
        }

        val otpValid = externalOtpVerified || verifyTotpCode(admin.totpSecretBase32, totpCode, now)
        if (!otpValid) {
            return recordFailureAndBuildResult(
                lockKey = lockKey,
                genericMessage = "Valid 6-digit Authenticator TOTP or verified Admin OTP is required."
            )
        }

        clearLockout(lockKey)
        val session = ActiveVaultSession(
            userId = admin.userId,
            normalizedId = admin.normalizedId,
            displayName = admin.displayName,
            emailOrPhone = admin.email.ifBlank { admin.phoneE164 },
            isAdmin = true,
            authMethodLabel = "Admin Vault",
            authenticatedAtMs = now
        )
        saveActiveSession(session)
        return VaultAuthResult.Success(session)
    }

    fun findAnyContactById(accountId: String): Pair<String, String>? {
        val normId = normalizeId(accountId)
        val admin = loadAdminRecord()
        if (admin != null && admin.normalizedId == normId) {
            return admin.email to admin.phoneE164
        }
        return findUserContactById(accountId)
    }

    fun getUnifiedLockoutRemainingSeconds(accountId: String): Long {
        val normId = normalizeId(accountId)
        if (normId.isBlank()) return 0L
        val now = clockMs()
        return maxOf(
            getLockoutStatus("UNIFIED:$normId").remainingSeconds(now),
            getLockoutStatus("ADMIN:$normId").remainingSeconds(now),
            getLockoutStatus("USER:$normId").remainingSeconds(now)
        )
    }

    /**
     * Unified single-panel sign-in for both Standard Users and the Admin account.
     * Supports:
     * 1) Admin credentials injected via Secrets (.env -> BuildConfig), constant-time checked
     * 2) Device-claimed Admin Vault (PBKDF2 + 2FA OTP)
     * 3) Registered User Vault accounts (PBKDF2 + 2FA OTP)
     */
    fun authenticateUnified(
        accountId: String,
        password: String,
        totpCode: String = "",
        externalOtpVerified: Boolean = false,
        configuredAdminId: String = "",
        configuredAdminPasscode: String = "",
        authLabel: String = "ID + 2FA"
    ): VaultAuthResult {
        val cleanId = accountId.trim()
        val normId = normalizeId(cleanId)
        if (cleanId.isBlank() || password.isBlank()) {
            return VaultAuthResult.Failure("Enter both User/Admin ID and Password.")
        }

        val lockKey = "UNIFIED:$normId"
        val now = clockMs()
        val remSec = getUnifiedLockoutRemainingSeconds(cleanId)
        if (remSec > 0L) {
            return VaultAuthResult.Failure(
                message = "Too many failed attempts. Locked for ${remSec}s.",
                lockedRemainingSeconds = remSec
            )
        }

        // 1. Check Secrets-configured Admin credentials first (overrides fallback claim)
        val secretPass = resolveConfiguredAdminSecret(configuredAdminPasscode)
        if (secretPass.isNotBlank()) {
            val cleanSecretId = resolveConfiguredAdminSecret(configuredAdminId).ifBlank { "admin" }
            val expectedSecretId = normalizeId(cleanSecretId)
            val idMatch = MessageDigest.isEqual(
                normId.toByteArray(StandardCharsets.UTF_8),
                expectedSecretId.toByteArray(StandardCharsets.UTF_8)
            )
            val passMatch = MessageDigest.isEqual(
                password.toByteArray(StandardCharsets.UTF_8),
                secretPass.toByteArray(StandardCharsets.UTF_8)
            )
            if (idMatch && passMatch) {
                val claimedAdmin = loadAdminRecord()
                val claimedTotpSecret = claimedAdmin?.totpSecretBase32.orEmpty()
                val totpBound = claimedTotpSecret.isNotBlank()
                val otpOk = externalOtpVerified ||
                    (totpBound && verifyTotpCode(claimedTotpSecret, totpCode, now)) ||
                    !totpBound
                if (!otpOk) {
                    return recordFailureAndBuildResult(
                        lockKey = lockKey,
                        genericMessage = "Invalid ID, password, or 6-digit OTP code."
                    )
                }
                clearLockout(lockKey)
                clearLockout("ADMIN:$normId")
                val session = ActiveVaultSession(
                    userId = configuredAdminId.ifBlank { cleanId },
                    normalizedId = expectedSecretId,
                    displayName = claimedAdmin?.displayName?.ifBlank { "Root Admin" } ?: "Root Admin",
                    emailOrPhone = claimedAdmin?.let { it.email.ifBlank { it.phoneE164 } }.orEmpty(),
                    isAdmin = true,
                    authMethodLabel = "Root Admin Session",
                    authenticatedAtMs = now
                )
                saveActiveSession(session)
                return VaultAuthResult.Success(session)
            }
        }

        // 2. Check claimed local Admin Vault record
        val admin = loadAdminRecord()
        if (admin != null && admin.normalizedId == normId) {
            if (!verifyPassword(password, admin.passwordSaltB64, admin.passwordHashB64)) {
                return recordFailureAndBuildResult(
                    lockKey = lockKey,
                    genericMessage = "Invalid ID, password, or 6-digit OTP code."
                )
            }
            val otpOk = externalOtpVerified || verifyTotpCode(admin.totpSecretBase32, totpCode, now)
            if (!otpOk) {
                return recordFailureAndBuildResult(
                    lockKey = lockKey,
                    genericMessage = "Enter your valid 6-digit Authenticator, Gmail OTP, or SMS OTP."
                )
            }
            clearLockout(lockKey)
            clearLockout("ADMIN:$normId")
            val session = ActiveVaultSession(
                userId = admin.userId,
                normalizedId = admin.normalizedId,
                displayName = admin.displayName,
                emailOrPhone = admin.email.ifBlank { admin.phoneE164 },
                isAdmin = true,
                authMethodLabel = "Admin Session ($authLabel)",
                authenticatedAtMs = now
            )
            saveActiveSession(session)
            return VaultAuthResult.Success(session)
        }

        // 3. Check standard registered User Vault records
        val user = loadUsers().firstOrNull { it.normalizedId == normId }
            ?: return recordFailureAndBuildResult(
                lockKey = lockKey,
                genericMessage = "Invalid ID, password, or 6-digit OTP code."
            )

        if (!verifyPassword(password, user.passwordSaltB64, user.passwordHashB64)) {
            return recordFailureAndBuildResult(
                lockKey = lockKey,
                genericMessage = "Invalid ID, password, or 6-digit OTP code."
            )
        }

        val secondFactorOk = externalOtpVerified || (
            user.totpSecretBase32.isNotBlank() &&
                verifyTotpCode(user.totpSecretBase32, totpCode, now)
            )
        if (!secondFactorOk) {
            return recordFailureAndBuildResult(
                lockKey = lockKey,
                genericMessage = "Enter your valid 6-digit Authenticator, Gmail OTP, or SMS OTP."
            )
        }

        clearLockout(lockKey)
        clearLockout("USER:$normId")
        val session = ActiveVaultSession(
            userId = user.userId,
            normalizedId = user.normalizedId,
            displayName = user.displayName,
            emailOrPhone = user.email.ifBlank { user.phoneE164 },
            isAdmin = false,
            authMethodLabel = authLabel,
            authenticatedAtMs = now
        )
        saveActiveSession(session)
        return VaultAuthResult.Success(session)
    }

    fun readActiveSession(): ActiveVaultSession? {
        val enc = prefs.getString(KEY_ACTIVE_SESSION_ENC, "").orEmpty()
        if (enc.isBlank()) return null
        val jsonStr = cipher.decrypt(enc)
        if (jsonStr.isBlank()) return null
        return runCatching {
            val obj = JSONObject(jsonStr)
            ActiveVaultSession(
                userId = obj.getString("userId"),
                normalizedId = obj.getString("normalizedId"),
                displayName = obj.optString("displayName", obj.getString("userId")),
                emailOrPhone = obj.optString("emailOrPhone", ""),
                isAdmin = obj.optBoolean("isAdmin", false),
                authMethodLabel = obj.optString("authMethodLabel", "Vault"),
                authenticatedAtMs = obj.optLong("authenticatedAtMs", 0L)
            )
        }.getOrNull()
    }

    fun clearActiveSession() {
        prefs.edit().remove(KEY_ACTIVE_SESSION_ENC).apply()
    }

    private fun saveActiveSession(session: ActiveVaultSession) {
        val obj = JSONObject().apply {
            put("userId", session.userId)
            put("normalizedId", session.normalizedId)
            put("displayName", session.displayName)
            put("emailOrPhone", session.emailOrPhone)
            put("isAdmin", session.isAdmin)
            put("authMethodLabel", session.authMethodLabel)
            put("authenticatedAtMs", session.authenticatedAtMs)
        }
        val sealed = cipher.encrypt(obj.toString())
        if (!sealed.isNullOrBlank()) {
            prefs.edit().putString(KEY_ACTIVE_SESSION_ENC, sealed).apply()
        }
    }

    private fun hashPassword(password: String, salt: ByteArray): ByteArray {
        val spec = PBEKeySpec(password.toCharArray(), salt, PBKDF2_ITERATIONS, PBKDF2_KEY_BITS)
        return try {
            SecretKeyFactory.getInstance(PBKDF2_ALGORITHM).generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
    }

    private fun verifyPassword(password: String, saltB64: String, expectedHashB64: String): Boolean {
        return runCatching {
            val salt = Base64.decode(saltB64, Base64.NO_WRAP)
            val expected = Base64.decode(expectedHashB64, Base64.NO_WRAP)
            val actual = hashPassword(password, salt)
            MessageDigest.isEqual(actual, expected)
        }.getOrDefault(false)
    }

    private fun recordFailureAndBuildResult(lockKey: String, genericMessage: String): VaultAuthResult.Failure {
        val now = clockMs()
        val map = loadLockouts().toMutableMap()
        val prev = map[lockKey] ?: LockoutStatus()
        val nextCount = prev.failCount + 1
        val lockSeconds = when {
            nextCount >= 10 -> 1800L
            nextCount >= 7 -> 300L
            nextCount >= 5 -> 60L
            else -> 0L
        }
        val lockedUntil = if (lockSeconds > 0L) now + lockSeconds * 1000L else 0L
        map[lockKey] = LockoutStatus(failCount = nextCount, lockedUntilMs = lockedUntil)
        saveLockouts(map)

        return if (lockSeconds > 0L) {
            VaultAuthResult.Failure(
                message = "$genericMessage Security lockout triggered for ${lockSeconds}s.",
                attemptsRemaining = 0,
                lockedRemainingSeconds = lockSeconds
            )
        } else {
            val remaining = (5 - nextCount).coerceAtLeast(0)
            VaultAuthResult.Failure(
                message = "$genericMessage ($remaining attempts before 60s lockout)",
                attemptsRemaining = remaining
            )
        }
    }

    private fun clearLockout(lockKey: String) {
        val map = loadLockouts().toMutableMap()
        if (map.remove(lockKey) != null) {
            saveLockouts(map)
        }
    }

    private fun loadUsers(): List<VaultAccountRecord> {
        val enc = prefs.getString(KEY_USERS_ENC, "").orEmpty()
        if (enc.isBlank()) return emptyList()
        val json = cipher.decrypt(enc)
        if (json.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(json)
            (0 until arr.length()).mapNotNull { i -> decodeRecord(arr.getJSONObject(i)) }
        }.getOrDefault(emptyList())
    }

    private fun saveUsers(list: List<VaultAccountRecord>): Boolean {
        val arr = JSONArray()
        list.forEach { arr.put(encodeRecord(it)) }
        val sealed = cipher.encrypt(arr.toString())
        if (sealed.isNullOrBlank()) return false
        prefs.edit().putString(KEY_USERS_ENC, sealed).apply()
        return true
    }

    private fun loadAdminRecord(): VaultAccountRecord? {
        val enc = prefs.getString(KEY_ADMIN_ENC, "").orEmpty()
        if (enc.isBlank()) return null
        val json = cipher.decrypt(enc)
        if (json.isBlank()) return null
        return runCatching { decodeRecord(JSONObject(json)) }.getOrNull()
    }

    private fun saveAdminRecord(record: VaultAccountRecord): Boolean {
        val sealed = cipher.encrypt(encodeRecord(record).toString())
        if (sealed.isNullOrBlank()) return false
        prefs.edit().putString(KEY_ADMIN_ENC, sealed).apply()
        return true
    }

    private fun loadLockouts(): Map<String, LockoutStatus> {
        val enc = prefs.getString(KEY_LOCKOUTS_ENC, "").orEmpty()
        if (enc.isBlank()) return emptyMap()
        val json = cipher.decrypt(enc)
        if (json.isBlank()) return emptyMap()
        return runCatching {
            val obj = JSONObject(json)
            val result = mutableMapOf<String, LockoutStatus>()
            obj.keys().forEach { key ->
                val item = obj.getJSONObject(key)
                result[key] = LockoutStatus(
                    failCount = item.optInt("failCount", 0),
                    lockedUntilMs = item.optLong("lockedUntilMs", 0L)
                )
            }
            result
        }.getOrDefault(emptyMap())
    }

    private fun saveLockouts(map: Map<String, LockoutStatus>) {
        val obj = JSONObject()
        map.forEach { (k, v) ->
            obj.put(k, JSONObject().apply {
                put("failCount", v.failCount)
                put("lockedUntilMs", v.lockedUntilMs)
            })
        }
        val sealed = cipher.encrypt(obj.toString())
        if (!sealed.isNullOrBlank()) {
            prefs.edit().putString(KEY_LOCKOUTS_ENC, sealed).apply()
        }
    }

    private fun encodeRecord(r: VaultAccountRecord): JSONObject = JSONObject().apply {
        put("userId", r.userId)
        put("normalizedId", r.normalizedId)
        put("displayName", r.displayName)
        put("rollNumber", r.rollNumber)
        put("course", r.course)
        put("email", r.email)
        put("phoneE164", r.phoneE164)
        put("passwordHashB64", r.passwordHashB64)
        put("passwordSaltB64", r.passwordSaltB64)
        put("totpSecretBase32", r.totpSecretBase32)
        put("twoFactorMethod", r.twoFactorMethod)
        put("isAdmin", r.isAdmin)
        put("createdAtMs", r.createdAtMs)
    }

    private fun decodeRecord(obj: JSONObject): VaultAccountRecord? = runCatching {
        VaultAccountRecord(
            userId = obj.getString("userId"),
            normalizedId = obj.getString("normalizedId"),
            displayName = obj.optString("displayName", obj.getString("userId")),
            rollNumber = obj.optString("rollNumber", ""),
            course = obj.optString("course", ""),
            email = obj.optString("email", ""),
            phoneE164 = obj.optString("phoneE164", ""),
            passwordHashB64 = obj.getString("passwordHashB64"),
            passwordSaltB64 = obj.getString("passwordSaltB64"),
            totpSecretBase32 = obj.optString("totpSecretBase32", ""),
            twoFactorMethod = obj.optString("twoFactorMethod", "TOTP"),
            isAdmin = obj.optBoolean("isAdmin", false),
            createdAtMs = obj.optLong("createdAtMs", 0L)
        )
    }.getOrNull()
}

object HardenedAuthVault {
    private const val PREFS_NAME = "flashmind_hardened_auth_vault"

    fun engine(context: Context): HardenedAuthVaultEngine {
        val appCtx = context.applicationContext ?: context
        val prefs = appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return HardenedAuthVaultEngine(prefs, DeviceKeyStoreVaultCipher)
    }

    fun readActiveSession(context: Context): ActiveVaultSession? =
        runCatching { engine(context).readActiveSession() }.getOrNull()

    fun clearActiveSession(context: Context) {
        runCatching { engine(context).clearActiveSession() }
    }
}
