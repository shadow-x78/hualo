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
import com.hualo.ui.HualoSwitchRow
import com.hualo.ui.HualoTonalButton

class MainActivity : ComponentActivity() {
    private var apps by mutableStateOf<List<ManagedApp>>(emptyList())
    private var diagnostics by mutableStateOf("")
    private var gmsFree by mutableStateOf(false)
    private var storeFree by mutableStateOf(false)
    private var gmsOwner by mutableStateOf<String?>(null)
    private var storeOwner by mutableStateOf<String?>(null)
    private var release by mutableStateOf<ReleaseInfo?>(null)
    private var releaseStatus by mutableStateOf("")
    private var installStatus by mutableStateOf("")
    private var identityMarked by mutableStateOf(false)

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
                        "The compatibility package names are available for Hualo."
                    } else {
                        "A foreign GMS or Play Store package occupies a compatibility name. Hualo cannot replace it without uninstalling that package."
                    }
                )
                StatusLine("Google package name", gmsFree, gmsOwner)
                StatusLine("Play Store package name", storeFree, storeOwner)
            }

            HualoSectionCard("Signed releases") {
                HualoCaption(
                    if (release == null) {
                        "Check the latest signed release before installing or updating."
                    } else {
                        "Latest release: ${release?.tag}"
                    }
                )
                HualoPrimaryButton("Check latest release") { checkRelease() }
                if (release != null) {
                    ManagedTargets.all.forEach { target ->
                        HualoTonalButton("Install or update ${target.label}") {
                            installTarget(target)
                        }
                    }
                }
                if (releaseStatus.isNotBlank()) HualoCaption(releaseStatus)
                if (installStatus.isNotBlank()) HualoCaption(installStatus)
            }

            if (apps.none { it.packageName == PACKAGE_GMS && it.signer == ApkVerifier.RELEASE_CERT_SHA256 }) {
                HualoSectionCard("Migration or first install") {
                    HualoCaption(
                        "A debug-signed or missing Hualo Core cannot be updated in place. Export the " +
                            "encrypted identity first, uninstall the old Core, install the signed release, " +
                            "then import the identity."
                    )
                    HualoTonalButton("Open Core setup and export identity") { openCoreSetup() }
                    HualoSwitchRow(
                        title = "Identity exported",
                        subtitle = "Required before uninstalling Hualo Core",
                        checked = identityMarked,
                        onCheckedChange = { identityMarked = it }
                    )
                    HualoTonalButton("Uninstall old Hualo Core", identityMarked) {
                        startSafely(Intent(Intent.ACTION_DELETE, Uri.parse("package:$PACKAGE_GMS")))
                    }
                    HualoTonalButton("Install signed Hualo Core", release != null) {
                        installTarget(ManagedTargets.all.first { it.packageName == PACKAGE_GMS })
                    }
                }
            }

            HualoSectionCard("Relay") {
                HualoCaption(
                    "Relay is optional and needs a second device with real Google services. " +
                        "Hualo Relay sends notifications to this phone; pairing stays in the Relay app."
                )
                HualoTonalButton("Open Hualo Relay") {
                    startSafely(
                        Intent().setComponent(
                            ComponentName(PACKAGE_RELAY, "com.hualo.relaysender.MainActivity")
                        )
                    )
                }
                HualoTonalButton("Install or update Hualo Relay") {
                    installTarget(ManagedTargets.all.first { it.packageName == PACKAGE_RELAY })
                }
            }

            HualoSectionCard("Applications") {
                apps.forEach { app ->
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(app.name, style = MaterialTheme.typography.titleMedium)
                        HualoCaption(app.packageName)
                        HualoCaption(
                            if (app.installed) {
                                "Installed ${app.versionName ?: "?"} (${app.versionCode}) · signer ${app.signer?.take(16) ?: "?"}"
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
    private fun StatusLine(label: String, ok: Boolean, owner: String?) {
        Text(
            "$label: ${if (ok) "available${if (owner != null) " ($owner installed)" else ""}" else "occupied"}${
                if (!ok && owner != null) " by another signer" else ""
            }",
            style = MaterialTheme.typography.bodyMedium,
            color = if (ok) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
        )
    }

    private fun refresh() {
        val coreInfo = inspect("Hualo Core", PACKAGE_GMS)
        val storeInfo = inspect("Hualo Store", PACKAGE_STORE)
        gmsOwner = if (coreInfo.installed && coreInfo.signer == ApkVerifier.RELEASE_CERT_SHA256) "Hualo Core" else null
        storeOwner = if (storeInfo.installed && storeInfo.signer == ApkVerifier.RELEASE_CERT_SHA256) "Hualo Store" else null
        gmsFree = !coreInfo.installed || gmsOwner != null
        storeFree = !storeInfo.installed || storeOwner != null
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
            appendLine("Recent registrations:")
            val uri = Uri.parse("content://com.google.android.gms.hualo.diagnostics")
            val rows = runCatching {
                contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                    buildList {
                        while (cursor.moveToNext()) {
                            add("${cursor.getString(0)} ${cursor.getString(1)}")
                        }
                    }
                }.orEmpty()
            }.getOrElse { listOf("unavailable: ${it.javaClass.simpleName}") }
            if (rows.isEmpty()) appendLine("none") else rows.takeLast(8).forEach { appendLine(it) }
            apps.forEach {
                appendLine("${it.name}: ${if (it.installed) "${it.versionName}/${it.versionCode}" else "missing"}")
            }
        }
    }

    private fun checkRelease() {
        releaseStatus = "Checking..."
        Thread({
            val info = try {
                val text = Remote.text("https://api.github.com/repos/shadow-x78/hualo/releases/latest")
                ReleaseParser.parse(text)
            } catch (error: Exception) {
                null
            }
            runOnUiThread {
                release = info
                releaseStatus = if (info == null) "Could not read the latest release" else "Release verified list loaded"
            }
        }, "hualo-release-check").start()
    }

    private fun installTarget(target: ManagedTarget) {
        if (!packageManager.canRequestPackageInstalls()) {
            installStatus = "Allow install unknown apps for Hualo Manager, then retry."
            runCatching {
                startActivity(
                    Intent(
                        Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                        Uri.parse("package:$packageName")
                    )
                )
            }
            return
        }
        val info = release ?: return
        val asset = info.asset(target.assetName) ?: run {
            installStatus = "${target.label} is not in this release"
            return
        }
        val checksumUrl = asset.checksumUrl ?: run {
            installStatus = "Missing checksum for ${target.label}"
            return
        }
        installStatus = "Downloading ${target.label}..."
        Thread({
            try {
                val apkBytes = Remote.bytes(asset.url)
                val checksum = Remote.text(checksumUrl).trim().substringBefore(' ')
                val file = java.io.File(cacheDir, target.assetName)
                file.writeBytes(apkBytes)
                val verified = ApkVerifier.verify(this, file.absolutePath, checksum)
                require(verified.packageName == target.packageName) { "package mismatch" }
                Installer.install(this, verified)
                runOnUiThread { installStatus = "${target.label} sent to the system installer" }
            } catch (error: Exception) {
                runOnUiThread { installStatus = "${target.label} failed: ${error.message}" }
            }
        }, "hualo-install").start()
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
