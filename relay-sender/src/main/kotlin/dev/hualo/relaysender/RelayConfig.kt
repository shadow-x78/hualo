package dev.hualo.relaysender

import android.content.Context

class RelayConfig(context: Context) {
    private val preferences = context.applicationContext
        .getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)

    var url: String
        get() = preferences.getString(KEY_URL, "http://192.168.1.100:8787") ?: ""
        set(value) {
            preferences.edit().putString(KEY_URL, value.trim()).apply()
        }

    var token: String
        get() = preferences.getString(KEY_TOKEN, "") ?: ""
        set(value) {
            preferences.edit().putString(KEY_TOKEN, value.trim()).apply()
        }

    fun isConfigured(): Boolean = url.isNotBlank() && token.isNotBlank()

    private companion object {
        const val PREFERENCES_NAME = "hualo.relay.sender"
        const val KEY_URL = "url"
        const val KEY_TOKEN = "token"
    }
}
