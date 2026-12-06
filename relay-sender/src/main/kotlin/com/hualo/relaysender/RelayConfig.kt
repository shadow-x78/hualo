package com.hualo.relaysender

import android.content.Context
import com.hualo.relay.ForwardingMode
import com.hualo.relay.ForwardingPolicy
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
            preferences.edit().putStringSet(KEY_ALLOWED, HashSet(normalize(value))).apply()
        }

    var excludedPackages: Set<String>
        get() = preferences.getStringSet(KEY_EXCLUDED, emptySet()) ?: emptySet()
        set(value) {
            preferences.edit().putStringSet(KEY_EXCLUDED, HashSet(normalize(value))).apply()
        }

    var mode: ForwardingMode
        get() {
            val stored = preferences.getString(KEY_MODE, null)
            if (stored != null) {
                return runCatching { ForwardingMode.valueOf(stored) }.getOrDefault(ForwardingMode.ALL)
            }
            return if (allowedPackages.isEmpty()) ForwardingMode.ALL else ForwardingMode.SELECTED
        }
        set(value) {
            preferences.edit().putString(KEY_MODE, value.name).apply()
        }

    fun policy(): ForwardingPolicy =
        ForwardingPolicy(mode, allowedPackages, excludedPackages)

    fun isAllowed(packageName: String): Boolean = policy().shouldForward(packageName)

    fun isConfigured(): Boolean =
        url.isNotBlank() && token.isNotBlank() && fingerprint.isNotBlank()

    private fun normalize(values: Set<String>): List<String> =
        values.map { it.trim() }.filter { it.isNotEmpty() }

    private companion object {
        const val PREFERENCES_NAME = "hualo.relay.sender"
        const val KEY_URL = "url"
        const val KEY_TOKEN = "token"
        const val KEY_FINGERPRINT = "tls_fingerprint"
        const val KEY_ALLOWED = "allowed_packages"
        const val KEY_EXCLUDED = "excluded_packages"
        const val KEY_MODE = "forwarding_mode"
    }
}
