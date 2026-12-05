package dev.hualo.transport.hms

import android.content.Context
import android.content.pm.PackageManager

class HmsProbeAdapter : HmsAdapter {

    override fun status(context: Context): HmsStatus {
        val packageManager = context.packageManager
        val coreInstalled =
            isInstalled(packageManager, HMS_CORE_PACKAGE) ||
                isInstalled(packageManager, HMS_SERVICES_PACKAGE)
        val sdkLinked = classPresent(HMS_PUSH_CLASS)

        return when {
            !coreInstalled -> HmsStatus(
                HmsAvailability.HMS_CORE_MISSING,
                "HMS Core ($HMS_CORE_PACKAGE) is not installed"
            )
            !sdkLinked -> HmsStatus(
                HmsAvailability.ADAPTER_MISSING,
                "HMS Core present; Push Kit SDK and a per-app adapter are required"
            )
            else -> HmsStatus(
                HmsAvailability.ADAPTER_MISSING,
                "HMS Push Kit linked; no per-app adapters are registered"
            )
        }
    }

    override fun supports(context: Context, packageName: String): Boolean = false

    override fun deliver(
        context: Context,
        packageName: String,
        payload: Map<String, String>
    ): HmsDelivery = HmsDelivery.Unsupported(
        targetPackage = packageName,
        reason = "HMS Push Kit cannot invoke an arbitrary app's FCM service; the target app must integrate HMS"
    )

    private fun isInstalled(packageManager: PackageManager, packageName: String): Boolean = try {
        packageManager.getPackageInfo(packageName, 0)
        true
    } catch (_: PackageManager.NameNotFoundException) {
        false
    }

    private fun classPresent(name: String): Boolean = try {
        Class.forName(name)
        true
    } catch (_: ClassNotFoundException) {
        false
    }

    private companion object {
        const val HMS_CORE_PACKAGE = "com.huawei.hwid"
        const val HMS_SERVICES_PACKAGE = "com.huawei.hms"
        const val HMS_PUSH_CLASS = "com.huawei.hms.push.HmsMessaging"
    }
}

class HmsAdapterRegistry(
    private val adapters: List<HmsAdapter> = listOf(HmsProbeAdapter())
) {

    fun status(context: Context): HmsStatus {
        val statuses = adapters.map { it.status(context) }
        return statuses.firstOrNull { it.availability == HmsAvailability.AVAILABLE }
            ?: statuses.firstOrNull { it.availability == HmsAvailability.ADAPTER_MISSING }
            ?: statuses.firstOrNull()
            ?: HmsStatus(HmsAvailability.HMS_CORE_MISSING, "no HMS adapter configured")
    }

    fun adapterFor(context: Context, packageName: String): HmsAdapter? =
        adapters.firstOrNull {
            it.status(context).availability == HmsAvailability.AVAILABLE &&
                it.supports(context, packageName)
        }
}
