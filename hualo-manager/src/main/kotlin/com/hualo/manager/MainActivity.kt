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
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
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
        val migration = apps.none {
            it.packageName == PACKAGE_GMS && it.signer == ApkVerifier.RELEASE_CERT_SHA256
        }
        if (migration) {
            MigrationScreen()
            return
        }

        HualoPage(title = "Hualo Manager", logoRole = HualoRole.MANAGER, statusText = "Installed") {
            Box(
                Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(22.dp))
            ) {
                Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            Icons.Outlined.SystemUpdate,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                        Text("Latest release", style = MaterialTheme.typography.headlineMedium)
                    }
                    HualoCaption(
                        if (release == null) {
                            "Check the latest signed release before installing or updating."
                        } else {
                            "Latest scheduled release: ${release?.tag}"
                        }
                    )
                    HualoPrimaryButton("Check latest release") { checkRelease() }
                    if (releaseStatus.isNotBlank()) HualoCaption(releaseStatus)
                    if (installStatus.isNotBlank()) HualoCaption(installStatus)
                }
            }

            if (release != null) {
                HualoGroup {
                    ManagedTargets.all.forEachIndexed { index, target ->
                        if (index > 0) HualoDivider()
                        HualoRow(
                            title = target.label,
                            subtitle = target.packageName,
                            trailing = "Install",
                            onClick = { installTarget(target) }
                        )
                    }
                }
            }

            HualoSectionTitle("Compatibility names")
            HualoGroup {
                HualoRow(
                    title = "Google package name",
                    subtitle = if (gmsOwner != null) "$gmsOwner installed" else null,
                    trailingContent = {
                        HualoStatusPill(
                            if (gmsFree) "Available" else "Occupied",
                            if (gmsFree) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.error
                        )
                    }
                )
                HualoDivider()
                HualoRow(
                    title = "Play Store package name",
                    subtitle = if (storeOwner != null) "$storeOwner installed" else null,
                    trailingContent = {
                        HualoStatusPill(
                            if (storeFree) "Available" else "Occupied",
                            if (storeFree) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.error
                        )
                    }
                )
            }

            HualoSectionTitle("Apps")
            HualoGroup {
                apps.forEachIndexed { index, app ->
                    if (index > 0) HualoDivider()
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                runCatching { startActivity(packageManager.getLaunchIntentForPackage(app.packageName)) }
                            }
                            .padding(horizontal = 18.dp, vertical = 12.dp),
                        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Box(
                            Modifier
                                .size(40.dp)
                                .background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(12.dp)),
                            contentAlignment = androidx.compose.ui.Alignment.Center
                                ) { HualoLogo(roleFor(app.packageName), 26.dp) }
                        Column(Modifier.weight(1f)) {
                            Text(app.name, style = MaterialTheme.typography.bodyLarge)
                            HualoCaption(app.packageName)
                        }
                        Text(
                            if (app.installed) app.versionName ?: "?" else "Not installed",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }

    private fun roleFor(packageName: String): HualoRole = when (packageName) {
        PACKAGE_GMS -> HualoRole.CORE
        PACKAGE_STORE -> HualoRole.STORE
        PACKAGE_RELAY -> HualoRole.RELAY
        packageName -> HualoRole.MANAGER
        else -> HualoRole.BRIDGE
    }

    @Composable
    private fun MigrationScreen() {
        HualoPage(
            title = "Hualo Manager",
            logoRole = HualoRole.MANAGER,
            statusText = "Action needed",
            statusColor = MaterialTheme.colorScheme.tertiary
        ) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF3B2E12), RoundedCornerShape(22.dp))
            ) {
                Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon(
                        Icons.Outlined.WarningAmber,
                        contentDescription = null,
                        tint = Color(0xFFF2C14E),
                        modifier = Modifier.size(26.dp)
                    )
                    Text(
                        "Migration required",
                        style = MaterialTheme.typography.headlineMedium,
                        color = Color(0xFFF7D589)
                    )
                    Text(
                        "A debug-signed or missing Hualo Core cannot be updated in place. Export the identity, uninstall the old Core, then install the signed release.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xFFF7D589).copy(alpha = 0.8f)
                    )
                }
            }

            HualoSectionTitle("Steps")
            HualoGroup {
                StepRow(1, "Export identity")
                HualoDivider()
                StepRow(2, "Uninstall old Hualo Core")
                HualoDivider()
                StepRow(3, "Install signed Hualo Core")
                HualoDivider()
                StepRow(4, "Import identity")
            }
            HualoSwitchRow(
                title = "Identity exported",
                subtitle = "Required before uninstalling Hualo Core",
                checked = identityMarked,
                onCheckedChange = { identityMarked = it }
            )
            HualoPrimaryButton("Open Core setup") { openCoreSetup() }
            HualoTonalButton("Uninstall old Hualo Core", identityMarked) {
                startSafely(Intent(Intent.ACTION_DELETE, Uri.parse("package:$PACKAGE_GMS")))
            }
            HualoTonalButton("Install signed Hualo Core", release != null) {
                installTarget(ManagedTargets.all.first { it.packageName == PACKAGE_GMS })
            }
            HualoCaption("This state appears only when the installed Hualo Core is not release-signed.")
        }
    }

    @Composable
    private fun StepRow(number: Int, label: String) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 12.dp),
            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                Modifier
                    .size(24.dp)
                    .background(MaterialTheme.colorScheme.primaryContainer, CircleShape),
                contentAlignment = androidx.compose.ui.Alignment.Center
            ) {
                Text("$number", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelMedium)
            }
            Text(label, style = MaterialTheme.typography.bodyLarge)
        }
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
                release = if (info != null && VersionTag.isNewer(info.tag, BuildConfig.VERSION_NAME)) info else null
                releaseStatus = when {
                    info == null -> "Could not read the latest release"
                    release == null -> "Hualo is up to date (${BuildConfig.VERSION_NAME})"
                    else -> "Update available: ${info.tag}"
                }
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
                val installedCode = runCatching {
                    packageManager.getPackageInfo(target.packageName, 0).longVersionCode
                }.getOrNull()
                if (installedCode != null) {
                    require(verified.versionCode >= installedCode) {
                        "downgrade refused (${verified.versionCode} < $installedCode)"
                    }
                }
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
