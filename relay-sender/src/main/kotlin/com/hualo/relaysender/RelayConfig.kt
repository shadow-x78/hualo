package com.hualo.relaysender

import android.content.Context
import com.hualo.secureprefs.SecretPrefs

class RelayConfig(context: Context) {
    private val preferences = context.applicationContext
        .getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)
    private val secrets = SecretPrefs(
        context.applicationContext,
        "hualo.relay.sender.secrets",
        "hualo.relay.sender.token.v1"
    )

    var url: String
        get() = preferences.getString(KEY_URL, "https://192.168.1.100:8788") ?: ""
        set(value) {
            preferences.edit().putString(KEY_URL, value.trim()).apply()
        }

    var fingerprint: String
        get() = preferences.getString(KEY_FINGERPRINT, "") ?: ""
        set(value) {
            preferences.edit().putString(KEY_FINGERPRINT, value.trim()).apply()
        }

    var token: String
        @Synchronized get() {
            secrets.get(KEY_TOKEN)?.let { return it }
            val legacy = preferences.getString(KEY_TOKEN, "") ?: ""
            if (legacy.isNotBlank()) {
                secrets.put(KEY_TOKEN, legacy)
                preferences.edit().remove(KEY_TOKEN).apply()
            }
            return legacy
        }
        @Synchronized set(value) {
            val trimmed = value.trim()
            if (trimmed.isEmpty()) {
                secrets.remove(KEY_TOKEN)
            } else {
                secrets.put(KEY_TOKEN, trimmed)
            }
        }

    var allowedPackages: Set<String>
        get() = preferences.getStringSet(KEY_ALLOWED, emptySet()) ?: emptySet()
        set(value) {
            preferences.edit().putStringSet(KEY_ALLOWED, HashSet(value.map { it.trim() }.filter { it.isNotEmpty() })).apply()
        }

    fun isAllowed(packageName: String): Boolean = allowedPackages.contains(packageName)

    fun isConfigured(): Boolean =
        url.isNotBlank() && token.isNotBlank() && fingerprint.isNotBlank() && allowedPackages.isNotEmpty()

    private companion object {
        const val PREFERENCES_NAME = "hualo.relay.sender"
        const val KEY_URL = "url"
        const val KEY_TOKEN = "token"
        const val KEY_FINGERPRINT = "tls_fingerprint"
        const val KEY_ALLOWED = "allowed_packages"
    }
}
