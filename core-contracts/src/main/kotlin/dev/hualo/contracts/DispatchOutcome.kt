package dev.hualo.contracts

import dev.hualo.contracts.delivery.DropReason

enum class TransportKind {
    FCM_BROADCAST,
    HMS_ADAPTER
}

enum class RejectReason {
    TRANSPORT_DISABLED,
    NOT_ALLOWLISTED,
    INVALID_PAYLOAD,
    PERMISSION_DENIED
}

sealed interface DispatchOutcome {
    data class Delivered(
        val targetPackage: String,
        val messageId: String
    ) : DispatchOutcome

    data class Dropped(
        val targetPackage: String,
        val messageId: String,
        val reason: DropReason,
        val detail: String
    ) : DispatchOutcome

    data class Rejected(
        val targetPackage: String,
        val reason: RejectReason,
        val detail: String
    ) : DispatchOutcome

    data class Unsupported(
        val targetPackage: String,
        val transport: TransportKind,
        val detail: String
    ) : DispatchOutcome
}
