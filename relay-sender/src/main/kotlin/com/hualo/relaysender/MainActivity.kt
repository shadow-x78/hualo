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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.hualo.relay.ForwardingMode
import com.hualo.relay.RelayNotification
import com.hualo.ui.HualoCaption
import com.hualo.ui.HualoExpressiveTheme
import com.hualo.ui.HualoField
import com.hualo.ui.HualoPrimaryButton
import com.hualo.ui.HualoScreen
import com.hualo.ui.HualoSegmentedChoice
import com.hualo.ui.HualoSectionCard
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
        var status by remember { mutableStateOf("") }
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
            val access = manager.isNotificationListenerAccessGranted(
                ComponentName(this, NotificationRelayService::class.java)
            )
            status = buildString {
                append(if (access) "Notification access: granted" else "Notification access: not granted")
                append("\nConfigured: ${config.isConfigured()}")
                append(if (mode == ForwardingMode.ALL) "\nForwarding: all apps" else "\nForwarding: selected apps")
            }
        }

        LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { refreshStatus() }

        if (confirmAll) {
            AlertDialog(
                onDismissRequest = { confirmAll = false },
                title = { Text("Forward all notifications?") },
                text = {
                    Text(
                        "Every notification this device shows, except Hualo apps, will be sent " +
                            "to Hualo Bridge over the configured relay. Notification contents can " +
                            "include sensitive information."
                    )
                },
                confirmButton = {
                    TextButton(onClick = {
                        mode = ForwardingMode.ALL
                        confirmAll = false
                        refreshStatus()
                    }) { Text("Forward all") }
                },
                dismissButton = {
                    TextButton(onClick = { confirmAll = false }) { Text("Cancel") }
                }
            )
        }

        HualoScreen(
            title = "Hualo Relay Sender",
            subtitle = "Forward notifications from this GMS device to Hualo Bridge"
        ) {
            HualoSectionCard("Relay server") {
                HualoField(url, "Server URL", { url = it })
                HualoField(token, "Relay token", { token = it }, secret = true)
                HualoField(fingerprint, "Server TLS SHA-256 pin", { fingerprint = it })
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    HualoPrimaryButton("Save") {
                        persist()
                        refreshStatus()
                    }
                }
            }

            HualoSectionCard("Forwarding") {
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
                    HualoCaption("All apps are forwarded except Hualo packages, system UI and the exclusions below.")
                    HualoField(
                        value = excluded,
                        label = "Excluded packages (comma separated)",
                        onValueChange = { excluded = it },
                        singleLine = false,
                        minLines = 2
                    )
                } else {
                    HualoCaption("Only the packages below are forwarded.")
                    HualoField(
                        value = selected,
                        label = "Allowed packages (comma separated)",
                        onValueChange = { selected = it },
                        singleLine = false,
                        minLines = 2
                    )
                }
            }

            HualoSectionCard("Device access") {
                HualoCaption(status)
                HualoTonalButton("Grant notification access") {
                    startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
                }
            }

            HualoSectionCard("Test") {
                HualoPrimaryButton("Send test notification") {
                    persist()
                    RelayClient.send(
                        config,
                        RelayNotification(
                            packageName = "com.hualo.relaysender",
                            appLabel = "Hualo Relay Sender",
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
                            status = if (ok) "Test delivered" else "Test failed: $message"
                        }
                    }
                }
            }

            Text(
                "Notification contents leave this device through the relay. Keep the token private.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }

    private fun splitPackages(value: String): Set<String> =
        value.split(',').map { it.trim() }.filter { it.isNotEmpty() }.toSet()
}
