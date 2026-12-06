package com.hualo.cleanroom

import com.hualo.cleanroom.mcs.McsProtocol
import com.hualo.cleanroom.mcs.McsStreamReader
import com.hualo.cleanroom.mcs.McsStreamWriter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream

class McsFramingTest {

    @Test
    fun `stream starts with the mcs version and frames round trip`() {
        val login = byteArrayOf(1, 2, 3)
        val data = ByteArray(300) { (it and 0xFF).toByte() }
        val stream = McsProtocol.stream(
            McsProtocol.Frame(McsProtocol.TAG_LOGIN_REQUEST, login),
            McsProtocol.Frame(McsProtocol.TAG_DATA_MESSAGE_STANZA, data)
        )

        assertEquals(McsProtocol.VERSION, stream[0].toInt() and 0xFF)

        val reader = McsStreamReader(ByteArrayInputStream(stream))
        assertEquals(McsProtocol.VERSION, reader.readVersion())

        val first = reader.readFrame()
        assertEquals(McsProtocol.TAG_LOGIN_REQUEST, first?.tag)
        assertTrue(first!!.payload.contentEquals(login))

        val second = reader.readFrame()
        assertEquals(McsProtocol.TAG_DATA_MESSAGE_STANZA, second?.tag)
        assertTrue(second!!.payload.contentEquals(data))

        assertEquals(null, reader.readFrame())
    }

    @Test
    fun `writer emits the version only once`() {
        val output = ByteArrayOutputStream()
        val writer = McsStreamWriter(output)
        writer.writeFrame(McsProtocol.TAG_HEARTBEAT_PING, byteArrayOf(9))
        writer.writeFrame(McsProtocol.TAG_HEARTBEAT_ACK, byteArrayOf(8))
        val bytes = output.toByteArray()

        assertEquals(McsProtocol.VERSION, bytes[0].toInt() and 0xFF)
        assertEquals(McsProtocol.TAG_HEARTBEAT_PING, bytes[1].toInt() and 0xFF)
    }
}
