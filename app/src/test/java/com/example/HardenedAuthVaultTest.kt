package com.example

import android.app.Application
import android.content.Context
import android.util.Base64
import androidx.test.core.app.ApplicationProvider
import com.example.security.GmailOtpRelayEngine
import com.example.security.GmailOtpVerifyOutcome
import com.example.security.HardenedAuthVaultEngine
import com.example.security.OtpFormatHelper
import com.example.security.VaultAuthResult
import com.example.security.VaultCipher
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.nio.charset.StandardCharsets

private class TestXorVaultCipher : VaultCipher {
    override fun encrypt(plaintext: String): String {
        val bytes = plaintext.toByteArray(StandardCharsets.UTF_8)
        val scrambled = ByteArray(bytes.size) { idx -> (bytes[idx].toInt() xor 0x5A).toByte() }
        return "test.enc:" + Base64.encodeToString(scrambled, Base64.NO_WRAP)
    }

    override fun decrypt(storedValue: String): String {
        if (!storedValue.startsWith("test.enc:")) return ""
        val raw = Base64.decode(storedValue.removePrefix("test.enc:"), Base64.NO_WRAP)
        val plain = ByteArray(raw.size) { idx -> (raw[idx].toInt() xor 0x5A).toByte() }
        return String(plain, StandardCharsets.UTF_8)
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class HardenedAuthVaultTest {

    private var fakeNowMs: Long = 1_750_000_000_000L
    private lateinit var context: Context

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext<Application>()
        context.getSharedPreferences("test_vault_prefs", Context.MODE_PRIVATE).edit().clear().commit()
        context.getSharedPreferences("test_gmail_prefs", Context.MODE_PRIVATE).edit().clear().commit()
    }

    private fun newVaultEngine(): HardenedAuthVaultEngine {
        val prefs = context.getSharedPreferences("test_vault_prefs", Context.MODE_PRIVATE)
        return HardenedAuthVaultEngine(prefs, TestXorVaultCipher()) { fakeNowMs }
    }

    private fun newGmailEngine(): GmailOtpRelayEngine {
        val prefs = context.getSharedPreferences("test_gmail_prefs", Context.MODE_PRIVATE)
        return GmailOtpRelayEngine(prefs, TestXorVaultCipher()) { fakeNowMs }
    }

    @Test
    fun `password policy enforces complexity and blocks userId inclusion`() {
        val weak = HardenedAuthVaultEngine.validatePasswordPolicy("abc123", "ayush", isAdmin = false)
        assertFalse(weak.isValid)
        assertTrue(weak.missingRules.isNotEmpty())

        val containsId = HardenedAuthVaultEngine.validatePasswordPolicy("Ayush@2026!", "ayush", isAdmin = false)
        assertFalse("Password containing ID must fail", containsId.isValid)

        val strongUser = HardenedAuthVaultEngine.validatePasswordPolicy("Krypton#92!", "ayush", isAdmin = false)
        assertTrue("Expected valid strong user password", strongUser.isValid)

        val shortAdmin = HardenedAuthVaultEngine.validatePasswordPolicy("Krypt#9!", "root_adm", isAdmin = true)
        assertFalse("Admin password under 10 chars must fail", shortAdmin.isValid)

        val validAdmin = HardenedAuthVaultEngine.validatePasswordPolicy("V@ult$99Shield", "root_adm", isAdmin = true)
        assertTrue("Expected valid sovereign admin password", validAdmin.isValid)
    }

    @Test
    fun `register, login with RFC 6238 TOTP, and brute-force lockout protection work end-to-end`() {
        val vault = newVaultEngine()
        val totpSecret = HardenedAuthVaultEngine.generateBase32Secret()

        val regRes = vault.registerUser(
            userId = "ayush.dev",
            displayName = "Ayush Kumar",
            rollNumber = "CS-042",
            course = "B.Tech",
            email = "ayush@example.com",
            phoneE164 = "+919876543210",
            password = "F@stMint#2026",
            totpSecretBase32 = totpSecret,
            twoFactorMethod = "Authenticator"
        )
        assertTrue(regRes is VaultAuthResult.Success)
        assertNotNull(vault.readActiveSession())
        vault.clearActiveSession()
        assertNull(vault.readActiveSession())

        val validCode = HardenedAuthVaultEngine.generateTotpCode(totpSecret, fakeNowMs)
        val okLogin = vault.authenticateUser(
            userId = "ayush.dev",
            password = "F@stMint#2026",
            totpCode = validCode
        )
        assertTrue("Expected valid TOTP + PBKDF2 login to succeed", okLogin is VaultAuthResult.Success)

        // 5 failed attempts trigger 60s lockout
        repeat(4) {
            val fail = vault.authenticateUser("ayush.dev", "WrongPass#1", validCode)
            assertTrue(fail is VaultAuthResult.Failure)
            assertEquals(0L, (fail as VaultAuthResult.Failure).lockedRemainingSeconds)
        }
        val fifthFail = vault.authenticateUser("ayush.dev", "WrongPass#1", validCode) as VaultAuthResult.Failure
        assertEquals(60L, fifthFail.lockedRemainingSeconds)

        // Even the real password must be blocked while locked
        val blockedEvenCorrect = vault.authenticateUser("ayush.dev", "F@stMint#2026", validCode) as VaultAuthResult.Failure
        assertTrue(blockedEvenCorrect.lockedRemainingSeconds > 0L)

        // Advance clock past 60s -> unlocks cleanly
        fakeNowMs += 61_000L
        val codeAfterLock = HardenedAuthVaultEngine.generateTotpCode(totpSecret, fakeNowMs)
        val unlockedOk = vault.authenticateUser("ayush.dev", "F@stMint#2026", codeAfterLock)
        assertTrue(unlockedOk is VaultAuthResult.Success)
    }

    @Test
    fun `separate Admin ID portal is isolated from standard user IDs`() {
        val vault = newVaultEngine()
        val userSecret = HardenedAuthVaultEngine.generateBase32Secret()
        assertTrue(
            vault.registerUser(
                userId = "student.01",
                displayName = "Student",
                rollNumber = "R01",
                course = "CSE",
                email = "s@example.com",
                phoneE164 = "",
                password = "St@ndard#99",
                totpSecretBase32 = userSecret,
                twoFactorMethod = "Authenticator"
            ) is VaultAuthResult.Success
        )

        val adminSecret = HardenedAuthVaultEngine.generateBase32Secret()
        val collisionAttempt = vault.initializeAdminVault(
            adminId = "student.01",
            displayName = "Root Admin",
            adminEmail = "root@example.com",
            adminPhone = "",
            password = "Sovereign#Admin!99",
            totpSecretBase32 = adminSecret
        )
        assertTrue("Admin ID must not collide with standard User ID", collisionAttempt is VaultAuthResult.Failure)

        val initOk = vault.initializeAdminVault(
            adminId = "root.ayush",
            displayName = "Ayush Root",
            adminEmail = "root@example.com",
            adminPhone = "+919876543210",
            password = "Sovereign#Admin!99",
            totpSecretBase32 = adminSecret
        )
        assertTrue(initOk is VaultAuthResult.Success)
        assertTrue((initOk as VaultAuthResult.Success).session.isAdmin)

        // Standard user trying Admin Portal must fail
        val studentRejectedInAdmin = vault.authenticateAdmin(
            adminId = "student.01",
            password = "St@ndard#99",
            totpCode = HardenedAuthVaultEngine.generateTotpCode(userSecret, fakeNowMs)
        )
        assertTrue(studentRejectedInAdmin is VaultAuthResult.Failure)

        val adminTotp = HardenedAuthVaultEngine.generateTotpCode(adminSecret, fakeNowMs)
        val adminLoginOk = vault.authenticateAdmin(
            adminId = "root.ayush",
            password = "Sovereign#Admin!99",
            totpCode = adminTotp
        )
        assertTrue(adminLoginOk is VaultAuthResult.Success)
        assertTrue((adminLoginOk as VaultAuthResult.Success).session.isAdmin)
    }

    @Test
    fun `gmail OTP enforces https relay, 3-attempt limit, and 5-minute TTL`() {
        val relay = newGmailEngine()
        assertFalse("Insecure http relay must be rejected", relay.saveRelayWebhookUrl("http://evil.com/otp"))
        assertTrue(relay.saveRelayWebhookUrl("https://script.google.com/macros/s/demo-id/exec"))

        relay.createChallengeForTest("user@gmail.com", "482910")
        assertTrue(relay.verifyGmailOtp("user@gmail.com", "111111") is GmailOtpVerifyOutcome.Failed)
        assertTrue(relay.verifyGmailOtp("user@gmail.com", "482910") is GmailOtpVerifyOutcome.Verified)

        // Expiry check
        relay.createChallengeForTest("user@gmail.com", "990011")
        fakeNowMs += 5 * 60 * 1000L + 1000L
        val expired = relay.verifyGmailOtp("user@gmail.com", "990011") as GmailOtpVerifyOutcome.Failed
        assertTrue(expired.message.contains("expired", ignoreCase = true))

        // Max 3 wrong attempts invalidates OTP
        relay.createChallengeForTest("user@gmail.com", "775533")
        repeat(3) {
            assertTrue(relay.verifyGmailOtp("user@gmail.com", "000000") is GmailOtpVerifyOutcome.Failed)
        }
        val lockedOut = relay.verifyGmailOtp("user@gmail.com", "775533")
        assertTrue(lockedOut is GmailOtpVerifyOutcome.Failed)
    }

    @Test
    fun `mobile phone E164 normalization handles Indian 10-digit and international formats`() {
        assertEquals("+919876543210", OtpFormatHelper.normalizePhoneE164("98765 43210"))
        assertEquals("+919876543210", OtpFormatHelper.normalizePhoneE164("09876543210"))
        assertEquals("+14155550199", OtpFormatHelper.normalizePhoneE164("+1 (415) 555-0199"))
        assertEquals("", OtpFormatHelper.normalizePhoneE164("123"))
        assertTrue(OtpFormatHelper.isValidEmail("ayush.creator@gmail.com"))
        assertFalse(OtpFormatHelper.isValidEmail("not-an-email"))
    }

    @Test
    fun `unified authentication logs in Secrets Admin, claimed Admin, and standard Users on one panel`() {
        val vault = newVaultEngine()
        val userSecret = HardenedAuthVaultEngine.generateBase32Secret()
        assertTrue(
            vault.registerUser(
                userId = "regular.user",
                displayName = "Regular User",
                rollNumber = "U-10",
                course = "CS",
                email = "user@example.com",
                phoneE164 = "+919876543210",
                password = "UserPass#2026!",
                totpSecretBase32 = userSecret,
                twoFactorMethod = "Authenticator"
            ) is VaultAuthResult.Success
        )

        val adminSecret = HardenedAuthVaultEngine.generateBase32Secret()
        assertTrue(
            vault.initializeAdminVault(
                adminId = "owner.admin",
                displayName = "Ayush Admin",
                adminEmail = "admin@example.com",
                adminPhone = "+919811112222",
                password = "OwnerAdmin#2026!",
                totpSecretBase32 = adminSecret
            ) is VaultAuthResult.Success
        )
        vault.clearActiveSession()

        // 1. Standard user authenticates via unified sign-in -> isAdmin = false
        val userLogin = vault.authenticateUnified(
            accountId = "regular.user",
            password = "UserPass#2026!",
            totpCode = HardenedAuthVaultEngine.generateTotpCode(userSecret, fakeNowMs)
        )
        assertTrue(userLogin is VaultAuthResult.Success)
        assertFalse((userLogin as VaultAuthResult.Success).session.isAdmin)

        // 2. Claimed Admin authenticates via same unified sign-in -> isAdmin = true
        val claimedAdminLogin = vault.authenticateUnified(
            accountId = "owner.admin",
            password = "OwnerAdmin#2026!",
            totpCode = HardenedAuthVaultEngine.generateTotpCode(adminSecret, fakeNowMs)
        )
        assertTrue(claimedAdminLogin is VaultAuthResult.Success)
        assertTrue((claimedAdminLogin as VaultAuthResult.Success).session.isAdmin)

        // 3. Secrets-configured Admin ID + Passcode authenticates via unified sign-in -> isAdmin = true
        val secretsAdminLogin = vault.authenticateUnified(
            accountId = "env.admin",
            password = "EnvConfigured#Admin99",
            totpCode = HardenedAuthVaultEngine.generateTotpCode(adminSecret, fakeNowMs),
            configuredAdminId = "env.admin",
            configuredAdminPasscode = "EnvConfigured#Admin99"
        )
        assertTrue(secretsAdminLogin is VaultAuthResult.Success)
        assertTrue((secretsAdminLogin as VaultAuthResult.Success).session.isAdmin)

        // 4. Repeated bad attempts trigger uniform brute-force lockout
        repeat(4) {
            val fail = vault.authenticateUnified("unknown.target", "WrongPass#1", "000000")
            assertTrue(fail is VaultAuthResult.Failure)
            assertEquals(0L, (fail as VaultAuthResult.Failure).lockedRemainingSeconds)
        }
        val locked = vault.authenticateUnified("unknown.target", "WrongPass#1", "000000") as VaultAuthResult.Failure
        assertEquals(60L, locked.lockedRemainingSeconds)
        assertTrue(vault.getUnifiedLockoutRemainingSeconds("unknown.target") > 0L)
    }
}
