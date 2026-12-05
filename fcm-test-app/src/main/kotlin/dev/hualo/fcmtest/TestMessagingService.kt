package dev.hualo.fcmtest

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage

class TestMessagingService : FirebaseMessagingService() {

    override fun onNewToken(token: String) {
        TestStore(this).saveToken(token)
    }

    override fun onMessageReceived(message: RemoteMessage) {
        TestStore(this).saveMessage(message)
        showNotification(message)
    }

    private fun showNotification(message: RemoteMessage) {
        if (Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }

        val manager = getSystemService(NotificationManager::class.java)
        if (manager.getNotificationChannel(CHANNEL_ID) == null) {
            manager.createNotificationChannel(
                NotificationChannel(CHANNEL_ID, "Hualo FCM test", NotificationManager.IMPORTANCE_HIGH)
            )
        }

        val title = message.notification?.title ?: message.data["title"] ?: "Hualo FCM test"
        val body = message.notification?.body ?: message.data["body"] ?: "Message received"
        val tapIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = Notification.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(Notification.BigTextStyle().bigText(body))
            .setContentIntent(tapIntent)
            .setAutoCancel(true)
            .build()
        manager.notify((message.messageId ?: title).hashCode() and 0x7FFFFFFF, notification)
    }

    private companion object {
        const val CHANNEL_ID = "hualo_fcm_test"
    }
}
