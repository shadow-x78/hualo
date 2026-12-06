package com.hualo.securityprobe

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
            val nested = bundle?.getBundle("data")
            val hasToken = !(nested ?: bundle)?.getString("registration_id").isNullOrEmpty()
            val error = (nested ?: bundle)?.getString("error")
                ?: bundle?.getString("error")
                ?: nested?.getString("unregistered")
            val ack = bundle?.getBoolean("ack") == true
            val unsupported = bundle?.getBoolean("unsupported") == true
            resultView.text = "reply received\nwhat=${message.what}\n" +
                "token=$hasToken\nerror=$error\nack=$ack\nunsupported=$unsupported"
        }
    }

    private var pendingAction: (() -> Unit)? = null

    private val connection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
            messenger = service?.let { Messenger(it) }
            pendingAction?.invoke()
            pendingAction = null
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
            setText("com.hualo.fcmtest")
            setSingleLine()
        }
        root.addView(claimedField, topMargin(10))

        root.addView(
            Button(this).apply {
                text = "Send forged request"
                isAllCaps = false
                setOnClickListener { bindAndSend { sendForgedRequest() } }
            },
            topMargin(16)
        )

        root.addView(
            Button(this).apply {
                text = "Modern binder: register (what=1)"
                isAllCaps = false
                setOnClickListener { bindAndSend { sendModern(CALL_REGISTER) } }
            },
            topMargin(10)
        )
        root.addView(
            Button(this).apply {
                text = "Modern binder: message handled (what=3)"
                isAllCaps = false
                setOnClickListener { bindAndSend { sendModern(CALL_MESSAGE_HANDLED) } }
            },
            topMargin(10)
        )
        root.addView(
            Button(this).apply {
                text = "Modern binder: retain proxied (what=4)"
                isAllCaps = false
                setOnClickListener { bindAndSend { sendModern(CALL_RETAIN_PROXIED) } }
            },
            topMargin(10)
        )
        root.addView(
            Button(this).apply {
                text = "Modern binder: get proxied (what=5)"
                isAllCaps = false
                setOnClickListener { bindAndSend { sendModern(CALL_GET_PROXIED) } }
            },
            topMargin(10)
        )

        resultView = TextView(this).apply {
            text = "idle"
            textSize = 13f
            setPadding(0, dp(18), 0, 0)
        }
        root.addView(resultView)

        setContentView(scroll)
    }

    private fun bindAndSend(action: () -> Unit) {
        if (messenger != null) {
            action()
            return
        }
        pendingAction = action
        val intent = Intent("com.google.android.c2dm.intent.REGISTER")
            .setPackage("com.google.android.gms")
        val bound = bindService(intent, connection, Context.BIND_AUTO_CREATE)
        resultView.text = if (bound) "binding to core" else "bind failed"
    }

    private fun sendModern(what: Int) {
        val sender = senderField.text.toString().trim()
        val claimed = claimedField.text.toString().trim()
        if (sender.isEmpty() || claimed.isEmpty()) {
            resultView.text = "sender and claimed package are required"
            return
        }

        val inner = Bundle().apply {
            putString("sender", sender)
            putString("subtype", sender)
            putString("scope", "*")
            putString("gmp_app_id", "1:$sender:android:0000000000000000")
            putString("gmsv", "252432036")
            putString("osv", "29")
            putString("app_ver", "1")
            putString("app_ver_name", "1.0")
            putString("firebase-app-name-hash", "probe")
            if (what != CALL_REGISTER) {
                putString("google.message_id", "hualo-probe")
                putInt("google.product_id", 111881501)
            }
        }
        inner.putString("delete", "0")
        val data = Bundle().apply {
            putBoolean("oneWay", what != CALL_REGISTER && what != CALL_GET_PROXIED)
            putString("pkg", claimed)
            putBundle("data", inner)
        }
        val message = Message.obtain(null, what, 41, 0).apply {
            this.data = data
            replyTo = Messenger(replyHandler)
        }

        try {
            messenger?.send(message)
            resultView.text = "modern request sent\nwhat=$what\nclaimed=$claimed"
        } catch (error: Exception) {
            resultView.text = "send failed: ${error.message}"
        }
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

    private companion object {
        const val CALL_REGISTER = 1
        const val CALL_MESSAGE_HANDLED = 3
        const val CALL_RETAIN_PROXIED = 4
        const val CALL_GET_PROXIED = 5
    }
}
