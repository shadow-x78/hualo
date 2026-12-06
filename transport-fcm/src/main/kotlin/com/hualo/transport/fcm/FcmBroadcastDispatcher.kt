package com.hualo.transport.fcm

import android.content.Context
import android.content.Intent
import com.hualo.contracts.DispatchOutcome
import com.hualo.contracts.RejectReason
import com.hualo.contracts.fcm.FcmMessage
import com.hualo.contracts.fcm.FcmPayloadCodec

class FcmBroadcastDispatcher(private val context: Context) {

    fun hasReceiver(targetPackage: String): Boolean {
        val intent = Intent(FcmBroadcastContract.ACTION_RECEIVE).setPackage(targetPackage)
        @Suppress("DEPRECATION")
        val receivers = context.packageManager.queryBroadcastReceivers(intent, 0)
        return receivers.isNotEmpty()
    }

    fun dispatch(targetPackage: String, message: FcmMessage): DispatchOutcome {
        val extras = try {
            FcmPayloadCodec.encodeExtras(message)
        } catch (error: IllegalArgumentException) {
            return DispatchOutcome.Rejected(
                targetPackage = targetPackage,
                reason = RejectReason.INVALID_PAYLOAD,
                detail = error.message ?: "invalid message payload"
            )
        }

        val intent = Intent(FcmBroadcastContract.ACTION_RECEIVE)
            .setPackage(targetPackage)
            .addFlags(Intent.FLAG_INCLUDE_STOPPED_PACKAGES)

        for ((key, value) in extras) {
            intent.putExtra(key, value)
        }

        return try {
            context.sendBroadcast(intent)
            DispatchOutcome.Delivered(targetPackage, message.messageId)
        } catch (error: SecurityException) {
            DispatchOutcome.Rejected(
                targetPackage = targetPackage,
                reason = RejectReason.PERMISSION_DENIED,
                detail = "core app must hold ${FcmBroadcastContract.PERMISSION_SEND}: ${error.message ?: "security exception"}"
            )
        }
    }
}
