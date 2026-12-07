package com.hualo.cleanroom.core

import org.junit.Assert.assertEquals
import org.junit.Test

class IdentityBackupTest {
    private val identity = CheckinIdentity(
        androidId = 123456789L,
        securityToken = 987654321L,
        lastCheckinMillis = 1700000000000L,
        digest = "digest"
    )

    @Test
    fun `export and import round trip`() {
        val bytes = IdentityBackup.export(identity, "correct horse battery")
        assertEquals(identity, IdentityBackup.import(bytes, "correct horse battery"))
    }

    @Test
    fun `wrong passphrase is rejected`() {
        val bytes = IdentityBackup.export(identity, "correct horse battery")
        try {
            IdentityBackup.import(bytes, "wrong passphrase")
            throw AssertionError("expected failure")
        } catch (_: Exception) {
        }
    }

    @Test
    fun `tampered backup is rejected`() {
        val bytes = IdentityBackup.export(identity, "correct horse battery")
        bytes[bytes.size - 1] = (bytes.last().toInt() xor 1).toByte()
        try {
            IdentityBackup.import(bytes, "correct horse battery")
            throw AssertionError("expected failure")
        } catch (_: Exception) {
        }
    }

    @Test
    fun `short passphrase is rejected`() {
        try {
            IdentityBackup.export(identity, "short")
            throw AssertionError("expected failure")
        } catch (_: IllegalArgumentException) {
        }
    }
}
