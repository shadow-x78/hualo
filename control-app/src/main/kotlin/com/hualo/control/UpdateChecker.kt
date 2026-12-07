package com.hualo.control

import android.content.Context
import java.net.HttpURLConnection
import java.net.URL

data class UpdateInfo(val tag: String, val url: String)

object UpdateChecker {
    private const val API = "https://api.github.com/repos/shadow-x78/hualo/releases/latest"
    private const val PREFS = "hualo.updates"
    private const val KEY_LAST_CHECK = "last_check"
    private const val CHECK_INTERVAL = 24L * 60L * 60L * 1000L

    fun shouldCheck(context: Context): Boolean {
        val last = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getLong(KEY_LAST_CHECK, 0L)
        return System.currentTimeMillis() - last > CHECK_INTERVAL
    }

    fun check(currentVersion: String): UpdateInfo? {
        val connection = (URL(API).openConnection() as HttpURLConnection).apply {
            connectTimeout = 5_000
            readTimeout = 8_000
            setRequestProperty("Accept", "application/vnd.github+json")
            setRequestProperty("User-Agent", "Hualo")
        }
        try {
            if (connection.responseCode !in 200..299) return null
            val body = connection.inputStream.bufferedReader().use { reader ->
                reader.readText().take(128 * 1024)
            }
            val tag = Regex("\"tag_name\"\\s*:\\s*\"([^\"]+)\"").find(body)?.groupValues?.get(1)
                ?: return null
            val url = Regex("\"html_url\"\\s*:\\s*\"([^\"]+)\"").find(body)?.groupValues?.get(1)
                ?: return null
            return if (isNewer(tag, currentVersion)) UpdateInfo(tag, url) else null
        } catch (_: Exception) {
            return null
        } finally {
            connection.disconnect()
        }
    }

    fun markChecked(context: Context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putLong(KEY_LAST_CHECK, System.currentTimeMillis()).apply()
    }

    fun isNewer(remote: String, current: String): Boolean {
        val a = remote.trimStart('v').split('.').map { it.toIntOrNull() ?: 0 }
        val b = current.trimStart('v').split('.').map { it.toIntOrNull() ?: 0 }
        for (i in 0 until maxOf(a.size, b.size)) {
            val left = a.getOrElse(i) { 0 }
            val right = b.getOrElse(i) { 0 }
            if (left != right) return left > right
        }
        return false
    }
}
