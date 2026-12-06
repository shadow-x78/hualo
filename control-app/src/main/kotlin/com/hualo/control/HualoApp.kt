package com.hualo.control

import android.content.Context
import com.hualo.transport.fcm.CapabilityProbe
import com.hualo.transport.fcm.FcmTransport
import com.hualo.transport.hms.HmsAdapterRegistry

object HualoApp {
    private var transportInstance: FcmTransport? = null
    private var probeInstance: CapabilityProbe? = null
    private var hmsRegistryInstance: HmsAdapterRegistry? = null

    fun init(context: Context) {
        if (transportInstance != null) return
        val applicationContext = context.applicationContext
        transportInstance = FcmTransport(applicationContext)
        probeInstance = CapabilityProbe(applicationContext)
        hmsRegistryInstance = HmsAdapterRegistry()
    }

    val transport: FcmTransport
        get() = requireNotNull(transportInstance) { "HualoApp is not initialized" }

    val probe: CapabilityProbe
        get() = requireNotNull(probeInstance) { "HualoApp is not initialized" }

    val hmsRegistry: HmsAdapterRegistry
        get() = requireNotNull(hmsRegistryInstance) { "HualoApp is not initialized" }
}
