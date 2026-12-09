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
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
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
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.hualo.ui.HualoCaption
import com.hualo.ui.HualoCard
import com.hualo.ui.HualoChipKind
import com.hualo.ui.HualoChipState
import com.hualo.ui.HualoDivider
import com.hualo.ui.HualoDialog
import com.hualo.ui.HualoExpressiveTheme
import com.hualo.ui.HualoField
import com.hualo.ui.HualoLogo
import com.hualo.ui.HualoPage
import com.hualo.ui.HualoPrimaryButton
import com.hualo.ui.HualoRole
import com.hualo.ui.HualoRow
import com.hualo.ui.HualoSection
import com.hualo.ui.HualoText
import com.hualo.ui.HualoTonalButton
import com.hualo.ui.LocalHualoColors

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
            val info = packageManager.getPackageInfo(packageName, 0)
            "${info.versionName.orEmpty()} (${info.longVersionCode})"
        }.getOrDefault("")

        setContent {
            HualoExpressiveTheme {
                CoreScreen()
                backupDialog?.let { dialog ->
                    BackupDialogContent(dialog)
                }
                pendingImport?.let { identity ->
                    HualoDialog(
                        onDismissRequest = { pendingImport = null },
                        title = "Replace check-in identity?",
                        body = "An identity already exists. Importing this backup replaces it and " +
                            "restarts push registration for every app.",
                        confirmLabel = "Replace",
                        onConfirm = {
                            CoreStore(this).save(identity)
                            pendingImport = null
                            restartCore()
                            toast("Identity imported")
                        }
                    )
                }
            }
        }
    }

    @Composable
    private fun BackupDialogContent(dialog: BackupDialog) {
        val exporting = dialog is BackupDialog.Export
        HualoDialog(
            onDismissRequest = {
                backupDialog = null
                passphrase = ""
            },
            title = if (exporting) "Export check-in identity" else "Import check-in identity",
            body = if (exporting) {
                "Choose a passphrase of at least 8 characters. The file contains the " +
                    "server-issued check-in identity; keep it private."
            } else {
                "Enter the passphrase used when the backup was created."
            },
            confirmLabel = if (exporting) "Export" else "Import",
            onConfirm = {
                if (passphrase.length < 8) {
                    toast("Passphrase must be at least 8 characters")
                } else {
                    when (dialog) {
                        is BackupDialog.Export -> exportIdentity(dialog.uri)
                        is BackupDialog.Import -> importIdentity(dialog.uri)
                    }
                }
            }
        ) {
            HualoField(
                value = passphrase,
                label = "Passphrase",
                onValueChange = { passphrase = it },
                modifier = Modifier.width(272.dp),
                secret = true,
                labelBackground = LocalHualoColors.current.dialog
            )
        }
    }

    private fun exportIdentity(uri: Uri) {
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

    private fun importIdentity(uri: Uri) {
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

    private fun readBounded(uri: Uri): ByteArray? {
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
        val colors = LocalHualoColors.current

        HualoPage(
            title = "Hualo Core",
            logoRole = HualoRole.CORE,
            chip = HualoChipState(HualoChipKind.Success, "Active")
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(124.dp)
                    .background(colors.card, RoundedCornerShape(20.dp))
                    .padding(start = 16.dp, end = 16.dp, top = 16.dp),
                contentAlignment = Alignment.TopStart
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            Modifier
                                .size(36.dp)
                                .background(colors.successContainer, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                painter = painterResource(com.hualo.ui.R.drawable.ic_hualo_check),
                                contentDescription = null,
                                tint = colors.primary,
                                modifier = Modifier.size(width = 14.dp, height = 10.414.dp)
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Text(
                        "Core is active",
                        style = HualoText.hero,
                        color = colors.onSurface,
                        modifier = Modifier.height(30.dp)
                    )
                    }
                    Text(
                        "Runs as a normal user app, without root or system modification.",
                        style = HualoText.body,
                        color = colors.onSurfaceVariant,
                        modifier = Modifier.height(40.dp)
                    )
                    Text(
                        "Hualo Core $versionLabel",
                        style = HualoText.mono,
                        color = colors.onSurfaceVariant,
                        modifier = Modifier.height(16.dp)
                    )
                }
            }

            HualoSection("System checks") {
                HualoCard {
                    HualoRow(
                        title = "Cloud Messaging",
                        icon = painterResource(com.hualo.ui.R.drawable.ic_hualo_cloud),
                        iconSize = 18.dp,
                        height = 44.dp,
                        trailing = { com.hualo.ui.HualoChip(HualoChipKind.Success, "Active") }
                    )
                    HualoDivider()
                    HualoRow(
                        title = "Device registration",
                        icon = painterResource(com.hualo.ui.R.drawable.ic_hualo_shield),
                        iconSize = 18.dp,
                        height = 44.dp,
                        trailing = { com.hualo.ui.HualoChip(HualoChipKind.Success, "Active") }
                    )
                    HualoDivider()
                    HualoRow(
                        title = "Battery optimization",
                        icon = painterResource(com.hualo.ui.R.drawable.ic_hualo_battery),
                        iconSize = 18.dp,
                        height = 44.dp,
                        trailing = {
                            com.hualo.ui.HualoChip(
                                if (batteryExempt) HualoChipKind.Success else HualoChipKind.Warning,
                                if (batteryExempt) "Doze exempt" else "Needs attention"
                            )
                        }
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                HualoPrimaryButton("Disable battery optimization") { requestBatteryExemption() }
                HualoTonalButton("App settings and auto-start") { openAppSettings() }
            }

            HualoSection("Identity backup") {
                HualoCaption(
                    "Back up the check-in identity before uninstalling.",
                    modifier = Modifier.height(20.dp)
                )
                HualoCard {
                    HualoRow(
                        title = "Export identity",
                        icon = painterResource(com.hualo.ui.R.drawable.ic_hualo_upload),
                        height = 44.dp,
                        onClick = { createBackup.launch("hualo-identity.huid") }
                    )
                    HualoDivider()
                    HualoRow(
                        title = "Import identity",
                        icon = painterResource(com.hualo.ui.R.drawable.ic_hualo_download),
                        height = 44.dp,
                        onClick = { openBackup.launch(arrayOf("application/octet-stream", "*/*")) }
                    )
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
