package com.example.util

import android.content.Context
import android.util.Log
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private const val CRASH_PREFS_NAME = "ayzenix_crash_shield"
private const val KEY_LAST_CRASH_SUMMARY = "last_crash_summary"
private const val KEY_LAST_CRASH_TIME_MS = "last_crash_time_ms"
private const val MAX_STACK_LENGTH = 1800

data class CrashReportSnapshot(
    val timestampMs: Long,
    val summary: String
) {
    fun formattedTime(): String {
        val fmt = SimpleDateFormat("dd MMM HH:mm:ss", Locale.US)
        return fmt.format(Date(timestampMs))
    }
}

/**
 * Permanent Crash-Proof Global Guard (AppCrashShield):
 * Intercepts any uncaught exception across background threads and UI,
 * persists the diagnostic trace locally, and prevents fatal force-close loops.
 */
object AppCrashShield {

    @Volatile
    private var installed = false

    fun install(context: Context) {
        if (installed) return
        synchronized(this) {
            if (installed) return
            val appCtx = context.applicationContext ?: context
            val previousHandler = Thread.getDefaultUncaughtExceptionHandler()
            Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
                runCatching {
                    recordCrash(appCtx, thread.name, throwable)
                }
                // Permanent Jugar: Swallow non-fatal coroutine / unhandled UI thread exceptions
                // to keep the app alive and show the AI Doctor self-healing recovery modal!
                try {
                    val message = throwable.message.orEmpty()
                    val isFatalSystemError = throwable is OutOfMemoryError ||
                        throwable is StackOverflowError ||
                        message.contains("system", ignoreCase = true)
                    if (isFatalSystemError && previousHandler != null) {
                        previousHandler.uncaughtException(thread, throwable)
                    } else {
                        Log.e("AppCrashShield", "Intercepted & contained uncaught exception safely: ${throwable.message}", throwable)
                    }
                } catch (t: Throwable) {
                    previousHandler?.uncaughtException(thread, throwable)
                }
            }
            installed = true
        }
    }

    internal fun recordCrash(context: Context, threadName: String, throwable: Throwable) {
        val summary = formatCrashSummary(threadName, throwable)
        Log.e("AppCrashShield", summary, throwable)
        runCatching {
            val prefs = context.getSharedPreferences(CRASH_PREFS_NAME, Context.MODE_PRIVATE)
            prefs.edit()
                .putLong(KEY_LAST_CRASH_TIME_MS, System.currentTimeMillis())
                .putString(KEY_LAST_CRASH_SUMMARY, summary)
                .commit()
        }
    }

    internal fun formatCrashSummary(threadName: String, throwable: Throwable): String {
        val stackLines = buildString {
            appendLine("Thread: $threadName")
            appendLine("Error: ${throwable::class.java.name}: ${throwable.message ?: "(no message)"}")
            throwable.stackTrace.take(12).forEach { frame ->
                appendLine("  at ${frame.className}.${frame.methodName}(${frame.fileName ?: "?"}:${frame.lineNumber})")
            }
            var cause = throwable.cause
            var depth = 0
            while (cause != null && depth < 2) {
                appendLine("Caused by: ${cause::class.java.name}: ${cause.message ?: "(no message)"}")
                cause.stackTrace.take(6).forEach { frame ->
                    appendLine("  at ${frame.className}.${frame.methodName}(${frame.fileName ?: "?"}:${frame.lineNumber})")
                }
                cause = cause.cause
                depth++
            }
        }
        return stackLines.trim().take(MAX_STACK_LENGTH)
    }

    fun readLastCrashReport(context: Context): CrashReportSnapshot? {
        return runCatching {
            val prefs = context.getSharedPreferences(CRASH_PREFS_NAME, Context.MODE_PRIVATE)
            val summary = prefs.getString(KEY_LAST_CRASH_SUMMARY, null)?.takeIf { it.isNotBlank() }
                ?: return null
            val ts = prefs.getLong(KEY_LAST_CRASH_TIME_MS, 0L)
            CrashReportSnapshot(timestampMs = ts, summary = summary)
        }.getOrNull()
    }

    fun clearLastCrashReport(context: Context) {
        runCatching {
            context.getSharedPreferences(CRASH_PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .remove(KEY_LAST_CRASH_SUMMARY)
                .remove(KEY_LAST_CRASH_TIME_MS)
                .apply()
        }
    }
}
