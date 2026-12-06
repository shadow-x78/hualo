package com.hualo.cleanroom

import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.io.File

class LiveSendOnlyTest {

    @Test
    fun `send a data message to an existing token`() {
        assumeTrue(System.getenv("HUALO_LIVE_SEND") == "1")
        val token = System.getenv("HUALO_TARGET_TOKEN")
        assumeTrue("HUALO_TARGET_TOKEN is not set", !token.isNullOrBlank())

        val serviceAccountFile = listOfNotNull(
            System.getenv("HUALO_SERVICE_ACCOUNT")?.let(::File),
            File("service-account.json"),
            File("../service-account.json"),
            File("../../service-account.json")
        ).firstOrNull { it.isFile }
        assumeTrue("service-account.json not found", serviceAccountFile != null)

        val credentials = ServiceAccount.load(serviceAccountFile!!)
        val accessToken = ServiceAccount.accessToken(credentials)
        val response = FcmV1Sender(accessToken).sendData(
            projectId = credentials.projectId,
            token = token!!,
            data = mapOf(
                "title" to "Hualo Core message",
                "body" to "Delivered by the clean-room core",
                "hualo_delivery" to "1"
            )
        )
        assertTrue(response.isNotEmpty())
    }
}
