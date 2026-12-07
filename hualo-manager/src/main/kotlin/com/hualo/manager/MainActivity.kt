package com.hualo.manager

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
import android.widget.Toast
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
import androidx.compose.ui.unit.dp
import com.hualo.ui.HualoCaption
import com.hualo.ui.HualoExpressiveTheme
import com.hualo.ui.HualoPrimaryButton
import com.hualo.ui.HualoScreen
import com.hualo.ui.HualoSectionCard
import com.hualo.ui.HualoTonalButton

class MainActivity : ComponentActivity() {
    private var apps by mutableStateOf<List<ManagedApp>>(emptyList())
    private var diagnostics by mutableStateOf("")
    private var gmsFree by mutableStateOf(false)
    private var storeFree by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            HualoExpressiveTheme {
                ManagerScreen()
            }
        }
    }

    override fun onResume() {
        super.onResume()
        refresh()
    }

    @Composable
    private fun ManagerScreen() {
        HualoScreen(
            title = "Hualo Manager",
            subtitle = "${Build.MANUFACTURER} ${Build.MODEL} · Android ${Build.VERSION.RELEASE}"
        ) {
            HualoSectionCard("Device check") {
                HualoCaption(
                    if (gmsFree && storeFree) {
                        "The compatibility package names are free on this device."
                    } else {
                        "A Google-signed GMS or Play Store package already owns a compatibility name. Hualo cannot be installed here."
                    }
                )
                StatusLine("Google package name", gmsFree)
                StatusLine("Play Store package name", storeFree)
            }

            HualoSectionCard("Applications") {
                apps.forEach { app ->
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(app.name, style = MaterialTheme.typography.titleMedium)
                        HualoCaption(app.packageName)
                        HualoCaption(
                            if (app.installed) {
                                "Installed ${app.versionName ?: "?"} (${app.versionCode}) · signer ${app.signer ?: "?"}"
                            } else {
                                "Not installed"
                            }
                        )
                    }
                }
            }

            HualoSectionCard("Actions") {
                HualoPrimaryButton("Open signed releases") { openReleases() }
                HualoTonalButton("Open Hualo Core setup") { openCoreSetup() }
                HualoTonalButton("Open Hualo") { openHualo() }
                HualoTonalButton("Battery optimization settings") { openBatterySettings() }
            }

            HualoSectionCard("Diagnostics") {
                SelectionContainer {
                    Text(
                        diagnostics,
                        style = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                HualoTonalButton("Copy diagnostics") { copyDiagnostics() }
            }
        }
    }

    @Composable
    private fun StatusLine(label: String, ok: Boolean) {
        Text(
            "$label: ${if (ok) "available" else "occupied"}",
            style = MaterialTheme.typography.bodyMedium,
            color = if (ok) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
        )
    }

    private fun refresh() {
        gmsFree = !isInstalled(PACKAGE_GMS)
        storeFree = !isInstalled(PACKAGE_STORE)
        apps = listOf(
            inspect("Hualo", PACKAGE_HUALO),
            inspect("Hualo Core", PACKAGE_GMS),
            inspect("Hualo Store", PACKAGE_STORE),
            inspect("Hualo Relay", PACKAGE_RELAY),
            inspect("Hualo Manager", packageName)
        )
        diagnostics = buildString {
            appendLine("Hualo Manager ${BuildConfig.VERSION_NAME}")
            appendLine("Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})")
            appendLine("GMS package free: $gmsFree")
            appendLine("Store package free: $storeFree")
            apps.forEach {
                appendLine("${it.name}: ${if (it.installed) "${it.versionName}/${it.versionCode}" else "missing"}")
            }
        }
    }

    private fun inspect(name: String, packageName: String): ManagedApp {
        return try {
            @Suppress("DEPRECATION")
            val info = packageManager.getPackageInfo(
                packageName,
                PackageManager.GET_SIGNING_CERTIFICATES
            )
            val signer = info.signingInfo?.apkContentsSigners?.firstOrNull()?.toByteArray()
                ?.let { java.security.MessageDigest.getInstance("SHA-256").digest(it) }
                ?.joinToString("") { "%02x".format(it) }
                ?.take(16)
            ManagedApp(
                name = name,
                packageName = packageName,
                installed = true,
                versionName = info.versionName,
                versionCode = info.longVersionCode,
                signer = signer
            )
        } catch (_: PackageManager.NameNotFoundException) {
            ManagedApp(name, packageName, false, null, 0, null)
        }
    }

    private fun isInstalled(packageName: String): Boolean = try {
        packageManager.getPackageInfo(packageName, 0)
        true
    } catch (_: PackageManager.NameNotFoundException) {
        false
    }

    private fun openReleases() {
        startSafely(Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/shadow-x78/hualo/releases")))
    }

    private fun openCoreSetup() {
        startSafely(
            Intent().setComponent(
                ComponentName(PACKAGE_GMS, "com.hualo.cleanroom.core.CoreSetupActivity")
            )
        )
    }

    private fun openHualo() {
        startSafely(Intent().setComponent(ComponentName(PACKAGE_HUALO, "com.hualo.control.MainActivity")))
    }

    private fun openBatterySettings() {
        startSafely(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
    }

    private fun copyDiagnostics() {
        val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText("Hualo diagnostics", diagnostics))
        toast("Copied")
    }

    private fun startSafely(intent: Intent): Boolean = try {
        startActivity(intent)
        true
    } catch (_: ActivityNotFoundException) {
        toast("Not installed")
        false
    }

    private fun toast(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }

    private data class ManagedApp(
        val name: String,
        val packageName: String,
        val installed: Boolean,
        val versionName: String?,
        val versionCode: Long,
        val signer: String?
    )

    private companion object {
        const val PACKAGE_GMS = "com.google.android.gms"
        const val PACKAGE_STORE = "com.android.vending"
        const val PACKAGE_HUALO = "com.hualo.core"
        const val PACKAGE_RELAY = "com.hualo.relaysender"
    }
}
