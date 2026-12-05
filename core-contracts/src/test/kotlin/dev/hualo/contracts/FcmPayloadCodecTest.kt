package dev.hualo.contracts

import dev.hualo.contracts.fcm.DecodeResult
import dev.hualo.contracts.fcm.FcmMessage
import dev.hualo.contracts.fcm.FcmNotification
import dev.hualo.contracts.fcm.FcmPayloadCodec
import dev.hualo.contracts.fcm.FcmPriority
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class FcmPayloadCodecTest {

    @Test
    fun `round trips a notification message through extras`() {
        val message = FcmMessage(
            messageId = "msg-1",
            from = "project-1",
            collapseKey = "chat",
            priority = FcmPriority.HIGH,
            ttlSeconds = 120,
            sentTimeMillis = 1_700_000_000_000L,
            data = mapOf("conversation" to "42", "sender" to "hualo"),
            notification = FcmNotification(
                title = "Hello",
                body = "World",
                icon = "ic_chat",
                channelId = "chat_channel",
                clickAction = "OPEN_CHAT",
                tag = "chat-tag"
            )
        )

        val extras = FcmPayloadCodec.encodeExtras(message)
        val decoded = FcmPayloadCodec.decodeExtras(extras)

        assertTrue(decoded is DecodeResult.Success)
        val restored = (decoded as DecodeResult.Success).message
        assertEquals(message.messageId, restored.messageId)
        assertEquals(message.from, restored.from)
        assertEquals(message.collapseKey, restored.collapseKey)
        assertEquals(FcmPriority.HIGH, restored.priority)
        assertEquals(120, restored.ttlSeconds)
        assertEquals(message.sentTimeMillis, restored.sentTimeMillis)
        assertEquals(message.data, restored.data)
        assertEquals("Hello", restored.notification?.title)
        assertEquals("World", restored.notification?.body)
        assertEquals("chat_channel", restored.notification?.channelId)
        assertEquals("OPEN_CHAT", restored.notification?.clickAction)
    }

    @Test
    fun `rejects reserved data keys`() {
        val message = FcmMessage(
            messageId = "msg-2",
            data = mapOf("google.message_id" to "spoof")
        )

        assertThrows(IllegalArgumentException::class.java) {
            FcmPayloadCodec.encodeExtras(message)
        }
        assertNotNull(FcmPayloadCodec.validate(message))
    }

    @Test
    fun `rejects gcm notification namespace in data`() {
        val message = FcmMessage(
            messageId = "msg-3",
            data = mapOf("gcm.n.title" to "spoof")
        )

        assertThrows(IllegalArgumentException::class.java) {
            FcmPayloadCodec.encodeExtras(message)
        }
    }

    @Test
    fun `rejects oversized data payload`() {
        val message = FcmMessage(
            messageId = "msg-4",
            data = mapOf("blob" to "x".repeat(FcmPayloadCodec.MAX_DATA_BYTES + 1))
        )

        assertThrows(IllegalArgumentException::class.java) {
            FcmPayloadCodec.encodeExtras(message)
        }
    }

    @Test
    fun `applies default ttl and normal priority when missing`() {
        val extras = mapOf(
            FcmPayloadCodec.MESSAGE_ID to "msg-5",
            FcmPayloadCodec.MESSAGE_TYPE to "gcm"
        )

        val decoded = FcmPayloadCodec.decodeExtras(extras)
        assertTrue(decoded is DecodeResult.Success)
        val message = (decoded as DecodeResult.Success).message
        assertEquals(FcmMessage.DEFAULT_TTL_SECONDS, message.ttlSeconds)
        assertEquals(FcmPriority.NORMAL, message.priority)
        assertNull(message.notification)
        assertTrue(message.data.isEmpty())
    }

    @Test
    fun `fails decoding without a message id`() {
        val decoded = FcmPayloadCodec.decodeExtras(emptyMap())
        assertTrue(decoded is DecodeResult.Failure)
    }

    @Test
    fun `filters reserved keys out of data on decode`() {
        val extras = mapOf(
            FcmPayloadCodec.MESSAGE_ID to "msg-6",
            FcmPayloadCodec.MESSAGE_TYPE to "gcm",
            "google.sent_time" to "123",
            "custom" to "value"
        )

        val decoded = FcmPayloadCodec.decodeExtras(extras) as DecodeResult.Success
        assertEquals(mapOf("custom" to "value"), decoded.message.data)
        assertEquals(123L, decoded.message.sentTimeMillis)
    }
}
