package dev.hualo.relaysender

import android.app.Activity
import android.app.NotificationManager
import android.service.notification.NotificationListenerService
import android.content.ComponentName
import android.content.Intent
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import dev.hualo.relay.RelayNotification
import kotlin.math.roundToInt

class MainActivity : Activity() {
    private lateinit var config: RelayConfig
    private lateinit var urlField: EditText
    private lateinit var tokenField: EditText
    private lateinit var fingerprintField: EditText
    private lateinit var allowedField: EditText
    private lateinit var statusView: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        config = RelayConfig(this)
        NotificationListenerService.requestRebind(
            ComponentName(this, NotificationRelayService::class.java)
        )
        RelaySenderService.start(this)
        if (Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1)
        }
        window.statusBarColor = 0xFF0B1412.toInt()
        window.navigationBarColor = 0xFF0B1412.toInt()

        val scroll = ScrollView(this).apply {
            isFillViewport = true
            setBackgroundColor(0xFF0B1412.toInt())
        }
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(28), dp(20), dp(28))
        }
        scroll.addView(root, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ))

        root.addView(label("Hualo Relay Sender", 26f, true))
        root.addView(label("Forward notifications from this GMS device to Hualo Bridge on the Huawei phone.", 13f, false))

        urlField = field("Relay server URL", config.url)
        root.addView(urlField, marginTop(20))
        tokenField = field("Relay token", config.token)
        root.addView(tokenField, marginTop(10))
        fingerprintField = field("Server TLS SHA-256 pin", config.fingerprint)
        root.addView(fingerprintField, marginTop(10))

        allowedField = field(
            "Allowed packages (comma separated)",
            config.allowedPackages.joinToString(", ")
        )
        root.addView(allowedField, marginTop(10))

        root.addView(button("Save") {
            config.url = urlField.text.toString()
            config.token = tokenField.text.toString()
            config.fingerprint = fingerprintField.text.toString()
            config.allowedPackages = allowedField.text.toString()
                .split(',')
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .toSet()
            refreshStatus()
        }, marginTop(14))
        root.addView(button("Grant notification access") {
            startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
        }, marginTop(8))
        root.addView(button("Send test notification") {
            config.url = urlField.text.toString()
            config.token = tokenField.text.toString()
            config.fingerprint = fingerprintField.text.toString()
            config.allowedPackages = allowedField.text.toString()
                .split(',')
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .toSet()
            RelayClient.send(
                config,
                RelayNotification(
                    packageName = "dev.hualo.relaysender",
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
                runOnUiThread { statusView.text = if (ok) "Test delivered" else "Test failed: $message" }
            }
        }, marginTop(8))

        statusView = label("", 13f, false)
        root.addView(statusView, marginTop(16))
        setContentView(scroll)
    }

    override fun onResume() {
        super.onResume()
        refreshStatus()
    }

    private fun refreshStatus() {
        val manager = getSystemService(NotificationManager::class.java)
        val component = ComponentName(this, NotificationRelayService::class.java)
        val access = manager.isNotificationListenerAccessGranted(component)
        statusView.text = if (access) {
            "Notification access: granted\nConfigured: ${config.isConfigured()}"
        } else {
            "Notification access: not granted\nOpen the system settings and allow Hualo Relay Sender."
        }
    }

    private fun field(hintText: String, initial: String): EditText =
        EditText(this).apply {
            hint = hintText
            setText(initial)
            textSize = 14f
            setTextColor(0xFFEAF6F1.toInt())
            setHintTextColor(0xFF93ACA4.toInt())
            background = rounded(0xFF0F1A18.toInt())
            setPadding(dp(12), dp(10), dp(12), dp(10))
            setSingleLine()
        }

    private fun button(text: String, onClick: () -> Unit): Button =
        Button(this).apply {
            this.text = text
            isAllCaps = false
            textSize = 14f
            setTextColor(0xFF052019.toInt())
            background = rounded(0xFF56E0B0.toInt())
            stateListAnimator = null
            setOnClickListener { onClick() }
        }

    private fun label(text: String, size: Float, bold: Boolean): TextView =
        TextView(this).apply {
            this.text = text
            textSize = size
            setTextColor(0xFFEAF6F1.toInt())
            setPadding(0, dp(6), 0, dp(6))
            if (bold) setTypeface(typeface, Typeface.BOLD)
        }

    private fun rounded(color: Int): GradientDrawable =
        GradientDrawable().apply {
            setColor(color)
            cornerRadius = dp(12).toFloat()
            setStroke(dp(1), 0xFF22332E.toInt())
        }

    private fun marginTop(topDp: Int): LinearLayout.LayoutParams =
        LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = dp(topDp) }

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).roundToInt()
}
