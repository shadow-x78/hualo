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
import androidx.compose.foundation.layout.Row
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
import androidx.compose.ui.unit.dp
import com.hualo.contracts.Capability
import com.hualo.contracts.CapabilityIds
import com.hualo.contracts.CapabilityStatus
import com.hualo.contracts.DispatchOutcome
import com.hualo.contracts.packages.AllowlistChange
import com.hualo.contracts.packages.AndroidPackages
import com.hualo.gmscore.GmsCoreMode
import com.hualo.gmscore.GmsCoreRuntime
import com.hualo.transport.fcm.CapabilityProbe
import com.hualo.transport.fcm.Diagnostics
import com.hualo.transport.fcm.FcmBroadcastContract
import com.hualo.transport.fcm.FcmTransport
import com.hualo.transport.hms.HmsAdapterRegistry
import com.hualo.ui.HualoCaption
import com.hualo.ui.HualoEmptyState
import com.hualo.ui.HualoExpressiveTheme
import com.hualo.ui.HualoField
import com.hualo.ui.HualoPrimaryButton
import com.hualo.ui.HualoScreen
import com.hualo.ui.HualoSectionCard
import com.hualo.ui.HualoSwitchRow
import com.hualo.ui.HualoTonalButton

class MainActivity : ComponentActivity() {

    private val transport: FcmTransport by lazy { HualoApp.transport }
    private val probe: CapabilityProbe by lazy { HualoApp.probe }
    private val hmsRegistry: HmsAdapterRegistry by lazy { HualoApp.hmsRegistry }
    private val relaySettings by lazy { RelaySettings(this) }

