package com.hualo.relaysender

import android.app.Notification
import android.content.pm.ApplicationInfo
import android.app.NotificationManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.Drawable
import android.graphics.drawable.Icon
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.util.Base64
import android.util.Log
import com.hualo.relay.RelayNotification
import java.io.ByteArrayOutputStream

class NotificationRelayService : NotificationListenerService() {
    override fun onCreate() {
        super.onCreate()
        Log.d(TAG, "listener created")
    }

    override fun onListenerConnected() {
        super.onListenerConnected()
        Log.d(TAG, "listener connected")
    }

    private val seen = object : LinkedHashMap<String, Long>(128, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Long>?): Boolean =
            size > MAX_SEEN
    }

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        if (sbn.packageName == packageName || sbn.packageName == RELAY_PACKAGE) return
        if (sbn.isOngoing) return
        val notification = sbn.notification ?: return
        if (notification.flags and Notification.FLAG_GROUP_SUMMARY != 0) return

        val extras = notification.extras ?: return
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
        val body = extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString()
            ?: extras.getCharSequence(Notification.EXTRA_TEXT)?.toString().orEmpty()
        if (title.isBlank() && body.isBlank()) return

        val key = "${sbn.packageName}|${sbn.id}|${sbn.postTime}|$title"
        synchronized(seen) {
            if (seen.containsKey(key)) return
            seen[key] = sbn.postTime
        }

        val config = RelayConfig(this)
        if (!config.isConfigured()) return
        if (!config.isAllowed(sbn.packageName)) return
        RelayClient.send(config, relayNotification(sbn, notification, extras, title, body)) { ok, message ->
            if (!ok) Log.w(TAG, "relay failed for ${sbn.packageName}: $message")
        }
    }

    private fun relayNotification(
        sbn: StatusBarNotification,
        notification: Notification,
        extras: android.os.Bundle,
        title: String,
        body: String
    ): RelayNotification {
        val appInfo = extras.getParcelable("android.appInfo") as? ApplicationInfo
        val appLabel = runCatching {
            appInfo?.loadLabel(packageManager)?.toString()
                ?: packageManager.getApplicationLabel(
                    packageManager.getApplicationInfo(sbn.packageName, 0)
                ).toString()
        }.getOrDefault(sbn.packageName)
        val channelId = notification.channelId
        val channelName = channelId?.let {
            getSystemService(NotificationManager::class.java)
                .getNotificationChannel(it)?.name?.toString()
        }
        val displayLabel = appLabel.takeIf { it != sbn.packageName }
            ?: channelName?.takeIf { it.isNotBlank() }
            ?: sbn.packageName
        val largeBitmap = extras.getParcelable(Notification.EXTRA_LARGE_ICON) as? Bitmap
        return RelayNotification(
            packageName = sbn.packageName,
            appLabel = displayLabel,
            sourceId = "${sbn.id}:${sbn.postTime}",
            title = title,
            body = body,
            subText = extras.getCharSequence(Notification.EXTRA_SUB_TEXT)?.toString(),
            channelId = channelId,
            channelName = channelName,
            color = notification.color.takeIf { it != 0 },
            whenMillis = notification.`when`.takeIf { it > 0 } ?: sbn.postTime,
            category = notification.category,
            number = notification.number.takeIf { it > 0 },
            smallIconBase64 = bitmapBase64(largeBitmap, 64)
                ?: iconBase64(notification.smallIcon, 64)
                ?: appIconBase64(sbn.packageName, 64),
            largeIconBase64 = bitmapBase64(largeBitmap, 128)
                ?: iconBase64(notification.getLargeIcon(), 128)
                ?: appIconBase64(sbn.packageName, 128)
        )
    }

    private fun appIconBase64(packageName: String, size: Int): String? {
        val drawable = runCatching { packageManager.getApplicationIcon(packageName) }.getOrNull()
            ?: return null
        return drawableBase64(drawable, size)
    }

    private fun iconBase64(icon: Icon?, size: Int): String? {
        val drawable = loadIcon(icon) ?: return null
        return drawableBase64(drawable, size)
    }

    private fun loadIcon(icon: Icon?): Drawable? {
        if (icon == null) return null
        runCatching { icon.loadDrawable(this) }.getOrNull()?.let { return it }
        if (icon.type == Icon.TYPE_RESOURCE) {
            val packageName = icon.resPackage ?: return null
            val context = runCatching { createPackageContext(packageName, 0) }.getOrNull()
                ?: return null
            return runCatching {
                context.resources.getDrawable(icon.resId, context.theme)
            }.getOrNull()
        }
        return null
    }

    private fun drawableBase64(drawable: Drawable, size: Int): String? =
        bitmapBase64(drawableToBitmap(drawable, size))

    private fun bitmapBase64(bitmap: Bitmap?, size: Int): String? {
        if (bitmap == null) return null
        return bitmapBase64(Bitmap.createScaledBitmap(bitmap, size, size, true))
    }

    private fun bitmapBase64(bitmap: Bitmap): String? {
        val output = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.PNG, 100, output)
        val bytes = output.toByteArray()
        if (bytes.size > MAX_ICON_BYTES) return null
        return Base64.encodeToString(bytes, Base64.NO_WRAP)
    }

    private fun drawableToBitmap(drawable: Drawable, size: Int): Bitmap {
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawable.setBounds(0, 0, size, size)
        drawable.draw(canvas)
        return bitmap
    }

    private companion object {
        const val MAX_SEEN = 128
        const val MAX_ICON_BYTES = 32 * 1024
        const val RELAY_PACKAGE = "com.hualo.core"
        const val TAG = "HualoRelaySender"
    }
}
