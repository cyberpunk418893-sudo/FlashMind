package com.example.security

import android.content.Context
import android.content.SharedPreferences

/**
 * Automated Owner Conduct & Profanity Guard ("Sabak Mode").
 *
 * Scans user-submitted text for abusive language / profanity (Hindi, Hinglish, English)
 * using whole-word and normalized leetspeak matching while avoiding false positives on
 * normal educational or technical vocabulary.
 *
 * When the root owner triggers a violation, full ownership is automatically suspended and
 * transferred to a designated/selected community admin or user for 48 hours (2 days).
 */
data class ConductCheckResult(
    val isViolation: Boolean,
    val matchedCategory: String = "",
    val sanitizedReason: String = ""
)

data class OwnershipTransferState(
    val isActive: Boolean = false,
    val transferredAtMs: Long = 0L,
    val suspendedUntilMs: Long = 0L,
    val actingOwnerUid: String = "",
    val actingOwnerEmail: String = "",
    val actingOwnerName: String = "",
    val reason: String = "",
    val strikeCount: Long = 0L
) {
    fun remainingMillis(nowMs: Long = System.currentTimeMillis()): Long =
        (suspendedUntilMs - nowMs).coerceAtLeast(0L)

    fun formattedCountdown(nowMs: Long = System.currentTimeMillis()): String {
        val rem = remainingMillis(nowMs)
        if (rem <= 0L) return "00h 00m 00s"
        val totalSeconds = rem / 1000L
        val hours = totalSeconds / 3600L
        val minutes = (totalSeconds % 3600L) / 60L
        val seconds = totalSeconds % 60L
        return "%02dh %02dm %02ds".format(hours, minutes, seconds)
    }
}

object ConductDisciplineGuard {
    const val PENALTY_DURATION_MS: Long = 48L * 60L * 60L * 1000L // Exact 2 Days (48 hours)

    // Strict word-level Hindi, Hinglish, and English profanity / gali dictionary.
    // Excludes short ambiguous acronyms so normal educational/cybersecurity words never false-trigger.
    private val HINDI_HINGLISH_PROFANITY: Set<String> = setOf(
        "madarchod", "madarchodh", "maderchod", "maadarchod", "mdrchd",
        "bhenchod", "behenchod", "bhanchod", "bhnchd", "bhenke", "behenkelode",
        "bhosdike", "bhosadike", "bhosdi", "bhosda", "bsdk", "bhosdiwala", "bhosdiwale",
        "chutiya", "chutiye", "chutiyapa", "chutya", "chutmarike", "chut", "choot",
        "gandu", "gaandu", "gaand", "gandmara", "gandfat",
        "harami", "haramzada", "haramzade", "haramkhor",
        "kamina", "kamine", "kaminey", "kameena", "kameene",
        "randi", "raand", "randwa", "chinal", "chinaal",
        "lauda", "lawda", "loda", "lode", "lund", "laude", "lowde",
        "kutta", "kutte", "kutti", "kutiya", "kuttiya",
        "suar", "suwar", "saala", "saale", "sala", "sale",
        "jhatu", "jhantu", "tatti", "bakchod", "bakchodi", "bkl", "mkc", "bkm",
        "ullu", "chodu", "chod", "chodna", "chudai", "bhadwa", "bhadwe", "dalla", "dalle",
        "hijra", "chakka", "pataka"
    ).filterNot { it == "pataka" || it == "ullu" || it == "sala" || it == "sale" }.toSet()

    // Explicit unambiguously abusive English terms
    private val ENGLISH_PROFANITY: Set<String> = setOf(
        "fuck", "fucking", "fucker", "fucked", "fuckoff", "motherfucker", "mf",
        "bitch", "bitches", "bitching", "sonofabitch",
        "asshole", "arsehole", "dumbass", "jackass", "dipshit",
        "bastard", "bastards", "bullshit", "shithead", "shitty",
        "cunt", "dickhead", "cocksucker", "whore", "slut", "retard", "retarded"
    )

