package dev.hualo.control

import android.Manifest
import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.text.InputType
import android.view.Gravity
import android.widget.Button
import android.widget.CompoundButton
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast
import dev.hualo.contracts.Capability
import dev.hualo.contracts.CapabilityIds
import dev.hualo.contracts.CapabilityStatus
import dev.hualo.contracts.DispatchOutcome
import dev.hualo.contracts.packages.AllowlistChange
import dev.hualo.contracts.packages.AndroidPackages
import dev.hualo.gmscore.GmsCoreMode
import dev.hualo.gmscore.GmsCoreRuntime
import dev.hualo.transport.fcm.CapabilityProbe
import dev.hualo.transport.fcm.Diagnostics
import dev.hualo.transport.fcm.FcmBroadcastContract
import dev.hualo.transport.fcm.FcmTransport
import dev.hualo.transport.hms.HmsAdapterRegistry

class MainActivity : Activity() {

    private val ui by lazy { UiKit(this) }
    private val transport: FcmTransport by lazy { HualoApp.transport }
    private val probe: CapabilityProbe by lazy { HualoApp.probe }
    private val hmsRegistry: HmsAdapterRegistry by lazy { HualoApp.hmsRegistry }

    private lateinit var deviceLine: TextView
    private lateinit var relaySwitch: Switch
    private lateinit var relayInfo: TextView
    private val relaySettings by lazy { RelaySettings(this) }
    private lateinit var coreStatusView: TextView
    private lateinit var coreDetailView: TextView
    private lateinit var microgSettingsButton: Button
    private lateinit var cloudMessagingButton: Button
    private lateinit var microgInfoButton: Button
    private lateinit var delegatedCard: LinearLayout
    private lateinit var transportCard: LinearLayout
    private lateinit var allowlistCard: LinearLayout
    private lateinit var testCard: LinearLayout
    private lateinit var enabledSwitch: Switch
    private lateinit var capabilitiesContainer: LinearLayout
    private lateinit var allowlistContainer: LinearLayout
    private lateinit var allowlistInput: EditText
    private lateinit var targetInput: EditText
    private lateinit var titleInput: EditText
    private lateinit var bodyInput: EditText
    private lateinit var resultView: TextView
    private lateinit var diagnosticsView: TextView

    private val onTransportToggle = CompoundButton.OnCheckedChangeListener { _, isChecked ->
        transport.settings.enabled = isChecked
        refreshAll()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = ui.color(R.color.background)
        window.navigationBarColor = ui.color(R.color.background)

        val scroll = ScrollView(this).apply {
            isFillViewport = true
            setBackgroundColor(ui.color(R.color.background))
        }
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(ui.dp(18), ui.dp(20), ui.dp(18), ui.dp(28))
        }
        scroll.addView(root, ui.matchWrap())

        buildHeader(root)
        buildCoreCard(root)
        buildRelayCard(root)
        delegatedCard = buildDelegatedCard(root)
        transportCard = buildTransportCard(root)
        allowlistCard = buildAllowlistCard(root)
        testCard = buildTestCard(root)
        buildDiagnosticsCard(root)

        root.addView(
            ui.caption(getString(R.string.footer_note)),
            ui.withTopMargin(LinearLayout.LayoutParams.WRAP_CONTENT, 16)
        )

