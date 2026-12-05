package dev.hualo.contracts

import dev.hualo.contracts.delivery.RetryPolicy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class RetryPolicyTest {

    @Test
    fun `grows exponentially with neutral jitter`() {
        val policy = RetryPolicy(maxAttempts = 5, baseDelayMillis = 1_000L, maxDelayMillis = 64_000L)

        assertEquals(1_000L, policy.nextDelayMillis(0) { 0.5 })
        assertEquals(2_000L, policy.nextDelayMillis(1) { 0.5 })
        assertEquals(4_000L, policy.nextDelayMillis(2) { 0.5 })
        assertEquals(8_000L, policy.nextDelayMillis(3) { 0.5 })
    }

    @Test
    fun `caps delays at the configured maximum`() {
        val policy = RetryPolicy(
            maxAttempts = 20,
            baseDelayMillis = 1_000L,
            maxDelayMillis = 64_000L
        )

        assertEquals(64_000L, policy.nextDelayMillis(10) { 0.5 })
    }

    @Test
    fun `stops retrying when attempts are exhausted`() {
        val policy = RetryPolicy(maxAttempts = 3)

        assertTrue(policy.shouldRetry(0))
        assertTrue(policy.shouldRetry(1))
        assertFalse(policy.shouldRetry(2))
        assertEquals(0L, policy.nextDelayMillis(2) { 0.5 })
    }

    @Test
    fun `keeps jitter inside configured bounds`() {
        val policy = RetryPolicy(
            maxAttempts = 5,
            baseDelayMillis = 1_000L,
            maxDelayMillis = 64_000L,
            jitterRatio = 0.2
        )

        assertEquals(800L, policy.nextDelayMillis(0) { 0.0 })
        assertEquals(1_200L, policy.nextDelayMillis(0) { 1.0 })
    }

    @Test
    fun `rejects invalid configuration`() {
        assertThrows(IllegalArgumentException::class.java) { RetryPolicy(maxAttempts = 0) }
        assertThrows(IllegalArgumentException::class.java) { RetryPolicy(baseDelayMillis = 0) }
        assertThrows(IllegalArgumentException::class.java) {
            RetryPolicy(baseDelayMillis = 2_000L, maxDelayMillis = 1_000L)
        }
        assertThrows(IllegalArgumentException::class.java) { RetryPolicy(jitterRatio = 1.5) }
    }
}
