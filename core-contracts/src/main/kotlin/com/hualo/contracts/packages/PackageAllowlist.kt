package com.hualo.contracts.packages

sealed interface AllowlistChange {
    data object Added : AllowlistChange
    data object AlreadyPresent : AllowlistChange
    data class Rejected(val reason: String) : AllowlistChange
}

class PackageAllowlist(initial: Collection<String> = emptyList()) {
    private val entries = LinkedHashSet<String>()

    init {
        initial.forEach { if (AndroidPackages.isValid(it)) entries.add(it) }
    }

    @Synchronized
    fun add(packageName: String): AllowlistChange {
        if (!AndroidPackages.isValid(packageName)) return AllowlistChange.Rejected("invalid package name")
        return if (entries.add(packageName)) AllowlistChange.Added else AllowlistChange.AlreadyPresent
    }

    @Synchronized
    fun remove(packageName: String): Boolean = entries.remove(packageName)

    @Synchronized
    fun contains(packageName: String): Boolean = entries.contains(packageName)

    @Synchronized
    fun snapshot(): Set<String> = LinkedHashSet(entries)

    @Synchronized
    fun size(): Int = entries.size
}
