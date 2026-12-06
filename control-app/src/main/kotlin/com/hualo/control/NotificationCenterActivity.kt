package com.hualo.control

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.os.Bundle
import android.text.format.DateUtils
import android.util.Base64
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.clickable
import com.hualo.ui.HualoCaption
import com.hualo.ui.HualoEmptyState
import com.hualo.ui.HualoExpressiveTheme
import com.hualo.ui.HualoPrimaryButton
import com.hualo.ui.HualoTonalButton

class NotificationCenterActivity : ComponentActivity() {
    private val store by lazy { RelayNotificationStore(this) }
    private var entries by mutableStateOf<List<RelayNotificationStore.Entry>>(emptyList())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            HualoExpressiveTheme {
                Column {
                    androidx.compose.material3.Scaffold { inner ->
                        Column(Modifier.padding(inner)) {
                            Column(Modifier.padding(horizontal = 18.dp, vertical = 18.dp)) {
                                Text(
                                    getString(R.string.notification_center_title),
                                    style = MaterialTheme.typography.headlineMedium
                                )
                                HualoCaption(getString(R.string.notification_center_hint))
                                if (entries.isEmpty()) {
                                    HualoEmptyState(getString(R.string.notification_center_empty))
                                } else {
                                    HualoTonalButton(getString(R.string.notification_center_clear)) {
                                        store.clear()
                                        refresh()
                                    }
                                }
                            }
                            LazyColumn(
                                modifier = Modifier.fillMaxWidth(),
                                contentPadding = androidx.compose.foundation.layout.PaddingValues(
                                    start = 16.dp, end = 16.dp, bottom = 24.dp
                                ),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                items(entries) { entry ->
                                    NotificationCard(entry)
                                }
                            }
                        }
                    }
                }
            }
        }
        refresh()
    }

    override fun onResume() {
        super.onResume()
        refresh()
    }

    private fun refresh() {
        entries = store.entries()
    }

    @Composable
    private fun NotificationCard(entry: RelayNotificationStore.Entry) {
        val note = entry.notification
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { openPackage(note.packageName) },
            shape = MaterialTheme.shapes.largeIncreased,
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant
            )
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                val icon = decode(note.smallIconBase64) ?: appIcon(note.packageName)
                if (icon != null) {
                    Image(
                        bitmap = icon,
                        contentDescription = null,
                        modifier = Modifier.size(44.dp),
                        contentScale = ContentScale.Crop
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(note.appLabel, style = MaterialTheme.typography.labelLarge)
                    Text(
                        note.title,
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                    if (note.body.isNotBlank()) {
                        Text(
                            note.body,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 2.dp)
                        )
                    }
                    HualoCaption(
                        DateUtils.getRelativeTimeSpanString(
                            entry.receivedAt,
                            System.currentTimeMillis(),
                            DateUtils.MINUTE_IN_MILLIS
                        ).toString()
                    )
                }
            }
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
        val bitmap = Bitmap.createBitmap(44, 44, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawable.setBounds(0, 0, 44, 44)
        drawable.draw(canvas)
        return bitmap.asImageBitmap()
    }
}
