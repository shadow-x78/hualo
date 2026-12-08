package com.hualo.manager

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VersionTagTest {
    @Test
    fun `newer patch is an update`() {
        assertTrue(VersionTag.isNewer("v0.7.3", "0.7.2"))
    }

    @Test
    fun `equal and older are not updates`() {
        assertFalse(VersionTag.isNewer("v0.7.2", "0.7.2"))
        assertFalse(VersionTag.isNewer("v0.7.1", "0.7.2"))
    }

    @Test
    fun `prerelease suffix is ignored for ordering`() {
        assertFalse(VersionTag.isNewer("v0.7.2-beta1", "0.7.2"))
    }
}
