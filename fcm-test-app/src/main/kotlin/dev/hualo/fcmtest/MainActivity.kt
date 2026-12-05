package dev.hualo.fcmtest

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Bundle
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import com.google.firebase.messaging.FirebaseMessaging
import kotlin.math.roundToInt

class MainActivity : Activity() {

    private lateinit var statusView: TextView
    private lateinit var tokenView: TextView
    private lateinit var messageView: TextView
    private lateinit var store: TestStore

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        store = TestStore(this)
        window.statusBarColor = color(R.color.background)
        window.navigationBarColor = color(R.color.background)

        val scroll = ScrollView(this).apply {
            isFillViewport = true
            setBackgroundColor(color(R.color.background))
        }
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(20), dp(18), dp(28))
        }
        scroll.addView(root, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ))

        root.addView(label(getString(R.string.app_name), 26f, R.color.text_primary, true))
        root.addView(
            label("A real Firebase client served by Hualo Core", 13f, R.color.text_secondary, false),
            marginTop(4)
        )

        statusView = label("Firebase: starting", 14f, R.color.text_primary, false)
        root.addView(statusView, marginTop(18))

        tokenView = label("Token: not requested", 12f, R.color.text_secondary, false)
        root.addView(tokenView, marginTop(8))

        val tokenButton = button("Request FCM token")
        tokenButton.setOnClickListener { requestToken() }
        root.addView(tokenButton, marginTop(14))

        if (Build.VERSION.SDK_INT >= 33) {
            val permissionButton = button("Allow notifications", false)
            permissionButton.setOnClickListener {
                requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), REQUEST_NOTIFICATIONS)
            }
            root.addView(permissionButton, marginTop(8))
        }

        messageView = label("Last message: none", 13f, R.color.text_secondary, false)
        messageView.setTextIsSelectable(true)
        root.addView(messageView, marginTop(18))

        val refresh = button("Refresh", false)
        refresh.setOnClickListener { refresh() }
        root.addView(refresh, marginTop(12))

        setContentView(scroll)
    }

    override fun onResume() {
        super.onResume()
        refresh()
        if (store.token() == null) {
            requestToken()
        }
    }

    private fun requestToken() {
        statusView.text = "Firebase: requesting token"
        try {
            FirebaseMessaging.getInstance().token.addOnCompleteListener { task ->
                if (!task.isSuccessful) {
                    statusView.text = "Firebase error: ${task.exception?.message ?: "unknown"}"
                    return@addOnCompleteListener
                }
                val token = task.result
                store.saveToken(token)
                tokenView.text = "Token: acquired (length ${token.length})"
                statusView.text = "Firebase: token acquired"
            }
        } catch (error: Exception) {
            statusView.text = "Firebase init error: ${error.message}"
        }
    }

    private fun refresh() {
        val token = store.token()
        tokenView.text = if (token == null) {
            "Token: not requested"
        } else {
            "Token: acquired (length ${token.length})"
        }
        messageView.text = "Last message:\n${store.lastMessage() ?: "none"}"
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == REQUEST_NOTIFICATIONS) {
            Toast.makeText(this, "Notification permission updated", Toast.LENGTH_SHORT).show()
        }
    }

    private fun label(text: CharSequence, size: Float, colorId: Int, bold: Boolean): TextView =
        TextView(this).apply {
            this.text = text
            textSize = size
            setTextColor(color(colorId))
            if (bold) setTypeface(typeface, Typeface.BOLD)
        }

    private fun button(text: String, accent: Boolean = true): Button =
        Button(this).apply {
            this.text = text
            isAllCaps = false
            textSize = 14f
            setTextColor(color(if (accent) R.color.on_accent else R.color.text_primary))
            background = rounded(
                color(if (accent) R.color.accent else R.color.field),
                12,
                color(R.color.stroke)
            )
            stateListAnimator = null
            minHeight = dp(44)
        }

    private fun marginTop(topDp: Int): LinearLayout.LayoutParams =
        LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = dp(topDp) }

    private fun rounded(fill: Int, radiusDp: Int, stroke: Int): GradientDrawable =
        GradientDrawable().apply {
            setColor(fill)
            cornerRadius = dp(radiusDp).toFloat()
            setStroke(dp(1), stroke)
        }

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).roundToInt()

    private fun color(id: Int): Int = getColor(id)

    private companion object {
        const val REQUEST_NOTIFICATIONS = 9001
    }
}
