package com.hualo.cleanroom.core

import android.content.Context
import android.os.Build
import android.util.Log
import com.hualo.cleanroom.checkin.CheckinCodec
import com.hualo.cleanroom.checkin.CheckinDevice
import com.hualo.cleanroom.checkin.CheckinHttpClient
import com.hualo.cleanroom.checkin.CheckinState
import java.util.Locale
import java.util.TimeZone
import kotlin.random.Random

object CheckinManager {
    private const val TAG = "HualoCoreCheckin"
    private const val CHECKIN_VALIDITY_MILLIS = 7L * 24L * 60L * 60L * 1000L

    @Synchronized
    fun ensure(context: Context, force: Boolean = false): CheckinIdentity? {
        val store = CoreStore(context)
        val existing = store.load()
        if (!force && existing != null &&
            System.currentTimeMillis() - existing.lastCheckinMillis < CHECKIN_VALIDITY_MILLIS
        ) {
            return existing
        }

        return try {
            val device = device(context)
            val state = CheckinState(
                androidId = existing?.androidId ?: 0L,
                securityToken = existing?.securityToken ?: 0L,
                digest = existing?.digest.orEmpty(),
                lastCheckinMs = existing?.lastCheckinMillis ?: 0L
            )
            val result = CheckinHttpClient().checkin(
                CheckinCodec.encodeRequest(
                    device = device,
                    state = state,
                    locale = Locale.getDefault().toString(),
                    timeZone = TimeZone.getDefault().id,
                    loggingId = positiveRandom(),
                    fragment = if ((existing?.androidId ?: 0L) != 0L) 1 else 0
                )
            )
            if (result.androidId == 0L || result.securityToken == 0L) {
                Log.w(TAG, "Check-in returned an empty identity")
                existing
            } else {
                val identity = CheckinIdentity(
                    androidId = result.androidId,
                    securityToken = result.securityToken,
                    lastCheckinMillis = System.currentTimeMillis(),
                    digest = result.digest ?: existing?.digest.orEmpty()
                )
                store.save(identity)
                identity
            }
        } catch (error: Exception) {
            Log.w(TAG, "Check-in failed", error)
            existing
        }
    }

    private fun device(context: Context): CheckinDevice {
        val packageInfo = context.packageManager.getPackageInfo(context.packageName, 0)
        return CheckinDevice(
            fingerprint = Build.FINGERPRINT.orEmpty(),
            hardware = Build.HARDWARE.orEmpty(),
            brand = Build.BRAND.orEmpty(),
            radio = Build.getRadioVersion().orEmpty(),
            bootloader = Build.BOOTLOADER.orEmpty(),
            clientId = "android-google",
            timeSeconds = Build.TIME / 1000L,
            packageVersionCode = packageInfo.longVersionCode.toInt(),
            device = Build.DEVICE.orEmpty(),
            sdkVersion = Build.VERSION.SDK_INT,
            model = Build.MODEL.orEmpty(),
            manufacturer = Build.MANUFACTURER.orEmpty(),
            product = Build.PRODUCT.orEmpty(),
            otaInstalled = false
        )
    }

    private fun positiveRandom(): Long {
        var value = Random.nextLong()
        if (value == 0L) value = 1L
        return value
    }
}
