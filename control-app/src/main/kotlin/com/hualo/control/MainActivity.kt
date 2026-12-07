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
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import com.hualo.gmscore.GmsCoreMode
import com.hualo.gmscore.GmsCoreRuntime
import com.hualo.ui.HualoCaption
import com.hualo.ui.HualoExpressiveTheme
import com.hualo.ui.HualoPrimaryButton
import com.hualo.ui.HualoScreen
import com.hualo.ui.HualoSectionCard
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
        HualoScreen(
            title = getString(R.string.app_name),
            subtitle = device.ifBlank { getString(R.string.screen_subtitle) }
        ) {
            HualoSectionCard(getString(R.string.core_card_title)) {
                Text(
                    coreStatus,
                    style = MaterialTheme.typography.titleMedium,
                    color = if (coreInstalled) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.error
                )
                HualoCaption(coreDetail)
                HualoCaption(getString(R.string.core_guidance))
                HualoPrimaryButton(getString(R.string.open_core_settings), coreInstalled) {
                    openCoreSettings()
                }
                HualoTonalButton(getString(R.string.open_cloud_messaging), coreInstalled) {
                    openCloudMessaging()
                }
                HualoTonalButton(getString(R.string.battery_settings), coreInstalled) {
                    openBatterySettings()
                }
                HualoTonalButton(getString(R.string.app_info), coreInstalled) {
                    openCoreAppInfo()
                }
            }

            HualoSectionCard(getString(R.string.relay_title)) {
                HualoCaption(getString(R.string.relay_hint))
                HualoSwitchRow(
                    title = getString(R.string.relay_enable),
                    subtitle = null,
                    checked = relayEnabled,
                    onCheckedChange = { toggleRelay(it) }
                )
                SelectionContainer {
                    Text(
                        relayInfo,
                        style = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                HualoTonalButton(getString(R.string.notification_center)) {
                    startActivity(Intent(this@MainActivity, NotificationCenterActivity::class.java))
                }
                HualoTonalButton(getString(R.string.relay_copy)) { copyRelayToken() }
                HualoTonalButton(getString(R.string.relay_copy_fingerprint)) { copyRelayFingerprint() }
            }

            HualoSectionCard(getString(R.string.diagnostics_title)) {
                SelectionContainer {
                    Text(
                        diagnostics,
                        style = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                HualoTonalButton(getString(R.string.copy)) { copyDiagnostics() }
                HualoTonalButton("Check for updates") { checkUpdates(force = true) }
                if (updateUrl != null) {
                    HualoTonalButton("Open release page") {
                        updateUrl?.let { startSafely(Intent(Intent.ACTION_VIEW, android.net.Uri.parse(it))) }
                    }
                }
                if (updateStatus.isNotBlank()) {
                    HualoCaption(updateStatus)
                }
            }

            HualoCaption(getString(R.string.footer_note))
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
        coreStatus = if (coreInstalled) {
            getString(R.string.core_installed, status.versionName ?: "?", status.versionCode)
        } else {
            getString(R.string.core_missing)
        }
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
