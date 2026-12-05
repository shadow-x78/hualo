package dev.hualo.control

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.SystemClock
import dev.hualo.gmscore.GmsCoreRuntime

object PushWatchdog {
    const val CORE_PACKAGE = GmsCoreRuntime.GMS_PACKAGE
    const val TRIGGER_RECEIVER = "org.microg.gms.gcm.TriggerReceiver"
    const val ACTION_RECONNECT = "org.microg.gms.gcm.RECONNECT"

    private const val INTERVAL_MILLIS = 15L * 60L * 1000L
    private const val REQUEST_CODE = 4200

    fun ensureScheduled(context: Context) {
        if (GmsCoreRuntime.coreInfo(context) == null) return
        val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            REQUEST_CODE,
            Intent(context, WatchdogReceiver::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.setInexactRepeating(
            AlarmManager.ELAPSED_REALTIME_WAKEUP,
            SystemClock.elapsedRealtime() + INTERVAL_MILLIS,
            INTERVAL_MILLIS,
            pendingIntent
        )
    }

    fun triggerCore(context: Context) {
        if (GmsCoreRuntime.coreInfo(context) == null) return
        val intent = Intent(ACTION_RECONNECT)
            .setComponent(ComponentName(CORE_PACKAGE, TRIGGER_RECEIVER))
            .addFlags(Intent.FLAG_INCLUDE_STOPPED_PACKAGES)
        try {
            context.sendBroadcast(intent)
        } catch (_: Exception) {
        }
    }
}

class WatchdogReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        PushWatchdog.triggerCore(context)
        PushWatchdog.ensureScheduled(context)
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        PushWatchdog.ensureScheduled(context)
        PushWatchdog.triggerCore(context)
    }
}
