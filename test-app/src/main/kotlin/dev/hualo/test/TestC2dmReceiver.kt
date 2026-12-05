package dev.hualo.test

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import dev.hualo.transport.fcm.FcmBroadcastContract

class TestC2dmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != FcmBroadcastContract.ACTION_RECEIVE) return

        val serviceIntent = Intent(context, TestMessagingService::class.java)
            .setAction(FcmBroadcastContract.MESSAGING_EVENT_ACTION)
        intent.extras?.let { serviceIntent.putExtras(it) }

        try {
            context.startForegroundService(serviceIntent)
        } catch (_: Exception) {
            val pending = goAsync()
            try {
                TestMessageProcessor.process(context, intent.extras)
            } finally {
                pending.finish()
            }
        }
    }
}
