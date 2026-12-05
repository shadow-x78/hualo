package dev.hualo.cleanroom.core

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log

class TokenRequestReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != TokenRegistrar.ACTION_TOKEN_REQUEST) return
        CoreServiceStarter.start(context)

        val pending = goAsync()
        Thread({
            try {
                TokenRegistrar.handle(context, intent)
            } catch (error: Exception) {
                Log.w(TAG, "Token request failed", error)
                TokenRegistrar.replyFailure(context, intent, "SERVICE_NOT_AVAILABLE")
            } finally {
                pending.finish()
            }
        }, "hualo-token-register").start()
    }

    private companion object {
        const val TAG = "HualoCoreToken"
    }
}
