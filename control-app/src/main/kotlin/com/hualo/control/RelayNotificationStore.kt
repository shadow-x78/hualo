package com.hualo.control

import android.content.Context
import com.hualo.contracts.diagnostics.JsonValue
import com.hualo.contracts.diagnostics.MiniJson
import com.hualo.relay.RelayNotification

class RelayNotificationStore(context: Context) {
    private val preferences = context.applicationContext
        .getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)

    @Synchronized
    fun record(notification: RelayNotification) {
        val entries = read().toMutableList()
        entries.removeAll {
            it.notification.packageName == notification.packageName &&
                it.notification.sourceId == notification.sourceId
        }
        entries.add(Entry(notification, System.currentTimeMillis()))
        while (entries.size > MAX_ENTRIES) {
            entries.removeAt(0)
        }
        preferences.edit().putString(KEY_ENTRIES, encode(entries)).apply()
    }

    fun entries(): List<Entry> = read()

    fun clear() {
        preferences.edit().remove(KEY_ENTRIES).apply()
    }

    private fun read(): List<Entry> {
        val text = preferences.getString(KEY_ENTRIES, null) ?: return emptyList()
        val array = runCatching { MiniJson.parse(text) as? JsonValue.Arr }.getOrNull()
            ?: return emptyList()
        return array.items.mapNotNull { item ->
            val fields = (item as? JsonValue.Obj)?.fields ?: return@mapNotNull null
            fun string(key: String): String? = (fields[key] as? JsonValue.Str)?.value
            fun number(key: String): Double? = (fields[key] as? JsonValue.Num)?.value
            val notification = RelayNotification(
                packageName = string("package") ?: return@mapNotNull null,
                appLabel = string("app_label") ?: string("package") ?: return@mapNotNull null,
                sourceId = string("id") ?: "",
                title = string("title") ?: "",
                body = string("body") ?: "",
                subText = string("sub_text"),
                channelId = string("channel_id"),
                channelName = string("channel_name"),
                color = number("color")?.toInt(),
                whenMillis = number("when")?.toLong(),
                category = string("category"),
                number = number("number")?.toInt(),
                smallIconBase64 = string("small_icon"),
                largeIconBase64 = string("large_icon")
            )
            Entry(notification, number("received_at")?.toLong() ?: 0L)
        }.sortedByDescending { it.receivedAt }
    }

    private fun encode(entries: List<Entry>): String =
        MiniJson.writeValue(JsonValue.Arr(entries.map { entry ->
            MiniJson.obj(
                "package" to entry.notification.packageName,
                "app_label" to entry.notification.appLabel,
                "id" to entry.notification.sourceId,
                "title" to entry.notification.title,
                "body" to entry.notification.body,
                "sub_text" to entry.notification.subText,
                "channel_id" to entry.notification.channelId,
                "channel_name" to entry.notification.channelName,
                "color" to entry.notification.color,
                "when" to entry.notification.whenMillis,
                "category" to entry.notification.category,
                "number" to entry.notification.number,
                "small_icon" to entry.notification.smallIconBase64,
                "large_icon" to entry.notification.largeIconBase64,
                "received_at" to entry.receivedAt
            )
        }))

    data class Entry(val notification: RelayNotification, val receivedAt: Long)

    private companion object {
        const val PREFERENCES_NAME = "hualo.relay.history"
        const val KEY_ENTRIES = "entries"
        const val MAX_ENTRIES = 30
    }
}
