package com.hualo.transport.hms

import android.content.Context
import com.hualo.contracts.Capability
import com.hualo.contracts.CapabilityIds
import com.hualo.contracts.CapabilityStatus

enum class HmsAvailability {
    AVAILABLE,
    HMS_CORE_MISSING,
    ADAPTER_MISSING
}

data class HmsStatus(
    val availability: HmsAvailability,
    val detail: String
) {
    fun toCapability(): Capability = when (availability) {
        HmsAvailability.AVAILABLE ->
            Capability(CapabilityIds.HMS_ADAPTER, CapabilityStatus.SUPPORTED, detail)
        HmsAvailability.HMS_CORE_MISSING ->
            Capability(CapabilityIds.HMS_ADAPTER, CapabilityStatus.NOT_INSTALLED, detail)
        HmsAvailability.ADAPTER_MISSING ->
            Capability(CapabilityIds.HMS_ADAPTER, CapabilityStatus.DEGRADED, detail)
    }
}

sealed interface HmsDelivery {
    data class Routed(val targetPackage: String, val providerMessageId: String) : HmsDelivery
    data class Unsupported(val targetPackage: String, val reason: String) : HmsDelivery
    data class Failed(val targetPackage: String, val detail: String) : HmsDelivery
}

interface HmsAdapter {
    fun status(context: Context): HmsStatus
    fun supports(context: Context, packageName: String): Boolean
    fun deliver(context: Context, packageName: String, payload: Map<String, String>): HmsDelivery
}
