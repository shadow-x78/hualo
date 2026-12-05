package dev.hualo.contracts

import dev.hualo.contracts.packages.AllowlistChange
import dev.hualo.contracts.packages.AndroidPackages
import dev.hualo.contracts.packages.PackageAllowlist
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PackageAllowlistTest {

    @Test
    fun `adds valid packages once`() {
        val allowlist = PackageAllowlist()

        assertEquals(AllowlistChange.Added, allowlist.add("dev.hualo.test"))
        assertEquals(AllowlistChange.AlreadyPresent, allowlist.add("dev.hualo.test"))
        assertTrue(allowlist.contains("dev.hualo.test"))
        assertEquals(1, allowlist.size())
    }

    @Test
    fun `rejects invalid package names`() {
        val allowlist = PackageAllowlist()

        assertTrue(allowlist.add("invalid") is AllowlistChange.Rejected)
        assertTrue(allowlist.add("dev.hualo.bad-name") is AllowlistChange.Rejected)
        assertEquals(0, allowlist.size())
    }

    @Test
    fun `removes packages`() {
        val allowlist = PackageAllowlist(listOf("dev.hualo.test"))

        assertTrue(allowlist.remove("dev.hualo.test"))
        assertFalse(allowlist.contains("dev.hualo.test"))
        assertFalse(allowlist.remove("dev.hualo.test"))
    }

    @Test
    fun `filters invalid values in the initial set`() {
        val allowlist = PackageAllowlist(listOf("dev.hualo.test", "invalid", "dev.other_app"))

        assertEquals(setOf("dev.hualo.test", "dev.other_app"), allowlist.snapshot())
    }

    @Test
    fun `validates android package syntax`() {
        assertTrue(AndroidPackages.isValid("a.b"))
        assertTrue(AndroidPackages.isValid("dev.hualo.test"))
        assertTrue(AndroidPackages.isValid("dev.hualo.test_app1"))

        assertFalse(AndroidPackages.isValid("single"))
        assertFalse(AndroidPackages.isValid("1dev.hualo"))
        assertFalse(AndroidPackages.isValid(".dev.hualo"))
        assertFalse(AndroidPackages.isValid("dev..hualo"))
        assertFalse(AndroidPackages.isValid("dev.hualo-test"))
        assertFalse(AndroidPackages.isValid("dev.hualo."))
        assertFalse(AndroidPackages.isValid("x".repeat(256) + ".y"))
    }
}
