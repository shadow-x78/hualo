package dev.hualo.cleanroom.core

import android.content.Context
import android.content.Intent
import android.util.Log
import dev.hualo.cleanroom.mcs.McsDataMessage
import dev.hualo.contracts.fcm.FcmMessage
import dev.hualo.contracts.fcm.FcmNotification
import dev.hualo.contracts.fcm.FcmPayloadCodec
import dev.hualo.contracts.fcm.FcmPriority
import java.util.UUID

object MessageDispatcher {
    private const val TAG = "HualoCoreDelivery"
    const val ACTION_RECEIVE = "com.google.android.c2dm.intent.RECEIVE"

    fun dispatch(context: Context, message: McsDataMessage) {
        val target = message.category
        if (target.isNullOrEmpty()) {
            Log.w(TAG, "Dropping a message without a package category")
            return
        }

        val appData = message.appData.associate { it.key to it.value }
        val notification = FcmNotification(
            title = appData[FcmPayloadCodec.NOTIFICATION_TITLE],
            body = appData[FcmPayloadCodec.NOTIFICATION_BODY],
            icon = appData[FcmPayloadCodec.NOTIFICATION_ICON],
            channelId = appData[FcmPayloadCodec.NOTIFICATION_CHANNEL],
            clickAction = appData[FcmPayloadCodec.NOTIFICATION_CLICK_ACTION],
            tag = appData[FcmPayloadCodec.NOTIFICATION_TAG]
        ).takeUnless { it.isEmpty() }

        val fcm = FcmMessage(
            messageId = message.id ?: UUID.randomUUID().toString(),
            from = message.from,
            collapseKey = message.token,
            priority = FcmPriority.NORMAL,
            ttlSeconds = message.ttlSeconds ?: FcmMessage.DEFAULT_TTL_SECONDS,
            sentTimeMillis = (message.sentSeconds ?: 0L) * 1000L,
            data = appData.filterKeys { !FcmPayloadCodec.isReservedDataKey(it) },
            notification = notification
        )

        val extras = try {
            FcmPayloadCodec.encodeExtras(fcm)
        } catch (error: IllegalArgumentException) {
            Log.w(TAG, "Dropping an invalid message for $target", error)
            return
        }

        val intent = Intent(ACTION_RECEIVE)
            .setPackage(target)
            .addFlags(Intent.FLAG_INCLUDE_STOPPED_PACKAGES)
        for ((key, value) in extras) {
            intent.putExtra(key, value)
        }

        try {
            context.sendBroadcast(intent)
            Log.d(TAG, "Delivered ${fcm.messageId} to $target")
        } catch (error: SecurityException) {
            Log.w(TAG, "Core lacks permission to deliver to $target", error)
        }
    }
}