        setContentView(scroll)
    }

    override fun onResume() {
        super.onResume()
        refreshAll()
    }

    private fun buildHeader(root: LinearLayout) {
        root.addView(ui.textView(getString(R.string.app_name), 28f, ui.color(R.color.text_primary), true))
        root.addView(
            ui.body(getString(R.string.screen_subtitle)),
            ui.withTopMargin(LinearLayout.LayoutParams.WRAP_CONTENT, 4)
        )
        deviceLine = ui.caption("")
        root.addView(deviceLine, ui.withTopMargin(LinearLayout.LayoutParams.WRAP_CONTENT, 10))
    }

    private fun buildCoreCard(root: LinearLayout) {
        val card = addCard(root, getString(R.string.core_card_title))

        coreStatusView = ui.body("")
        card.addView(coreStatusView, ui.withTopMargin(LinearLayout.LayoutParams.WRAP_CONTENT, 10))

        coreDetailView = ui.caption("")
        card.addView(coreDetailView, ui.withTopMargin(LinearLayout.LayoutParams.WRAP_CONTENT, 6))

        card.addView(
            ui.caption(getString(R.string.core_guidance)),
            ui.withTopMargin(LinearLayout.LayoutParams.WRAP_CONTENT, 8)
        )

        microgSettingsButton = ui.button(getString(R.string.open_microg_settings))
        microgSettingsButton.setOnClickListener { openMicrogSettings() }
        cloudMessagingButton = ui.button(getString(R.string.open_cloud_messaging), accent = false)
        cloudMessagingButton.setOnClickListener { openCloudMessaging() }
        card.addView(buttonRow(microgSettingsButton, cloudMessagingButton), ui.withTopMargin(LinearLayout.LayoutParams.WRAP_CONTENT, 12))

        val batteryButton = ui.button(getString(R.string.battery_settings), accent = false)
        batteryButton.setOnClickListener { openBatterySettings() }
        microgInfoButton = ui.button(getString(R.string.app_info), accent = false)
        microgInfoButton.setOnClickListener { openMicrogAppInfo() }
        card.addView(buttonRow(batteryButton, microgInfoButton), ui.withTopMargin(LinearLayout.LayoutParams.WRAP_CONTENT, 8))
    }

    private fun buildRelayCard(root: LinearLayout) {
        val card = addCard(root, getString(R.string.relay_title))
        card.addView(
            ui.body(getString(R.string.relay_hint)),
            ui.withTopMargin(LinearLayout.LayoutParams.WRAP_CONTENT, 8)
        )

        val switchRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        switchRow.addView(
            ui.label(getString(R.string.relay_enable)),
            LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        )
        relaySwitch = Switch(this).apply {
            contentDescription = getString(R.string.relay_enable)
            setOnCheckedChangeListener(onRelayToggle)
        }
        switchRow.addView(relaySwitch)
        card.addView(switchRow, ui.withTopMargin(LinearLayout.LayoutParams.WRAP_CONTENT, 10))

        relayInfo = ui.caption("").apply {
            typeface = Typeface.MONOSPACE
            setTextIsSelectable(true)
        }
        card.addView(relayInfo, ui.withTopMargin(LinearLayout.LayoutParams.WRAP_CONTENT, 10))

        val centerButton = ui.button(getString(R.string.notification_center), accent = false)
        centerButton.setOnClickListener {
            startActivity(Intent(this, NotificationCenterActivity::class.java))
        }
        card.addView(
            centerButton,
            ui.withTopMargin(LinearLayout.LayoutParams.WRAP_CONTENT, 10)
        )
        val copyButton = ui.button(getString(R.string.relay_copy), accent = false)
        copyButton.setOnClickListener { copyRelayToken() }
        val copyFingerprintButton = ui.button(getString(R.string.relay_copy_fingerprint), accent = false)
        copyFingerprintButton.setOnClickListener { copyRelayFingerprint() }
        card.addView(
            buttonRow(copyButton, copyFingerprintButton),
            ui.withTopMargin(LinearLayout.LayoutParams.WRAP_CONTENT, 8)
        )
        refreshRelay()
    }

    private val onRelayToggle = CompoundButton.OnCheckedChangeListener { _, isChecked ->
        relaySettings.enabled = isChecked
        if (isChecked) {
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

    private fun refreshRelay() {
        val enabled = relaySettings.enabled
        if (relaySwitch.isChecked != enabled) {
            relaySwitch.setOnCheckedChangeListener(null)
            relaySwitch.isChecked = enabled
            relaySwitch.setOnCheckedChangeListener(onRelayToggle)
        }
        relayInfo.text = getString(
            R.string.relay_info,
            RelaySettings.url(),
            relaySettings.token(),
            relaySettings.fingerprint()
        )
    }

    private fun buildDelegatedCard(root: LinearLayout): LinearLayout {
        val card = addCard(root, getString(R.string.delegated_title))
        card.addView(
            ui.body(getString(R.string.delegated_body)),
            ui.withTopMargin(LinearLayout.LayoutParams.WRAP_CONTENT, 8)
        )
        val openButton = ui.button(getString(R.string.open_cloud_messaging), accent = false)
        openButton.setOnClickListener { openCloudMessaging() }
        card.addView(openButton, ui.withTopMargin(LinearLayout.LayoutParams.WRAP_CONTENT, 10))
        return card
    }

    private fun buildTransportCard(root: LinearLayout): LinearLayout {
        val card = addCard(root, getString(R.string.transport_card_title))

        val switchRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        switchRow.addView(
            ui.label(getString(R.string.transport_enabled)),
            LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        )
        enabledSwitch = Switch(this).apply {
            contentDescription = getString(R.string.transport_enabled)
            setOnCheckedChangeListener(onTransportToggle)
        }
        switchRow.addView(enabledSwitch)
        card.addView(switchRow, ui.withTopMargin(LinearLayout.LayoutParams.WRAP_CONTENT, 10))

        card.addView(
            ui.caption(getString(R.string.transport_hint)),
            ui.withTopMargin(LinearLayout.LayoutParams.WRAP_CONTENT, 8)
        )

        capabilitiesContainer = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        card.addView(capabilitiesContainer, ui.withTopMargin(LinearLayout.LayoutParams.WRAP_CONTENT, 12))
        return card
    }

    private fun buildAllowlistCard(root: LinearLayout): LinearLayout {
        val card = addCard(root, getString(R.string.allowlist_title))
        card.addView(
            ui.caption(getString(R.string.allowlist_hint)),
            ui.withTopMargin(LinearLayout.LayoutParams.WRAP_CONTENT, 8)
        )

        val inputRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        allowlistInput = ui.field(R.string.allowlist_input_hint).apply {
            inputType = InputType.TYPE_CLASS_TEXT
        }
        inputRow.addView(
            allowlistInput,
            LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        )
        val addButton = ui.button(getString(R.string.add))
        addButton.setOnClickListener { addPackage() }
        inputRow.addView(
            addButton,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { leftMargin = ui.dp(10) }
        )
        card.addView(inputRow, ui.withTopMargin(LinearLayout.LayoutParams.WRAP_CONTENT, 10))

        allowlistContainer = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        card.addView(allowlistContainer, ui.withTopMargin(LinearLayout.LayoutParams.WRAP_CONTENT, 10))
        return card
    }

    private fun buildTestCard(root: LinearLayout): LinearLayout {
        val card = addCard(root, getString(R.string.test_title))
        card.addView(
            ui.caption(getString(R.string.test_hint)),
            ui.withTopMargin(LinearLayout.LayoutParams.WRAP_CONTENT, 8)
        )

        targetInput = ui.field(R.string.test_target_hint, getString(R.string.test_default_package))
        targetInput.inputType = InputType.TYPE_CLASS_TEXT
        card.addView(targetInput, ui.withTopMargin(LinearLayout.LayoutParams.WRAP_CONTENT, 10))

        titleInput = ui.field(R.string.test_message_title_hint, getString(R.string.test_default_title))
        card.addView(titleInput, ui.withTopMargin(LinearLayout.LayoutParams.WRAP_CONTENT, 8))

        bodyInput = ui.multilineField(R.string.test_message_body_hint, getString(R.string.test_default_body))
        card.addView(bodyInput, ui.withTopMargin(LinearLayout.LayoutParams.WRAP_CONTENT, 8))

        val sendButton = ui.button(getString(R.string.send_test))
        sendButton.setOnClickListener { sendTest() }
        card.addView(sendButton, ui.withTopMargin(LinearLayout.LayoutParams.WRAP_CONTENT, 12))

        resultView = ui.caption("")
        card.addView(resultView, ui.withTopMargin(LinearLayout.LayoutParams.WRAP_CONTENT, 10))
        return card
    }

    private fun buildDiagnosticsCard(root: LinearLayout) {
        val card = addCard(root, getString(R.string.diagnostics_title))

        val actions = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val refreshButton = ui.button(getString(R.string.refresh), accent = false)
        refreshButton.setOnClickListener { refreshDiagnostics() }
        actions.addView(refreshButton)
        val copyButton = ui.button(getString(R.string.copy), accent = false)
        copyButton.setOnClickListener { copyDiagnostics() }
        actions.addView(
            copyButton,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { leftMargin = ui.dp(10) }
        )
        card.addView(actions, ui.withTopMargin(LinearLayout.LayoutParams.WRAP_CONTENT, 10))

        diagnosticsView = ui.caption("").apply {
            typeface = Typeface.MONOSPACE
            setTextIsSelectable(true)
        }
        card.addView(diagnosticsView, ui.withTopMargin(LinearLayout.LayoutParams.WRAP_CONTENT, 10))
    }

    private fun addCard(root: LinearLayout, title: String): LinearLayout {
        val card = ui.card()
        card.addView(ui.cardTitle(title))
        root.addView(card, ui.withTopMargin(LinearLayout.LayoutParams.WRAP_CONTENT, 14))
        return card
    }

    private fun buttonRow(first: Button, second: Button): LinearLayout {
        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        row.addView(first, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        row.addView(
            second,
            LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                leftMargin = ui.dp(10)
            }
        )
        return row
    }

    private fun canUseLocalBridge(): Boolean =
        checkSelfPermission(FcmBroadcastContract.PERMISSION_SEND) == PackageManager.PERMISSION_GRANTED

    private fun addPackage() {
        val packageName = allowlistInput.text.toString().trim()
        if (!AndroidPackages.isValid(packageName)) {
            toast(getString(R.string.invalid_package))
            return
        }
        when (val change = transport.allowlistStore.add(packageName)) {
            AllowlistChange.Added -> {
                allowlistInput.setText("")
                toast(getString(R.string.package_added))
            }
            AllowlistChange.AlreadyPresent -> toast(getString(R.string.package_exists))
            is AllowlistChange.Rejected -> toast(change.reason)
        }
        refreshAll()
    }

    private fun sendTest() {
        val target = targetInput.text.toString().trim()
        if (!AndroidPackages.isValid(target)) {
            showResult(getString(R.string.invalid_package), isError = true)
            return
        }

        val title = titleInput.text.toString().ifBlank { getString(R.string.test_default_title) }
        val body = bodyInput.text.toString().ifBlank { getString(R.string.test_default_body) }
        val message = transport.createTestMessage(
            title = title,
            body = body,
            data = mapOf("source" to "hualo-control")
        )
        val outcome = transport.dispatch(target, message)

        val text = when (outcome) {
            is DispatchOutcome.Delivered ->
                getString(R.string.test_success, outcome.messageId.take(8), outcome.targetPackage)
            is DispatchOutcome.Dropped ->
                getString(R.string.test_dropped, outcome.reason.name, outcome.detail)
            is DispatchOutcome.Rejected ->
                getString(R.string.test_rejected, outcome.reason.name, outcome.detail)
            is DispatchOutcome.Unsupported ->
                getString(R.string.test_unsupported, outcome.transport.name, outcome.detail)
        }
        showResult(text, isError = outcome !is DispatchOutcome.Delivered)
    }

    private fun showResult(text: String, isError: Boolean) {
        resultView.text = text
        resultView.setTextColor(ui.color(if (isError) R.color.danger else R.color.accent))
    }

    private fun refreshAll() {
        val device = probe.deviceSummary()
        deviceLine.text = getString(
            R.string.device_format,
            device.manufacturer,
            device.model,
            device.androidRelease,
            device.sdkInt,
            device.emuiVersion ?: getString(R.string.unknown)
        )

        refreshCoreStatus()
        refreshRelay()

        val localBridge = canUseLocalBridge()
        transportCard.visibility = if (localBridge) LinearLayout.VISIBLE else LinearLayout.GONE
        allowlistCard.visibility = if (localBridge) LinearLayout.VISIBLE else LinearLayout.GONE
        testCard.visibility = if (localBridge) LinearLayout.VISIBLE else LinearLayout.GONE
        delegatedCard.visibility = if (localBridge) LinearLayout.GONE else LinearLayout.VISIBLE

        if (localBridge) {
            val enabled = transport.settings.enabled
            if (enabledSwitch.isChecked != enabled) {
                enabledSwitch.setOnCheckedChangeListener(null)
                enabledSwitch.isChecked = enabled
                enabledSwitch.setOnCheckedChangeListener(onTransportToggle)
            }
            refreshCapabilities()
            refreshAllowlist()
        }

        refreshDiagnostics()
    }

    private fun refreshCoreStatus() {
        val status = GmsCoreRuntime.status(this)
        val installed = status.mode == GmsCoreMode.MICROG_PREBUILT
        coreStatusView.text = if (installed) {
            getString(R.string.core_installed, status.versionName ?: "?", status.versionCode)
        } else {
            getString(R.string.core_missing)
        }
        coreStatusView.setTextColor(ui.color(if (installed) R.color.accent else R.color.warning))
        coreDetailView.text = getString(
            if (installed) R.string.core_installed_detail else R.string.core_missing_detail
        )
        microgSettingsButton.isEnabled = installed
        cloudMessagingButton.isEnabled = installed
        microgInfoButton.isEnabled = installed
    }

    private fun extraCapabilities(): List<Capability> = listOf(
        hmsRegistry.status(this).toCapability(),
        GmsCoreRuntime.status(this).toCapability()
    )

    private fun refreshCapabilities() {
        val capabilities = probe.probe(extraCapabilities()).capabilities
        capabilitiesContainer.removeAllViews()
        capabilities.forEachIndexed { index, capability ->
            val row = capabilityRow(capability)
            capabilitiesContainer.addView(
                row,
                if (index == 0) {
                    ui.matchWrap()
                } else {
                    ui.withTopMargin(LinearLayout.LayoutParams.WRAP_CONTENT, 8)
                }
            )
        }
    }

    private fun capabilityRow(capability: Capability): LinearLayout {
        val row = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        header.addView(
            ui.label(capabilityLabel(capability.id)),
            LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        )
        header.addView(
            ui.caption(statusLabel(capability.status)).apply {
                setTextColor(statusColor(capability.status))
            }
        )
        row.addView(header)
        row.addView(
            ui.caption(capability.detail),
            ui.withTopMargin(LinearLayout.LayoutParams.WRAP_CONTENT, 2)
        )
        return row
    }

    private fun refreshAllowlist() {
        allowlistContainer.removeAllViews()
        val packages = transport.allowlistStore.snapshot().sorted()
        if (packages.isEmpty()) {
            allowlistContainer.addView(ui.caption(getString(R.string.allowlist_empty)))
            return
        }

        packages.forEachIndexed { index, packageName ->
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
            }
            row.addView(
                ui.label(packageName).apply { textSize = 13f },
                LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            )
            val removeButton = ui.button(getString(R.string.remove), accent = false).apply {
                textSize = 12f
                minHeight = ui.dp(36)
                setPadding(ui.dp(12), 0, ui.dp(12), 0)
            }
            removeButton.setOnClickListener {
                transport.allowlistStore.remove(packageName)
                refreshAll()
            }
            row.addView(removeButton)
            allowlistContainer.addView(
                row,
                if (index == 0) {
                    ui.matchWrap()
                } else {
                    ui.withTopMargin(LinearLayout.LayoutParams.WRAP_CONTENT, 6)
                }
            )
        }
    }

    private fun refreshDiagnostics() {
        diagnosticsView.text = try {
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
        clipboard.setPrimaryClip(ClipData.newPlainText("Hualo diagnostics", diagnosticsView.text))
        toast(getString(R.string.copied))
    }

    private fun openMicrogSettings() {
        val microgIntent = Intent().setComponent(
            ComponentName(GmsCoreRuntime.GMS_PACKAGE, GmsCoreRuntime.SETTINGS_ACTIVITY)
        )
        if (startSafely(microgIntent)) return
        val cleanroomIntent = Intent().setComponent(
            ComponentName(GmsCoreRuntime.GMS_PACKAGE, GmsCoreRuntime.CLEANROOM_SETUP_ACTIVITY)
        )
        startSafely(cleanroomIntent)
    }

    private fun openCloudMessaging() {
        val intent = Intent(GmsCoreRuntime.CLOUD_MESSAGING_ACTION)
            .setPackage(GmsCoreRuntime.GMS_PACKAGE)
        if (!startSafely(intent)) {
            openMicrogSettings()
        }
    }

    private fun openBatterySettings() {
        startSafely(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
    }

    private fun openMicrogAppInfo() {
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

    private fun statusColor(status: CapabilityStatus): Int = when (status) {
        CapabilityStatus.SUPPORTED -> ui.color(R.color.accent)
        CapabilityStatus.DEGRADED, CapabilityStatus.NOT_INSTALLED -> ui.color(R.color.warning)
        else -> ui.color(R.color.danger)
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == REQUEST_RELAY_NOTIFICATIONS) {
            refreshAll()
        }
    }

    private fun toast(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }

    private companion object {
        const val REQUEST_RELAY_NOTIFICATIONS = 6201
    }
}
