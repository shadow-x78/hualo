package com.hualo.cleanroom.core

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        CoreServiceStarter.start(context)
        CoreWatchdog.scheduleRetry(context)
    }
}
