package com.hualo.fcmtest

import android.content.Context
import com.google.firebase.messaging.RemoteMessage

class TestStore(context: Context) {
    private val preferences = context.applicationContext
        .getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)

    fun token(): String? = preferences.getString(KEY_TOKEN, null)

    fun saveToken(token: String) {
        preferences.edit().putString(KEY_TOKEN, token).apply()
    }

    fun saveMessage(message: RemoteMessage) {
        val title = message.notification?.title ?: message.data["title"] ?: "(untitled)"
        val body = message.notification?.body ?: message.data["body"] ?: ""
        val data = message.data.entries.joinToString(", ") { "${it.key}=${it.value}" }
        val summary = "$title\n$body\n${message.messageId ?: ""}\n$data"
        preferences.edit().putString(KEY_LAST_MESSAGE, summary).apply()
    }

    fun lastMessage(): String? = preferences.getString(KEY_LAST_MESSAGE, null)

    private companion object {
        const val PREFERENCES_NAME = "hualo.fcmtest"
        const val KEY_TOKEN = "token"
        const val KEY_LAST_MESSAGE = "last_message"
    }
}
