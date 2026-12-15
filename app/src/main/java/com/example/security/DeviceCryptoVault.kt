package com.example.security

import android.content.Context
import android.content.SharedPreferences
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.nio.charset.StandardCharsets
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Encrypts sensitive user credentials (e.g. optional Meta Cloud API bearer tokens) using an
 * AndroidKeyStore-backed AES-256-GCM key before storing in private SharedPreferences.
 */
object DeviceCryptoVault {
    private const val ANDROID_KEYSTORE = "AndroidKeyStore"
    private const val KEY_ALIAS = "ayzenix_device_vault_aes_gcm_v1"
    private const val TRANSFORMATION = "AES/GCM/NoPadding"
    private const val GCM_IV_LENGTH_BYTES = 12
    private const val GCM_TAG_LENGTH_BITS = 128
    private const val ENCRYPTED_PREFIX = "v1.gcm:"

    private fun getOrCreateKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        (keyStore.getKey(KEY_ALIAS, null) as? SecretKey)?.let { return it }

        val keyGenerator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .setRandomizedEncryptionRequired(true)
            .build()
        keyGenerator.init(spec)
        return keyGenerator.generateKey()
    }

    fun encrypt(plaintext: String): String? {
        if (plaintext.isBlank()) return ""
        return runCatching {
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
            val iv = cipher.iv
            val cipherBytes = cipher.doFinal(plaintext.toByteArray(StandardCharsets.UTF_8))
            val combined = ByteArray(iv.size + cipherBytes.size)
            System.arraycopy(iv, 0, combined, 0, iv.size)
            System.arraycopy(cipherBytes, 0, combined, iv.size, cipherBytes.size)
            ENCRYPTED_PREFIX + Base64.encodeToString(combined, Base64.NO_WRAP)
        }.getOrNull()
    }

    fun decrypt(storedValue: String): String {
        if (storedValue.isBlank() || !storedValue.startsWith(ENCRYPTED_PREFIX)) return ""
        return runCatching {
            val payload = Base64.decode(storedValue.removePrefix(ENCRYPTED_PREFIX), Base64.NO_WRAP)
            if (payload.size <= GCM_IV_LENGTH_BYTES) return ""
            val iv = payload.copyOfRange(0, GCM_IV_LENGTH_BYTES)
            val cipherBytes = payload.copyOfRange(GCM_IV_LENGTH_BYTES, payload.size)
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(
                Cipher.DECRYPT_MODE,
                getOrCreateKey(),
                GCMParameterSpec(GCM_TAG_LENGTH_BITS, iv)
            )
            String(cipher.doFinal(cipherBytes), StandardCharsets.UTF_8)
        }.getOrDefault("")
    }

    fun putEncryptedSecret(
        prefs: SharedPreferences,
        encryptedKey: String,
        legacyPlaintextKey: String?,
        plaintext: String
    ) {
        val editor = prefs.edit()
        if (!legacyPlaintextKey.isNullOrBlank()) {
            editor.remove(legacyPlaintextKey)
        }
        val clean = plaintext.trim()
        if (clean.isBlank()) {
            editor.remove(encryptedKey)
        } else {
            val sealed = encrypt(clean)
            if (!sealed.isNullOrBlank()) {
                editor.putString(encryptedKey, sealed)
            }
        }
        editor.apply()
    }

    fun getEncryptedSecret(
        prefs: SharedPreferences,
        encryptedKey: String,
        legacyPlaintextKey: String? = null
    ): String {
        val storedEncrypted = prefs.getString(encryptedKey, "").orEmpty()
        if (storedEncrypted.isNotBlank()) {
            return decrypt(storedEncrypted)
        }
        if (!legacyPlaintextKey.isNullOrBlank()) {
            val legacy = prefs.getString(legacyPlaintextKey, "").orEmpty().trim()
            if (legacy.isNotBlank()) {
                putEncryptedSecret(prefs, encryptedKey, legacyPlaintextKey, legacy)
                return legacy
            }
        }
        return ""
    }
}