    // Masked / censored profanity patterns like f*ck, b*dk, ch*tiya, m*darchod, g*ndu
    private val MASKED_PATTERNS: List<Regex> = listOf(
        Regex("\\bf[\\*@#$%x]+c?k\\w*\\b", RegexOption.IGNORE_CASE),
        Regex("\\bb[\\*@#$%x]+tch\\w*\\b", RegexOption.IGNORE_CASE),
        Regex("\\bm[\\*@#$%x]+d[a@4]rch[o0]d\\w*\\b", RegexOption.IGNORE_CASE),
        Regex("\\bbh[\\*@#$%x]+sd[i1!]?k[e3]?\\b", RegexOption.IGNORE_CASE),
        Regex("\\bb[\\*@#$%x]+dk\\b", RegexOption.IGNORE_CASE),
        Regex("\\bch[\\*@#$%x]+t[i1!]?y[a@4e3]?\\b", RegexOption.IGNORE_CASE),
        Regex("\\bg[\\*@#$%x]+nd[u\\*]?\\b", RegexOption.IGNORE_CASE)
    )

    private val NON_ALNUM_SEPARATOR = Regex("[^a-z0-9]+")

    fun inspectText(rawText: String): ConductCheckResult {
        val trimmed = rawText.trim()
        if (trimmed.length < 2) return ConductCheckResult(isViolation = false)

        for (pattern in MASKED_PATTERNS) {
            if (pattern.containsMatchIn(trimmed)) {
                return ConductCheckResult(
                    isViolation = true,
                    matchedCategory = "Abusive / Masked Profanity",
                    sanitizedReason = "Abusive language detected — 48h full ownership transfer triggered for discipline (Sabak Mode)."
                )
            }
        }

        val normalized = normalizeLeetspeak(trimmed.lowercase())
        val tokens = normalized.split(NON_ALNUM_SEPARATOR).filter { it.isNotBlank() }

        for (token in tokens) {
            val collapsed = collapseRepeatedChars(token)
            if (token in HINDI_HINGLISH_PROFANITY || collapsed in HINDI_HINGLISH_PROFANITY) {
                return ConductCheckResult(
                    isViolation = true,
                    matchedCategory = "Hinglish / Hindi Profanity",
                    sanitizedReason = "Gali / abusive word detected — Full ownership transferred to another member for 2 days (48h Sabak Lock)."
                )
            }
            if (token in ENGLISH_PROFANITY || collapsed in ENGLISH_PROFANITY) {
                return ConductCheckResult(
                    isViolation = true,
                    matchedCategory = "English Profanity",
                    sanitizedReason = "Abusive language detected — Full ownership transferred to another member for 2 days (48h Sabak Lock)."
                )
            }
        }

        // Also check joined adjacent short tokens (e.g. "f u c k", "b s d k", "m c" avoided unless explicit)
        val squeezed = tokens.filter { it.length <= 2 }.joinToString("")
        if (squeezed.length >= 4 && (squeezed in HINDI_HINGLISH_PROFANITY || squeezed in ENGLISH_PROFANITY)) {
            return ConductCheckResult(
                isViolation = true,
                matchedCategory = "Obfuscated Profanity",
                sanitizedReason = "Obfuscated abusive term detected — Full ownership transferred for 2 days (48h Sabak Lock)."
            )
        }

        return ConductCheckResult(isViolation = false)
    }

    private fun normalizeLeetspeak(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            when (ch) {
                '@' -> sb.append('a')
                '4' -> sb.append('a')
                '3' -> sb.append('e')
                '1', '!' -> sb.append('i')
                '0' -> sb.append('o')
                '$', '5' -> sb.append('s')
                '7' -> sb.append('t')
                else -> sb.append(ch)
            }
        }
        return sb.toString()
    }

    private fun collapseRepeatedChars(token: String): String {
        if (token.length <= 2) return token
        val sb = StringBuilder(token.length)
        var prev = '\u0000'
        for (ch in token) {
            if (ch != prev) {
                sb.append(ch)
                prev = ch
            }
        }
        return sb.toString()
    }
}

/**
 * Local durable mirror of the 48-hour Ownership Transfer Lock so that
 * offline mode, guest switch, or app restarts cannot bypass the 2-day Sabak Mode.
 */
object ConductDisciplineStore {
    private const val PREFS_NAME = "flashmind_conduct_discipline_v1"
    private const val KEY_TRANSFERRED_AT = "transferred_at_ms"
    private const val KEY_SUSPENDED_UNTIL = "suspended_until_ms"
    private const val KEY_ACTING_UID = "acting_owner_uid"
    private const val KEY_ACTING_EMAIL = "acting_owner_email"
    private const val KEY_ACTING_NAME = "acting_owner_name"
    private const val KEY_REASON = "transfer_reason"
    private const val KEY_STRIKE_COUNT = "strike_count"

