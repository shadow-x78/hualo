package com.hualo.contracts

import com.hualo.contracts.packages.AllowlistChange
import com.hualo.contracts.packages.AndroidPackages
import com.hualo.contracts.packages.PackageAllowlist
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PackageAllowlistTest {

    @Test
    fun `adds valid packages once`() {
        val allowlist = PackageAllowlist()

        assertEquals(AllowlistChange.Added, allowlist.add("com.hualo.test"))
        assertEquals(AllowlistChange.AlreadyPresent, allowlist.add("com.hualo.test"))
        assertTrue(allowlist.contains("com.hualo.test"))
        assertEquals(1, allowlist.size())
    }

    @Test
    fun `rejects invalid package names`() {
        val allowlist = PackageAllowlist()

        assertTrue(allowlist.add("invalid") is AllowlistChange.Rejected)
        assertTrue(allowlist.add("com.hualo.bad-name") is AllowlistChange.Rejected)
        assertEquals(0, allowlist.size())
    }

    @Test
    fun `removes packages`() {
        val allowlist = PackageAllowlist(listOf("com.hualo.test"))

        assertTrue(allowlist.remove("com.hualo.test"))
        assertFalse(allowlist.contains("com.hualo.test"))
        assertFalse(allowlist.remove("com.hualo.test"))
    }

    @Test
    fun `filters invalid values in the initial set`() {
        val allowlist = PackageAllowlist(listOf("com.hualo.test", "invalid", "dev.other_app"))

        assertEquals(setOf("com.hualo.test", "dev.other_app"), allowlist.snapshot())
    }

    @Test
    fun `validates android package syntax`() {
        assertTrue(AndroidPackages.isValid("a.b"))
        assertTrue(AndroidPackages.isValid("com.hualo.test"))
        assertTrue(AndroidPackages.isValid("com.hualo.test_app1"))

        assertFalse(AndroidPackages.isValid("single"))
        assertFalse(AndroidPackages.isValid("1com.hualo"))
        assertFalse(AndroidPackages.isValid(".com.hualo"))
        assertFalse(AndroidPackages.isValid("dev..hualo"))
        assertFalse(AndroidPackages.isValid("com.hualo-test"))
        assertFalse(AndroidPackages.isValid("com.hualo."))
        assertFalse(AndroidPackages.isValid("x".repeat(256) + ".y"))
    }
}
