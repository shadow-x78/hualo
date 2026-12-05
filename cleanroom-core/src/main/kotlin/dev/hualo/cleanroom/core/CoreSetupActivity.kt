package dev.hualo.cleanroom.core

import android.app.Activity
import android.content.Intent
import android.graphics.Typeface
import android.net.Uri
import android.os.Bundle
import android.os.PowerManager
import android.provider.Settings
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import kotlin.math.roundToInt

class CoreSetupActivity : Activity() {
    private lateinit var statusView: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        CoreServiceStarter.start(this)
        CoreWatchdog.schedule(this)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(24), dp(48), dp(24), dp(24))
            setBackgroundColor(0xFF0B1412.toInt())
        }

        root.addView(
            TextView(this).apply {
                text = "Hualo Core"
                textSize = 26f
                setTextColor(0xFFEAF6F1.toInt())
                setTypeface(typeface, Typeface.BOLD)
            }
        )
        root.addView(
            TextView(this).apply {
                text = "The clean-room FCM core runs as a normal user app. No root or system modification is required."
                textSize = 14f
                setTextColor(0xFF93ACA4.toInt())
                setPadding(0, dp(12), 0, 0)
            }
        )

        statusView = TextView(this).apply {
            textSize = 13f
            setTextColor(0xFFEAF6F1.toInt())
            setPadding(0, dp(16), 0, 0)
        }
        root.addView(statusView)

        root.addView(
            button("Disable battery optimization") { requestBatteryExemption() },
            marginTop(16)
        )
        root.addView(
            button("App settings and auto-start") { openAppSettings() },
            marginTop(10)
        )
        root.addView(
            button("Start cloud messaging") {
                CoreServiceStarter.start(this)
                toast("Cloud messaging service started")
            },
            marginTop(10)
        )

        setContentView(root)
    }

    override fun onResume() {
        super.onResume()
        statusView.text = if (isIgnoringBatteryOptimizations()) {
            "Battery optimization: exempt"
        } else {
            "Battery optimization: active (can interrupt push)"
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

    private fun button(text: String, onClick: () -> Unit): Button =
        Button(this).apply {
            this.text = text
            isAllCaps = false
            textSize = 14f
            setTextColor(0xFF052019.toInt())
            setBackgroundColor(0xFF56E0B0.toInt())
            stateListAnimator = null
            minHeight = dp(44)
            setOnClickListener { onClick() }
        }

    private fun marginTop(topDp: Int): LinearLayout.LayoutParams =
        LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = dp(topDp) }

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).roundToInt()

    private fun toast(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }
}
