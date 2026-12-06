package com.hualo.contracts.tokens

import com.hualo.contracts.packages.AndroidPackages

data class TokenScope(
    val packageName: String,
    val projectId: String
) {
    init {
        require(AndroidPackages.isValid(packageName)) { "invalid package name: $packageName" }
        require(projectId.isNotBlank()) { "project id must not be blank" }
        require(projectId.length <= 256) { "project id is too long" }
    }
}

data class TokenRecord(
    val scope: TokenScope,
    val token: String,
    val appVersionCode: Long,
    val issuedAtMillis: Long,
    val expiresAtMillis: Long? = null
) {
    init {
        require(token.isNotBlank()) { "token must not be blank" }
        require(appVersionCode >= 0) { "appVersionCode must be >= 0" }
        require(issuedAtMillis >= 0) { "issuedAtMillis must be >= 0" }
        expiresAtMillis?.let { require(it > issuedAtMillis) { "expiry must be after issue" } }
    }
}

enum class TokenPutResult {
    INSERTED,
    REPLACED
}

class TokenRegistry(initial: Collection<TokenRecord> = emptyList()) {
    private val records = LinkedHashMap<TokenScope, TokenRecord>()

    init {
        initial.forEach { records[it.scope] = it }
    }

    @Synchronized
    fun put(record: TokenRecord): TokenPutResult {
        val previous = records.put(record.scope, record)
        return if (previous == null) TokenPutResult.INSERTED else TokenPutResult.REPLACED
    }

    @Synchronized
    fun get(scope: TokenScope): TokenRecord? = records[scope]

    @Synchronized
    fun revoke(scope: TokenScope): Boolean = records.remove(scope) != null

    @Synchronized
    fun revokePackage(packageName: String): Int {
        var removed = 0
        val iterator = records.entries.iterator()
        while (iterator.hasNext()) {
            if (iterator.next().key.packageName == packageName) {
                iterator.remove()
                removed++
            }
        }
        return removed
    }

    @Synchronized
    fun scopesForPackage(packageName: String): List<TokenScope> =
        records.keys.filter { it.packageName == packageName }

    @Synchronized
    fun snapshot(): List<TokenRecord> = records.values.toList()

    @Synchronized
    fun replaceAll(records: Collection<TokenRecord>) {
        this.records.clear()
        records.forEach { this.records[it.scope] = it }
    }

    @Synchronized
    fun size(): Int = records.size
}

data class CallerIdentity(
    val packageName: String,
    val uid: Int
) {
    init {
        require(AndroidPackages.isValid(packageName)) { "invalid caller package: $packageName" }
        require(uid >= 0) { "uid must be >= 0" }
    }
}

data class OwnerIdentity(
    val packageName: String,
    val uid: Int
)

enum class AccessDecision {
    ALLOWED,
    DENIED_PACKAGE_MISMATCH,
    DENIED_UID_MISMATCH
}

object CallerGuard {

    fun canAccess(caller: CallerIdentity, owner: OwnerIdentity): AccessDecision {
        if (caller.packageName != owner.packageName) return AccessDecision.DENIED_PACKAGE_MISMATCH
        if (caller.uid != owner.uid) return AccessDecision.DENIED_UID_MISMATCH
        return AccessDecision.ALLOWED
    }

    fun canAccessScope(
        caller: CallerIdentity,
        owner: OwnerIdentity,
        scope: TokenScope
    ): AccessDecision {
        val identity = canAccess(caller, owner)
        if (identity != AccessDecision.ALLOWED) return identity
        if (scope.packageName != owner.packageName) return AccessDecision.DENIED_PACKAGE_MISMATCH
        return AccessDecision.ALLOWED
    }
}
