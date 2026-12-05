package dev.hualo.transport.fcm

import android.content.Context
import dev.hualo.contracts.packages.AllowlistChange
import dev.hualo.contracts.packages.PackageAllowlist

class AllowlistStore(context: Context) {
    private val preferences = context.applicationContext
        .getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)

    fun load(): PackageAllowlist =
        PackageAllowlist(preferences.getStringSet(KEY_PACKAGES, emptySet()) ?: emptySet())

    fun snapshot(): Set<String> = load().snapshot()

    @Synchronized
    fun add(packageName: String): AllowlistChange {
        val allowlist = load()
        val result = allowlist.add(packageName)
        if (result == AllowlistChange.Added) persist(allowlist)
        return result
    }

    @Synchronized
    fun remove(packageName: String): Boolean {
        val allowlist = load()
        val removed = allowlist.remove(packageName)
        if (removed) persist(allowlist)
        return removed
    }

    private fun persist(allowlist: PackageAllowlist) {
        preferences.edit()
            .putStringSet(KEY_PACKAGES, HashSet(allowlist.snapshot()))
            .commit()
    }

    private companion object {
        const val PREFERENCES_NAME = "hualo.allowlist"
        const val KEY_PACKAGES = "packages"
    }
}
