package com.hualo.relaysender

import android.Manifest
import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.service.notification.NotificationListenerService
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.hualo.relay.ForwardingMode
import com.hualo.relay.RelayNotification
import com.hualo.ui.HualoCaption
import com.hualo.ui.HualoCard
import com.hualo.ui.HualoChip
import com.hualo.ui.HualoChipKind
import com.hualo.ui.HualoChipState
import com.hualo.ui.HualoDialog
import com.hualo.ui.HualoExpressiveTheme
import com.hualo.ui.HualoField
import com.hualo.ui.HualoFootnote
import com.hualo.ui.HualoPage
import com.hualo.ui.HualoPrimaryButton
import com.hualo.ui.HualoRole
import com.hualo.ui.HualoRow
import com.hualo.ui.HualoSection
import com.hualo.ui.HualoSegmentedChoice
import com.hualo.ui.HualoTonalButton

class MainActivity : ComponentActivity() {
    private lateinit var config: RelayConfig

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        config = RelayConfig(this)
        NotificationListenerService.requestRebind(
            ComponentName(this, NotificationRelayService::class.java)
        )
        RelaySenderService.start(this)
        if (Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1)
        }

        setContent {
            HualoExpressiveTheme {
                RelaySenderScreen()
            }
        }
    }

    @Composable
    private fun RelaySenderScreen() {
        var url by remember { mutableStateOf(config.url) }
        var token by remember { mutableStateOf(config.token) }
        var fingerprint by remember { mutableStateOf(config.fingerprint) }
        var mode by remember { mutableStateOf(config.mode) }
        var selected by remember { mutableStateOf(config.allowedPackages.sorted().joinToString(", ")) }
        var excluded by remember { mutableStateOf(config.excludedPackages.sorted().joinToString(", ")) }
        var accessGranted by remember { mutableStateOf(false) }
        var configured by remember { mutableStateOf(config.isConfigured()) }
        var confirmAll by remember { mutableStateOf(false) }

        fun persist() {
            config.url = url
            config.token = token
            config.fingerprint = fingerprint
            config.mode = mode
            config.allowedPackages = splitPackages(selected)
            config.excludedPackages = splitPackages(excluded)
        }

        fun refreshStatus() {
            val manager = getSystemService(android.app.NotificationManager::class.java)
            accessGranted = manager.isNotificationListenerAccessGranted(
                ComponentName(this, NotificationRelayService::class.java)
            )
            configured = config.isConfigured()
        }

        LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { refreshStatus() }

        if (confirmAll) {
            HualoDialog(
                onDismissRequest = { confirmAll = false },
                title = "Forward all notifications?",
                body = "Every notification this device shows, except\n" +
                    "Hualo apps, will be sent to Hualo Bridge\n" +
                    "over the configured relay. Notification\n" +
                    "contents can include sensitive information.",
                confirmLabel = "Forward all",
                onConfirm = {
                    mode = ForwardingMode.ALL
                    confirmAll = false
                    refreshStatus()
                }
            )
        }

        HualoPage(
            title = "Hualo Relay",
            logoRole = HualoRole.RELAY,
            chip = HualoChipState(
                if (configured) HualoChipKind.Success else HualoChipKind.Warning,
                if (configured) "Configured" else "Not configured"
            )
        ) {
            HualoSection("Relay server") {
                HualoCard(padding = 16.dp) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        HualoField(url, "Server URL", { url = it })
                        HualoField(token, "Relay token", { token = it }, secret = true)
                        HualoField(fingerprint, "Server TLS SHA-256 pin", { fingerprint = it })
                        HualoPrimaryButton("Save") {
                            persist()
                            refreshStatus()
                            toast("Relay settings saved")
                        }
                    }
                }
            }

            HualoSection("Forwarding") {
                HualoCard(padding = 16.dp) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        HualoSegmentedChoice(
                            options = listOf("All apps", "Selected apps"),
                            selectedIndex = if (mode == ForwardingMode.ALL) 0 else 1,
                            onSelect = { index ->
                                val next = if (index == 0) ForwardingMode.ALL else ForwardingMode.SELECTED
                                when {
                                    next == ForwardingMode.ALL && mode != ForwardingMode.ALL -> confirmAll = true
                                    else -> {
                                        mode = next
                                        refreshStatus()
                                    }
                                }
                            }
                        )
                        if (mode == ForwardingMode.ALL) {
                            HualoCaption(
                                "All apps are forwarded except Hualo packages, system UI and the exclusions below.",
                                modifier = Modifier.height(40.dp)
                            )
                            HualoField(
                                value = excluded,
                                label = "Excluded packages (comma separated)",
                                onValueChange = { excluded = it },
                                singleLine = false,
                                minLines = 2
                            )
                        } else {
                            HualoCaption(
                                "Only the packages below are forwarded.",
                                modifier = Modifier.height(20.dp)
                            )
                            HualoField(
                                value = selected,
                                label = "Allowed packages (comma separated)",
                                onValueChange = { selected = it },
                                singleLine = false,
                                minLines = 2
                            )
                        }
                    }
                }
            }

            HualoSection("Device access") {
                HualoCard(padding = 16.dp) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        HualoRow(
                            title = "Notification access",
                            height = 44.dp,
                            trailing = {
                                HualoChip(
                                    if (accessGranted) HualoChipKind.Success else HualoChipKind.Warning,
                                    if (accessGranted) "Granted" else "Required"
                                )
                            }
                        )
                        HualoRow(
                            title = "Configured",
                            height = 44.dp,
                            trailing = {
                                HualoChip(
                                    if (configured) HualoChipKind.Success else HualoChipKind.Warning,
                                    if (configured) "Yes" else "No"
                                )
                            }
                        )
                        HualoTonalButton("Grant notification access") {
                            startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
                        }
                    }
                }
            }

            HualoSection("Test") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    HualoPrimaryButton("Send test notification") {
                        persist()
                        RelayClient.send(
                            config,
                            RelayNotification(
                                packageName = "com.hualo.relaysender",
                                appLabel = "Hualo Relay",
                                sourceId = "test",
                                title = "Hualo relay test",
                                body = "Forwarding works",
                                subText = null,
                                channelId = null,
                                channelName = null,
                                color = null,
                                whenMillis = System.currentTimeMillis(),
                                category = null,
                                number = null,
                                smallIconBase64 = null,
                                largeIconBase64 = null
                            )
                        ) { ok, message ->
                            runOnUiThread {
                                if (ok) {
                                    toast("Test delivered")
                                } else {
                                    toast("Test failed: $message")
                                }
                                refreshStatus()
                            }
                        }
                    }
                    HualoCaption(
                        "Notification contents leave this device through the relay.",
                        modifier = Modifier.height(20.dp)
                    )
                }
            }

            HualoFootnote("Keep the token private")
        }
    }

    private fun splitPackages(value: String): Set<String> =
        value.split(',').map { it.trim() }.filter { it.isNotEmpty() }.toSet()

    private fun toast(message: String) {
        android.widget.Toast.makeText(this, message, android.widget.Toast.LENGTH_SHORT).show()
    }
}
