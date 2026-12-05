package dev.hualo.gmscore

import android.content.Context
import android.content.pm.PackageManager
import dev.hualo.contracts.Capability
import dev.hualo.contracts.CapabilityIds
import dev.hualo.contracts.CapabilityStatus

data class CoreInfo(
    val packageName: String,
    val versionName: String?,
    val versionCode: Long
)

enum class GmsCoreMode {
    NOT_INSTALLED,
    MICROG_PREBUILT
}

data class GmsCoreStatus(
    val mode: GmsCoreMode,
    val versionName: String?,
    val versionCode: Long,
    val detail: String
) {
    fun toCapability(): Capability = when (mode) {
        GmsCoreMode.NOT_INSTALLED ->
            Capability(CapabilityIds.FCM_REGISTRATION, CapabilityStatus.NOT_INSTALLED, detail)
        GmsCoreMode.MICROG_PREBUILT ->
            Capability(CapabilityIds.FCM_REGISTRATION, CapabilityStatus.SUPPORTED, detail)
    }
}

object GmsCoreRuntime {
    const val GMS_PACKAGE = "com.google.android.gms"
    const val SETTINGS_ACTIVITY = "org.microg.gms.ui.MainSettingsActivity"
    const val CLEANROOM_SETUP_ACTIVITY = "dev.hualo.cleanroom.core.CoreSetupActivity"
    const val CLOUD_MESSAGING_ACTION = "org.microg.gms.settings.GCM_SETTINGS"

    fun status(context: Context): GmsCoreStatus {
        val info = coreInfo(context)
        return if (info == null) {
            GmsCoreStatus(
                mode = GmsCoreMode.NOT_INSTALLED,
                versionName = null,
                versionCode = 0L,
                detail = "$GMS_PACKAGE is not installed"
            )
        } else {
            GmsCoreStatus(
                mode = GmsCoreMode.MICROG_PREBUILT,
                versionName = info.versionName,
                versionCode = info.versionCode,
                detail = "Hualo Core ${info.versionName} (${info.versionCode}) handles GMS/FCM; verify Cloud Messaging"
            )
        }
    }

    fun coreInfo(context: Context): CoreInfo? = try {
        val packageInfo = context.packageManager.getPackageInfo(GMS_PACKAGE, 0)
        CoreInfo(GMS_PACKAGE, packageInfo.versionName, packageInfo.longVersionCode)
    } catch (_: PackageManager.NameNotFoundException) {
        null
    }
}
