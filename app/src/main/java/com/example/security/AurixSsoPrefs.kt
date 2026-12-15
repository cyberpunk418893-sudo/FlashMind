package com.example.security

import android.content.Context
import java.net.URLDecoder
import java.net.URLEncoder
import java.security.SecureRandom
import kotlin.math.abs

data class PendingAurixSsoSession(
    val handle: String = "",
    val workspace: String = "AURIX Core",
    val csrfState: String = ""
)

data class CachedAurixSsoConfig(
    val enabled: Boolean = true,
    val domain: String = "aurix.id",
    val portalUrl: String = ""
)

data class SavedAurixAccount(
    val aurixId: String,
    val displayName: String,
    val workspace: String = "AURIX Core",
    val linkedEmail: String = "",
    val rollNumber: String = "",
    val avatarColorIndex: Int = 0,
    val lastUsedAtMillis: Long = 0L
)

object AurixAccountCodec {
    private const val MAX_SAVED_ACCOUNTS = 8

    fun upsertSorted(
        existing: List<SavedAurixAccount>,
        incoming: SavedAurixAccount
    ): List<SavedAurixAccount> {
        val cleanId = incoming.aurixId.trim().take(100)
        if (cleanId.isBlank()) return existing
        val cleanName = incoming.displayName.trim().ifBlank {
            cleanId.substringBefore('@').replaceFirstChar { it.uppercaseChar() }.ifBlank { "AURIX User" }
        }.take(80)
        val normalized = incoming.copy(
            aurixId = cleanId,
            displayName = cleanName,
            workspace = incoming.workspace.trim().ifBlank { "AURIX Core" }.take(80),
            linkedEmail = incoming.linkedEmail.trim().take(120),
            rollNumber = incoming.rollNumber.trim().take(40),
            avatarColorIndex = if (incoming.avatarColorIndex in 0..5) incoming.avatarColorIndex else abs(cleanId.hashCode()) % 6,
            lastUsedAtMillis = incoming.lastUsedAtMillis.takeIf { it > 0L } ?: System.currentTimeMillis()
        )
        return (listOf(normalized) + existing.filterNot { it.aurixId.equals(cleanId, ignoreCase = true) })
            .sortedByDescending { it.lastUsedAtMillis }
            .take(MAX_SAVED_ACCOUNTS)
    }

    fun mergeSorted(
        primary: List<SavedAurixAccount>,
        secondary: List<SavedAurixAccount>
    ): List<SavedAurixAccount> {
        var merged = emptyList<SavedAurixAccount>()
        (secondary + primary).forEach { candidate ->
            val cleanId = candidate.aurixId.trim()
            if (cleanId.isNotBlank()) {
                val existing = merged.firstOrNull { it.aurixId.equals(cleanId, ignoreCase = true) }
                val combined = if (existing != null) {
                    val preferNewer = candidate.lastUsedAtMillis >= existing.lastUsedAtMillis
                    val newer = if (preferNewer) candidate else existing
                    val older = if (preferNewer) existing else candidate
                    newer.copy(
                        displayName = newer.displayName.ifBlank { older.displayName },
                        workspace = newer.workspace.ifBlank { older.workspace },
                        linkedEmail = newer.linkedEmail.ifBlank { older.linkedEmail },
                        rollNumber = newer.rollNumber.ifBlank { older.rollNumber },
                        lastUsedAtMillis = maxOf(existing.lastUsedAtMillis, candidate.lastUsedAtMillis)
                    )
                } else candidate
                merged = upsertSorted(merged, combined)
            }
        }
        return merged.sortedByDescending { it.lastUsedAtMillis }.take(MAX_SAVED_ACCOUNTS)
    }

    fun encodeList(accounts: List<SavedAurixAccount>): String {
        if (accounts.isEmpty()) return ""
        val lines = accounts.take(MAX_SAVED_ACCOUNTS).map { acc ->
            listOf(
                enc(acc.aurixId.take(100)),
                enc(acc.displayName.take(80)),
                enc(acc.workspace.take(80)),
                enc(acc.linkedEmail.take(120)),
                enc(acc.rollNumber.take(40)),
                acc.avatarColorIndex.coerceIn(0, 5).toString(),
                acc.lastUsedAtMillis.toString()
            ).joinToString("|")
        }
        return "AURIX_V1\n" + lines.joinToString("\n")
    }

