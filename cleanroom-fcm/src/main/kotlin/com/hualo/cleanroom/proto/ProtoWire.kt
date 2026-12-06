package com.hualo.cleanroom.proto

import java.io.ByteArrayOutputStream
import java.nio.charset.StandardCharsets

class ProtoWriter {
    private val out = ByteArrayOutputStream()

    fun writeVarint(value: Long) {
        var current = value
        while (current and 0x7FL.inv() != 0L) {
            out.write(((current and 0x7FL) or 0x80L).toInt())
            current = current ushr 7
        }
        out.write(current.toInt())
    }

    fun tag(field: Int, wireType: Int) {
        require(field > 0) { "field must be positive" }
        writeVarint((field.toLong() shl 3) or wireType.toLong())
    }

    fun int32(field: Int, value: Int) {
        tag(field, WIRE_VARINT)
        writeVarint(value.toLong())
    }

    fun int64(field: Int, value: Long) {
        tag(field, WIRE_VARINT)
        writeVarint(value)
    }

    fun bool(field: Int, value: Boolean) {
        tag(field, WIRE_VARINT)
        writeVarint(if (value) 1L else 0L)
    }

    fun fixed64(field: Int, value: Long) {
        tag(field, WIRE_FIXED64)
        for (shift in 0 until 64 step 8) {
            out.write(((value ushr shift) and 0xFFL).toInt())
        }
    }

    fun string(field: Int, value: String) {
        bytes(field, value.toByteArray(StandardCharsets.UTF_8))
    }

    fun bytes(field: Int, value: ByteArray) {
        tag(field, WIRE_LENGTH_DELIMITED)
        writeVarint(value.size.toLong())
        out.write(value)
    }

    fun message(field: Int, block: ProtoWriter.() -> Unit) {
        val nested = ProtoWriter().apply(block).toByteArray()
        bytes(field, nested)
    }

    fun toByteArray(): ByteArray = out.toByteArray()

    companion object {
        const val WIRE_VARINT = 0
        const val WIRE_FIXED64 = 1
        const val WIRE_LENGTH_DELIMITED = 2
        const val WIRE_FIXED32 = 5
    }
}

class ProtoReader(
    private val data: ByteArray,
    private var position: Int = 0,
    private val limit: Int = data.size
) {
    fun hasMore(): Boolean = position < limit

    fun readTag(): Int {
        val raw = readVarint()
        require(raw <= Int.MAX_VALUE) { "tag out of range" }
        return raw.toInt()
    }

    fun field(tag: Int): Int = tag ushr 3

    fun wireType(tag: Int): Int = tag and 0x07

    fun readVarint(): Long {
        var result = 0L
        var shift = 0
        while (true) {
            require(position < limit) { "truncated varint" }
            val byte = data[position++].toInt() and 0xFF
            result = result or ((byte and 0x7F).toLong() shl shift)
            if (byte and 0x80 == 0) return result
            shift += 7
            require(shift <= 63) { "varint too long" }
        }
    }

    fun readString(): String = String(readBytes(), StandardCharsets.UTF_8)

    fun readBytes(): ByteArray {
        val rawLength = readVarint()
        require(rawLength <= Int.MAX_VALUE) { "length out of range" }
        val length = rawLength.toInt()
        require(length >= 0 && length <= limit - position) { "truncated bytes" }
        val result = data.copyOfRange(position, position + length)
        position += length
        return result
    }

    fun readFixed64(): Long {
        require(limit - position >= 8) { "truncated fixed64" }
        var result = 0L
        for (offset in 0 until 8) {
            result = result or ((data[position + offset].toLong() and 0xFF) shl (8 * offset))
        }
        position += 8
        return result
    }

    fun readInt32(): Int = readVarint().toInt()

    fun readInt64(): Long = readVarint()

    fun readBool(): Boolean = readVarint() != 0L

    fun readSubReader(): ProtoReader = ProtoReader(readBytes())

    fun skip(wireType: Int) {
        when (wireType) {
            ProtoWriter.WIRE_VARINT -> readVarint()
            ProtoWriter.WIRE_FIXED64 -> {
                require(limit - position >= 8) { "truncated fixed64" }
                position += 8
            }
            ProtoWriter.WIRE_LENGTH_DELIMITED -> {
                val rawLength = readVarint()
                require(rawLength <= Int.MAX_VALUE) { "length out of range" }
                val length = rawLength.toInt()
                require(length >= 0 && length <= limit - position) { "truncated bytes" }
                position += length
            }
            ProtoWriter.WIRE_FIXED32 -> {
                require(limit - position >= 4) { "truncated fixed32" }
                position += 4
            }
            else -> throw IllegalArgumentException("unsupported wire type $wireType")
        }
    }

    fun expectEnd() {
        require(!hasMore()) { "trailing protobuf data" }
    }
}
