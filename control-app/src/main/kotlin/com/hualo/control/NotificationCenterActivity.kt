package com.hualo.control

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.os.Bundle
import android.util.Base64
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.unit.dp
import com.hualo.ui.HualoCard
import com.hualo.ui.HualoDivider
import com.hualo.ui.HualoEmptyState
import com.hualo.ui.HualoExpressiveTheme
import com.hualo.ui.HualoNotificationRow
import com.hualo.ui.HualoPage
import com.hualo.ui.HualoText
import com.hualo.ui.LocalHualoColors
import com.hualo.ui.hualoRoleForPackage

class NotificationCenterActivity : ComponentActivity() {
    private val store by lazy { RelayNotificationStore(this) }
    private var entries by mutableStateOf<List<RelayNotificationStore.Entry>>(emptyList())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            HualoExpressiveTheme {
                NotificationScreen()
            }
        }
        refresh()
    }

    @Composable
    private fun NotificationScreen() {
        val colors = LocalHualoColors.current
        val clearAction: (@Composable () -> Unit)? = if (entries.isNotEmpty()) {
            {
                Text(
                    "Clear",
                    style = HualoText.label,
                    color = colors.primary,
                    modifier = Modifier
                        .clickable {
                            store.clear()
                            refresh()
                        }
                        .padding(horizontal = 4.dp)
                )
            }
        } else {
            null
        }

        if (entries.isEmpty()) {
            HualoPage(
                title = "Notifications",
                onBack = { finish() },
                horizontalPadding = 20.dp,
                scrollable = false
            ) {
                HualoEmptyState(
                    title = "No relayed notifications",
                    body = "Notifications from your paired GMS device will appear here."
                )
            }
        } else {
            HualoPage(
                title = "Notifications",
                onBack = { finish() },
                action = clearAction,
                horizontalPadding = 16.dp,
                contentGap = 12.dp
            ) {
                HualoCard(padding = 16.dp) {
                    entries.forEachIndexed { index, entry ->
                        if (index > 0) HualoDivider()
                        val note = entry.notification
                        val role = hualoRoleForPackage(note.packageName)
                        val icon = if (role == null) {
                            decode(note.smallIconBase64) ?: appIcon(note.packageName)
                        } else {
                            null
                        }
                        HualoNotificationRow(
                            appLabel = note.appLabel,
                            time = relativeTime(entry.receivedAt),
                            title = note.title,
                            body = note.body,
                            role = role,
                            icon = icon
                        ) {
                            openPackage(note.packageName)
                        }
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        refresh()
    }

    private fun refresh() {
        entries = store.entries()
    }

    private fun relativeTime(receivedAt: Long): String {
        val minutes = ((System.currentTimeMillis() - receivedAt) / 60_000L).coerceAtLeast(0L)
        return when {
            minutes < 1L -> "just now"
            minutes < 60L -> "$minutes min ago"
            minutes < 1_440L -> "${minutes / 60L} hr ago"
            else -> "${minutes / 1_440L} days ago"
        }
    }

    private fun openPackage(packageName: String) {
        val launch = packageManager.getLaunchIntentForPackage(packageName)
        if (launch != null) {
            startActivity(launch)
        } else {
            Toast.makeText(
                this,
                getString(R.string.notification_center_remote),
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    private fun decode(encoded: String?): ImageBitmap? {
        if (encoded.isNullOrBlank() || encoded.length > 48 * 1024) return null
        return runCatching {
            val bytes = Base64.decode(encoded, Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
        }.getOrNull()
    }

    private fun appIcon(packageName: String): ImageBitmap? {
        val drawable = runCatching { packageManager.getApplicationIcon(packageName) }.getOrNull()
            ?: return null
        val bitmap = Bitmap.createBitmap(40, 40, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawable.setBounds(0, 0, 40, 40)
        drawable.draw(canvas)
        return bitmap.asImageBitmap()
    }
}
