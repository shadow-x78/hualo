package dev.hualo.shell

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.drawable.Icon
import android.util.Base64

class NotificationShellReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_POST) return
        val manager = context.getSystemService(NotificationManager::class.java)
        val appLabel = context.applicationInfo.loadLabel(context.packageManager).toString()
        val channelName = intent.getStringExtra("channel_name")?.takeIf { it.isNotBlank() } ?: appLabel
        val channelId = intent.getStringExtra("channel_id")?.let {
            "hualo_shell_${it.hashCode().toUInt().toString(16)}"
        } ?: "hualo_shell"
        if (manager.getNotificationChannel(channelId) == null) {
            manager.createNotificationChannel(
                NotificationChannel(channelId, channelName, NotificationManager.IMPORTANCE_HIGH)
            )
        }
        val title = intent.getStringExtra("title") ?: appLabel
        val body = intent.getStringExtra("body").orEmpty()
        val subText = intent.getStringExtra("sub_text") ?: appLabel
        val sourceId = intent.getStringExtra("id") ?: title
        val builder = Notification.Builder(context, channelId)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(Notification.BigTextStyle().bigText(body))
            .setSubText(subText)
            .setWhen(intent.getLongExtra("when", System.currentTimeMillis()))
            .setShowWhen(true)
            .setAutoCancel(true)
        val small = decode(intent.getStringExtra("small_icon"))
        val large = decode(intent.getStringExtra("large_icon"))
        if (small != null) {
            builder.setSmallIcon(Icon.createWithBitmap(small))
        } else {
            builder.setSmallIcon(Icon.createWithBitmap(appIcon(context)))
        }
        if (large != null) {
            builder.setLargeIcon(large)
        }
        intent.getIntExtra("color", 0).takeIf { it != 0 }?.let(builder::setColor)
        intent.getStringExtra("category")?.takeIf { it.isNotBlank() }?.let(builder::setCategory)
        intent.getIntExtra("number", 0).takeIf { it > 0 }?.let(builder::setNumber)
        context.packageManager.getLaunchIntentForPackage("dev.hualo.core")?.let {
            builder.setContentIntent(
                PendingIntent.getActivity(
                    context,
                    0,
                    it,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
            )
        }
        manager.notify((context.packageName + sourceId).hashCode() and 0x7FFFFFFF, builder.build())
    }

    private fun appIcon(context: Context): Bitmap {
        val drawable = context.applicationInfo.loadIcon(context.packageManager)
        val bitmap = Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawable.setBounds(0, 0, 64, 64)
        drawable.draw(canvas)
        return bitmap
    }

    private fun decode(encoded: String?): Bitmap? {
        if (encoded.isNullOrBlank() || encoded.length > 48 * 1024) return null
        return runCatching {
            val bytes = Base64.decode(encoded, Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        }.getOrNull()
    }

    private companion object {
        const val ACTION_POST = "dev.hualo.shell.POST"
    }
}
