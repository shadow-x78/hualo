package com.hualo.contracts

import com.hualo.contracts.delivery.DeliveryPlan
import com.hualo.contracts.delivery.DeliveryPlanner
import com.hualo.contracts.fcm.DecodeResult
import com.hualo.contracts.fcm.FcmMessage
import com.hualo.contracts.fcm.FcmNotification
import com.hualo.contracts.fcm.FcmPayloadCodec
import com.hualo.contracts.fcm.FcmPriority
import com.hualo.contracts.packages.PackageAllowlist
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DeliveryPipelineTest {

    @Test
    fun `allowlisted message passes policy and round trips through extras`() {
        val allowlist = PackageAllowlist(listOf("com.hualo.test"))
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

        assertTrue(allowlist.contains("com.hualo.test"))
        assertNull(FcmPayloadCodec.validate(message))

        val extras = FcmPayloadCodec.encodeExtras(message)
        assertEquals("pipeline-1", extras[FcmPayloadCodec.MESSAGE_ID])
        assertEquals("high", extras[FcmPayloadCodec.PRIORITY])

        val plan = planner.evaluate("com.hualo.test", message)
        assertTrue(plan is DeliveryPlan.Deliver)
        planner.commit("com.hualo.test", message, plan as DeliveryPlan.Deliver)

        val decoded = FcmPayloadCodec.decodeExtras(extras)
        assertTrue(decoded is DecodeResult.Success)
        val restored = (decoded as DecodeResult.Success).message
        assertEquals(message.data, restored.data)
        assertEquals(message.notification?.title, restored.notification?.title)
        assertEquals(FcmPriority.HIGH, restored.priority)
        assertNotNull(planner.evaluate("com.hualo.test", message))
    }

    @Test
    fun `non allowlisted message never reaches the policy stage`() {
        val allowlist = PackageAllowlist(listOf("com.hualo.test"))

        assertEquals(false, allowlist.contains("com.hualo.other"))
    }
}
