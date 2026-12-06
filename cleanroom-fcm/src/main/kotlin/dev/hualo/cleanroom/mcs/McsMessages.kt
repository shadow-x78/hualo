package dev.hualo.cleanroom.mcs

import dev.hualo.cleanroom.proto.ProtoReader
import dev.hualo.cleanroom.proto.ProtoWriter

data class McsSetting(val name: String, val value: String)

data class McsError(val code: Int, val message: String?, val type: String?)

data class McsLoginRequest(
    val id: String,
    val domain: String = McsProtocol.LOGIN_DOMAIN,
    val user: String,
    val resource: String,
    val authToken: String,
    val deviceId: String? = null,
    val settings: List<McsSetting> = emptyList(),
    val receivedPersistentIds: List<String> = emptyList(),
    val adaptiveHeartbeat: Boolean = false,
    val useRmq2: Boolean = true,
    val authService: Int = McsProtocol.ANDROID_ID_AUTH_SERVICE,
    val networkType: Int = 1,
    val status: Long? = null
)

data class McsLoginResponse(
    val id: String,
    val jid: String?,
    val error: McsError?,
    val settings: List<McsSetting>,
    val streamId: Int?,
    val lastStreamIdReceived: Int?,
    val serverTimestamp: Long?
)

data class McsHeartbeat(
    val streamId: Int? = null,
    val lastStreamIdReceived: Int? = null,
    val status: Long? = null
)

data class McsAppData(val key: String, val value: String)

data class McsDataMessage(
    val id: String?,
    val from: String?,
    val to: String?,
    val category: String?,
    val token: String?,
    val appData: List<McsAppData>,
    val persistentId: String?,
    val streamId: Int?,
    val lastStreamIdReceived: Int?,
    val regId: String?,
    val deviceUserId: Long?,
    val ttlSeconds: Int?,
    val sentSeconds: Long?,
    val queuedSeconds: Int?,
    val delaySeconds: Int?
)

data class McsSelectiveAck(val ids: List<String>)

data class McsIq(
    val type: Int?,
    val id: String?,
    val extensionId: Int?,
    val extensionData: ByteArray?,
    val lastStreamIdReceived: Int? = null,
    val status: Long? = null
)

data class McsStreamAck(val lastStreamIdReceived: Int?, val status: Long = 0L)

object McsCodec {

    fun encodeLoginRequest(request: McsLoginRequest): ByteArray = ProtoWriter().apply {
        string(1, request.id)
        string(2, request.domain)
        string(3, request.user)
        string(4, request.resource)
        string(5, request.authToken)
        request.deviceId?.let { string(6, it) }
        for (setting in request.settings) {
            message(8) {
                string(1, setting.name)
                string(2, setting.value)
            }
        }
        for (persistentId in request.receivedPersistentIds) {
            string(10, persistentId)
        }
        if (request.adaptiveHeartbeat) bool(12, true)
        if (request.useRmq2) bool(14, true)
        int32(16, request.authService)
        int32(17, request.networkType)
        request.status?.let { int64(18, it) }
    }.toByteArray()

    fun decodeLoginResponse(bytes: ByteArray): McsLoginResponse {
        var id = ""
        var jid: String? = null
        var error: McsError? = null
        val settings = ArrayList<McsSetting>()
        var streamId: Int? = null
        var lastStreamIdReceived: Int? = null
        var serverTimestamp: Long? = null

        val reader = ProtoReader(bytes)
        while (reader.hasMore()) {
            val tag = reader.readTag()
            when (reader.field(tag)) {
                1 -> id = reader.readString()
                2 -> jid = reader.readString()
                3 -> error = readError(reader.readSubReader())
                4 -> settings.add(readSetting(reader.readSubReader()))
                5 -> streamId = reader.readInt32()
                6 -> lastStreamIdReceived = reader.readInt32()
                8 -> serverTimestamp = reader.readInt64()
                else -> reader.skip(reader.wireType(tag))
            }
        }
        return McsLoginResponse(
            id = id,
            jid = jid,
            error = error,
            settings = settings,
            streamId = streamId,
            lastStreamIdReceived = lastStreamIdReceived,
            serverTimestamp = serverTimestamp
        )
    }

    fun encodeHeartbeatPing(heartbeat: McsHeartbeat): ByteArray = encodeHeartbeat(heartbeat)

    fun encodeHeartbeatAck(heartbeat: McsHeartbeat): ByteArray = encodeHeartbeat(heartbeat)

    fun decodeHeartbeat(bytes: ByteArray): McsHeartbeat {
        var streamId: Int? = null
        var lastStreamIdReceived: Int? = null
        var status: Long? = null
        val reader = ProtoReader(bytes)
        while (reader.hasMore()) {
            val tag = reader.readTag()
            when (reader.field(tag)) {
                1 -> streamId = reader.readInt32()
                2 -> lastStreamIdReceived = reader.readInt32()
                3 -> status = reader.readInt64()
                else -> reader.skip(reader.wireType(tag))
            }
        }
        return McsHeartbeat(streamId, lastStreamIdReceived, status)
    }

