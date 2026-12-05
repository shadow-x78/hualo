package dev.hualo.contracts

import dev.hualo.contracts.tokens.AccessDecision
import dev.hualo.contracts.tokens.CallerGuard
import dev.hualo.contracts.tokens.CallerIdentity
import dev.hualo.contracts.tokens.OwnerIdentity
import dev.hualo.contracts.tokens.TokenPutResult
import dev.hualo.contracts.tokens.TokenRecord
import dev.hualo.contracts.tokens.TokenRegistry
import dev.hualo.contracts.tokens.TokenScope
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TokenRegistryTest {

    private val scope = TokenScope("dev.hualo.test", "project-alpha")
    private val record = TokenRecord(
        scope = scope,
        token = "token-alpha",
        appVersionCode = 10,
        issuedAtMillis = 1_000L
    )

    @Test
    fun `stores and retrieves tokens per scope`() {
        val registry = TokenRegistry()
        assertEquals(TokenPutResult.INSERTED, registry.put(record))
        assertEquals("token-alpha", registry.get(scope)?.token)
        assertEquals(1, registry.size())
    }

    @Test
    fun `replaces tokens for the same scope`() {
        val registry = TokenRegistry()
        registry.put(record)
        val updated = record.copy(token = "token-beta", issuedAtMillis = 2_000L)

        assertEquals(TokenPutResult.REPLACED, registry.put(updated))
        assertEquals("token-beta", registry.get(scope)?.token)
        assertEquals(1, registry.size())
    }

    @Test
    fun `keeps scopes isolated by project`() {
        val registry = TokenRegistry()
        registry.put(record)
        registry.put(record.copy(scope = TokenScope("dev.hualo.test", "project-beta"), token = "other"))

        assertEquals("token-alpha", registry.get(scope)?.token)
        assertEquals(2, registry.scopesForPackage("dev.hualo.test").size)
    }

    @Test
    fun `revokes a single scope and a whole package`() {
        val registry = TokenRegistry()
        registry.put(record)
        registry.put(record.copy(scope = TokenScope("dev.hualo.test", "project-beta"), token = "other-2"))
        registry.put(record.copy(scope = TokenScope("dev.hualo.other", "project-alpha"), token = "other-3"))

        assertTrue(registry.revoke(scope))
        assertNull(registry.get(scope))
        assertEquals(1, registry.revokePackage("dev.hualo.test"))
        assertEquals(1, registry.size())
    }

    @Test
    fun `caller guard requires matching package and uid`() {
        val owner = OwnerIdentity("dev.hualo.test", 10_100)
        val same = CallerIdentity("dev.hualo.test", 10_100)
        val otherPackage = CallerIdentity("dev.hualo.other", 10_100)
        val otherUid = CallerIdentity("dev.hualo.test", 10_200)

        assertEquals(AccessDecision.ALLOWED, CallerGuard.canAccess(same, owner))
        assertEquals(AccessDecision.DENIED_PACKAGE_MISMATCH, CallerGuard.canAccess(otherPackage, owner))
        assertEquals(AccessDecision.DENIED_UID_MISMATCH, CallerGuard.canAccess(otherUid, owner))
    }

    @Test
    fun `scope access rejects a project belonging to another package`() {
        val owner = OwnerIdentity("dev.hualo.test", 10_100)
        val caller = CallerIdentity("dev.hualo.test", 10_100)
        val foreignScope = TokenScope("dev.hualo.other", "project-alpha")

        assertEquals(
            AccessDecision.DENIED_PACKAGE_MISMATCH,
            CallerGuard.canAccessScope(caller, owner, foreignScope)
        )
        assertFalse(foreignScope.packageName == owner.packageName)
    }
}
