package com.hualo.cleanroom.core

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.os.Build
import android.os.IBinder
import android.util.Log
import com.hualo.cleanroom.mcs.McsClient
import com.hualo.cleanroom.mcs.McsDataMessage
import com.hualo.cleanroom.mcs.McsListener
import com.hualo.cleanroom.mcs.McsLoginRequest
import com.hualo.cleanroom.mcs.McsSetting
import com.hualo.cleanroom.mcs.SocketMcsTransport
import java.io.IOException
import java.net.SocketTimeoutException
import java.util.concurrent.atomic.AtomicBoolean

class McsService : Service() {
    private val running = AtomicBoolean(false)
    private var worker: Thread? = null

    private val store by lazy { CoreStore(this) }

    private val listener = object : McsListener {
        override fun onMessage(message: McsDataMessage) {
            MessageDispatcher.dispatch(this@McsService, message)
            val persistentId = message.persistentId ?: message.id
            if (!persistentId.isNullOrEmpty()) {
                store.rememberPersistentId(persistentId)
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        createChannel()
        startForeground(
            NOTIFICATION_ID,
            buildNotification(getString(R.string.notification_connecting))
        )
        running.set(true)
        worker = Thread({ connectLoop() }, "hualo-mcs").apply { start() }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int = START_STICKY

    override fun onDestroy() {
        running.set(false)
        worker?.interrupt()
        worker = null
        stopForeground(STOP_FOREGROUND_REMOVE)
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun connectLoop() {
        var backoffMillis = 5_000L
        while (running.get()) {
            var transport: SocketMcsTransport? = null
            try {
                val identity = CheckinManager.ensure(this)
                    ?: throw IOException("Check-in did not produce a device identity")

                transport = SocketMcsTransport(readTimeoutMillis = 300_000)
                val client = McsClient(transport, listener, heartbeatIntervalMillis = 0)
                val login = McsLoginRequest(
                    id = "android-${Build.VERSION.SDK_INT}",
                    user = identity.androidId.toString(),
                    resource = identity.androidId.toString(),
                    authToken = identity.securityToken.toString(),
                    deviceId = "android-" + java.lang.Long.toHexString(identity.androidId),
                    settings = listOf(McsSetting("new_vc", "1")),
                    receivedPersistentIds = store.loadPersistentIds()
                )

                val response = client.connect(login)
                val loginError = response.error
                if (loginError != null) {
                    throw IOException("MCS login failed: ${loginError.message ?: loginError.code}")
                }
                updateNotification(getString(R.string.notification_connected))
                CoreWatchdog.scheduleSafety(this)
                backoffMillis = 5_000L

                while (running.get()) {
                    try {
                        if (!client.pollOnce()) break
                    } catch (_: SocketTimeoutException) {
                        client.sendHeartbeat()
                    }
                }
            } catch (error: Exception) {
                if (running.get()) {
                    Log.w(TAG, "MCS connection ended", error)
                    updateNotification(getString(R.string.notification_reconnecting))
                    CoreWatchdog.scheduleRetry(this)
                }
            } finally {
                transport?.close()
            }

            if (!running.get()) break
            try {
                Thread.sleep(backoffMillis)
            } catch (_: InterruptedException) {
                break
            }
            backoffMillis = (backoffMillis * 2).coerceAtMost(5L * 60L * 1000L)
        }
    }

    private fun createChannel() {
        val manager = getSystemService(NotificationManager::class.java)
        if (manager.getNotificationChannel(CHANNEL_ID) == null) {
            manager.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_ID,
                    getString(R.string.channel_core),
                    NotificationManager.IMPORTANCE_LOW
                )
            )
        }
    }

    private fun buildNotification(text: String): Notification =
        Notification.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(getString(R.string.notification_title))
            .setContentText(text)
            .setOngoing(true)
            .build()

    private fun updateNotification(text: String) {
        try {
            getSystemService(NotificationManager::class.java)
                .notify(NOTIFICATION_ID, buildNotification(text))
        } catch (error: Exception) {
            Log.w(TAG, "Could not update the foreground notification", error)
        }
    }

    private companion object {
        const val TAG = "HualoCoreMcs"
        const val CHANNEL_ID = "hualo_core"
        const val NOTIFICATION_ID = 7001
    }
}
