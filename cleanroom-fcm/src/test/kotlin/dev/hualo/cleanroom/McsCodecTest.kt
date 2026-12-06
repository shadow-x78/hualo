package dev.hualo.cleanroom

import dev.hualo.cleanroom.mcs.McsAppData
import dev.hualo.cleanroom.mcs.McsCodec
import dev.hualo.cleanroom.mcs.McsLoginRequest
import dev.hualo.cleanroom.mcs.McsProtocol
import dev.hualo.cleanroom.mcs.McsSelectiveAck
import dev.hualo.cleanroom.mcs.McsStreamAck
import dev.hualo.cleanroom.mcs.McsSetting
import dev.hualo.cleanroom.proto.ProtoReader
import dev.hualo.cleanroom.proto.ProtoWriter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class McsCodecTest {

    @Test
    fun `login request encodes the required mcs fields`() {
        val request = McsLoginRequest(
            id = "android-29",
            user = "1234567890",
            resource = "1234567890",
            authToken = "987654321",
            deviceId = "android-abcdef",
            settings = listOf(McsSetting("new_vc", "1")),
            receivedPersistentIds = listOf("persistent-1")
        )

        val encoded = McsCodec.encodeLoginRequest(request)
        val reader = ProtoReader(encoded)
        val fields = HashMap<Int, String>()
        while (reader.hasMore()) {
            val tag = reader.readTag()
            when (reader.field(tag)) {
                1, 2, 3, 4, 5, 6 -> fields[reader.field(tag)] = reader.readString()
                8 -> reader.skip(reader.wireType(tag))
                10 -> reader.skip(reader.wireType(tag))
                14 -> reader.skip(reader.wireType(tag))
                16 -> assertEquals(McsProtocol.ANDROID_ID_AUTH_SERVICE, reader.readInt32())
                17 -> assertEquals(1, reader.readInt32())
                else -> reader.skip(reader.wireType(tag))
            }
        }

        assertEquals("android-29", fields[1])
        assertEquals("mcs.android.com", fields[2])
        assertEquals("1234567890", fields[3])
        assertEquals("1234567890", fields[4])
        assertEquals("987654321", fields[5])
        assertEquals("android-abcdef", fields[6])
    }

    @Test
    fun `login response parses identifier stream and timestamp`() {
        val encoded = ProtoWriter().apply {
            string(1, "mcs-id")
            string(2, "jid")
            int32(5, 4)
            int32(6, 9)
            int64(8, 1_700_000_000L)
        }.toByteArray()

        val response = McsCodec.decodeLoginResponse(encoded)
        assertEquals("mcs-id", response.id)
        assertEquals("jid", response.jid)
        assertEquals(4, response.streamId)
        assertEquals(9, response.lastStreamIdReceived)
        assertEquals(1_700_000_000L, response.serverTimestamp)
    }

    @Test
    fun `login error is decoded`() {
        val encoded = ProtoWriter().apply {
            string(1, "mcs-id")
            message(3) {
                int32(1, 7)
                string(2, "auth failed")
                string(3, "AUTH")
            }
        }.toByteArray()

        val response = McsCodec.decodeLoginResponse(encoded)
        assertNotNull(response.error)
        assertEquals(7, response.error?.code)
        assertEquals("auth failed", response.error?.message)
        assertEquals("AUTH", response.error?.type)
    }

    @Test
    fun `data message decodes app data and delivery fields`() {
        val encoded = ProtoWriter().apply {
            string(2, "message-1")
            string(3, "sender")
            string(5, "com.example.app")
            string(6, "collapse")
            message(7) {
                string(1, "google.message_id")
                string(2, "message-1")
            }
            message(7) {
                string(1, "body")
                string(2, "Hello")
            }
            string(9, "persistent-1")
            int32(10, 3)
            int32(17, 60)
            int64(18, 1_700_000_000L)
        }.toByteArray()

        val message = McsCodec.decodeDataMessage(encoded)
        assertEquals("message-1", message.id)
        assertEquals("sender", message.from)
        assertEquals("com.example.app", message.category)
        assertEquals("collapse", message.token)
        assertEquals("persistent-1", message.persistentId)
        assertEquals(3, message.streamId)
        assertEquals(60, message.ttlSeconds)
        assertEquals(1_700_000_000L, message.sentSeconds)
        assertEquals(
            listOf(
                McsAppData("google.message_id", "message-1"),
                McsAppData("body", "Hello")
            ),
            message.appData
        )
    }

    @Test
    fun `selective ack round trips`() {
        val encoded = McsCodec.encodeSelectiveAck(McsSelectiveAck(listOf("a", "b", "c")))
        assertEquals(listOf("a", "b", "c"), McsCodec.decodeSelectiveAck(encoded).ids)
    }

    @Test
    fun `stream ack encodes a SET iq with extension 13`() {
        val encoded = McsCodec.encodeStreamAck(McsStreamAck(lastStreamIdReceived = 77, status = 0L))
        val iq = McsCodec.decodeIq(encoded)
        assertEquals(1, iq.type)
        assertEquals("", iq.id)
        assertEquals(13, iq.extensionId)
        assertEquals(77, iq.lastStreamIdReceived)
        assertEquals(0L, iq.status)
    }

    @Test
    fun `selective ack iq encodes extension 12 with ids`() {
        val encoded = McsCodec.encodeSelectiveAckIq(
            McsSelectiveAck(listOf("p1", "p2")),
            lastStreamIdReceived = 9
        )
        val iq = McsCodec.decodeIq(encoded)
        assertEquals(1, iq.type)
        assertEquals(12, iq.extensionId)
        assertEquals(9, iq.lastStreamIdReceived)
        assertEquals(listOf("p1", "p2"), McsCodec.decodeSelectiveAck(iq.extensionData!!).ids)
    }

    @Test
    fun `iq selective ack extension is decoded`() {
        val encoded = ProtoWriter().apply {
            int32(2, 2)
            string(3, "iq-1")
            message(7) {
                int32(1, 12)
                bytes(2, McsCodec.encodeSelectiveAck(McsSelectiveAck(listOf("x"))))
            }
        }.toByteArray()

        val iq = McsCodec.decodeIq(encoded)
        assertEquals(2, iq.type)
        assertEquals("iq-1", iq.id)
        assertEquals(12, iq.extensionId)
        assertEquals(listOf("x"), McsCodec.decodeSelectiveAck(iq.extensionData!!).ids)
        assertTrue(iq.extensionData!!.isNotEmpty())
    }
}
