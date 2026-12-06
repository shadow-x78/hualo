package com.hualo.test

import android.content.Context
import com.hualo.contracts.diagnostics.MiniJson
import com.hualo.contracts.fcm.FcmMessage

class TestMessageStore(context: Context) {
    private val preferences = context.applicationContext
        .getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)

    fun saveMessage(message: FcmMessage) {
        val title = message.notification?.title ?: message.data["title"] ?: "(untitled)"
        val body = message.notification?.body ?: message.data["body"] ?: ""
        val summary = "$title\n$body\nID: ${message.messageId} · from: ${message.from ?: "unknown"} · ${message.priority.name}"
        preferences.edit()
            .putString(KEY_SUMMARY, summary)
            .putString(KEY_JSON, toJson(message))
            .putLong(KEY_RECEIVED_AT, System.currentTimeMillis())
            .remove(KEY_ERROR)
            .commit()
    }

    fun saveError(reason: String, extras: Map<String, String>) {
        val encoded = MiniJson.write(
            MiniJson.obj(
                "reason" to reason,
                "extras" to extras
            )
        )
        preferences.edit()
            .putString(KEY_ERROR, encoded)
            .commit()
    }

    fun lastSummary(): String? = preferences.getString(KEY_SUMMARY, null)

    fun lastJson(): String? = preferences.getString(KEY_JSON, null)

    fun lastError(): String? = preferences.getString(KEY_ERROR, null)

    fun receivedAt(): Long = preferences.getLong(KEY_RECEIVED_AT, 0L)

    fun clear() {
        preferences.edit().clear().commit()
    }

    private fun toJson(message: FcmMessage): String = MiniJson.write(
        MiniJson.obj(
            "messageId" to message.messageId,
            "from" to message.from,
            "collapseKey" to message.collapseKey,
            "priority" to message.priority.name,
            "ttlSeconds" to message.ttlSeconds,
            "sentTimeMillis" to message.sentTimeMillis,
            "data" to message.data,
            "notification" to message.notification?.let { notification ->
                MiniJson.obj(
                    "title" to notification.title,
                    "body" to notification.body,
                    "icon" to notification.icon,
                    "channelId" to notification.channelId,
                    "clickAction" to notification.clickAction,
                    "tag" to notification.tag
                )
            }
        )
    )

    private companion object {
        const val PREFERENCES_NAME = "hualo.test.state"
        const val KEY_SUMMARY = "last_summary"
        const val KEY_JSON = "last_json"
        const val KEY_RECEIVED_AT = "received_at"
        const val KEY_ERROR = "last_error"
    }
}
