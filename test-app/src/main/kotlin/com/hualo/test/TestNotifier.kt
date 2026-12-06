package com.hualo.test

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import com.hualo.contracts.fcm.FcmMessage

object TestNotifier {
    const val CHANNEL_DEFAULT = "hualo_test_default"
    const val CHANNEL_SERVICE = "hualo_test_service"

    fun ensureChannels(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java)
        if (manager.getNotificationChannel(CHANNEL_DEFAULT) == null) {
            manager.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_DEFAULT,
                    context.getString(R.string.channel_default),
                    NotificationManager.IMPORTANCE_HIGH
                )
            )
        }
        if (manager.getNotificationChannel(CHANNEL_SERVICE) == null) {
            manager.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_SERVICE,
                    context.getString(R.string.channel_service),
                    NotificationManager.IMPORTANCE_LOW
                )
            )
        }
    }

    fun foregroundNotification(context: Context): Notification =
        Notification.Builder(context, CHANNEL_SERVICE)
            .setSmallIcon(R.drawable.ic_stat_hualo)
            .setContentTitle(context.getString(R.string.service_title))
            .setContentText(context.getString(R.string.service_text))
            .setOngoing(true)
            .build()

    fun show(context: Context, message: FcmMessage) {
        if (!canPostNotifications(context)) return
        ensureChannels(context)

        val title = message.notification?.title ?: message.data["title"] ?: "Hualo message"
        val body = message.notification?.body ?: message.data["body"] ?: "Message ${message.messageId}"
        val tapIntent = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = Notification.Builder(context, CHANNEL_DEFAULT)
            .setSmallIcon(R.drawable.ic_stat_hualo)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(Notification.BigTextStyle().bigText(body))
            .setContentIntent(tapIntent)
            .setAutoCancel(true)
            .build()

        val id = message.messageId.hashCode() and 0x7FFFFFFF
        context.getSystemService(NotificationManager::class.java).notify(id, notification)
    }

    private fun canPostNotifications(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < 33) return true
        return context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
    }
}
