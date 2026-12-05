package dev.hualo.control

import android.content.Context
import dev.hualo.transport.fcm.CapabilityProbe
import dev.hualo.transport.fcm.FcmTransport
import dev.hualo.transport.hms.HmsAdapterRegistry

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
        PushWatchdog.ensureScheduled(applicationContext)
        PushWatchdog.triggerCore(applicationContext)
    }

    val transport: FcmTransport
        get() = requireNotNull(transportInstance) { "HualoApp is not initialized" }

    val probe: CapabilityProbe
        get() = requireNotNull(probeInstance) { "HualoApp is not initialized" }

    val hmsRegistry: HmsAdapterRegistry
        get() = requireNotNull(hmsRegistryInstance) { "HualoApp is not initialized" }
}