    fun decodeList(raw: String): List<SavedAurixAccount> {
        if (raw.isBlank()) return emptyList()
        return runCatching {
            val trimmed = raw.trim()
            if (!trimmed.startsWith("AURIX_V1")) return emptyList()
            trimmed.lineSequence()
                .drop(1)
                .mapNotNull { line ->
                    if (line.isBlank()) return@mapNotNull null
                    val parts = line.split('|')
                    if (parts.size < 7) return@mapNotNull null
                    val aurixId = dec(parts[0]).trim()
                    if (aurixId.isBlank()) return@mapNotNull null
                    val displayName = dec(parts[1]).trim().ifBlank { "AURIX User" }
                    val workspace = dec(parts[2]).trim().ifBlank { "AURIX Core" }
                    val linkedEmail = dec(parts[3]).trim()
                    val rollNumber = dec(parts[4]).trim()
                    val colorIndex = parts[5].toIntOrNull()?.coerceIn(0, 5)
                        ?: (abs(aurixId.hashCode()) % 6)
                    val lastUsed = parts[6].toLongOrNull() ?: 0L
                    SavedAurixAccount(
                        aurixId = aurixId,
                        displayName = displayName,
                        workspace = workspace,
                        linkedEmail = linkedEmail,
                        rollNumber = rollNumber,
                        avatarColorIndex = colorIndex,
                        lastUsedAtMillis = lastUsed
                    )
                }
                .sortedByDescending { it.lastUsedAtMillis }
                .take(MAX_SAVED_ACCOUNTS)
                .toList()
        }.getOrDefault(emptyList())
    }

    private fun enc(value: String): String = URLEncoder.encode(value, "UTF-8")

    private fun dec(value: String): String = URLDecoder.decode(value, "UTF-8")
}

object AurixSsoPrefs {
    private const val PREF_NAME = "aurix_sso_state_prefs"
    private const val KEY_LAST_HANDLE = "last_aurix_handle"
    private const val KEY_LAST_WORKSPACE = "last_aurix_workspace"
    private const val KEY_SAVED_ACCOUNTS_JSON = "saved_aurix_accounts_json"
    private const val KEY_PENDING_ACTIVE = "pending_sso_active"
    private const val KEY_PENDING_STATE = "pending_csrf_state"
    private const val KEY_SSO_ENABLED = "cached_sso_enabled"
    private const val KEY_SSO_DOMAIN = "cached_sso_domain"
    private const val KEY_SSO_PORTAL_URL = "cached_sso_portal_url"

    private val secureRandom = SecureRandom()

    fun generateCsrfState(): String {
        val bytes = ByteArray(16)
        secureRandom.nextBytes(bytes)
        return bytes.joinToString("") { "%02x".format(it) }
    }

    fun loadSavedAccounts(context: Context): List<SavedAurixAccount> {
        val prefs = context.applicationContext.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val decoded = AurixAccountCodec.decodeList(prefs.getString(KEY_SAVED_ACCOUNTS_JSON, "").orEmpty())
        if (decoded.isNotEmpty()) return decoded
        // Migrate legacy single last-used handle cleanly if present
        val legacyHandle = prefs.getString(KEY_LAST_HANDLE, "").orEmpty().trim()
        if (legacyHandle.isBlank()) return emptyList()
        val migrated = SavedAurixAccount(
            aurixId = legacyHandle,
            displayName = legacyHandle.substringBefore('@').replaceFirstChar { it.uppercaseChar() }.ifBlank { "AURIX User" },
            workspace = prefs.getString(KEY_LAST_WORKSPACE, "AURIX Core").orEmpty().ifBlank { "AURIX Core" },
            lastUsedAtMillis = System.currentTimeMillis()
        )
        return listOf(migrated)
    }

    fun upsertSavedAccount(context: Context, account: SavedAurixAccount): List<SavedAurixAccount> {
        val prefs = context.applicationContext.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val updated = AurixAccountCodec.upsertSorted(loadSavedAccounts(context), account)
        prefs.edit()
            .putString(KEY_SAVED_ACCOUNTS_JSON, AurixAccountCodec.encodeList(updated))
            .putString(KEY_LAST_HANDLE, account.aurixId.trim().take(100))
            .putString(KEY_LAST_WORKSPACE, account.workspace.trim().ifBlank { "AURIX Core" }.take(80))
            .apply()
        return updated
    }

