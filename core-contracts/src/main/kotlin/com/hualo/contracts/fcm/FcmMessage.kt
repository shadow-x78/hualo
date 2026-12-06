package com.hualo.contracts.fcm

import java.nio.charset.StandardCharsets
import java.util.Locale

enum class FcmPriority {
    HIGH,
    NORMAL
}

data class FcmNotification(
    val title: String? = null,
    val body: String? = null,
    val icon: String? = null,
    val channelId: String? = null,
    val clickAction: String? = null,
    val tag: String? = null
) {
    fun isEmpty(): Boolean =
        title == null && body == null && icon == null && channelId == null && clickAction == null && tag == null
}

data class FcmMessage(
    val messageId: String,
    val from: String? = null,
    val collapseKey: String? = null,
    val priority: FcmPriority = FcmPriority.NORMAL,
    val ttlSeconds: Int = DEFAULT_TTL_SECONDS,
    val sentTimeMillis: Long = 0L,
    val data: Map<String, String> = emptyMap(),
    val notification: FcmNotification? = null
) {
    companion object {
        const val DEFAULT_TTL_SECONDS = 2_419_200
    }

    fun isNotificationMessage(): Boolean = notification != null
}

sealed interface DecodeResult {
    data class Success(val message: FcmMessage) : DecodeResult
    data class Failure(val reason: String) : DecodeResult
}

object FcmPayloadCodec {
    const val MESSAGE_ID = "google.message_id"
    const val SENT_TIME = "google.sent_time"
    const val TTL = "google.ttl"
    const val PRIORITY = "google.priority"
    const val FROM = "from"
    const val MESSAGE_TYPE = "message_type"
    const val COLLAPSE_KEY = "collapse_key"
    const val NOTIFICATION_TITLE = "gcm.n.title"
    const val NOTIFICATION_BODY = "gcm.n.body"
    const val NOTIFICATION_ICON = "gcm.n.icon"
    const val NOTIFICATION_CHANNEL = "gcm.n.android_channel_id"
    const val NOTIFICATION_CLICK_ACTION = "gcm.n.click_action"
    const val NOTIFICATION_TAG = "gcm.n.tag"

    const val MAX_DATA_BYTES = 4096
    const val MAX_DATA_ENTRIES = 100
    const val MAX_MESSAGE_ID_LENGTH = 512

    private val RESERVED_DATA_KEYS = setOf(
        MESSAGE_ID,
        SENT_TIME,
        TTL,
        PRIORITY,
        FROM,
        MESSAGE_TYPE,
        COLLAPSE_KEY
    )

    fun encodeExtras(message: FcmMessage): Map<String, String> {
        val error = validate(message)
        require(error == null) { error ?: "invalid message" }

        val extras = LinkedHashMap<String, String>()
        extras[MESSAGE_ID] = message.messageId
        extras[MESSAGE_TYPE] = "gcm"
        extras[SENT_TIME] = message.sentTimeMillis.toString()
        extras[TTL] = message.ttlSeconds.toString()
        extras[PRIORITY] = if (message.priority == FcmPriority.HIGH) "high" else "normal"
        message.from?.let { extras[FROM] = it }
        message.collapseKey?.let { extras[COLLAPSE_KEY] = it }
        message.notification?.let { notification ->
            notification.title?.let { extras[NOTIFICATION_TITLE] = it }
            notification.body?.let { extras[NOTIFICATION_BODY] = it }
            notification.icon?.let { extras[NOTIFICATION_ICON] = it }
            notification.channelId?.let { extras[NOTIFICATION_CHANNEL] = it }
            notification.clickAction?.let { extras[NOTIFICATION_CLICK_ACTION] = it }
            notification.tag?.let { extras[NOTIFICATION_TAG] = it }
        }
        extras.putAll(message.data)
        return extras
    }

    fun decodeExtras(extras: Map<String, String>): DecodeResult {
        val messageId = extras[MESSAGE_ID]
        if (messageId.isNullOrBlank()) return DecodeResult.Failure("missing $MESSAGE_ID")
        if (messageId.length > MAX_MESSAGE_ID_LENGTH) {
            return DecodeResult.Failure("$MESSAGE_ID exceeds $MAX_MESSAGE_ID_LENGTH characters")
        }

        val ttl = extras[TTL]?.let { raw ->
            raw.toIntOrNull() ?: return DecodeResult.Failure("invalid $TTL '$raw'")
        } ?: FcmMessage.DEFAULT_TTL_SECONDS
        if (ttl < 0) return DecodeResult.Failure("$TTL must be >= 0")

        val priority = when (extras[PRIORITY]?.lowercase(Locale.ROOT)) {
            "high" -> FcmPriority.HIGH
            "normal", null -> FcmPriority.NORMAL
            else -> FcmPriority.NORMAL
        }

        val sentTime = extras[SENT_TIME]?.let { raw ->
            raw.toLongOrNull() ?: 0L
        } ?: 0L

        val data = extras.filterKeys { !isReservedDataKey(it) }
        val notification = FcmNotification(
            title = extras[NOTIFICATION_TITLE],
            body = extras[NOTIFICATION_BODY],
            icon = extras[NOTIFICATION_ICON],
            channelId = extras[NOTIFICATION_CHANNEL],
            clickAction = extras[NOTIFICATION_CLICK_ACTION],
            tag = extras[NOTIFICATION_TAG]
        ).takeUnless { it.isEmpty() }

        val message = FcmMessage(
            messageId = messageId,
            from = extras[FROM],
            collapseKey = extras[COLLAPSE_KEY]?.takeIf { it.isNotBlank() },
            priority = priority,
            ttlSeconds = ttl,
            sentTimeMillis = sentTime,
            data = data,
            notification = notification
        )

        val error = validate(message)
        return if (error == null) DecodeResult.Success(message) else DecodeResult.Failure(error)
    }

    fun validate(message: FcmMessage): String? {
        if (message.messageId.isBlank()) return "message id must not be blank"
        if (message.messageId.length > MAX_MESSAGE_ID_LENGTH) {
            return "message id exceeds $MAX_MESSAGE_ID_LENGTH characters"
        }
        if (message.ttlSeconds < 0) return "ttl must be >= 0"
        if (message.data.size > MAX_DATA_ENTRIES) {
            return "data exceeds $MAX_DATA_ENTRIES entries"
        }

        var dataBytes = 0
        for ((key, value) in message.data) {
            if (key.isBlank()) return "data key must not be blank"
            if (isReservedDataKey(key)) return "data key '$key' is reserved"
            dataBytes += key.toByteArray(StandardCharsets.UTF_8).size
            dataBytes += value.toByteArray(StandardCharsets.UTF_8).size
        }
        if (dataBytes > MAX_DATA_BYTES) return "data payload exceeds $MAX_DATA_BYTES bytes"

        return null
    }

    fun isReservedDataKey(key: String): Boolean =
        key in RESERVED_DATA_KEYS || key.startsWith("google.") || key.startsWith("gcm.")
}
