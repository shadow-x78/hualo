package com.hualo.relaysender

import com.hualo.contracts.diagnostics.MiniJson
import com.hualo.relay.RelayCrypto
import com.hualo.relay.RelayNotification
import com.hualo.relay.tls.RelayTlsClient
import java.net.URL
import javax.net.ssl.HttpsURLConnection
import java.nio.charset.StandardCharsets
import java.util.concurrent.Executors

object RelayClient {
    private val executor = Executors.newSingleThreadExecutor { runnable ->
        Thread(runnable, "hualo-relay-send").apply { isDaemon = true }
    }

    fun send(
        config: RelayConfig,
        notification: RelayNotification,
        callback: ((Boolean, String) -> Unit)? = null
    ) {
        executor.execute {
            val result = try {
                val endpoint = if (config.url.endsWith("/notify")) {
                    config.url
                } else {
                    config.url.trimEnd('/') + "/notify"
                }
                val target = URL(endpoint)
                if (!target.protocol.equals("https", ignoreCase = true)) {
                    throw IllegalArgumentException("TLS relay URL required")
                }
                val plaintext = MiniJson.write(
                    MiniJson.obj(
                        "package" to notification.packageName,
                        "app_label" to notification.appLabel,
                        "id" to notification.sourceId,
                        "title" to notification.title,
                        "body" to notification.body,
                        "sub_text" to notification.subText,
                        "channel_id" to notification.channelId,
                        "channel_name" to notification.channelName,
                        "color" to notification.color,
                        "when" to (notification.whenMillis ?: System.currentTimeMillis()),
                        "category" to notification.category,
                        "number" to notification.number,
                        "small_icon" to notification.smallIconBase64,
                        "large_icon" to notification.largeIconBase64
                    )
                ).toByteArray(StandardCharsets.UTF_8)
                val envelope = RelayCrypto.create(config.token, plaintext)
                val payload = envelope.body.toByteArray(StandardCharsets.UTF_8)

                val connection = target.openConnection() as HttpsURLConnection
                try {
                    connection.sslSocketFactory = RelayTlsClient.socketFactory(config.fingerprint)
                    connection.hostnameVerifier = RelayTlsClient.pinnedHostnameVerifier
                    connection.requestMethod = "POST"
                    connection.doOutput = true
                    connection.setFixedLengthStreamingMode(payload.size)
                    connection.connectTimeout = 8_000
                    connection.readTimeout = 8_000
                    connection.setRequestProperty("Content-Type", "application/octet-stream")
                    connection.setRequestProperty("X-Hualo-Timestamp", envelope.timestampMillis.toString())
                    connection.setRequestProperty("X-Hualo-Nonce", envelope.nonce)
                    connection.setRequestProperty("X-Hualo-Signature", envelope.signature)
                    connection.outputStream.use { it.write(payload) }
                    val status = connection.responseCode
                    val text = (if (status in 200..299) connection.inputStream else connection.errorStream)
                        ?.bufferedReader(StandardCharsets.UTF_8)?.use { it.readText() }.orEmpty()
                    (status in 200..299) to text
                } finally {
                    connection.disconnect()
                }
            } catch (error: Exception) {
                false to (error.message ?: error.javaClass.simpleName)
            }
            callback?.invoke(result.first, result.second)
        }
    }
}
