package com.hualo.cleanroom

import com.hualo.cleanroom.proto.ProtoReader
import com.hualo.cleanroom.proto.ProtoWriter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ProtoWireTest {

    @Test
    fun `varints round trip including negative values`() {
        val values = longArrayOf(0, 1, 127, 128, 300, 16_384, Long.MAX_VALUE, -1, -300)
        for (value in values) {
            val encoded = ProtoWriter().apply { writeVarint(value) }.toByteArray()
            val reader = ProtoReader(encoded)
            assertEquals(value, reader.readVarint())
            reader.expectEnd()
        }
    }

    @Test
    fun `fixed64 round trips`() {
        val value = 0x0123456789ABCDEFL
        val encoded = ProtoWriter().apply { fixed64(7, value) }.toByteArray()
        val reader = ProtoReader(encoded)
        val tag = reader.readTag()
        assertEquals(7, reader.field(tag))
        assertEquals(value, reader.readFixed64())
        reader.expectEnd()
    }

    @Test
    fun `strings and nested messages round trip`() {
        val encoded = ProtoWriter().apply {
            string(1, "Hualo")
            message(2) {
                string(1, "nested")
                int32(2, 42)
            }
        }.toByteArray()

        val reader = ProtoReader(encoded)
        var text = ""
        var nested = ""
        var number = 0
        while (reader.hasMore()) {
            val tag = reader.readTag()
            when (reader.field(tag)) {
                1 -> text = reader.readString()
                2 -> {
                    val sub = reader.readSubReader()
                    while (sub.hasMore()) {
                        val subTag = sub.readTag()
                        when (sub.field(subTag)) {
                            1 -> nested = sub.readString()
                            2 -> number = sub.readInt32()
                            else -> sub.skip(sub.wireType(subTag))
                        }
                    }
                }
                else -> reader.skip(reader.wireType(tag))
            }
        }

        assertEquals("Hualo", text)
        assertEquals("nested", nested)
        assertEquals(42, number)
    }

    @Test
    fun `unknown fields are skipped`() {
        val encoded = ProtoWriter().apply {
            int32(1, 5)
            string(9, "ignore me")
            int32(2, 7)
        }.toByteArray()

        val reader = ProtoReader(encoded)
        var first = 0
        var second = 0
        while (reader.hasMore()) {
            val tag = reader.readTag()
            when (reader.field(tag)) {
                1 -> first = reader.readInt32()
                2 -> second = reader.readInt32()
                else -> reader.skip(reader.wireType(tag))
            }
        }
        assertEquals(5, first)
        assertEquals(7, second)
    }

    @Test
    fun `length delimited payload larger than one byte is handled`() {
        val payload = ByteArray(300) { (it and 0xFF).toByte() }
        val encoded = ProtoWriter().apply { bytes(1, payload) }.toByteArray()
        val reader = ProtoReader(encoded)
        reader.readTag()
        assertTrue(reader.readBytes().contentEquals(payload))
    }
}
