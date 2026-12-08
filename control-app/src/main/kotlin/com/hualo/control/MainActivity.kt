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
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Article
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.BatteryChargingFull
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.CloudQueue
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.SettingsEthernet
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.hualo.gmscore.GmsCoreMode
import com.hualo.gmscore.GmsCoreRuntime
import com.hualo.ui.HualoCaption
import com.hualo.ui.HualoDivider
import com.hualo.ui.HualoExpressiveTheme
import com.hualo.ui.HualoGroup
import com.hualo.ui.HualoLogo
import com.hualo.ui.HualoRole
import com.hualo.ui.HualoPage
import com.hualo.ui.HualoPrimaryButton
import com.hualo.ui.HualoRow
import com.hualo.ui.HualoSectionTitle
import com.hualo.ui.HualoStatusPill
import com.hualo.ui.HualoSwitchRow
import com.hualo.ui.HualoTonalButton

class MainActivity : ComponentActivity() {
    private val relaySettings by lazy { RelaySettings(this) }

    private var device by mutableStateOf("")
    private var coreInstalled by mutableStateOf(false)
    private var coreStatus by mutableStateOf("")
    private var coreDetail by mutableStateOf("")
    private var relayEnabled by mutableStateOf(false)
    private var relayInfo by mutableStateOf("")
    private var diagnostics by mutableStateOf("")
    private var updateStatus by mutableStateOf("")
    private var updateUrl by mutableStateOf<String?>(null)
    private var deviceShort by mutableStateOf("")
    private var coreVersion by mutableStateOf("")
    private var batteryExempt by mutableStateOf(false)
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
        when (screen) {
            "settings" -> SettingsScreen()
            "connection" -> ConnectionScreen()
            "diagnostics" -> DiagnosticsScreen()
            else -> MainScreen()
        }
    }

    @Composable
    private fun MainScreen() {
        HualoPage(
            title = getString(R.string.app_name),
            statusText = if (coreInstalled) "Core active" else "Core missing",
            statusColor = if (coreInstalled) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.error,
            onSettings = { screen = "settings" }
        ) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceContainerLow, RoundedCornerShape(20.dp))
            ) {
                Column(
                    Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            HualoCaption(deviceShort)
                            Text(
                                if (coreInstalled) "Hualo is ready" else "Hualo Core is missing",
                                style = MaterialTheme.typography.headlineMedium
                            )
                        }
                        Box(
                            Modifier
                                .size(58.dp)
                                .background(
                                    MaterialTheme.colorScheme.primaryContainer,
                                    RoundedCornerShape(16.dp)
                                ),
                            contentAlignment = androidx.compose.ui.Alignment.Center
                        ) {
                            HualoLogo(HualoRole.BRIDGE, 32.dp)
                        }
                    }
                    Row(
                        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            Icons.Outlined.CheckCircle,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            if (coreInstalled) "Hualo Core $coreVersion installed" else getString(R.string.core_missing),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    HualoCaption("Push registration is managed by Hualo Core.")
                    HualoPrimaryButton(getString(R.string.open_core_settings), coreInstalled) {
                        openCoreSettings()
                    }
                }
            }

            HualoSectionTitle("Quick actions")
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                QuickTile(
                    icon = painterResource(com.hualo.ui.R.drawable.ic_hualo_cloud),
                    title = "Messaging",
                    subtitle = "Cloud push",
                    modifier = Modifier.weight(1f)
                ) { openCloudMessaging() }
                QuickTile(
                    icon = painterResource(com.hualo.ui.R.drawable.ic_hualo_battery),
                    title = "Battery",
                    subtitle = if (batteryExempt) "Doze exempt" else "Optimization active",
                    modifier = Modifier.weight(1f)
                ) { openBatterySettings() }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                QuickTile(
                    icon = painterResource(com.hualo.ui.R.drawable.ic_hualo_notifications),
                    title = "Notifications",
                    subtitle = "Relay inbox",
                    modifier = Modifier.weight(1f)
                ) {
                    startActivity(Intent(this@MainActivity, NotificationCenterActivity::class.java))
                }
                QuickTile(
                    icon = painterResource(com.hualo.ui.R.drawable.ic_hualo_info),
                    title = "Diagnostics",
                    subtitle = "System info",
                    modifier = Modifier.weight(1f)
                ) { screen = "diagnostics" }
            }

            HualoSectionTitle("Notification relay")
            HualoGroup {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    HualoSwitchRow(
                        title = getString(R.string.relay_enable),
                        subtitle = if (relayEnabled) "Configured" else "Not configured",
                        checked = relayEnabled,
                        onCheckedChange = { toggleRelay(it) }
                    )
                    HualoTonalButton(getString(R.string.notification_center)) {
                        startActivity(Intent(this@MainActivity, NotificationCenterActivity::class.java))
                    }
                }
            }

        }
    }

    @Composable
    private fun QuickTile(
        icon: Painter,
        title: String,
        subtitle: String,
        modifier: Modifier = Modifier,
        onClick: () -> Unit
    ) {
        Column(
            modifier = modifier
                .background(MaterialTheme.colorScheme.surfaceContainerLow, RoundedCornerShape(16.dp))
                .clickable(onClick = onClick)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                painter = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp)
            )
            Text(title, style = MaterialTheme.typography.bodyLarge)
            HualoCaption(subtitle)
        }
    }

    @Composable
    private fun SettingsScreen() {
        HualoPage(title = "Settings", onBack = { screen = "main" }) {
            HualoSectionTitle("Relay")
            HualoGroup {
                HualoRow(
                    icon = Icons.Outlined.SettingsEthernet,
                    title = "Connection details",
                    subtitle = "Server, token and TLS pin"
                ) { screen = "connection" }
                HualoDivider()
                HualoRow(
                    icon = Icons.Outlined.NotificationsNone,
                    title = "Notification center",
                    subtitle = "Relayed notifications"
                ) {
                    startActivity(Intent(this@MainActivity, NotificationCenterActivity::class.java))
                }
            }

            HualoSectionTitle("Support")
            HualoGroup {
                HualoRow(
                    icon = Icons.Outlined.Assessment,
                    title = "Diagnostics",
                    subtitle = "Hualo ${BuildConfig.VERSION_NAME} / Core ${coreInstalled}"
                ) { screen = "diagnostics" }
                HualoDivider()
                HualoRow(
                    icon = Icons.Outlined.Refresh,
                    title = "Check for updates",
                    subtitle = updateStatus.ifBlank { "Signed releases" }
                ) { checkUpdates(force = true) }
                HualoDivider()
                HualoRow(
                    icon = Icons.Outlined.Info,
                    title = "App info",
                    subtitle = "Hualo ${BuildConfig.VERSION_NAME}"
                ) { openOwnAppInfo() }
            }

            HualoSectionTitle("About")
            HualoGroup {
                HualoRow(
                    icon = Icons.Outlined.Article,
                    title = "Release notes",
                    subtitle = "GitHub releases"
                ) { openReleaseNotes() }
                HualoDivider()
                HualoRow(
                    icon = Icons.Outlined.Info,
                    title = "Version",
                    subtitle = "${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})"
                )
            }
            HualoCaption("FCM push runs through Hualo Core.")
        }
    }

    @Composable
    private fun ConnectionScreen() {
        HualoPage(title = "Connection details", onBack = { screen = "settings" }) {
            HualoSectionTitle("Relay server")
            HualoGroup {
                SelectionContainer {
                    Text(
                        relayInfo,
                        style = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(18.dp)
                    )
                }
            }
            HualoTonalButton(getString(R.string.relay_copy)) { copyRelayToken() }
            HualoTonalButton(getString(R.string.relay_copy_fingerprint)) { copyRelayFingerprint() }
        }
    }

    @Composable
    private fun DiagnosticsScreen() {
        HualoPage(title = "Diagnostics", onBack = { screen = "settings" }) {
            HualoSectionTitle("System info")
            HualoGroup {
                SelectionContainer {
                    Text(
                        diagnostics,
                        style = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(18.dp)
                    )
                }
            }
            HualoTonalButton(getString(R.string.copy)) { copyDiagnostics() }
            HualoTonalButton("Check for updates") { checkUpdates(force = true) }
            if (updateUrl != null) {
                HualoTonalButton("Open release page") {
                    updateUrl?.let { startSafely(Intent(Intent.ACTION_VIEW, Uri.parse(it))) }
                }
            }
            if (updateStatus.isNotBlank()) HualoCaption(updateStatus)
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
                updateUrl = info?.url
                updateStatus = when {
                    info != null -> "Update available: ${info.tag}"
                    force -> "Hualo is up to date"
                    else -> ""
                }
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

    private fun copyRelayToken() {
        val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText("Hualo relay token", relaySettings.token()))
        toast(getString(R.string.relay_copied))
    }

    private fun copyRelayFingerprint() {
        val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(
            ClipData.newPlainText("Hualo relay TLS fingerprint", relaySettings.fingerprint())
        )
        toast(getString(R.string.relay_fingerprint_copied))
    }

    private fun copyDiagnostics() {
        val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText("Hualo diagnostics", diagnostics))
        toast(getString(R.string.copied))
    }

    private fun refreshAll() {
        device = getString(
            R.string.device_format,
            Build.MANUFACTURER,
            Build.MODEL,
            Build.VERSION.RELEASE,
            Build.VERSION.SDK_INT,
            getString(R.string.unknown)
        )
        val status = GmsCoreRuntime.status(this)
        coreInstalled = status.mode == GmsCoreMode.MICROG_PREBUILT
        coreVersion = status.versionName ?: "?"
        coreStatus = if (coreInstalled) {
            getString(R.string.core_installed, status.versionName ?: "?", status.versionCode)
        } else {
            getString(R.string.core_missing)
        }
        deviceShort = "${Build.MANUFACTURER.uppercase()} ${Build.MODEL} / Android ${Build.VERSION.RELEASE}"
        batteryExempt = getSystemService(PowerManager::class.java)
            ?.isIgnoringBatteryOptimizations(GmsCoreRuntime.GMS_PACKAGE) == true
        coreDetail = getString(
            if (coreInstalled) R.string.core_installed_detail else R.string.core_missing_detail
        )
        relayEnabled = relaySettings.enabled
        relayInfo = getString(
            R.string.relay_info,
            RelaySettings.url(),
            relaySettings.token(),
            relaySettings.fingerprint()
        )
        diagnostics = buildString {
            appendLine("Hualo ${BuildConfig.VERSION_NAME}")
            appendLine("Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})")
            appendLine("Core: ${status.mode} ${status.versionName ?: ""}")
            appendLine("Relay enabled: $relayEnabled")
            appendLine("Relay URL: ${RelaySettings.url()}")
            append("Relay pin set: ${relaySettings.fingerprint().isNotBlank()}")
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

    private fun openCoreAppInfo() {
        startSafely(
            Intent(
                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.parse("package:${GmsCoreRuntime.GMS_PACKAGE}")
            )
        )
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
