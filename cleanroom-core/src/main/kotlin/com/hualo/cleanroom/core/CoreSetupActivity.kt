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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.hualo.ui.HualoCaption
import com.hualo.ui.HualoExpressiveTheme
import com.hualo.ui.HualoField
import com.hualo.ui.HualoPrimaryButton
import com.hualo.ui.HualoScreen
import com.hualo.ui.HualoSectionCard
import com.hualo.ui.HualoTonalButton

class CoreSetupActivity : ComponentActivity() {
    private var batteryExempt by mutableStateOf(false)
    private var backupDialog by mutableStateOf<BackupDialog?>(null)
    private var passphrase by mutableStateOf("")
    private var pendingImport by mutableStateOf<CheckinIdentity?>(null)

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
            val bytes = contentResolver.openInputStream(uri)?.use { it.readBytes() }
                ?: error("could not open backup")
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

    private fun restartCore() {
        stopService(Intent(this, McsService::class.java))
        CoreServiceStarter.start(this)
    }

    @Composable
    private fun CoreScreen() {
        LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
            batteryExempt = isIgnoringBatteryOptimizations()
        }

        HualoScreen(
            title = "Hualo Core",
            subtitle = "FCM core"
        ) {
            HualoSectionCard("Status") {
                Text(
                    "The core runs as a normal user app. No root or system modification is required.",
                    style = MaterialTheme.typography.bodyLarge
                )
                HualoCaption(
                    if (batteryExempt) {
                        "Battery optimization: exempt"
                    } else {
                        "Battery optimization: active (can interrupt push)"
                    }
                )
                HualoCaption(
                    if (batteryExempt) {
                        "Push delivery can survive Doze when the device is idle."
                    } else {
                        "Exempt the core to keep the MCS connection alive in Doze."
                    }
                )
            }

            HualoSectionCard("Actions") {
                HualoPrimaryButton("Disable battery optimization") { requestBatteryExemption() }
                HualoTonalButton("App settings and auto-start") { openAppSettings() }
                HualoTonalButton("Start cloud messaging") {
                    CoreServiceStarter.start(this@CoreSetupActivity)
                    toast("Cloud messaging service started")
                }
            }

            HualoSectionCard("Identity backup") {
                HualoCaption(
                    "Export the server-issued check-in identity before uninstalling or changing " +
                        "the signing key. The backup is encrypted with your passphrase."
                )
                HualoTonalButton("Export identity") { createBackup.launch("hualo-identity.huid") }
                HualoTonalButton("Import identity") {
                    openBackup.launch(arrayOf("application/octet-stream", "*/*"))
                }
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
