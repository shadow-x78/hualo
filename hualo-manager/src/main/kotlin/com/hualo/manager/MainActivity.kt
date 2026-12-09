package com.hualo.manager

import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import com.hualo.ui.HualoAppRow
import com.hualo.ui.HualoCaption
import com.hualo.ui.HualoCard
import com.hualo.ui.HualoChip
import com.hualo.ui.HualoChipKind
import com.hualo.ui.HualoChipState
import com.hualo.ui.HualoDivider
import com.hualo.ui.HualoExpressiveTheme
import com.hualo.ui.HualoFootnote
import com.hualo.ui.HualoPage
import com.hualo.ui.HualoPrimaryButton
import com.hualo.ui.HualoRole
import com.hualo.ui.HualoRow
import com.hualo.ui.HualoSection
import com.hualo.ui.HualoStepRow
import com.hualo.ui.HualoText
import com.hualo.ui.HualoTonalButton
import com.hualo.ui.LocalHualoColors
import com.hualo.ui.hualoRoleForPackage

class MainActivity : ComponentActivity() {
    private var apps by mutableStateOf<List<ManagedApp>>(emptyList())
    private var gmsFree by mutableStateOf(false)
    private var storeFree by mutableStateOf(false)
    private var gmsOwner by mutableStateOf<String?>(null)
    private var storeOwner by mutableStateOf<String?>(null)
    private var release by mutableStateOf<ReleaseInfo?>(null)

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

        HualoPage(
            title = "Hualo Manager",
            logoRole = HualoRole.MANAGER,
            chip = HualoChipState(HualoChipKind.Success, "Installed")
        ) {
            ReleaseHero()
            release?.let { ReleaseTargets(it) }

            HualoSection("Compatibility names") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    HualoCaption(
                        "The compatibility package names are available for Hualo.",
                        modifier = Modifier.width(340.dp).height(40.dp)
                    )
                    HualoCard {
                        HualoRow(
                            title = "Google package name",
                            height = 44.dp,
                            trailing = {
                                HualoChip(
                                    if (gmsFree) HualoChipKind.Success else HualoChipKind.Warning,
                                    if (gmsFree) "Available" else "Occupied"
                                )
                            }
                        )
                        HualoDivider()
                        HualoRow(
                            title = "Play Store package name",
                            height = 44.dp,
                            trailing = {
                                HualoChip(
                                    if (storeFree) HualoChipKind.Success else HualoChipKind.Warning,
                                    if (storeFree) "Available" else "Occupied"
                                )
                            }
                        )
                    }
                }
            }

            HualoSection("Apps") {
                HualoCard {
                    val visible = apps.filter { it.packageName != PACKAGE_STORE }
                    visible.forEachIndexed { index, app ->
                        if (index > 0) HualoDivider()
                        HualoAppRow(
                            role = hualoRoleForPackage(app.packageName) ?: HualoRole.BRIDGE,
                            name = app.name,
                            packageName = app.packageName,
                            version = if (app.installed) app.versionName ?: "?" else "Not installed"
                        ) {
                            if (app.installed) {
                                runCatching {
                                    startActivity(packageManager.getLaunchIntentForPackage(app.packageName))
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    @Composable
    private fun ReleaseHero() {
        val colors = LocalHualoColors.current
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(160.dp)
                .background(colors.card, RoundedCornerShape(20.dp))
                .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 14.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Latest release",
                    style = HualoText.hero,
                    color = colors.onSurface,
                    modifier = Modifier.height(30.dp)
                )
                Text(
                    "Check the latest signed release before installing or updating.",
                    style = HualoText.body,
                    color = colors.onSurfaceVariant,
                    modifier = Modifier.height(40.dp)
                )
                HualoPrimaryButton("Check latest release") { checkRelease() }
            }
        }
    }

    @Composable
    private fun ReleaseTargets(info: ReleaseInfo) {
        HualoSection("Release ${info.tag}") {
            HualoCard {
                ManagedTargets.all.forEachIndexed { index, target ->
                    if (index > 0) HualoDivider()
                    HualoRow(
                        title = target.label,
                        subtitle = target.packageName,
                        onClick = { installTarget(target) }
                    )
                }
            }
        }
    }

    @Composable
    private fun MigrationScreen() {
        val colors = LocalHualoColors.current
        HualoPage(
            title = "Hualo Manager",
            logoRole = HualoRole.MANAGER,
            chip = HualoChipState(HualoChipKind.Warning, "Action needed")
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(180.dp)
                    .background(colors.warningContainer, RoundedCornerShape(20.dp))
                    .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 18.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(
                        painter = painterResource(com.hualo.ui.R.drawable.ic_hualo_warning),
                        contentDescription = null,
                        tint = colors.warningDot,
                        modifier = Modifier.size(40.dp)
                    )
                    Text(
                        "Migration required",
                        style = HualoText.hero,
                        color = colors.warningLabel,
                        modifier = Modifier.height(30.dp)
                    )
                    Text(
                        "A debug-signed or missing Hualo Core cannot be updated in place. Export the identity, uninstall the old Core, then install the signed release.",
                        style = HualoText.body,
                        color = colors.warningLabel.copy(alpha = 0.8f),
                        modifier = Modifier.height(60.dp)
                    )
                }
            }

            HualoSection("Steps") {
                HualoCard {
                    HualoStepRow(1, "Export identity") { openCoreSetup() }
                    HualoDivider()
                    HualoStepRow(2, "Uninstall old Core") {
                        startSafely(Intent(Intent.ACTION_DELETE, Uri.parse("package:$PACKAGE_GMS")))
                    }
                    HualoDivider()
                    HualoStepRow(3, "Install signed Core") {
                        installTarget(ManagedTargets.all.first { it.packageName == PACKAGE_GMS })
                    }
                    HualoDivider()
                    HualoStepRow(4, "Import identity") { openHualo() }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                HualoPrimaryButton("Open Core setup") { openCoreSetup() }
                HualoTonalButton("Install signed Core") {
                    installTarget(ManagedTargets.all.first { it.packageName == PACKAGE_GMS })
                }
            }

            HualoFootnote("This state appears only when the installed Hualo Core is not release-signed.")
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
    }

    private fun checkRelease() {
        Thread({
            val info = try {
                val text = Remote.text("https://api.github.com/repos/shadow-x78/hualo/releases/latest")
                ReleaseParser.parse(text)
            } catch (error: Exception) {
                null
            }
            runOnUiThread {
                release = if (info != null && VersionTag.isNewer(info.tag, BuildConfig.VERSION_NAME)) info else null
                val message = when {
                    info == null -> "Could not read the latest release"
                    release == null -> "Hualo is up to date (${BuildConfig.VERSION_NAME})"
                    else -> "Update available: ${info.tag}"
                }
                toast(message)
            }
        }, "hualo-release-check").start()
    }

    private fun installTarget(target: ManagedTarget) {
        if (!packageManager.canRequestPackageInstalls()) {
            toast("Allow install unknown apps for Hualo Manager, then retry.")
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
        val info = release ?: run {
            toast("Check the latest release first")
            return
        }
        val asset = info.asset(target.assetName) ?: run {
            toast("${target.label} is not in this release")
            return
        }
        val checksumUrl = asset.checksumUrl ?: run {
            toast("Missing checksum for ${target.label}")
            return
        }
        toast("Downloading ${target.label}...")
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
                runOnUiThread { toast("${target.label} sent to the system installer") }
            } catch (error: Exception) {
                runOnUiThread { toast("${target.label} failed: ${error.message}") }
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
