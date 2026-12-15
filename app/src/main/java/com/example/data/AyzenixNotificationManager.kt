package com.example.data

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R

import com.example.util.DevicePerformanceProfile
import java.lang.ref.WeakReference

object AyzenixNotificationManager {

    private const val CHANNEL_PRESENTATIONS = "ayzenix_presentations"
    private const val CHANNEL_EXPORTS = "ayzenix_exports"
    private const val CHANNEL_UPDATES = "ayzenix_updates"
    const val CHANNEL_BROADCASTS = "ayzenix_broadcasts"

    @Volatile
    private var cachedNotificationIconRef: WeakReference<android.graphics.Bitmap>? = null

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        runCatching {
            val manager = context.getSystemService(NotificationManager::class.java) ?: return
            val channels = listOf(
                NotificationChannel(
                    CHANNEL_PRESENTATIONS,
                    "Presentation Generation",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "Alerts when AYZENIX finishes creating your AI slides and realistic photos."
                    enableLights(true)
                    lightColor = 0xFF00D4FF.toInt()
                },
                NotificationChannel(
                    CHANNEL_EXPORTS,
                    "PPTX & PDF Downloads",
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply {
                    description = "Confirms when your .pptx or .pdf presentation file finishes downloading."
                },
                NotificationChannel(
                    CHANNEL_UPDATES,
                    "Reviews, Roles & Studio Alerts",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "Admin approval updates, role changes, and AYZENIX reminders."
                    enableLights(true)
                    lightColor = 0xFFFF2E54.toInt()
                },
                NotificationChannel(
                    CHANNEL_BROADCASTS,
                    "Owner Push Broadcasts",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "Classroom announcements and urgent notices from AYZENIX Owner."
                    enableLights(true)
                    lightColor = 0xFF00D4FF.toInt()
                }
            )
            manager.createNotificationChannels(channels)
        }
    }

    fun notifyDeckGenerated(context: Context, topic: String, slideCount: Int, deckId: String) {
        postNotification(
            context = context,
            channelId = CHANNEL_PRESENTATIONS,
            notificationId = (deckId.hashCode() and 0x7FFFFFFF) + 1000,
            title = "Presentation Ready • $slideCount Slides",
            body = "\"$topic\" is generated with realistic photos and ready to preview or export as PPTX/PDF."
        )
    }

    fun notifyExportCompleted(context: Context, fileName: String, formatLabel: String) {
        postNotification(
            context = context,
            channelId = CHANNEL_EXPORTS,
            notificationId = (fileName.hashCode() and 0x7FFFFFFF) + 2000,
            title = "$formatLabel Downloaded",
            body = "Saved \"$fileName\" to Downloads/AYZENIX on your device."
        )
    }

    fun notifyStatusChanged(context: Context, topic: String, newStatusLabel: String, note: String) {
        val noteText = if (note.isNotBlank()) " Note: $note" else ""
        postNotification(
            context = context,
            channelId = CHANNEL_UPDATES,
            notificationId = (topic.hashCode() and 0x7FFFFFFF) + 3000,
            title = "Deck $newStatusLabel by Reviewer",
            body = "\"$topic\" was marked as $newStatusLabel.$noteText"
        )
    }

    fun notifyCustomAlert(context: Context, title: String, message: String) {
        postNotification(
            context = context,
            channelId = CHANNEL_UPDATES,
            notificationId = (System.currentTimeMillis() % 100_000).toInt() + 4000,
            title = title.ifBlank { "FlashMind Notification" },
            body = message.ifBlank { "Your FlashMind Studio workspace is ready." }
        )
    }

    fun notifyBroadcastAnnouncement(
        context: Context,
        broadcastId: String,
        title: String,
        message: String,
        priority: String = "NORMAL",
        joinCode: String = ""
    ) {
        val prefix = if (priority == "URGENT") "[URGENT] " else ""
        val cleanCode = joinCode.trim().uppercase()
        val body = if (cleanCode.isNotBlank()) {
            "$message\nTap to join classroom deck: $cleanCode"
        } else {
            message
        }
        postNotification(
            context = context,
            channelId = CHANNEL_BROADCASTS,
            notificationId = (broadcastId.hashCode() and 0x7FFFFFFF) + 5000,
            title = "$prefix${title.ifBlank { "FlashMind Announcement" }}",
            body = body,
            deepLinkCode = cleanCode
        )
    }

    private fun getCompactNotificationIcon(context: Context): android.graphics.Bitmap? {
        cachedNotificationIconRef?.get()?.let { existing ->
            if (!existing.isRecycled) return existing
        }
        val decoded = DevicePerformanceProfile.decodeSampledBitmapFromResource(
            resources = context.resources,
            resId = R.drawable.flashmind_icon_fg,
            reqMaxDim = 128,
            useRgb565 = false
        )
        if (decoded != null) {
            cachedNotificationIconRef = WeakReference(decoded)
        }
        return decoded
    }

    private fun postNotification(
        context: Context,
        channelId: String,
        notificationId: Int,
        title: String,
        body: String,
        deepLinkCode: String = ""
    ) {
        runCatching {
            val appCtx = context.applicationContext
            if (!hasNotificationPermission(appCtx)) return
            ensureChannels(appCtx)

            val launchIntent = Intent(appCtx, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                if (deepLinkCode.isNotBlank()) {
                    action = Intent.ACTION_VIEW
                    data = android.net.Uri.parse("ayzenix://join/$deepLinkCode")
                }
            }
            val pendingIntent = PendingIntent.getActivity(
                appCtx,
                notificationId,
                launchIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val largeIcon = runCatching { getCompactNotificationIcon(appCtx) }
                .getOrNull()
                ?.takeIf { !it.isRecycled }

            val notification = NotificationCompat.Builder(appCtx, channelId)
                .setSmallIcon(R.drawable.ic_ayzenix_notif)
                .apply { if (largeIcon != null) setLargeIcon(largeIcon) }
                .setColor(0xFF00D4FF.toInt())
                .setContentTitle(title)
                .setContentText(body)
                .setStyle(NotificationCompat.BigTextStyle().bigText(body))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true)
                .setContentIntent(pendingIntent)
                .build()

            NotificationManagerCompat.from(appCtx).notify(notificationId, notification)
        }
    }
}
