package com.hualo.control

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.hualo.gmscore.GmsCoreMode
import com.hualo.gmscore.GmsCoreRuntime
import com.hualo.ui.HualoCaption
import com.hualo.ui.HualoCard
import com.hualo.ui.HualoChipKind
import com.hualo.ui.HualoChipState
import com.hualo.ui.HualoDivider
import com.hualo.ui.HualoExpressiveTheme
import com.hualo.ui.HualoFootnote
import com.hualo.ui.HualoInfoRow
import com.hualo.ui.HualoLogo
import com.hualo.ui.HualoPage
import com.hualo.ui.HualoPrimaryButton
import com.hualo.ui.HualoQuickTile
import com.hualo.ui.HualoRole
import com.hualo.ui.HualoRow
import com.hualo.ui.HualoSection
import com.hualo.ui.HualoSwitchRow
import com.hualo.ui.HualoText
import com.hualo.ui.HualoTonalButton
import com.hualo.ui.LocalHualoColors

class MainActivity : ComponentActivity() {
    private val relaySettings by lazy { RelaySettings(this) }

    private var coreInstalled by mutableStateOf(false)
    private var coreVersionName by mutableStateOf("")
    private var coreVersionCode by mutableStateOf(0L)
    private var relayEnabled by mutableStateOf(false)
    private var relayToken by mutableStateOf("")
    private var relayFingerprint by mutableStateOf("")
    private var diagnostics by mutableStateOf("")
    private var batteryExempt by mutableStateOf(false)
    private var notificationAccess by mutableStateOf(false)
    private var screen by mutableStateOf("main")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            HualoExpressiveTheme {
                BridgeScreen()
            }
        }
    }

    @Composable
    private fun BridgeScreen() {
        BackHandler(enabled = screen != "main") {
            screen = when (screen) {
                "settings" -> "main"
                else -> "settings"
            }
        }
        when (screen) {
            "settings" -> SettingsScreen()
            "connection" -> ConnectionScreen()
            "diagnostics" -> DiagnosticsScreen()
            "appInfo" -> AppInfoScreen()
            "releases" -> ReleaseNotesScreen()
            else -> MainScreen()
        }
    }

    @Composable
    private fun MainScreen() {
        val colors = LocalHualoColors.current
        val coreVersionText = if (coreInstalled) coreVersionName else "?"
        HualoPage(
            title = getString(R.string.app_name),
            chip = HualoChipState(
                if (coreInstalled) HualoChipKind.Success else HualoChipKind.Warning,
                if (coreInstalled) "Core active" else "Core missing"
            ),
            onSettings = { screen = "settings" }
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(196.dp)
                    .background(colors.card, RoundedCornerShape(20.dp))
                    .padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 18.dp),
                verticalAlignment = Alignment.Top
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        deviceShort,
                        style = HualoText.meta,
                        color = colors.onSurfaceVariant,
                        maxLines = 1,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                        modifier = Modifier.height(16.dp)
                    )
                    Text(
                        if (coreInstalled) "Hualo is ready" else "Hualo Core is missing",
                        style = HualoText.hero,
                        color = colors.onSurface,
                        modifier = Modifier.height(30.dp)
                    )
                    Row(
                        modifier = Modifier.height(20.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(Modifier.size(16.dp), contentAlignment = Alignment.Center) {
                            Icon(
                                painter = painterResource(com.hualo.ui.R.drawable.ic_hualo_check),
                                contentDescription = null,
                                tint = colors.primary,
                                modifier = Modifier.size(width = 14.dp, height = 10.414.dp)
                            )
                        }
                        Spacer(Modifier.width(6.dp))
                        Text(
                            if (coreInstalled) "Hualo Core $coreVersionText installed" else getString(R.string.core_missing),
                            style = HualoText.rowTitle,
                            color = colors.primary
                        )
                    }
                    HualoFootnote(
                        "Push registration is managed by Hualo Core.",
                        modifier = Modifier.height(16.dp)
                    )
                    HualoPrimaryButton(
                        text = getString(R.string.open_core_settings),
                        enabled = coreInstalled
                    ) { openCoreSettings() }
                }
                Spacer(Modifier.width(12.dp))
                HualoLogo(HualoRole.BRIDGE, 56.dp)
            }

            HualoSection("Quick actions") {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        HualoQuickTile(
                            icon = painterResource(com.hualo.ui.R.drawable.ic_hualo_cloud),
                            title = "Messaging",
                            meta = "Cloud push",
                            modifier = Modifier.weight(1f)
                        ) { openCloudMessaging() }
                        HualoQuickTile(
                            icon = painterResource(com.hualo.ui.R.drawable.ic_hualo_battery),
                            title = "Battery",
                            meta = if (batteryExempt) "Doze exempt" else "Optimization active",
                            modifier = Modifier.weight(1f)
                        ) { openBatterySettings() }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        HualoQuickTile(
                            icon = painterResource(com.hualo.ui.R.drawable.ic_hualo_bell),
                            title = "Notifications",
                            meta = "Relay inbox",
                            modifier = Modifier.weight(1f)
                        ) {
                            startActivity(Intent(this@MainActivity, NotificationCenterActivity::class.java))
                        }
                        HualoQuickTile(
                            icon = painterResource(com.hualo.ui.R.drawable.ic_hualo_terminal),
                            title = "Diagnostics",
                            meta = "System info",
                            modifier = Modifier.weight(1f)
                        ) { screen = "diagnostics" }
                    }
                }
            }

            HualoSection("Notification relay") {
                HualoCard(padding = 16.dp) {
                    HualoSwitchRow(
                        title = "Enable relay server",
                        subtitle = if (relayEnabled) "Configured" else "Not configured",
                        checked = relayEnabled,
                        onCheckedChange = { toggleRelay(it) }
                    )
                    Spacer(Modifier.height(12.dp))
                    HualoTonalButton(
                        text = getString(R.string.notification_center),
                        icon = painterResource(com.hualo.ui.R.drawable.ic_hualo_bell)
                    ) {
                        startActivity(Intent(this@MainActivity, NotificationCenterActivity::class.java))
                    }
                }
            }
        }
    }

    @Composable
    private fun SettingsScreen() {
        HualoPage(title = "Settings", onBack = { screen = "main" }) {
            HualoSection("Relay") {
                HualoCard {
                    HualoRow(
                        icon = painterResource(com.hualo.ui.R.drawable.ic_hualo_key),
                        title = "Connection details",
                        subtitle = "Server, token and TLS pin",
                        onClick = { screen = "connection" }
                    )
                    HualoDivider()
                    HualoRow(
                        icon = painterResource(com.hualo.ui.R.drawable.ic_hualo_bell),
                        title = "Notification center",
                        subtitle = "Relayed notifications",
                        onClick = {
                            startActivity(Intent(this@MainActivity, NotificationCenterActivity::class.java))
                        }
                    )
                }
            }

            HualoSection("Support") {
                HualoCard {
                    HualoRow(
                        icon = painterResource(com.hualo.ui.R.drawable.ic_hualo_terminal),
                        title = "Diagnostics",
                        subtitle = "Hualo ${BuildConfig.VERSION_NAME} / Core ${if (coreInstalled) coreVersionName else "missing"}",
                        onClick = { screen = "diagnostics" }
                    )
                    HualoDivider()
                    HualoRow(
                        icon = painterResource(com.hualo.ui.R.drawable.ic_hualo_refresh),
                        title = "Check for updates",
                        subtitle = "Signed releases",
                        onClick = { checkUpdates(force = true) }
                    )
                    HualoDivider()
                    HualoRow(
                        icon = painterResource(com.hualo.ui.R.drawable.ic_hualo_info),
                        title = "App info",
                        subtitle = "Hualo ${BuildConfig.VERSION_NAME}",
                        onClick = { screen = "appInfo" }
                    )
                }
            }

            HualoSection("About") {
                HualoCard {
                    HualoRow(
                        icon = painterResource(com.hualo.ui.R.drawable.ic_hualo_external),
                        title = "Release notes",
                        subtitle = "GitHub releases",
                        onClick = { screen = "releases" }
                    )
                    HualoDivider()
                    HualoRow(
                        icon = painterResource(com.hualo.ui.R.drawable.ic_hualo_info),
                        title = "Version",
                        subtitle = "${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})"
                    )
                }
            }

            HualoFootnote("FCM push runs through Hualo Core.")
        }
    }

    @Composable
    private fun ConnectionScreen() {
        HualoPage(title = "Connection details", onBack = { screen = "settings" }) {
            HualoSection("Relay") {
                HualoCard {
                    HualoInfoRow("Server URL", RelaySettings.url()) {
                        copyText("Hualo relay URL", RelaySettings.url())
                    }
                    HualoDivider()
                    HualoInfoRow("Relay token", "Stored on this device") {
                        copyText("Hualo relay token", relayToken)
                    }
                    HualoDivider()
                    HualoInfoRow("TLS pin", "SHA-256 pinned") {
                        copyText("Hualo relay TLS fingerprint", relayFingerprint)
                    }
                }
            }
            HualoPrimaryButton("Save") { copyConnectionDetails() }
            HualoFootnote("Stored on this device. The token is never shared.")
        }
    }

    @Composable
    private fun DiagnosticsScreen() {
        HualoPage(title = "Diagnostics", onBack = { screen = "settings" }) {
            HualoSection("Report") {
                HualoCard {
                    HualoInfoRow("App version", "Hualo ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})")
                    HualoDivider()
                    HualoInfoRow(
                        "Core version",
                        if (coreInstalled) "$coreVersionName ($coreVersionCode)" else "Not installed"
                    )
                    HualoDivider()
                    HualoInfoRow("Android", Build.VERSION.RELEASE)
                    HualoDivider()
                    HualoInfoRow("Device", deviceLabel)
                    HualoDivider()
                    HualoInfoRow("Notification access", if (notificationAccess) "Granted" else "Missing")
                    HualoDivider()
                    HualoInfoRow(
                        "Battery optimization",
                        if (batteryExempt) "Exempt" else "Active (can interrupt push)"
                    )
                }
            }
            HualoTonalButton("Copy diagnostics") { copyDiagnostics() }
            HualoFootnote("Runs as a normal user app.")
        }
    }

    @Composable
    private fun AppInfoScreen() {
        HualoPage(title = "App info", onBack = { screen = "settings" }) {
            HualoSection("About") {
                HualoCard {
                    HualoInfoRow("App version", "Hualo ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})")
                    HualoDivider()
                    HualoInfoRow(
                        "Core version",
                        if (coreInstalled) "$coreVersionName ($coreVersionCode)" else "Not installed"
                    )
                    HualoDivider()
                    HualoInfoRow("Package", packageName) { openOwnAppInfo() }
                    HualoDivider()
                    HualoInfoRow("Android", Build.VERSION.RELEASE)
                    HualoDivider()
                    HualoInfoRow("Device", deviceLabel)
                }
            }
            HualoFootnote("Push registration is managed by Hualo Core.")
        }
    }

    @Composable
    private fun ReleaseNotesScreen() {
        HualoPage(title = "Release notes", onBack = { screen = "settings" }) {
            HualoSection("Installed") {
                HualoCard {
                    HualoInfoRow("Version", "${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})")
                }
            }
            HualoSection("Releases") {
                HualoCard(padding = 16.dp) {
                    HualoCaption(
                        "Signed release notes are published on GitHub for every version.",
                        modifier = Modifier.height(40.dp)
                    )
                }
            }
            HualoTonalButton("Open GitHub releases") { openReleaseNotes() }
            HualoFootnote("Signed releases only.")
        }
    }

    override fun onResume() {
        super.onResume()
        refreshAll()
        if (UpdateChecker.shouldCheck(this)) checkUpdates(force = false)
    }

    private fun checkUpdates(force: Boolean) {
        Thread({
            val info = UpdateChecker.check(BuildConfig.VERSION_NAME)
            UpdateChecker.markChecked(this)
            runOnUiThread {
                val message = when {
                    info != null -> "Update available: ${info.tag}"
                    force -> "Hualo is up to date"
                    else -> null
                }
                if (message != null) toast(message)
            }
        }, "hualo-update-check").start()
    }

    private fun toggleRelay(enabled: Boolean) {
        relaySettings.enabled = enabled
        if (enabled) {
            if (Build.VERSION.SDK_INT >= 33 &&
                checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
            ) {
                requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), REQUEST_RELAY_NOTIFICATIONS)
            }
            RelayService.start(this)
        } else {
            RelayService.stop(this)
        }
        refreshAll()
    }

    private fun copyConnectionDetails() {
        copyText(
            "Hualo connection details",
            "Server URL: ${RelaySettings.url()}",
            "Relay token: $relayToken",
            "TLS pin: $relayFingerprint"
        )
    }

    private fun copyDiagnostics() {
        copyText("Hualo diagnostics", diagnostics)
    }

    private fun copyText(label: String, vararg lines: String) {
        val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText(label, lines.joinToString("\n")))
        toast(getString(R.string.copied_generic))
    }

    private fun refreshAll() {
        val status = GmsCoreRuntime.status(this)
        coreInstalled = status.mode == GmsCoreMode.MICROG_PREBUILT
        coreVersionName = status.versionName ?: "?"
        coreVersionCode = status.versionCode
        batteryExempt = getSystemService(PowerManager::class.java)
            ?.isIgnoringBatteryOptimizations(GmsCoreRuntime.GMS_PACKAGE) == true
        relayEnabled = relaySettings.enabled
        relayToken = relaySettings.token()
        relayFingerprint = relaySettings.fingerprint()
        notificationAccess = hasNotificationAccess()
        diagnostics = buildString {
            appendLine("Hualo ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})")
            appendLine("Core: ${if (coreInstalled) "$coreVersionName ($coreVersionCode)" else "Not installed"}")
            appendLine("Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})")
            appendLine("Device: $deviceLabel")
            appendLine("Notification access: ${if (notificationAccess) "Granted" else "Missing"}")
            appendLine("Battery optimization: ${if (batteryExempt) "Exempt" else "Active"}")
            appendLine("Relay enabled: $relayEnabled")
            appendLine("Relay URL: ${RelaySettings.url()}")
            append("Relay pin set: ${relayFingerprint.isNotBlank()}")
        }
    }

    private val deviceLabel: String
        get() = "${Build.MANUFACTURER.uppercase()} ${Build.MODEL}"

    private val deviceShort: String
        get() = "$deviceLabel / Android ${Build.VERSION.RELEASE}"

    private fun hasNotificationAccess(): Boolean {
        val enabled = Settings.Secure.getString(contentResolver, "enabled_notification_listeners").orEmpty()
        return enabled.split(':').any {
            ComponentName.unflattenFromString(it)?.packageName == "com.hualo.relaysender"
        }
    }

    private fun openOwnAppInfo() {
        startSafely(
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName"))
        )
    }

    private fun openReleaseNotes() {
        startSafely(Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/shadow-x78/hualo/releases")))
    }

    private fun openCoreSettings() {
        startSafely(
            Intent().setComponent(
                ComponentName(GmsCoreRuntime.GMS_PACKAGE, GmsCoreRuntime.CLEANROOM_SETUP_ACTIVITY)
            )
        )
    }

    private fun openCloudMessaging() {
        val intent = Intent(GmsCoreRuntime.CLOUD_MESSAGING_ACTION)
            .setPackage(GmsCoreRuntime.GMS_PACKAGE)
        if (!startSafely(intent)) openCoreSettings()
    }

    private fun openBatterySettings() {
        startSafely(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
    }

    private fun startSafely(intent: Intent): Boolean = try {
        startActivity(intent)
        true
    } catch (_: ActivityNotFoundException) {
        toast(getString(R.string.intent_unavailable))
        false
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == REQUEST_RELAY_NOTIFICATIONS) refreshAll()
    }

    private fun toast(message: String) {
        android.widget.Toast.makeText(this, message, android.widget.Toast.LENGTH_SHORT).show()
    }

    private companion object {
        const val REQUEST_RELAY_NOTIFICATIONS = 6201
    }
}