    fun decodeDataMessage(bytes: ByteArray): McsDataMessage {
        var id: String? = null
        var from: String? = null
        var to: String? = null
        var category: String? = null
        var token: String? = null
        val appData = ArrayList<McsAppData>()
        var persistentId: String? = null
        var streamId: Int? = null
        var lastStreamIdReceived: Int? = null
        var regId: String? = null
        var deviceUserId: Long? = null
        var ttl: Int? = null
        var sent: Long? = null
        var queued: Int? = null
        var delay: Int? = null

        val reader = ProtoReader(bytes)
        while (reader.hasMore()) {
            val tag = reader.readTag()
            when (reader.field(tag)) {
                2 -> id = reader.readString()
                3 -> from = reader.readString()
                4 -> to = reader.readString()
                5 -> category = reader.readString()
                6 -> token = reader.readString()
                7 -> appData.add(readAppData(reader.readSubReader()))
                9 -> persistentId = reader.readString()
                10 -> streamId = reader.readInt32()
                11 -> lastStreamIdReceived = reader.readInt32()
                13 -> regId = reader.readString()
                16 -> deviceUserId = reader.readInt64()
                17 -> ttl = reader.readInt32()
                18 -> sent = reader.readInt64()
                19 -> queued = reader.readInt32()
                22 -> delay = reader.readInt32()
                else -> reader.skip(reader.wireType(tag))
            }
        }

        return McsDataMessage(
            id = id,
            from = from,
            to = to,
            category = category,
            token = token,
            appData = appData,
            persistentId = persistentId,
            streamId = streamId,
            lastStreamIdReceived = lastStreamIdReceived,
            regId = regId,
            deviceUserId = deviceUserId,
            ttlSeconds = ttl,
            sentSeconds = sent,
            queuedSeconds = queued,
            delaySeconds = delay
        )
    }

    fun encodeSelectiveAck(ack: McsSelectiveAck): ByteArray = ProtoWriter().apply {
        for (id in ack.ids) string(1, id)
    }.toByteArray()

    fun encodeStreamAck(ack: McsStreamAck): ByteArray = ProtoWriter().apply {
        int32(2, IQ_TYPE_SET)
        string(3, "")
        message(7) {
            int32(1, EXTENSION_STREAM_ACK)
            bytes(2, ByteArray(0))
        }
        ack.lastStreamIdReceived?.let { int32(10, it) }
        int64(12, ack.status)
    }.toByteArray()

    fun encodeSelectiveAckIq(
        ack: McsSelectiveAck,
        lastStreamIdReceived: Int?
    ): ByteArray = ProtoWriter().apply {
        int32(2, IQ_TYPE_SET)
        string(3, "")
        message(7) {
            int32(1, EXTENSION_SELECTIVE_ACK)
            bytes(2, encodeSelectiveAck(ack))
        }
        lastStreamIdReceived?.let { int32(10, it) }
        int64(12, 0L)
    }.toByteArray()

    fun decodeSelectiveAck(bytes: ByteArray): McsSelectiveAck {
        val ids = ArrayList<String>()
        val reader = ProtoReader(bytes)
        while (reader.hasMore()) {
            val tag = reader.readTag()
            when (reader.field(tag)) {
                1 -> ids.add(reader.readString())
                else -> reader.skip(reader.wireType(tag))
            }
        }
        return McsSelectiveAck(ids)
    }

    fun decodeIq(bytes: ByteArray): McsIq {
        var type: Int? = null
        var id: String? = null
        var extensionId: Int? = null
        var extensionData: ByteArray? = null
        var lastStreamIdReceived: Int? = null
        var status: Long? = null

        val reader = ProtoReader(bytes)
        while (reader.hasMore()) {
            val tag = reader.readTag()
            when (reader.field(tag)) {
                2 -> type = reader.readInt32()
                3 -> id = reader.readString()
                7 -> {
                    val extension = reader.readSubReader()
                    while (extension.hasMore()) {
                        val extensionTag = extension.readTag()
                        when (extension.field(extensionTag)) {
                            1 -> extensionId = extension.readInt32()
                            2 -> extensionData = extension.readBytes()
                            else -> extension.skip(extension.wireType(extensionTag))
                        }
                    }
                }
                10 -> lastStreamIdReceived = reader.readInt32()
                12 -> status = reader.readInt64()
                else -> reader.skip(reader.wireType(tag))
            }
        }
        return McsIq(type, id, extensionId, extensionData, lastStreamIdReceived, status)
    }

    private const val IQ_TYPE_SET = 1
    private const val EXTENSION_SELECTIVE_ACK = 12
    private const val EXTENSION_STREAM_ACK = 13

    private fun encodeHeartbeat(heartbeat: McsHeartbeat): ByteArray = ProtoWriter().apply {
        heartbeat.streamId?.let { int32(1, it) }
        heartbeat.lastStreamIdReceived?.let { int32(2, it) }
        heartbeat.status?.let { int64(3, it) }
    }.toByteArray()

    private fun readSetting(reader: ProtoReader): McsSetting {
        var name = ""
        var value = ""
        while (reader.hasMore()) {
            val tag = reader.readTag()
            when (reader.field(tag)) {
                1 -> name = reader.readString()
                2 -> value = reader.readString()
                else -> reader.skip(reader.wireType(tag))
            }
        }
        return McsSetting(name, value)
    }

    private fun readError(reader: ProtoReader): McsError {
        var code = 0
        var message: String? = null
        var type: String? = null
        while (reader.hasMore()) {
            val tag = reader.readTag()
            when (reader.field(tag)) {
                1 -> code = reader.readInt32()
                2 -> message = reader.readString()
                3 -> type = reader.readString()
                else -> reader.skip(reader.wireType(tag))
            }
        }
        return McsError(code, message, type)
    }

    private fun readAppData(reader: ProtoReader): McsAppData {
        var key = ""
        var value = ""
        while (reader.hasMore()) {
            val tag = reader.readTag()
            when (reader.field(tag)) {
                1 -> key = reader.readString()
                2 -> value = reader.readString()
                else -> reader.skip(reader.wireType(tag))
            }
        }
        return McsAppData(key, value)
    }
}
