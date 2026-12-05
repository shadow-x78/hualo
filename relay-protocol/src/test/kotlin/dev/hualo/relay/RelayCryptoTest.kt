package dev.hualo.relay

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import java.security.SecureRandom

class RelayCryptoTest {

    private val token = "0123456789abcdef0123456789abcdef"
    private val plaintext = """{"package":"com.example","title":"Hello","body":"World"}"""
        .toByteArray()

    @Test
    fun `round trips an authenticated envelope`() {
        val random = SecureRandom()
        val now = 1_700_000_000_000L
        val envelope = RelayCrypto.create(token, plaintext, now, random)
        assertArrayEquals(plaintext, RelayCrypto.open(token, envelope, now + 1_000))
    }

    @Test
    fun `rejects a modified body`() {
        val envelope = RelayCrypto.create(token, plaintext, 1_700_000_000_000L)
        val tampered = envelope.copy(body = envelope.body.dropLast(1) + "A")
        assertNull(RelayCrypto.open(token, tampered, 1_700_000_000_000L))
    }

    @Test
    fun `rejects a modified signature`() {
        val envelope = RelayCrypto.create(token, plaintext, 1_700_000_000_000L)
        val tampered = envelope.copy(signature = envelope.signature.dropLast(1) + "0")
        assertNull(RelayCrypto.open(token, tampered, 1_700_000_000_000L))
    }

    @Test
    fun `rejects a stale envelope`() {
        val envelope = RelayCrypto.create(token, plaintext, 1_700_000_000_000L)
        assertNull(RelayCrypto.open(token, envelope, 1_700_000_301_000L))
        assertNotNull(RelayCrypto.open(token, envelope, 1_700_000_299_000L))
    }

    @Test
    fun `rejects a wrong token`() {
        val envelope = RelayCrypto.create(token, plaintext, 1_700_000_000_000L)
        assertNull(RelayCrypto.open("fedcba9876543210fedcba9876543210", envelope, 1_700_000_000_000L))
    }
}
