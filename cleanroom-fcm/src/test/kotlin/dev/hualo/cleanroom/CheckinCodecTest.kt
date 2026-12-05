package dev.hualo.cleanroom

import dev.hualo.cleanroom.checkin.CheckinCodec
import dev.hualo.cleanroom.checkin.CheckinDevice
import dev.hualo.cleanroom.checkin.CheckinState
import dev.hualo.cleanroom.proto.ProtoReader
import dev.hualo.cleanroom.proto.ProtoWriter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CheckinCodecTest {

    private val device = CheckinDevice(
        fingerprint = "HUAWEI/PPA-LX2/HWPPA-H:10/HUAWEIPPA-LX2/10.1.1:user/release-keys",
        hardware = "HWPPA-H",
        brand = "HUAWEI",
        radio = "unknown",
        bootloader = "unknown",
        clientId = "android-google",
        timeSeconds = 1_700_000_000L,
        packageVersionCode = 252432036,
        device = "HWPPA-H",
        sdkVersion = 29,
        model = "PPA-LX2",
        manufacturer = "HUAWEI",
        product = "PPAH-L22",
        otaInstalled = false
    )

    @Test
    fun `checkin request carries build locale and protocol fields`() {
        val request = CheckinCodec.encodeRequest(
            device = device,
            state = CheckinState(androidId = 1234L, securityToken = 5678L),
            locale = "en_US",
            timeZone = "Asia/Riyadh",
            loggingId = 42L,
            fragment = 1
        )

        val reader = ProtoReader(request)
        var protocolVersion: Int? = null
        var fragment: Int? = null
        var androidId: Long? = null
        var securityToken: Long? = null
        var fingerprint: String? = null

        while (reader.hasMore()) {
            val tag = reader.readTag()
            when (reader.field(tag)) {
                2 -> androidId = reader.readInt64()
                4 -> {
                    val checkin = reader.readSubReader()
                    while (checkin.hasMore()) {
                        val checkinTag = checkin.readTag()
                        when (checkin.field(checkinTag)) {
                            1 -> {
                                val build = checkin.readSubReader()
                                while (build.hasMore()) {
                                    val buildTag = build.readTag()
                                    when (build.field(buildTag)) {
                                        1 -> fingerprint = build.readString()
                                        else -> build.skip(build.wireType(buildTag))
                                    }
                                }
                            }
                            else -> checkin.skip(checkin.wireType(checkinTag))
                        }
                    }
                }
                13 -> securityToken = reader.readFixed64()
                14 -> protocolVersion = reader.readInt32()
                20 -> fragment = reader.readInt32()
                else -> reader.skip(reader.wireType(tag))
            }
        }

        assertEquals(1234L, androidId)
        assertEquals(5678L, securityToken)
        assertEquals(3, protocolVersion)
        assertEquals(1, fragment)
        assertEquals(device.fingerprint, fingerprint)
    }

    @Test
    fun `checkin response exposes android id security token and settings`() {
        val response = ProtoWriter().apply {
            fixed64(7, 123_456_789L)
            fixed64(8, 987_654_321L)
            string(4, "digest")
            message(5) {
                bytes(1, "android_id".toByteArray())
                bytes(2, "123456789".toByteArray())
            }
        }.toByteArray()

        val result = CheckinCodec.decodeResponse(response)
        assertEquals(123_456_789L, result.androidId)
        assertEquals(987_654_321L, result.securityToken)
        assertEquals("digest", result.digest)
        assertEquals("123456789", result.settings["android_id"])
        assertTrue(result.settings.isNotEmpty())
    }
}
