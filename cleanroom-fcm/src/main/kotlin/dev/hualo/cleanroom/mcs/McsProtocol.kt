package dev.hualo.cleanroom.mcs

import java.io.ByteArrayOutputStream
import java.io.Closeable
import java.io.InputStream
import java.io.OutputStream

object McsProtocol {
    const val VERSION = 41

    const val TAG_HEARTBEAT_PING = 0
    const val TAG_HEARTBEAT_ACK = 1
    const val TAG_LOGIN_REQUEST = 2
    const val TAG_LOGIN_RESPONSE = 3
    const val TAG_CLOSE = 4
    const val TAG_IQ_STANZA = 7
    const val TAG_DATA_MESSAGE_STANZA = 8

    const val HOST = "mtalk.google.com"
    const val PORT = 5228
    const val LOGIN_DOMAIN = "mcs.android.com"
    const val ANDROID_ID_AUTH_SERVICE = 2

    data class Frame(val tag: Int, val payload: ByteArray)

    fun frame(tag: Int, payload: ByteArray): ByteArray {
        val out = ByteArrayOutputStream()
        out.write(tag)
        writeVarint(out, payload.size.toLong())
        out.write(payload)
        return out.toByteArray()
    }

    fun stream(vararg frames: Frame): ByteArray {
        val out = ByteArrayOutputStream()
        out.write(VERSION)
        for (frame in frames) {
            out.write(frame(frame.tag, frame.payload))
        }
        return out.toByteArray()
    }

    internal fun writeVarint(out: OutputStream, value: Long) {
        var current = value
        while (current and 0x7FL.inv() != 0L) {
            out.write(((current and 0x7FL) or 0x80L).toInt())
            current = current ushr 7
        }
        out.write(current.toInt())
    }

    internal fun readVarint(input: InputStream): Long {
        var result = 0L
        var shift = 0
        while (true) {
            val byte = input.read()
            require(byte >= 0) { "truncated varint" }
            result = result or ((byte and 0x7F).toLong() shl shift)
            if (byte and 0x80 == 0) return result
            shift += 7
            require(shift <= 63) { "varint too long" }
        }
    }
}

class McsStreamWriter(private val out: OutputStream) : Closeable {
    private var versionWritten = false

    @Synchronized
    fun writeVersion() {
        if (!versionWritten) {
            out.write(McsProtocol.VERSION)
            versionWritten = true
            out.flush()
        }
    }

    @Synchronized
    fun writeFrame(tag: Int, payload: ByteArray) {
        writeVersion()
        out.write(tag)
        McsProtocol.writeVarint(out, payload.size.toLong())
        out.write(payload)
        out.flush()
    }

    @Synchronized
    override fun close() {
        out.close()
    }
}

class McsStreamReader(private val input: InputStream) {
    private var version: Int? = null

    fun readVersion(): Int {
        if (version == null) {
            val value = input.read()
            require(value >= 0) { "empty MCS stream" }
            version = value
        }
        return version!!
    }

    fun readFrame(): McsProtocol.Frame? {
        readVersion()
        val tag = input.read()
        if (tag < 0) return null
        val rawLength = McsProtocol.readVarint(input)
        require(rawLength <= Int.MAX_VALUE) { "frame too large" }
        val length = rawLength.toInt()
        require(length >= 0) { "invalid frame length" }
        val payload = ByteArray(length)
        var offset = 0
        while (offset < length) {
            val read = input.read(payload, offset, length - offset)
            require(read >= 0) { "truncated frame" }
            offset += read
        }
        return McsProtocol.Frame(tag, payload)
    }
}
