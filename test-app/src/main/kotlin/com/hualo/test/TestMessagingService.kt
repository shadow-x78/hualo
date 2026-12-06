package com.hualo.test

import android.app.Service
import android.content.Intent
import android.os.IBinder
import com.hualo.transport.fcm.FcmBroadcastContract

class TestMessagingService : Service() {

    override fun onCreate() {
        super.onCreate()
        TestNotifier.ensureChannels(this)
        startForeground(FOREGROUND_NOTIFICATION_ID, TestNotifier.foregroundNotification(this))
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == FcmBroadcastContract.MESSAGING_EVENT_ACTION) {
            TestMessageProcessor.process(this, intent.extras)
        }
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf(startId)
        return START_NOT_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private companion object {
        const val FOREGROUND_NOTIFICATION_ID = 4101
    }
}
