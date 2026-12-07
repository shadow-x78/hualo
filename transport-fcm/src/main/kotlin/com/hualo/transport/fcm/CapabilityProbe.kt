package com.hualo.transport.fcm

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import com.hualo.contracts.Capability
import com.hualo.contracts.CapabilityIds
import com.hualo.contracts.CapabilityReport
import com.hualo.contracts.CapabilityStatus
import java.security.KeyStore

data class DeviceSummary(
    val manufacturer: String,
    val model: String,
    val androidRelease: String,
    val sdkInt: Int,
    val buildId: String,
    val emuiVersion: String?
)

class CapabilityProbe(private val context: Context) {

    fun deviceSummary(): DeviceSummary = DeviceSummary(
        manufacturer = Build.MANUFACTURER ?: "unknown",
        model = Build.MODEL ?: "unknown",
        androidRelease = Build.VERSION.RELEASE ?: "unknown",
        sdkInt = Build.VERSION.SDK_INT,
        buildId = Build.ID ?: "unknown",
        emuiVersion = readSystemProperty("ro.build.version.emui")
    )

    fun probe(
        extraCapabilities: List<Capability> = emptyList(),
        now: Long = System.currentTimeMillis()
    ): CapabilityReport = CapabilityReport(now, baseCapabilities() + extraCapabilities)

    private fun baseCapabilities(): List<Capability> = listOf(
        permissionCapability(),
        keystoreCapability(),
        fcmCapability()
    )

    private fun permissionCapability(): Capability = try {
        val info = context.packageManager.getPermissionInfo(FcmBroadcastContract.PERMISSION_SEND, 0)
        Capability(
            CapabilityIds.C2DM_PERMISSION,
            CapabilityStatus.SUPPORTED,
            "defined with protectionLevel=${info.protectionLevel}"
        )
    } catch (error: PackageManager.NameNotFoundException) {
        Capability(
            CapabilityIds.C2DM_PERMISSION,
            CapabilityStatus.NOT_INSTALLED,
            "define ${FcmBroadcastContract.PERMISSION_SEND} in the compatibility core"
        )
    }

    private fun keystoreCapability(): Capability = try {
        KeyStore.getInstance("AndroidKeyStore").load(null)
        Capability(
            CapabilityIds.TOKEN_STORE,
            CapabilityStatus.SUPPORTED,
            "Android Keystore is available"
        )
    } catch (error: Exception) {
        Capability(
            CapabilityIds.TOKEN_STORE,
            CapabilityStatus.BLOCKED,
            "Keystore unavailable: ${error.javaClass.simpleName}"
        )
    }

    private fun fcmCapability(): Capability {
        val allowlist = try {
            AllowlistStore(context).snapshot()
        } catch (_: Exception) {
            emptySet()
        }
        if (allowlist.isEmpty()) {
            return Capability(
                CapabilityIds.FCM_BROADCAST,
                CapabilityStatus.SUPPORTED,
                "C2DM broadcast ready; add packages to the local allowlist"
            )
        }

        val dispatcher = FcmBroadcastDispatcher(context)
        val withReceiver = allowlist.count { dispatcher.hasReceiver(it) }
        val status = if (withReceiver == allowlist.size) {
            CapabilityStatus.SUPPORTED
        } else {
            CapabilityStatus.DEGRADED
        }
        return Capability(
            CapabilityIds.FCM_BROADCAST,
            status,
            "$withReceiver of ${allowlist.size} allowlisted packages expose a C2DM receiver"
        )
    }

    private fun readSystemProperty(name: String): String? = try {
        val clazz = Class.forName("android.os.SystemProperties")
        val getter = clazz.getMethod("get", String::class.java)
        (getter.invoke(null, name) as? String)?.takeIf { it.isNotBlank() && it != "unknown" }
    } catch (_: Exception) {
        null
    }
}
