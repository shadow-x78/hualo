package dev.hualo.control

import android.content.Context
import java.net.Inet4Address
import java.net.NetworkInterface
import java.security.SecureRandom
import java.util.Locale

class RelaySettings(context: Context) {
    private val preferences = context.applicationContext
        .getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)

    var enabled: Boolean
        get() = preferences.getBoolean(KEY_ENABLED, false)
        set(value) {
            preferences.edit().putBoolean(KEY_ENABLED, value).apply()
        }

    val port: Int = PORT

    fun token(): String {
        val existing = preferences.getString(KEY_TOKEN, null)
        if (existing != null) return existing
        val bytes = ByteArray(16)
        SecureRandom().nextBytes(bytes)
        val token = bytes.joinToString("") { String.format(Locale.US, "%02x", it.toInt() and 0xFF) }
        preferences.edit().putString(KEY_TOKEN, token).apply()
        return token
    }

    companion object {
        const val PORT = 8787
        private const val PREFERENCES_NAME = "hualo.relay"
        private const val KEY_ENABLED = "enabled"
        private const val KEY_TOKEN = "token"

        fun localIpv4(): String? {
            return try {
                NetworkInterface.getNetworkInterfaces().toList()
                    .flatMap { it.inetAddresses.toList() }
                    .firstOrNull { !it.isLoopbackAddress && it is Inet4Address }
                    ?.hostAddress
            } catch (_: Exception) {
                null
            }
        }

        fun url(): String = "http://${localIpv4() ?: "device-ip"}:$PORT"
    }
}
