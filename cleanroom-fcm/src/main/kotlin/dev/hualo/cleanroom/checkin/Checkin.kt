package dev.hualo.cleanroom.checkin

import dev.hualo.cleanroom.proto.ProtoReader
import dev.hualo.cleanroom.proto.ProtoWriter
import java.nio.charset.StandardCharsets

data class CheckinDevice(
    val fingerprint: String,
    val hardware: String,
    val brand: String,
    val radio: String,
    val bootloader: String,
    val clientId: String,
    val timeSeconds: Long,
    val packageVersionCode: Int,
    val device: String,
    val sdkVersion: Int,
    val model: String,
    val manufacturer: String,
    val product: String,
    val otaInstalled: Boolean
)

data class CheckinState(
    val androidId: Long = 0L,
    val securityToken: Long = 0L,
    val digest: String = "",
    val lastCheckinMs: Long = 0L
)

data class CheckinResult(
    val androidId: Long,
    val securityToken: Long,
    val digest: String?,
    val settings: Map<String, String>,
    val timeMs: Long?
)

object CheckinCodec {
    const val ENDPOINT = "https://android.clients.google.com/checkin"
    const val PROTOCOL_VERSION = 3

    fun encodeRequest(
        device: CheckinDevice,
        state: CheckinState,
        locale: String,
        timeZone: String,
        loggingId: Long,
        fragment: Int = 0
    ): ByteArray = ProtoWriter().apply {
        if (state.androidId != 0L) int64(2, state.androidId)
        if (state.digest.isNotEmpty()) string(3, state.digest)

        message(4) {
            message(1) {
                string(1, device.fingerprint)
                string(2, device.hardware)
                string(3, device.brand)
                string(4, device.radio)
                string(5, device.bootloader)
                string(6, device.clientId)
                int64(7, device.timeSeconds)
                int32(8, device.packageVersionCode)
                string(9, device.device)
                int32(10, device.sdkVersion)
                string(11, device.model)
                string(12, device.manufacturer)
                string(13, device.product)
                bool(14, device.otaInstalled)
            }
            if (state.lastCheckinMs != 0L) int64(2, state.lastCheckinMs)
            message(3) {
                string(1, if (state.androidId == 0L) "event_log_start" else "system_update")
                if (state.androidId != 0L) string(2, "1536,0,-1,NULL")
                int64(3, System.currentTimeMillis())
            }
            int32(9, 0)
        }

        string(6, locale)
        int64(7, loggingId)
        string(11, "")
        string(12, timeZone)
        if (state.securityToken != 0L) fixed64(13, state.securityToken)
        int32(14, PROTOCOL_VERSION)
        int32(20, fragment)
        int32(22, 0)
    }.toByteArray()

    fun decodeResponse(bytes: ByteArray): CheckinResult {
        var androidId = 0L
        var securityToken = 0L
        var digest: String? = null
        var timeMs: Long? = null
        val settings = LinkedHashMap<String, String>()

        val reader = ProtoReader(bytes)
        while (reader.hasMore()) {
            val tag = reader.readTag()
            when (reader.field(tag)) {
                3 -> timeMs = reader.readInt64()
                4 -> digest = reader.readString()
                5 -> {
                    val setting = reader.readSubReader()
                    var name = ""
                    var value = ""
                    while (setting.hasMore()) {
                        val settingTag = setting.readTag()
                        when (setting.field(settingTag)) {
                            1 -> name = String(setting.readBytes(), StandardCharsets.UTF_8)
                            2 -> value = String(setting.readBytes(), StandardCharsets.UTF_8)
                            else -> setting.skip(setting.wireType(settingTag))
                        }
                    }
                    settings[name] = value
                }
                7 -> androidId = reader.readFixed64()
                8 -> securityToken = reader.readFixed64()
                else -> reader.skip(reader.wireType(tag))
            }
        }

        return CheckinResult(androidId, securityToken, digest, settings, timeMs)
    }
}
