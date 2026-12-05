package dev.hualo.transport.fcm

import android.content.Context
import dev.hualo.contracts.DispatchOutcome
import dev.hualo.contracts.RejectReason
import dev.hualo.contracts.TransportKind
import dev.hualo.contracts.delivery.DeliveryPlan
import dev.hualo.contracts.delivery.DeliveryPlanner
import dev.hualo.contracts.fcm.FcmMessage
import dev.hualo.contracts.fcm.FcmNotification
import dev.hualo.contracts.fcm.FcmPayloadCodec
import dev.hualo.contracts.fcm.FcmPriority
import java.util.UUID

class FcmTransport(context: Context) {
    private val applicationContext = context.applicationContext

    val allowlistStore = AllowlistStore(applicationContext)
    val tokenStore = SecureTokenStore(applicationContext)
    val settings = TransportSettings(applicationContext)

    private val dispatcher = FcmBroadcastDispatcher(applicationContext)
    private val planner = DeliveryPlanner()

    fun dispatch(targetPackage: String, message: FcmMessage): DispatchOutcome {
        if (!settings.enabled) {
            return DispatchOutcome.Rejected(
                targetPackage,
                RejectReason.TRANSPORT_DISABLED,
                "transport is disabled"
            )
        }

        if (!allowlistStore.load().contains(targetPackage)) {
            return DispatchOutcome.Rejected(
                targetPackage,
                RejectReason.NOT_ALLOWLISTED,
                "package $targetPackage is not allowlisted"
            )
        }

        val validationError = FcmPayloadCodec.validate(message)
        if (validationError != null) {
            return DispatchOutcome.Rejected(
                targetPackage,
                RejectReason.INVALID_PAYLOAD,
                validationError
            )
        }

        return when (val plan = planner.evaluate(targetPackage, message)) {
            is DeliveryPlan.Drop -> DispatchOutcome.Dropped(
                targetPackage,
                message.messageId,
                plan.reason,
                plan.detail
            )

            is DeliveryPlan.Deliver -> {
                if (!dispatcher.hasReceiver(targetPackage)) {
                    DispatchOutcome.Unsupported(
                        targetPackage,
                        TransportKind.FCM_BROADCAST,
                        "package has no receiver for ${FcmBroadcastContract.ACTION_RECEIVE}"
                    )
                } else {
                    val outcome = dispatcher.dispatch(targetPackage, message)
                    if (outcome is DispatchOutcome.Delivered) {
                        planner.commit(targetPackage, message, plan)
                    }
                    outcome
                }
            }
        }
    }

    fun createTestMessage(
        title: String,
        body: String,
        data: Map<String, String> = emptyMap()
    ): FcmMessage = FcmMessage(
        messageId = UUID.randomUUID().toString(),
        from = "hualo-control",
        priority = FcmPriority.HIGH,
        ttlSeconds = 120,
        sentTimeMillis = System.currentTimeMillis(),
        data = data,
        notification = FcmNotification(
            title = title,
            body = body,
            channelId = "hualo_test_default"
        )
    )
}