    fun removeSavedAccount(context: Context, aurixId: String): List<SavedAurixAccount> {
        val prefs = context.applicationContext.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val remaining = loadSavedAccounts(context).filterNot { it.aurixId.equals(aurixId.trim(), ignoreCase = true) }
        prefs.edit()
            .putString(KEY_SAVED_ACCOUNTS_JSON, AurixAccountCodec.encodeList(remaining))
            .apply()
        return remaining
    }

    fun mergeAndSaveAccounts(
        context: Context,
        cloudAccounts: List<SavedAurixAccount>
    ): List<SavedAurixAccount> {
        val prefs = context.applicationContext.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val local = loadSavedAccounts(context)
        val merged = AurixAccountCodec.mergeSorted(primary = local, secondary = cloudAccounts)
        val editor = prefs.edit()
            .putString(KEY_SAVED_ACCOUNTS_JSON, AurixAccountCodec.encodeList(merged))
        merged.firstOrNull()?.let { top ->
            editor.putString(KEY_LAST_HANDLE, top.aurixId.take(100))
            editor.putString(KEY_LAST_WORKSPACE, top.workspace.ifBlank { "AURIX Core" }.take(80))
        }
        editor.apply()
        return merged
    }

    fun savePendingSsoSession(
        context: Context,
        handle: String,
        workspace: String,
        csrfState: String = ""
    ) {
        val prefs = context.applicationContext.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putString(KEY_LAST_HANDLE, handle.trim().take(100))
            .putString(KEY_LAST_WORKSPACE, workspace.trim().ifBlank { "AURIX Core" }.take(80))
            .putBoolean(KEY_PENDING_ACTIVE, true)
            .putString(KEY_PENDING_STATE, csrfState.trim().take(128))
            .apply()
    }

    fun peekPendingCsrfState(context: Context): String {
        val prefs = context.applicationContext.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        return prefs.getString(KEY_PENDING_STATE, "").orEmpty()
    }

    fun consumePendingSsoSession(context: Context): PendingAurixSsoSession? {
        val prefs = context.applicationContext.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val active = prefs.getBoolean(KEY_PENDING_ACTIVE, false)
        if (!active) return null
        val handle = prefs.getString(KEY_LAST_HANDLE, "").orEmpty()
        val workspace = prefs.getString(KEY_LAST_WORKSPACE, "AURIX Core").orEmpty()
        val state = prefs.getString(KEY_PENDING_STATE, "").orEmpty()
        prefs.edit()
            .putBoolean(KEY_PENDING_ACTIVE, false)
            .remove(KEY_PENDING_STATE)
            .apply()
        return PendingAurixSsoSession(handle = handle, workspace = workspace, csrfState = state)
    }

    fun loadSavedHandle(context: Context): String {
        val prefs = context.applicationContext.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        return prefs.getString(KEY_LAST_HANDLE, "").orEmpty()
    }

    fun loadSavedWorkspace(context: Context): String {
        val prefs = context.applicationContext.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        return prefs.getString(KEY_LAST_WORKSPACE, "AURIX Core").orEmpty().ifBlank { "AURIX Core" }
    }

    fun cacheServerSsoConfig(
        context: Context,
        enabled: Boolean,
        domain: String,
        portalUrl: String
    ) {
        val safeUrl = SecurityUrlSanitizer.sanitizeHttpsUrl(portalUrl, maxLength = 300)
        val cleanDomain = domain.trim().ifBlank { "aurix.id" }.take(80)
        val prefs = context.applicationContext.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putBoolean(KEY_SSO_ENABLED, enabled)
            .putString(KEY_SSO_DOMAIN, cleanDomain)
            .putString(KEY_SSO_PORTAL_URL, safeUrl)
            .apply()
    }

    fun loadCachedSsoConfig(context: Context): CachedAurixSsoConfig {
        val prefs = context.applicationContext.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        return CachedAurixSsoConfig(
            enabled = prefs.getBoolean(KEY_SSO_ENABLED, true),
            domain = prefs.getString(KEY_SSO_DOMAIN, "aurix.id").orEmpty().ifBlank { "aurix.id" },
            portalUrl = prefs.getString(KEY_SSO_PORTAL_URL, "").orEmpty()
        )
    }
}
