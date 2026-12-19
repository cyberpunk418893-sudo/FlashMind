package com.example.data

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

private const val TAG = "AyzenixMessagingSvc"

/**
 * Handles Firebase Cloud Messaging (FCM) push notifications when the app is in foreground,
 * background, or terminated, as well as FCM token refreshes.
 */
class AyzenixMessagingService : FirebaseMessagingService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        Log.d(TAG, "FCM token refreshed")
        val user = runCatching { Firebase.auth.currentUser }.getOrNull() ?: return
        serviceScope.launch {
            runCatching {
                val repo = SlideCraftRepository(applicationContext)
                repo.registerFcmDeviceToken(
                    fcmToken = token,
                    email = user.email.orEmpty(),
                    displayName = user.displayName.orEmpty(),
                    topicSubscribed = true
                )
            }
        }
    }

    override fun onMessageReceived(message: RemoteMessage) {
        super.onMessageReceived(message)
        val data = message.data
        val title = data["title"]
            ?: message.notification?.title
            ?: "AYZENIX Announcement"
        val body = data["body"]
            ?: data["message"]
            ?: message.notification?.body
            ?: "Open AYZENIX to view the latest announcement."
        val priority = data["priority"] ?: "NORMAL"
        val joinCode = data["joinCode"].orEmpty()
        val broadcastId = data["broadcastId"]
            ?: message.messageId
            ?: System.currentTimeMillis().toString()

        AyzenixNotificationManager.notifyBroadcastAnnouncement(
            context = applicationContext,
            broadcastId = broadcastId,
            title = title,
            message = body,
            priority = priority,
            joinCode = joinCode
        )
    }
}
