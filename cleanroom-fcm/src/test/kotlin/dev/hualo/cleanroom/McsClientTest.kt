package dev.hualo.cleanroom

import dev.hualo.cleanroom.mcs.McsClient
import dev.hualo.cleanroom.mcs.McsCodec
import dev.hualo.cleanroom.mcs.McsDataMessage
import dev.hualo.cleanroom.mcs.McsHeartbeat
import dev.hualo.cleanroom.mcs.McsListener
import dev.hualo.cleanroom.mcs.McsLoginRequest
import dev.hualo.cleanroom.mcs.McsLoginResponse
import dev.hualo.cleanroom.mcs.McsProtocol
import dev.hualo.cleanroom.mcs.McsTransport
import dev.hualo.cleanroom.proto.ProtoWriter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.ArrayDeque

class McsClientTest {

    private class FakeTransport(
        private val incoming: ArrayDeque<McsProtocol.Frame> = ArrayDeque()
    ) : McsTransport {
        val written = mutableListOf<Pair<Int, ByteArray>>()

        fun enqueue(tag: Int, payload: ByteArray) {
            incoming.addLast(McsProtocol.Frame(tag, payload))
        }

        override fun writeVersion() = Unit

        override fun writeFrame(tag: Int, payload: ByteArray) {
            written.add(tag to payload)
        }

        override fun readVersion(): Int = McsProtocol.VERSION

        override fun readFrame(): McsProtocol.Frame? = incoming.pollFirst()

        override fun close() = Unit
    }

    private fun loginResponseFrame(): ByteArray = ProtoWriter().apply {
        string(1, "mcs-connection")
        int32(5, 1)
    }.toByteArray()

    private fun dataMessageFrame(): ByteArray = ProtoWriter().apply {
        string(2, "message-1")
        string(3, "sender")
        string(5, "com.example.app")
        message(7) {
            string(1, "body")
            string(2, "Hello")
        }
    }.toByteArray()

    @Test
    fun `client logs in and dispatches data messages`() {
        val transport = FakeTransport()
        transport.enqueue(McsProtocol.TAG_LOGIN_RESPONSE, loginResponseFrame())

        var connected: McsLoginResponse? = null
        var received: McsDataMessage? = null
        val listener = object : McsListener {
            override fun onConnected(response: McsLoginResponse) {
                connected = response
            }

            override fun onMessage(message: McsDataMessage) {
                received = message
            }
        }

        val client = McsClient(transport, listener, heartbeatIntervalMillis = 0)
        val login = McsLoginRequest(
            id = "android-29",
            user = "123",
            resource = "123",
            authToken = "456"
        )

        val response = client.connect(login)
        assertEquals("mcs-connection", response.id)
        assertEquals("mcs-connection", connected?.id)
        assertEquals(McsProtocol.TAG_LOGIN_REQUEST, transport.written.first().first)

        transport.enqueue(McsProtocol.TAG_DATA_MESSAGE_STANZA, dataMessageFrame())
        assertTrue(client.pollOnce())
        assertEquals("message-1", received?.id)
        assertEquals("com.example.app", received?.category)

        val acks = transport.written.filter { it.first == McsProtocol.TAG_IQ_STANZA }
        assertEquals(2, acks.size)
        val selective = McsCodec.decodeIq(acks[0].second)
        assertEquals(12, selective.extensionId)
        assertEquals(listOf("message-1"), McsCodec.decodeSelectiveAck(selective.extensionData!!).ids)
        val stream = McsCodec.decodeIq(acks[1].second)
        assertEquals(13, stream.extensionId)
        assertEquals(1, stream.type)

        client.close()
    }

    @Test
    fun `heartbeat ping is acknowledged`() {
        val transport = FakeTransport()
        transport.enqueue(McsProtocol.TAG_LOGIN_RESPONSE, loginResponseFrame())
        val client = McsClient(transport, object : McsListener {}, heartbeatIntervalMillis = 0)
        client.connect(
            McsLoginRequest(
                id = "android-29",
                user = "123",
                resource = "123",
                authToken = "456"
            )
        )

        val ping = ProtoWriter().apply {
            int32(1, 10)
            int32(2, 3)
        }.toByteArray()
        transport.enqueue(McsProtocol.TAG_HEARTBEAT_PING, ping)
        assertTrue(client.pollOnce())

        val ack = transport.written.last()
        assertEquals(McsProtocol.TAG_HEARTBEAT_ACK, ack.first)
        val heartbeat = McsCodec.decodeHeartbeat(ack.second)
        assertEquals(10, heartbeat.lastStreamIdReceived)
        client.close()
    }
}
