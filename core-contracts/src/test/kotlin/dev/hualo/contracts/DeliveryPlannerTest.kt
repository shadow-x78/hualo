package dev.hualo.contracts

import dev.hualo.contracts.delivery.DeliveryPlan
import dev.hualo.contracts.delivery.DeliveryPlanner
import dev.hualo.contracts.delivery.DropReason
import dev.hualo.contracts.fcm.FcmMessage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DeliveryPlannerTest {

    private val packageName = "dev.hualo.test"

    @Test
    fun `delivers once and drops duplicates`() {
        var now = 10_000L
        val planner = DeliveryPlanner(clock = { now })
        val message = FcmMessage(messageId = "m1", sentTimeMillis = 9_000L, ttlSeconds = 600)

        val first = planner.evaluate(packageName, message)
        assertTrue(first is DeliveryPlan.Deliver)
        assertNull((first as DeliveryPlan.Deliver).replacedMessageId)
        planner.commit(packageName, message, first)

        val duplicate = planner.evaluate(packageName, message)
        assertTrue(duplicate is DeliveryPlan.Drop)
        assertEquals(DropReason.DUPLICATE, (duplicate as DeliveryPlan.Drop).reason)
    }

    @Test
    fun `drops expired messages`() {
        var now = 1_000_000L
        val planner = DeliveryPlanner(clock = { now })
        val expired = FcmMessage(messageId = "m1", sentTimeMillis = 1_000L, ttlSeconds = 10)

        val plan = planner.evaluate(packageName, expired)
        assertTrue(plan is DeliveryPlan.Drop)
        assertEquals(DropReason.EXPIRED, (plan as DeliveryPlan.Drop).reason)
    }

    @Test
    fun `drops messages with zero ttl after their send time`() {
        var now = 2_000L
        val planner = DeliveryPlanner(clock = { now })
        val message = FcmMessage(messageId = "m1", sentTimeMillis = 1_000L, ttlSeconds = 0)

        assertTrue(planner.evaluate(packageName, message) is DeliveryPlan.Drop)

        now = 1_000L
        assertTrue(planner.evaluate(packageName, message) is DeliveryPlan.Deliver)
    }

    @Test
    fun `replaces collapsed messages and rejects older ones`() {
        var now = 10_000L
        val planner = DeliveryPlanner(clock = { now })
        val first = FcmMessage(
            messageId = "m1",
            collapseKey = "chat",
            sentTimeMillis = 9_000L,
            ttlSeconds = 600
        )

        val firstPlan = planner.evaluate(packageName, first) as DeliveryPlan.Deliver
        planner.commit(packageName, first, firstPlan)

        val newer = first.copy(messageId = "m2", sentTimeMillis = 9_500L)
        val newerPlan = planner.evaluate(packageName, newer) as DeliveryPlan.Deliver
        assertEquals("m1", newerPlan.replacedMessageId)
        planner.commit(packageName, newer, newerPlan)

        val older = first.copy(messageId = "m3", sentTimeMillis = 9_100L)
        val olderPlan = planner.evaluate(packageName, older)
        assertTrue(olderPlan is DeliveryPlan.Drop)
        assertEquals(DropReason.SUPERSEDED, (olderPlan as DeliveryPlan.Drop).reason)
    }

    @Test
    fun `scopes deduplication per target package`() {
        var now = 10_000L
        val planner = DeliveryPlanner(clock = { now })
        val message = FcmMessage(messageId = "m1", sentTimeMillis = 9_000L, ttlSeconds = 600)

        val plan = planner.evaluate("dev.hualo.test", message) as DeliveryPlan.Deliver
        planner.commit("dev.hualo.test", message, plan)

        assertTrue(planner.evaluate("dev.hualo.other", message) is DeliveryPlan.Deliver)
    }
}