    private var device by mutableStateOf("")
    private var coreInstalled by mutableStateOf(false)
    private var coreStatus by mutableStateOf("")
    private var coreDetail by mutableStateOf("")
    private var relayEnabled by mutableStateOf(false)
    private var relayInfo by mutableStateOf("")
    private var localBridge by mutableStateOf(false)
    private var transportEnabled by mutableStateOf(false)
    private var capabilities by mutableStateOf<List<Capability>>(emptyList())
    private var allowlist by mutableStateOf<List<String>>(emptyList())
    private var allowlistInput by mutableStateOf("")
    private var testTarget by mutableStateOf("")
    private var testTitle by mutableStateOf("")
    private var testBody by mutableStateOf("")
    private var resultText by mutableStateOf("")
    private var resultIsError by mutableStateOf(false)
    private var diagnostics by mutableStateOf("")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        testTarget = getString(R.string.test_default_package)
        testTitle = getString(R.string.test_default_title)
        testBody = getString(R.string.test_default_body)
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
                    color = if (coreInstalled) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.error
                    }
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

            if (!localBridge) {
                HualoSectionCard(getString(R.string.delegated_title)) {
                    HualoCaption(getString(R.string.delegated_body))
                    HualoTonalButton(getString(R.string.open_cloud_messaging)) { openCloudMessaging() }
                }
            }

            if (localBridge) {
                HualoSectionCard(getString(R.string.transport_card_title)) {
                    HualoSwitchRow(
                        title = getString(R.string.transport_enabled),
                        subtitle = getString(R.string.transport_hint),
                        checked = transportEnabled,
                        onCheckedChange = { enabled ->
                            transport.settings.enabled = enabled
                            refreshAll()
                        }
                    )
                    capabilities.forEach { capability ->
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    capabilityLabel(capability.id),
                                    style = MaterialTheme.typography.bodyLarge
                                )
                                Text(
                                    statusLabel(capability.status),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = statusColor(capability.status)
                                )
                            }
                            HualoCaption(capability.detail)
                        }
                    }
                }

                HualoSectionCard(getString(R.string.allowlist_title)) {
                    HualoCaption(getString(R.string.allowlist_hint))
                    HualoField(
                        value = allowlistInput,
                        label = getString(R.string.allowlist_input_hint),
                        onValueChange = { allowlistInput = it }
                    )
                    HualoPrimaryButton(getString(R.string.add)) { addPackage() }
                    if (allowlist.isEmpty()) {
                        HualoCaption(getString(R.string.allowlist_empty))
                    } else {
                        allowlist.forEach { packageName ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(packageName, style = MaterialTheme.typography.bodyMedium)
                                HualoTonalButton(getString(R.string.remove)) {
                                    transport.allowlistStore.remove(packageName)
                                    refreshAll()
                                }
                            }
                        }
                    }
                }

                HualoSectionCard(getString(R.string.test_title)) {
                    HualoCaption(getString(R.string.test_hint))
                    HualoField(testTarget, getString(R.string.test_target_hint), { testTarget = it })
                    HualoField(testTitle, getString(R.string.test_message_title_hint), { testTitle = it })
                    HualoField(
                        value = testBody,
                        label = getString(R.string.test_message_body_hint),
                        onValueChange = { testBody = it },
                        singleLine = false,
                        minLines = 2
                    )
                    HualoPrimaryButton(getString(R.string.send_test)) { sendTest() }
                    if (resultText.isNotBlank()) {
                        Text(
                            resultText,
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (resultIsError) {
                                MaterialTheme.colorScheme.error
                            } else {
                                MaterialTheme.colorScheme.primary
                            }
                        )
                    }
                }
            }

            HualoSectionCard(getString(R.string.diagnostics_title)) {
                HualoTonalButton(getString(R.string.refresh)) { refreshDiagnostics() }
                HualoTonalButton(getString(R.string.copy)) { copyDiagnostics() }
                SelectionContainer {
                    Text(
                        diagnostics,
                        style = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            HualoCaption(getString(R.string.footer_note))
        }
    }

    override fun onResume() {
        super.onResume()
        refreshAll()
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

    private fun canUseLocalBridge(): Boolean =
        checkSelfPermission(FcmBroadcastContract.PERMISSION_SEND) == PackageManager.PERMISSION_GRANTED

    private fun addPackage() {
        val packageName = allowlistInput.trim()
        if (!AndroidPackages.isValid(packageName)) {
            toast(getString(R.string.invalid_package))
            return
        }
        when (val change = transport.allowlistStore.add(packageName)) {
            AllowlistChange.Added -> {
                allowlistInput = ""
                toast(getString(R.string.package_added))
            }
            AllowlistChange.AlreadyPresent -> toast(getString(R.string.package_exists))
            is AllowlistChange.Rejected -> toast(change.reason)
        }
        refreshAll()
    }

    private fun sendTest() {
        val target = testTarget.trim()
        if (!AndroidPackages.isValid(target)) {
            resultText = getString(R.string.invalid_package)
            resultIsError = true
            return
        }
        val title = testTitle.ifBlank { getString(R.string.test_default_title) }
        val body = testBody.ifBlank { getString(R.string.test_default_body) }
        val message = transport.createTestMessage(
            title = title,
            body = body,
            data = mapOf("source" to "hualo-control")
        )
        val outcome = transport.dispatch(target, message)
        resultText = when (outcome) {
            is DispatchOutcome.Delivered ->
                getString(R.string.test_success, outcome.messageId.take(8), outcome.targetPackage)
            is DispatchOutcome.Dropped ->
                getString(R.string.test_dropped, outcome.reason.name, outcome.detail)
            is DispatchOutcome.Rejected ->
                getString(R.string.test_rejected, outcome.reason.name, outcome.detail)
            is DispatchOutcome.Unsupported ->
                getString(R.string.test_unsupported, outcome.transport.name, outcome.detail)
        }
        resultIsError = outcome !is DispatchOutcome.Delivered
    }

    private fun refreshAll() {
        val deviceInfo = probe.deviceSummary()
        device = getString(
            R.string.device_format,
            deviceInfo.manufacturer,
            deviceInfo.model,
            deviceInfo.androidRelease,
            deviceInfo.sdkInt,
            deviceInfo.emuiVersion ?: getString(R.string.unknown)
        )
        refreshCoreStatus()
        relayEnabled = relaySettings.enabled
        relayInfo = getString(
            R.string.relay_info,
            RelaySettings.url(),
            relaySettings.token(),
            relaySettings.fingerprint()
        )
        localBridge = canUseLocalBridge()
        transportEnabled = transport.settings.enabled
        if (localBridge) {
            capabilities = probe.probe(extraCapabilities()).capabilities
            allowlist = transport.allowlistStore.snapshot().sorted()
        }
        refreshDiagnostics()
    }

    private fun refreshCoreStatus() {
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
    }

    private fun extraCapabilities(): List<Capability> = listOf(
        hmsRegistry.status(this).toCapability(),
        GmsCoreRuntime.status(this).toCapability()
    )

    private fun refreshDiagnostics() {
        diagnostics = try {
            Diagnostics.build(
                context = this,
                transport = transport,
                probe = probe,
                extraCapabilities = extraCapabilities()
            )
        } catch (error: Exception) {
            getString(
                R.string.diagnostics_unavailable,
                error.message ?: error.javaClass.simpleName
            )
        }
    }

    private fun copyDiagnostics() {
        val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText("Hualo diagnostics", diagnostics))
        toast(getString(R.string.copied))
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
        if (!startSafely(intent)) {
            openCoreSettings()
        }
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

    private fun capabilityLabel(id: String): String = when (id) {
        CapabilityIds.FCM_BROADCAST -> getString(R.string.cap_fcm_broadcast)
        CapabilityIds.FCM_REGISTRATION -> getString(R.string.cap_fcm_registration)
        CapabilityIds.C2DM_PERMISSION -> getString(R.string.cap_c2dm_permission)
        CapabilityIds.TOKEN_STORE -> getString(R.string.cap_token_store)
        CapabilityIds.HMS_ADAPTER -> getString(R.string.cap_hms_adapter)
        else -> id
    }

    private fun statusLabel(status: CapabilityStatus): String = getString(
        when (status) {
            CapabilityStatus.SUPPORTED -> R.string.status_supported
            CapabilityStatus.DEGRADED -> R.string.status_degraded
            CapabilityStatus.UNSUPPORTED -> R.string.status_unsupported
            CapabilityStatus.NOT_INSTALLED -> R.string.status_not_installed
            CapabilityStatus.DISABLED -> R.string.status_disabled
            CapabilityStatus.BLOCKED -> R.string.status_blocked
        }
    )

    @Composable
    private fun statusColor(status: CapabilityStatus) = when (status) {
        CapabilityStatus.SUPPORTED -> MaterialTheme.colorScheme.primary
        CapabilityStatus.DEGRADED, CapabilityStatus.NOT_INSTALLED -> MaterialTheme.colorScheme.tertiary
        else -> MaterialTheme.colorScheme.error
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
