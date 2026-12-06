package dev.hualo.relaysender

import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification

class NotificationRelayService : NotificationListenerService() {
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
        RelayClient.send(
            config = config,
            packageName = sbn.packageName,
            id = "${sbn.id}:${sbn.postTime}",
            title = title,
            body = body
        )
    }

    private companion object {
        const val MAX_SEEN = 128
        const val RELAY_PACKAGE = "dev.hualo.core"
    }
}
