package com.hualo.cleanroom.core

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.os.PowerManager
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BatteryChargingFull
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.CloudQueue
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Upload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.hualo.ui.HualoCaption
import com.hualo.ui.HualoDivider
import com.hualo.ui.HualoExpressiveTheme
import com.hualo.ui.HualoField
import com.hualo.ui.HualoGroup
import com.hualo.ui.HualoLogo
import com.hualo.ui.HualoRole
import com.hualo.ui.HualoPage
import com.hualo.ui.HualoPrimaryButton
import com.hualo.ui.HualoRow
import com.hualo.ui.HualoSectionTitle
import com.hualo.ui.HualoStatusPill
import com.hualo.ui.HualoTonalButton

class CoreSetupActivity : ComponentActivity() {
    private var batteryExempt by mutableStateOf(false)
    private var backupDialog by mutableStateOf<BackupDialog?>(null)
    private var passphrase by mutableStateOf("")
    private var pendingImport by mutableStateOf<CheckinIdentity?>(null)
    private var versionLabel by mutableStateOf("")

    private val createBackup = registerForActivityResult(
        ActivityResultContracts.CreateDocument("application/octet-stream")
    ) { uri ->
        if (uri != null) {
            passphrase = ""
            backupDialog = BackupDialog.Export(uri)
        }
    }

    private val openBackup = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            passphrase = ""
            backupDialog = BackupDialog.Import(uri)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        CoreServiceStarter.start(this)
        CoreWatchdog.scheduleRetry(this)
        batteryExempt = isIgnoringBatteryOptimizations()
        versionLabel = runCatching {
            packageManager.getPackageInfo(packageName, 0).versionName.orEmpty()
        }.getOrDefault("")

