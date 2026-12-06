package dev.hualo.securityprobe

import android.app.Activity
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.graphics.Typeface
import android.os.Bundle
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.Message
import android.os.Messenger
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

class MainActivity : Activity() {
    private lateinit var senderField: EditText
    private lateinit var claimedField: EditText
    private lateinit var resultView: TextView
    private var messenger: Messenger? = null

    private val replyHandler = object : Handler(Looper.getMainLooper()) {
        override fun handleMessage(message: Message) {
            val intent = message.obj as? Intent
            val bundle = intent?.extras ?: message.data
            val hasToken = !bundle?.getString("registration_id").isNullOrEmpty()
            val error = bundle?.getString("error") ?: bundle?.getString("unregistered")
            resultView.text = "reply received\ntoken=${hasToken}\nerror=$error"
        }
    }

    private val connection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
            messenger = service?.let { Messenger(it) }
            sendForgedRequest()
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            messenger = null
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val scroll = ScrollView(this).apply { isFillViewport = true }
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(24), dp(32), dp(24), dp(24))
        }
        scroll.addView(root)

        root.addView(
            TextView(this).apply {
                text = "Hualo Security Probe"
                textSize = 24f
                setTypeface(typeface, Typeface.BOLD)
            }
        )
        root.addView(
            TextView(this).apply {
                text = "Sends a legacy GMS token request with a forged package claim. The core must resolve the caller package, not the claim."
                textSize = 13f
                setPadding(0, dp(10), 0, 0)
            }
        )

        senderField = EditText(this).apply {
            hint = "Firebase sender ID"
            setText(intent?.getStringExtra("sender").orEmpty())
            setSingleLine()
        }
        root.addView(senderField, topMargin(18))

        claimedField = EditText(this).apply {
            hint = "Forged package claim"
            setText("dev.hualo.fcmtest")
            setSingleLine()
        }
        root.addView(claimedField, topMargin(10))

        root.addView(
            Button(this).apply {
                text = "Send forged request"
                isAllCaps = false
                setOnClickListener { bindAndSend() }
            },
            topMargin(16)
        )

        resultView = TextView(this).apply {
            text = "idle"
            textSize = 13f
            setPadding(0, dp(18), 0, 0)
        }
        root.addView(resultView)

        setContentView(scroll)
    }

    private fun bindAndSend() {
        if (messenger != null) {
            sendForgedRequest()
            return
        }
        val intent = Intent("com.google.android.c2dm.intent.REGISTER")
            .setPackage("com.google.android.gms")
        val bound = bindService(intent, connection, Context.BIND_AUTO_CREATE)
        resultView.text = if (bound) "binding to core" else "bind failed"
    }

    private fun sendForgedRequest() {
        val sender = senderField.text.toString().trim()
        val claimed = claimedField.text.toString().trim()
        if (sender.isEmpty() || claimed.isEmpty()) {
            resultView.text = "sender and claimed package are required"
            return
        }

        val inner = Bundle().apply {
            putString("pkg", claimed)
            putString("sender", sender)
            putString("subtype", sender)
        }
        val data = Bundle().apply {
            putString("pkg", claimed)
            putString("sender", sender)
            putString("subtype", sender)
            putBundle("data", inner)
        }
        val message = Message.obtain(null, 0, 1, 0).apply {
            this.data = data
            replyTo = Messenger(replyHandler)
        }

        try {
            messenger?.send(message)
            resultView.text = "forged request sent\nclaimed=$claimed"
        } catch (error: Exception) {
            resultView.text = "send failed: ${error.message}"
        }
    }

    override fun onDestroy() {
        try {
            unbindService(connection)
        } catch (_: Exception) {
        }
        super.onDestroy()
    }

    private fun topMargin(topDp: Int): LinearLayout.LayoutParams =
        LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = dp(topDp) }

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density + 0.5f).toInt()
}
