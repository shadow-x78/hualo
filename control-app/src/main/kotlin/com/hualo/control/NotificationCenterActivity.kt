package com.hualo.control

import android.app.Activity
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.os.Bundle
import android.text.format.DateUtils
import android.util.Base64
import android.view.Gravity
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast

class NotificationCenterActivity : Activity() {
    private val ui by lazy { UiKit(this) }
    private val store by lazy { RelayNotificationStore(this) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = ui.color(R.color.background)
        window.navigationBarColor = ui.color(R.color.background)
        render()
    }

    private fun render() {
        val scroll = ScrollView(this).apply {
            isFillViewport = true
            setBackgroundColor(ui.color(R.color.background))
        }
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(ui.dp(18), ui.dp(20), ui.dp(18), ui.dp(28))
        }
        scroll.addView(root, ui.matchWrap())

        root.addView(
            ui.textView(
                getString(R.string.notification_center_title),
                26f,
                ui.color(R.color.text_primary),
                true
            )
        )
        root.addView(
            ui.body(getString(R.string.notification_center_hint)),
            ui.withTopMargin(LinearLayout.LayoutParams.WRAP_CONTENT, 6)
        )

        val entries = store.entries()
        if (entries.isEmpty()) {
            root.addView(
                ui.body(getString(R.string.notification_center_empty)),
                ui.withTopMargin(LinearLayout.LayoutParams.WRAP_CONTENT, 18)
            )
        } else {
            val clear = ui.button(getString(R.string.notification_center_clear), accent = false)
            clear.setOnClickListener {
                store.clear()
                render()
            }
            root.addView(clear, ui.withTopMargin(LinearLayout.LayoutParams.WRAP_CONTENT, 14))
            entries.forEach { entry ->
                root.addView(
                    card(entry),
                    ui.withTopMargin(LinearLayout.LayoutParams.WRAP_CONTENT, 12)
                )
            }
        }

        setContentView(scroll)
    }

    private fun card(entry: RelayNotificationStore.Entry): LinearLayout {
        val note = entry.notification
        val card = ui.card()
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.TOP
        }
        val icon = ImageView(this).apply {
            layoutParams = LinearLayout.LayoutParams(ui.dp(44), ui.dp(44))
            scaleType = ImageView.ScaleType.CENTER_CROP
            setImageBitmap(decode(note.smallIconBase64) ?: appIcon(note.packageName))
        }
        row.addView(icon)
        val text = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(ui.dp(12), 0, 0, 0)
        }
        text.addView(ui.label(note.appLabel))
        text.addView(
            ui.textView(note.title, 15f, ui.color(R.color.text_primary), true),
            ui.withTopMargin(LinearLayout.LayoutParams.WRAP_CONTENT, 3)
        )
        if (note.body.isNotBlank()) {
            text.addView(
                ui.body(note.body),
                ui.withTopMargin(LinearLayout.LayoutParams.WRAP_CONTENT, 3)
            )
        }
        text.addView(
            ui.caption(
                DateUtils.getRelativeTimeSpanString(
                    entry.receivedAt,
                    System.currentTimeMillis(),
                    DateUtils.MINUTE_IN_MILLIS
                ).toString()
            ),
            ui.withTopMargin(LinearLayout.LayoutParams.WRAP_CONTENT, 5)
        )
        row.addView(text, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        card.addView(row)

        card.setOnClickListener {
            val launch = packageManager.getLaunchIntentForPackage(note.packageName)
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
        return card
    }

    private fun decode(encoded: String?): Bitmap? {
        if (encoded.isNullOrBlank() || encoded.length > 48 * 1024) return null
        return runCatching {
            val bytes = Base64.decode(encoded, Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        }.getOrNull()
    }

    private fun appIcon(packageName: String): Bitmap? {
        val drawable = runCatching { packageManager.getApplicationIcon(packageName) }.getOrNull()
            ?: return null
        val bitmap = Bitmap.createBitmap(44, 44, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawable.setBounds(0, 0, 44, 44)
        drawable.draw(canvas)
        return bitmap
    }
}
