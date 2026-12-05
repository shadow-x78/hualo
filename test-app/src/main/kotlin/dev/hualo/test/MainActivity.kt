package dev.hualo.test

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import dev.hualo.transport.fcm.FcmBroadcastContract

class MainActivity : Activity() {

    private val ui by lazy { UiKit(this) }

    private lateinit var receiverStatus: TextView
    private lateinit var messageView: TextView
    private lateinit var errorView: TextView
    private lateinit var rawView: TextView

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

        root.addView(ui.textView(getString(R.string.app_name), 28f, ui.color(R.color.text_primary), true))
        root.addView(
            ui.body(getString(R.string.screen_subtitle)),
            ui.withTopMargin(LinearLayout.LayoutParams.WRAP_CONTENT, 4)
        )

        buildReceiverCard(root)
        buildMessageCard(root)
        buildInstructionsCard(root)

        setContentView(scroll)
    }

    override fun onResume() {
        super.onResume()
        refresh()
    }

    private fun buildReceiverCard(root: LinearLayout) {
        val card = ui.card()
        card.addView(ui.cardTitle(getString(R.string.receiver_card_title)))
        receiverStatus = ui.caption("")
        card.addView(receiverStatus, ui.withTopMargin(LinearLayout.LayoutParams.WRAP_CONTENT, 10))

        val actions = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val refreshButton = ui.button(getString(R.string.refresh), accent = false)
        refreshButton.setOnClickListener { refresh() }
        actions.addView(refreshButton)

        if (Build.VERSION.SDK_INT >= 33) {
            val notificationsButton = ui.button(getString(R.string.request_notifications), accent = false)
            notificationsButton.setOnClickListener { requestNotificationPermission() }
            actions.addView(
                notificationsButton,
                LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { leftMargin = ui.dp(10) }
            )
        }

        val openButton = ui.button(getString(R.string.open_control), accent = false)
        openButton.setOnClickListener { openControlApp() }
        actions.addView(
            openButton,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { leftMargin = ui.dp(10) }
        )
        card.addView(actions, ui.withTopMargin(LinearLayout.LayoutParams.WRAP_CONTENT, 12))

        root.addView(card, ui.withTopMargin(LinearLayout.LayoutParams.WRAP_CONTENT, 14))
    }

    private fun buildMessageCard(root: LinearLayout) {
        val card = ui.card()
        card.addView(ui.cardTitle(getString(R.string.last_message_title)))

        messageView = ui.body(getString(R.string.no_messages))
        messageView.gravity = Gravity.START
        card.addView(messageView, ui.withTopMargin(LinearLayout.LayoutParams.WRAP_CONTENT, 10))

        errorView = ui.caption("").apply { setTextColor(ui.color(R.color.danger)) }
        errorView.visibility = TextView.GONE
        card.addView(errorView, ui.withTopMargin(LinearLayout.LayoutParams.WRAP_CONTENT, 8))

        rawView = ui.monospace("").apply { setTextIsSelectable(true) }
        rawView.visibility = TextView.GONE
        card.addView(rawView, ui.withTopMargin(LinearLayout.LayoutParams.WRAP_CONTENT, 10))

        root.addView(card, ui.withTopMargin(LinearLayout.LayoutParams.WRAP_CONTENT, 14))
    }

    private fun buildInstructionsCard(root: LinearLayout) {
        val card = ui.card()
        card.addView(ui.cardTitle(getString(R.string.instructions_title)))
        card.addView(
            ui.body(getString(R.string.instructions_body)),
            ui.withTopMargin(LinearLayout.LayoutParams.WRAP_CONTENT, 8)
        )
        root.addView(card, ui.withTopMargin(LinearLayout.LayoutParams.WRAP_CONTENT, 14))
    }

    private fun refresh() {
        val permissionDefined = try {
            packageManager.getPermissionInfo(FcmBroadcastContract.PERMISSION_SEND, 0)
            true
        } catch (_: PackageManager.NameNotFoundException) {
            false
        }
        val controlInstalled = try {
            packageManager.getPackageInfo(CONTROL_PACKAGE, 0)
            true
        } catch (_: PackageManager.NameNotFoundException) {
            false
        }

        receiverStatus.text = getString(
            R.string.receiver_status,
            getString(if (permissionDefined) R.string.value_defined else R.string.value_missing),
            getString(if (controlInstalled) R.string.value_installed else R.string.value_missing)
        )

        val store = TestMessageStore(this)
        messageView.text = store.lastSummary() ?: getString(R.string.no_messages)

        val error = store.lastError()
        errorView.text = error?.let { getString(R.string.error_format, it) } ?: ""
        errorView.visibility = if (error == null) TextView.GONE else TextView.VISIBLE

        val raw = store.lastJson()
        rawView.text = raw ?: ""
        rawView.visibility = if (raw == null) TextView.GONE else TextView.VISIBLE
    }

    private fun requestNotificationPermission() {
        if (Build.VERSION.SDK_INT < 33) return
        requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), REQUEST_NOTIFICATIONS)
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode != REQUEST_NOTIFICATIONS) return
        val granted = grantResults.isNotEmpty() &&
            grantResults[0] == PackageManager.PERMISSION_GRANTED
        toast(getString(if (granted) R.string.notifications_granted else R.string.notifications_denied))
    }

    private fun openControlApp() {
        val intent = packageManager.getLaunchIntentForPackage(CONTROL_PACKAGE)
        if (intent == null) {
            toast(getString(R.string.control_not_installed))
            return
        }
        startActivity(intent)
    }

    private fun toast(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }

    private companion object {
        const val CONTROL_PACKAGE = "dev.hualo.core"
        const val REQUEST_NOTIFICATIONS = 4102
    }
}