        setContent {
            HualoExpressiveTheme {
                CoreScreen()
                backupDialog?.let { dialog ->
                    BackupDialogContent(dialog)
                }
                pendingImport?.let { identity ->
                    AlertDialog(
                        onDismissRequest = { pendingImport = null },
                        title = { Text("Replace check-in identity?") },
                        text = {
                            Text(
                                "An identity already exists. Importing this backup replaces it and " +
                                    "restarts push registration for every app."
                            )
                        },
                        confirmButton = {
                            TextButton(onClick = {
                                CoreStore(this).save(identity)
                                pendingImport = null
                                restartCore()
                                toast("Identity imported")
                            }) { Text("Replace") }
                        },
                        dismissButton = {
                            TextButton(onClick = { pendingImport = null }) { Text("Cancel") }
                        }
                    )
                }
            }
        }
    }

    @Composable
    private fun BackupDialogContent(dialog: BackupDialog) {
        val exporting = dialog is BackupDialog.Export
        AlertDialog(
            onDismissRequest = {
                backupDialog = null
                passphrase = ""
            },
            title = { Text(if (exporting) "Export check-in identity" else "Import check-in identity") },
            text = {
                androidx.compose.foundation.layout.Column {
                    HualoCaption(
                        if (exporting) {
                            "Choose a passphrase of at least 8 characters. The file contains the " +
                                "server-issued check-in identity; keep it private."
                        } else {
                            "Enter the passphrase used when the backup was created."
                        }
                    )
                    HualoField(
                        value = passphrase,
                        label = "Passphrase",
                        onValueChange = { passphrase = it },
                        secret = true
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (passphrase.length < 8) {
                        toast("Passphrase must be at least 8 characters")
                        return@TextButton
                    }
                    when (dialog) {
                        is BackupDialog.Export -> exportIdentity(dialog.uri)
                        is BackupDialog.Import -> importIdentity(dialog.uri)
                    }
                }) { Text(if (exporting) "Export" else "Import") }
            },
            dismissButton = {
                TextButton(onClick = {
                    backupDialog = null
                    passphrase = ""
                }) { Text("Cancel") }
            }
        )
    }

    private fun exportIdentity(uri: android.net.Uri) {
        val identity = CoreStore(this).load()
        if (identity == null) {
            toast("No check-in identity to export")
            return
        }
        try {
            val bytes = IdentityBackup.export(identity, passphrase)
            contentResolver.openOutputStream(uri)?.use { it.write(bytes) }
                ?: error("could not open destination")
            backupDialog = null
            passphrase = ""
            toast("Identity exported")
        } catch (error: Exception) {
            toast("Export failed: ${error.message}")
        }
    }

    private fun importIdentity(uri: android.net.Uri) {
        try {
            val bytes = readBounded(uri)
            if (bytes == null) {
                toast("Backup is too large or unreadable")
                return
            }
            val identity = IdentityBackup.import(bytes, passphrase)
            val store = CoreStore(this)
            if (store.load() != null) {
                pendingImport = identity
            } else {
                store.save(identity)
                restartCore()
                toast("Identity imported")
            }
            backupDialog = null
            passphrase = ""
        } catch (error: Exception) {
            toast("Import failed: ${error.message}")
        }
    }

    private fun readBounded(uri: android.net.Uri): ByteArray? {
        val limit = 64 * 1024
        contentResolver.openInputStream(uri)?.use { input ->
            val output = java.io.ByteArrayOutputStream()
            val buffer = ByteArray(8 * 1024)
            var total = 0
            while (true) {
                val read = input.read(buffer)
                if (read < 0) break
                total += read
                if (total > limit) return null
                output.write(buffer, 0, read)
            }
            return output.toByteArray()
        }
        return null
    }

    private fun restartCore() {
        stopService(Intent(this, McsService::class.java))
        CoreServiceStarter.start(this)
    }

    @Composable
    private fun CoreScreen() {
        LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
            batteryExempt = isIgnoringBatteryOptimizations()
        }

        HualoPage(title = "Hualo Core", logoRole = HualoRole.CORE, statusText = "Active") {
            Box(
                Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(22.dp))
            ) {
                Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            Modifier
                                .size(52.dp)
                                .background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(16.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Outlined.CheckCircle,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                        Column {
                            Text("Core is active", style = MaterialTheme.typography.headlineMedium)
                            HualoCaption("Runs as a normal user app, without root or system modification.")
                        }
                    }
                    HualoCaption("Hualo Core $versionLabel")
                }
            }

            HualoSectionTitle("System checks")
            HualoGroup {
                HualoRow(
                    icon = Icons.Outlined.CloudQueue,
                    title = "Cloud Messaging",
                    trailingContent = { HualoStatusPill("Active") }
                )
                HualoDivider()
                HualoRow(
                    icon = Icons.Outlined.Security,
                    title = "Device registration",
                    trailingContent = { HualoStatusPill("Active") }
                )
                HualoDivider()
                HualoRow(
                    icon = Icons.Outlined.BatteryChargingFull,
                    title = "Battery optimization",
                    trailingContent = {
                        HualoStatusPill(
                            if (batteryExempt) "Exempt" else "Needs attention",
                            if (batteryExempt) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.tertiary
                        )
                    }
                )
            }

            HualoPrimaryButton("Disable battery optimization") { requestBatteryExemption() }
            HualoTonalButton("App settings and auto-start") { openAppSettings() }
            HualoTonalButton("Start cloud messaging") {
                CoreServiceStarter.start(this@CoreSetupActivity)
                toast("Cloud messaging service started")
            }

            HualoSectionTitle("Identity backup")
            HualoCaption("Back up the check-in identity before uninstalling.")
            HualoGroup {
                HualoRow(
                    icon = Icons.Outlined.Upload,
                    title = "Export identity",
                    onClick = { createBackup.launch("hualo-identity.huid") }
                )
                HualoDivider()
                HualoRow(
                    icon = Icons.Outlined.Download,
                    title = "Import identity",
                    onClick = { openBackup.launch(arrayOf("application/octet-stream", "*/*")) }
                )
            }
        }
    }

    private fun requestBatteryExemption() {
        val powerManager = getSystemService(PowerManager::class.java)
        if (powerManager?.isIgnoringBatteryOptimizations(packageName) == true) {
            toast("Battery optimization is already disabled")
            return
        }
        try {
            startActivity(
                Intent(
                    Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                    Uri.parse("package:$packageName")
                )
            )
        } catch (error: Exception) {
            toast("Open battery settings manually: ${error.message}")
        }
    }

    private fun openAppSettings() {
        startActivity(
            Intent(
                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.parse("package:$packageName")
            )
        )
    }

    private fun isIgnoringBatteryOptimizations(): Boolean =
        getSystemService(PowerManager::class.java)
            ?.isIgnoringBatteryOptimizations(packageName) == true

    private fun toast(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }

    private sealed interface BackupDialog {
        data class Export(val uri: Uri) : BackupDialog
        data class Import(val uri: Uri) : BackupDialog
    }
}
