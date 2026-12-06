package dev.hualo.control

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.IBinder
import android.util.Log
import dev.hualo.contracts.diagnostics.JsonValue
import dev.hualo.contracts.diagnostics.MiniJson
import dev.hualo.relay.RelayCrypto
import dev.hualo.relay.RelayEnvelope
import java.io.BufferedInputStream
import java.io.InputStream
import java.io.OutputStream
import java.net.ServerSocket
import java.net.Socket
import java.net.SocketException
import java.nio.charset.StandardCharsets
import java.util.concurrent.ArrayBlockingQueue
import java.util.concurrent.RejectedExecutionException
import java.util.concurrent.ThreadPoolExecutor
import java.util.concurrent.TimeUnit
import javax.net.ssl.SSLException
import javax.net.ssl.SSLSocket

class RelayService : Service() {
    private var running = false
    private var server: ServerSocket? = null
    private var thread: Thread? = null
    private lateinit var clients: ThreadPoolExecutor
    private val recentNonces = object : LinkedHashMap<String, Long>(256, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Long>?): Boolean =
            size > MAX_NONCES
    }

    override fun onCreate() {
        super.onCreate()
        createChannels()
        startForeground(
            SERVICE_NOTIFICATION_ID,
            buildServiceNotification()
        )
        running = true
        clients = ThreadPoolExecutor(
            MAX_CLIENTS,
            MAX_CLIENTS,
            0L,
            TimeUnit.MILLISECONDS,
            ArrayBlockingQueue(MAX_PENDING_CLIENTS),
            ThreadPoolExecutor.AbortPolicy()
        )
        thread = Thread({ serve() }, "hualo-relay").apply { start() }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int = START_STICKY

    override fun onDestroy() {
        running = false
        try {
            server?.close()
        } catch (_: Exception) {
        }
        thread?.interrupt()
        thread = null
        if (::clients.isInitialized) {
            clients.shutdownNow()
        }
        stopForeground(STOP_FOREGROUND_REMOVE)
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun serve() {
        try {
            val identity = RelayTlsStore(this).identity()
            val socket = identity.serverContext().serverSocketFactory
                .createServerSocket(RelaySettings.PORT)
            server = socket
            while (running) {
                val client = try {
                    socket.accept()
                } catch (_: Exception) {
                    break
                }
                try {
                    clients.execute { handle(client) }
                } catch (_: RejectedExecutionException) {
                    try {
                        client.close()
                    } catch (_: Exception) {
                    }
                }
            }
        } catch (error: Exception) {
            Log.w(TAG, "Relay server stopped", error)
        }
    }

    private fun handle(client: Socket) {
        try {
            client.soTimeout = 10_000
            if (client is SSLSocket) {
                client.startHandshake()
            }
            val input = BufferedInputStream(client.getInputStream())
            val requestLine = readLine(input) ?: return respond(client, 400, "bad request")
            val parts = requestLine.split(' ')
            if (parts.size < 2) return respond(client, 400, "bad request")
            val method = parts[0]
            val path = parts[1].substringBefore('?')

            val headers = LinkedHashMap<String, String>()
            while (true) {
                val line = readLine(input) ?: break
                if (line.isEmpty()) break
                val separator = line.indexOf(':')
                if (separator > 0) {
                    headers[line.substring(0, separator).trim().lowercase()] =
                        line.substring(separator + 1).trim()
                }
            }

            if (method != "POST" || path != "/notify") {
                return respond(client, 404, "not found")
            }
            val timestamp = headers["x-hualo-timestamp"]?.toLongOrNull()
            val nonce = headers["x-hualo-nonce"]
            val signature = headers["x-hualo-signature"]
            if (timestamp == null || nonce == null || signature == null) {
                return respond(client, 401, "missing authentication")
            }

            val length = headers["content-length"]?.toIntOrNull() ?: 0
            if (length <= 0 || length > MAX_BODY_BYTES) {
                return respond(client, 413, "invalid body size")
            }
            val body = ByteArray(length)
            var offset = 0
            while (offset < length) {
                val read = input.read(body, offset, length - offset)
                if (read < 0) break
                offset += read
            }

            val settings = RelaySettings(this)
            val plaintext = RelayCrypto.open(
                settings.token(),
                RelayEnvelope(timestamp, nonce, String(body, StandardCharsets.UTF_8), signature)
            ) ?: return respond(client, 401, "invalid authentication")
            if (!acceptNonce(nonce)) {
                return respond(client, 401, "replayed request")
            }

            val root = MiniJson.parse(String(plaintext, StandardCharsets.UTF_8)) as? JsonValue.Obj
                ?: return respond(client, 400, "invalid json")
            val title = (root.fields["title"] as? JsonValue.Str)?.value ?: "Relay notification"
            val text = (root.fields["body"] as? JsonValue.Str)?.value ?: ""
            val packageName = (root.fields["package"] as? JsonValue.Str)?.value ?: "unknown"
            val sourceId = (root.fields["id"] as? JsonValue.Str)?.value ?: title
            postNotification(title, text, packageName, sourceId)
            respond(client, 200, "ok")
        } catch (_: SocketException) {
        } catch (_: SSLException) {
        } catch (error: Exception) {
            Log.w(TAG, "Relay request failed", error)
            try {
                respond(client, 500, "error")
            } catch (_: Exception) {
            }
        } finally {
            try {
                client.close()
            } catch (_: Exception) {
            }
        }
    }

    private fun postNotification(title: String, text: String, packageName: String, sourceId: String) {
        if (Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) !=
            android.content.pm.PackageManager.PERMISSION_GRANTED
        ) {
            Log.w(TAG, "Relay notification skipped: POST_NOTIFICATIONS not granted")
            return
        }
        val launch = packageManager.getLaunchIntentForPackage(packageName)
        val pendingIntent = PendingIntent.getActivity(
            this,
            0,
            launch ?: Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = Notification.Builder(this, CHANNEL_RELAY)
            .setSmallIcon(R.drawable.ic_launcher)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(Notification.BigTextStyle().bigText(text))
            .setSubText(packageName)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .build()
        val id = (packageName + sourceId).hashCode() and 0x7FFFFFFF
        getSystemService(NotificationManager::class.java).notify(id, notification)
    }

    private fun respond(client: Socket, status: Int, message: String) {
        val body = MiniJson.write(MiniJson.obj("status" to message))
            .toByteArray(StandardCharsets.UTF_8)
        val header = "HTTP/1.1 $status ${statusText(status)}\r\n" +
            "Content-Type: application/json\r\n" +
            "Content-Length: ${body.size}\r\n" +
            "Connection: close\r\n\r\n"
        val output: OutputStream = client.getOutputStream()
        output.write(header.toByteArray(StandardCharsets.UTF_8))
        output.write(body)
        output.flush()
    }

    private fun statusText(status: Int): String = when (status) {
        200 -> "OK"
        400 -> "Bad Request"
        401 -> "Unauthorized"
        404 -> "Not Found"
        413 -> "Payload Too Large"
        else -> "Internal Server Error"
    }

    private fun readLine(input: InputStream): String? {
        val builder = StringBuilder()
        while (true) {
            val value = input.read()
            if (value < 0) return if (builder.isEmpty()) null else builder.toString()
            if (value == '\n'.code) {
                if (builder.endsWith("\r")) builder.setLength(builder.length - 1)
                return builder.toString()
            }
            builder.append(value.toChar())
            if (builder.length > MAX_LINE_BYTES) return null
        }
    }

    @Synchronized
    private fun acceptNonce(nonce: String): Boolean {
        val now = System.currentTimeMillis()
        val iterator = recentNonces.entries.iterator()
        while (iterator.hasNext()) {
            if (now - iterator.next().value > NONCE_WINDOW_MILLIS) {
                iterator.remove()
            }
        }
        if (recentNonces.containsKey(nonce)) return false
        recentNonces[nonce] = now
        return true
    }

    private fun createChannels() {
        val manager = getSystemService(NotificationManager::class.java)
        if (manager.getNotificationChannel(CHANNEL_RELAY) == null) {
            manager.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_RELAY,
                    getString(R.string.relay_channel),
                    NotificationManager.IMPORTANCE_HIGH
                )
            )
        }
        if (manager.getNotificationChannel(CHANNEL_SERVICE) == null) {
            manager.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_SERVICE,
                    getString(R.string.relay_service_channel),
                    NotificationManager.IMPORTANCE_LOW
                )
            )
        }
    }

    private fun buildServiceNotification(): Notification =
        Notification.Builder(this, CHANNEL_SERVICE)
            .setSmallIcon(R.drawable.ic_launcher)
            .setContentTitle(getString(R.string.relay_service_title))
            .setContentText(getString(R.string.relay_service_text))
            .setOngoing(true)
            .build()

    companion object {
        private const val TAG = "HualoRelay"
        private const val CHANNEL_RELAY = "hualo_relay"
        private const val CHANNEL_SERVICE = "hualo_relay_service"
        private const val SERVICE_NOTIFICATION_ID = 8100
        private const val MAX_CLIENTS = 4
        private const val MAX_NONCES = 256
        private const val NONCE_WINDOW_MILLIS = 10L * 60L * 1000L
        private const val MAX_PENDING_CLIENTS = 32
        private const val MAX_BODY_BYTES = 64 * 1024
        private const val MAX_LINE_BYTES = 8 * 1024

        fun start(context: Context) {
            val intent = Intent(context, RelayService::class.java)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, RelayService::class.java))
        }
    }
}
