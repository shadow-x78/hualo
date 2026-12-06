package com.hualo.transport.fcm

import android.content.Context

class TransportSettings(context: Context) {
    private val preferences = context.applicationContext
        .getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)

    var enabled: Boolean
        get() = preferences.getBoolean(KEY_ENABLED, false)
        set(value) {
            preferences.edit().putBoolean(KEY_ENABLED, value).apply()
        }

    private companion object {
        const val PREFERENCES_NAME = "hualo.settings"
        const val KEY_ENABLED = "transport_enabled"
    }
}
