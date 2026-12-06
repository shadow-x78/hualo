package com.hualo.cleanroom

import com.hualo.cleanroom.checkin.CheckinCodec
import com.hualo.cleanroom.checkin.CheckinDevice
import com.hualo.cleanroom.checkin.CheckinHttpClient
import com.hualo.cleanroom.checkin.CheckinState
import com.hualo.cleanroom.mcs.McsClient
import com.hualo.cleanroom.mcs.McsListener
import com.hualo.cleanroom.mcs.McsLoginRequest
import com.hualo.cleanroom.mcs.McsSetting
import com.hualo.cleanroom.mcs.SocketMcsTransport
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import kotlin.random.Random

class LiveMcsLoginTest {

    @Test
    fun `live checkin followed by mcs login succeeds`() {
        assumeTrue(System.getenv("HUALO_LIVE_MCS") == "1")

        val device = CheckinDevice(
            fingerprint = "HUAWEI/PPAH-L22/HWPPA-H:10/HUAWEIPPA-LX2/10.1.1.280C185:user/release-keys",
            hardware = "kirin710",
            brand = "HUAWEI",
            radio = "unknown",
            bootloader = "unknown",
            clientId = "android-google",
            timeSeconds = 1_710_995_530L,
            packageVersionCode = 252_432_036,
            device = "HWPPA-H",
            sdkVersion = 29,
            model = "PPA-LX2",
            manufacturer = "HUAWEI",
            product = "PPAH-L22",
            otaInstalled = false
        )

        var loggingId = Random.nextLong()
        if (loggingId == 0L) loggingId = 1L

        val checkin = CheckinHttpClient().checkin(
            CheckinCodec.encodeRequest(
                device = device,
                state = CheckinState(),
                locale = "en_US",
                timeZone = "Asia/Riyadh",
                loggingId = loggingId,
                fragment = 0
            )
        )
        assertTrue(checkin.androidId != 0L)
        assertTrue(checkin.securityToken != 0L)

        val login = McsLoginRequest(
            id = "android-29",
            user = checkin.androidId.toString(),
            resource = checkin.androidId.toString(),
            authToken = checkin.securityToken.toString(),
            deviceId = "android-" + java.lang.Long.toHexString(checkin.androidId),
            settings = listOf(McsSetting("new_vc", "1"))
        )

        val transport = SocketMcsTransport(readTimeoutMillis = 30_000)
        try {
            val client = McsClient(transport, object : McsListener {}, heartbeatIntervalMillis = 0)
            val response = client.connect(login)
            assertNull(response.error)
            assertTrue(response.id.isNotEmpty())
            client.sendHeartbeat()
            client.close()
        } finally {
            transport.close()
        }
    }
}
