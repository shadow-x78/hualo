package com.hualo.relay

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ForwardingPolicyTest {
    @Test
    fun `all mode forwards every third party package`() {
        val policy = ForwardingPolicy(ForwardingMode.ALL)
        assertTrue(policy.shouldForward("com.discord"))
        assertTrue(policy.shouldForward("org.telegram.messenger"))
    }

    @Test
    fun `all mode skips system hualo and excluded packages`() {
        val policy = ForwardingPolicy(
            ForwardingMode.ALL,
            excluded = setOf("com.example.noisy")
        )
        assertFalse(policy.shouldForward("android"))
        assertFalse(policy.shouldForward("com.android.systemui"))
        assertFalse(policy.shouldForward("com.hualo.core"))
        assertFalse(policy.shouldForward("com.example.noisy"))
    }

    @Test
    fun `selected mode only forwards listed packages`() {
        val policy = ForwardingPolicy(
            ForwardingMode.SELECTED,
            selected = setOf("com.discord")
        )
        assertTrue(policy.shouldForward("com.discord"))
        assertFalse(policy.shouldForward("org.telegram.messenger"))
    }

    @Test
    fun `selected mode still honours exclusions`() {
        val policy = ForwardingPolicy(
            ForwardingMode.SELECTED,
            selected = setOf("com.discord"),
            excluded = setOf("com.discord")
        )
        assertFalse(policy.shouldForward("com.discord"))
    }
}
