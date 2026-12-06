package com.hualo.cleanroom.core

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.os.PowerManager
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.hualo.ui.HualoCaption
import com.hualo.ui.HualoExpressiveTheme
import com.hualo.ui.HualoPrimaryButton
import com.hualo.ui.HualoScreen
import com.hualo.ui.HualoSectionCard
import com.hualo.ui.HualoTonalButton

class CoreSetupActivity : ComponentActivity() {
    private var batteryExempt by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        CoreServiceStarter.start(this)
        CoreWatchdog.schedule(this)
        batteryExempt = isIgnoringBatteryOptimizations()

        setContent {
            HualoExpressiveTheme {
                CoreScreen()
            }
        }
    }

    @Composable
    private fun CoreScreen() {
        LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
            batteryExempt = isIgnoringBatteryOptimizations()
        }

        HualoScreen(
            title = "Hualo Core",
            subtitle = "Clean-room FCM core"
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
}
