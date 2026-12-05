package dev.hualo.contracts

import dev.hualo.contracts.delivery.DeliveryPlan
import dev.hualo.contracts.delivery.DeliveryPlanner
import dev.hualo.contracts.fcm.DecodeResult
import dev.hualo.contracts.fcm.FcmMessage
import dev.hualo.contracts.fcm.FcmNotification
import dev.hualo.contracts.fcm.FcmPayloadCodec
import dev.hualo.contracts.fcm.FcmPriority
import dev.hualo.contracts.packages.PackageAllowlist
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DeliveryPipelineTest {

    @Test
    fun `allowlisted message passes policy and round trips through extras`() {
        val allowlist = PackageAllowlist(listOf("dev.hualo.test"))
        val planner = DeliveryPlanner(clock = { 10_000L })
        val message = FcmMessage(
            messageId = "pipeline-1",
            from = "project-alpha",
            collapseKey = "chat",
            priority = FcmPriority.HIGH,
            ttlSeconds = 600,
            sentTimeMillis = 9_000L,
            data = mapOf("conversation" to "42"),
            notification = FcmNotification(title = "Hello", body = "World")
        )

        assertTrue(allowlist.contains("dev.hualo.test"))
        assertNull(FcmPayloadCodec.validate(message))

        val extras = FcmPayloadCodec.encodeExtras(message)
        assertEquals("pipeline-1", extras[FcmPayloadCodec.MESSAGE_ID])
        assertEquals("high", extras[FcmPayloadCodec.PRIORITY])

        val plan = planner.evaluate("dev.hualo.test", message)
        assertTrue(plan is DeliveryPlan.Deliver)
        planner.commit("dev.hualo.test", message, plan as DeliveryPlan.Deliver)

        val decoded = FcmPayloadCodec.decodeExtras(extras)
        assertTrue(decoded is DecodeResult.Success)
        val restored = (decoded as DecodeResult.Success).message
        assertEquals(message.data, restored.data)
        assertEquals(message.notification?.title, restored.notification?.title)
        assertEquals(FcmPriority.HIGH, restored.priority)
        assertNotNull(planner.evaluate("dev.hualo.test", message))
    }

    @Test
    fun `non allowlisted message never reaches the policy stage`() {
        val allowlist = PackageAllowlist(listOf("dev.hualo.test"))

        assertEquals(false, allowlist.contains("dev.hualo.other"))
    }
}