    private fun prefs(context: Context): SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun saveTransferState(context: Context, state: OwnershipTransferState) {
        prefs(context).edit()
            .putLong(KEY_TRANSFERRED_AT, state.transferredAtMs)
            .putLong(KEY_SUSPENDED_UNTIL, state.suspendedUntilMs)
            .putString(KEY_ACTING_UID, state.actingOwnerUid.trim())
            .putString(KEY_ACTING_EMAIL, state.actingOwnerEmail.trim().lowercase())
            .putString(KEY_ACTING_NAME, state.actingOwnerName.trim())
            .putString(KEY_REASON, state.reason.trim())
            .putLong(KEY_STRIKE_COUNT, state.strikeCount)
            .apply()
    }

    fun getActiveTransferState(
        context: Context,
        nowMs: Long = System.currentTimeMillis()
    ): OwnershipTransferState {
        val p = prefs(context)
        val until = p.getLong(KEY_SUSPENDED_UNTIL, 0L)
        val strikes = p.getLong(KEY_STRIKE_COUNT, 0L)
        if (until <= nowMs) {
            if (until > 0L) {
                clearActiveTransferKeepStrikes(context, strikes)
            }
            return OwnershipTransferState(isActive = false, strikeCount = strikes)
        }
        return OwnershipTransferState(
            isActive = true,
            transferredAtMs = p.getLong(KEY_TRANSFERRED_AT, 0L),
            suspendedUntilMs = until,
            actingOwnerUid = p.getString(KEY_ACTING_UID, "").orEmpty(),
            actingOwnerEmail = p.getString(KEY_ACTING_EMAIL, "").orEmpty(),
            actingOwnerName = p.getString(KEY_ACTING_NAME, "").orEmpty(),
            reason = p.getString(KEY_REASON, "").orEmpty(),
            strikeCount = strikes
        )
    }

    fun syncFromRemoteSettings(
        context: Context,
        transferredAtMs: Long,
        suspendedUntilMs: Long,
        actingOwnerUid: String,
        actingOwnerEmail: String,
        actingOwnerName: String,
        reason: String,
        strikeCount: Long,
        nowMs: Long = System.currentTimeMillis()
    ) {
        val currentLocal = getActiveTransferState(context, nowMs)
        val effectiveStrikes = maxOf(currentLocal.strikeCount, strikeCount)
        if (suspendedUntilMs > nowMs && (actingOwnerEmail.isNotBlank() || actingOwnerUid.isNotBlank() || reason.isNotBlank())) {
            // Never shorten an active local lock if remote happens to lag behind
            val effectiveUntil = maxOf(currentLocal.suspendedUntilMs, suspendedUntilMs)
            saveTransferState(
                context,
                OwnershipTransferState(
                    isActive = true,
                    transferredAtMs = if (transferredAtMs > 0L) transferredAtMs else currentLocal.transferredAtMs,
                    suspendedUntilMs = effectiveUntil,
                    actingOwnerUid = actingOwnerUid.ifBlank { currentLocal.actingOwnerUid },
                    actingOwnerEmail = actingOwnerEmail.ifBlank { currentLocal.actingOwnerEmail },
                    actingOwnerName = actingOwnerName.ifBlank { currentLocal.actingOwnerName },
                    reason = reason.ifBlank { currentLocal.reason },
                    strikeCount = effectiveStrikes
                )
            )
        } else if (suspendedUntilMs <= nowMs && currentLocal.suspendedUntilMs <= nowMs) {
            clearActiveTransferKeepStrikes(context, effectiveStrikes)
        }
    }

    private fun clearActiveTransferKeepStrikes(context: Context, strikes: Long) {
        prefs(context).edit()
            .remove(KEY_TRANSFERRED_AT)
            .remove(KEY_SUSPENDED_UNTIL)
            .remove(KEY_ACTING_UID)
            .remove(KEY_ACTING_EMAIL)
            .remove(KEY_ACTING_NAME)
            .remove(KEY_REASON)
            .putLong(KEY_STRIKE_COUNT, strikes)
            .apply()
    }
}
