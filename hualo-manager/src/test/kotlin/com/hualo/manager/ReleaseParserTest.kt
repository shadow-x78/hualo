package com.hualo.manager

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test

class ReleaseParserTest {
    private val json = """
        {
          "tag_name": "v0.6.1",
          "assets": [
            {"name": "hualo-core-release.apk", "browser_download_url": "https://example.com/core"},
            {"name": "hualo-core-release.apk.sha256", "browser_download_url": "https://example.com/core.sha"},
            {"name": "hualo-release.apk", "browser_download_url": "https://example.com/hualo"}
          ]
        }
    """.trimIndent()

    @Test
    fun `parses tag and maps checksum`() {
        val release = ReleaseParser.parse(json)
        assertNotNull(release)
        assertEquals("v0.6.1", release?.tag)
        assertEquals("https://example.com/core", release?.asset("hualo-core-release.apk")?.url)
        assertEquals("https://example.com/core.sha", release?.asset("hualo-core-release.apk")?.checksumUrl)
        assertEquals(null, release?.asset("hualo-release.apk")?.checksumUrl)
    }

    @Test
    fun `rejects malformed release`() {
        assertEquals(null, ReleaseParser.parse("{}"))
    }
}
