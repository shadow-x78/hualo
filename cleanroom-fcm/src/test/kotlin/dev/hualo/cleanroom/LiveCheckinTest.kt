package dev.hualo.cleanroom

import dev.hualo.cleanroom.checkin.CheckinCodec
import dev.hualo.cleanroom.checkin.CheckinDevice
import dev.hualo.cleanroom.checkin.CheckinHttpClient
import dev.hualo.cleanroom.checkin.CheckinState
import org.junit.Assert.assertNotEquals
import org.junit.Assume.assumeTrue
import org.junit.Test
import kotlin.random.Random

class LiveCheckinTest {

    @Test
    fun `live checkin obtains a device identity`() {
        assumeTrue(System.getenv("HUALO_LIVE_CHECKIN") == "1")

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

        val result = CheckinHttpClient().checkin(
            CheckinCodec.encodeRequest(
                device = device,
                state = CheckinState(),
                locale = "en_US",
                timeZone = "Asia/Riyadh",
                loggingId = loggingId,
                fragment = 0
            )
        )

        assertNotEquals(0L, result.androidId)
        assertNotEquals(0L, result.securityToken)
    }
}
