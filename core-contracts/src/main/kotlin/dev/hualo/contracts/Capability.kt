package dev.hualo.contracts

enum class CapabilityStatus {
    SUPPORTED,
    DEGRADED,
    UNSUPPORTED,
    NOT_INSTALLED,
    DISABLED,
    BLOCKED
}

data class Capability(
    val id: String,
    val status: CapabilityStatus,
    val detail: String
)

data class CapabilityReport(
    val generatedAtMillis: Long,
    val capabilities: List<Capability>
) {
    fun find(id: String): Capability? = capabilities.firstOrNull { it.id == id }

    fun overall(): CapabilityStatus {
        if (capabilities.any { it.status == CapabilityStatus.UNSUPPORTED || it.status == CapabilityStatus.BLOCKED }) {
            return CapabilityStatus.DEGRADED
        }
        if (capabilities.any {
                it.status == CapabilityStatus.DEGRADED ||
                    it.status == CapabilityStatus.NOT_INSTALLED ||
                    it.status == CapabilityStatus.DISABLED
            }
        ) {
            return CapabilityStatus.DEGRADED
        }
        return CapabilityStatus.SUPPORTED
    }
}

object CapabilityIds {
    const val FCM_BROADCAST = "fcm.broadcast"
    const val FCM_REGISTRATION = "fcm.registration"
    const val HMS_ADAPTER = "hms.adapter"
    const val TOKEN_STORE = "token.store"
    const val C2DM_PERMISSION = "c2dm.permission"
}
