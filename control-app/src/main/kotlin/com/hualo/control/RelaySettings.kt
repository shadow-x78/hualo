package com.hualo.control

import android.content.Context
import com.hualo.secureprefs.SecretPrefs
import java.net.Inet4Address
import java.net.NetworkInterface
import java.security.SecureRandom
import java.util.Locale

class RelaySettings(context: Context) {
    private val appContext = context.applicationContext
    private val preferences = appContext
        .getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)
    private val secrets = SecretPrefs(
        appContext,
        "hualo.relay.secrets",
        "hualo.relay.token.v1"
    )
    private val tlsStore by lazy { RelayTlsStore(appContext) }

    var enabled: Boolean
        get() = preferences.getBoolean(KEY_ENABLED, false)
        set(value) {
            preferences.edit().putBoolean(KEY_ENABLED, value).apply()
        }

    val port: Int = PORT

    fun fingerprint(): String = tlsStore.identity().fingerprint

    @Synchronized
    fun token(): String {
        secrets.get(KEY_TOKEN)?.let { return it }

        val legacy = preferences.getString(KEY_TOKEN, null)
        if (legacy != null && legacy.isNotBlank()) {
            secrets.put(KEY_TOKEN, legacy)
            preferences.edit().remove(KEY_TOKEN).apply()
            return legacy
        }

        val bytes = ByteArray(16)
        SecureRandom().nextBytes(bytes)
        val token = bytes.joinToString("") { String.format(Locale.US, "%02x", it.toInt() and 0xFF) }
        secrets.put(KEY_TOKEN, token)
        return token
    }

    companion object {
        const val PORT = 8788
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

        fun url(): String = "https://${localIpv4() ?: "device-ip"}:$PORT"
    }
}
