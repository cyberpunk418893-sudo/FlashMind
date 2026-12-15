package com.example.data

import android.content.Context
import android.util.Log
import com.google.firebase.messaging.FirebaseMessaging
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await

private const val TAG = "PushBroadcastManager"

object PushBroadcastManager {

    const val TOPIC_ALL_STUDENTS = "ayzenix_students"
    private const val PREFS_NAME = "ayzenix_push_prefs"
    private const val KEY_SEEN_BROADCASTS = "seen_broadcast_ids"

    suspend fun syncFcmSubscriptionAndToken(
        context: Context,
        repository: SlideCraftRepository,
        email: String,
        displayName: String
    ): Boolean {
        return try {
            val messaging = FirebaseMessaging.getInstance()
            val topicOk = runCatching {
                messaging.subscribeToTopic(TOPIC_ALL_STUDENTS).await()
                true
            }.getOrElse {
                Log.w(TAG, "FCM topic subscribe failed", it)
                false
            }
            val token = runCatching {
                messaging.token.await()
            }.getOrNull().orEmpty()

            if (token.isNotBlank()) {
                repository.registerFcmDeviceToken(
                    fcmToken = token,
                    email = email,
                    displayName = displayName,
                    topicSubscribed = topicOk
                )
            }
            topicOk
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "FCM sync skipped cleanly: ${e.message}")
            false
        }
    }

    fun markAndFilterUnseenBroadcast(context: Context, broadcastId: String): Boolean {
        if (broadcastId.isBlank()) return false
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val existing = prefs.getStringSet(KEY_SEEN_BROADCASTS, emptySet()).orEmpty().toMutableSet()
        if (broadcastId in existing) return false
        existing.add(broadcastId)
        val trimmed = existing.toList().takeLast(50).toSet()
        prefs.edit().putStringSet(KEY_SEEN_BROADCASTS, trimmed).apply()
        return true
    }
}
