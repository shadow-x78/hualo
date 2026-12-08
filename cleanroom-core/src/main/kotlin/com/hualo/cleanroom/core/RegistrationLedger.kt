package com.hualo.cleanroom.core

import android.content.Context

object RegistrationLedger {
    private const val PREFS = "hualo.registration"
    private const val KEY = "entries"
    private const val MAX_ENTRIES = 32

    @Synchronized
    fun record(context: Context, packageName: String) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val entry = "${System.currentTimeMillis()}|$packageName"
        val entries = (prefs.getString(KEY, "") ?: "")
            .split('\n')
            .filter { it.isNotBlank() }
            .takeLast(MAX_ENTRIES - 1) + entry
        prefs.edit().putString(KEY, entries.joinToString("\n")).commit()
    }

    @Synchronized
    fun snapshot(context: Context): List<String> =
        (context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, "") ?: "")
            .split('\n')
            .filter { it.isNotBlank() }
            .takeLast(MAX_ENTRIES)
}
