package dev.hualo.relaysender

import dev.hualo.contracts.diagnostics.MiniJson
import java.net.HttpURLConnection
import java.net.URL
import java.nio.charset.StandardCharsets
import java.util.concurrent.Executors

object RelayClient {
    private val executor = Executors.newSingleThreadExecutor { runnable ->
        Thread(runnable, "hualo-relay-send").apply { isDaemon = true }
    }

    fun send(
        config: RelayConfig,
        packageName: String,
        id: String,
        title: String,
        body: String,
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
                val payload = MiniJson.write(
                    MiniJson.obj(
                        "package" to packageName,
                        "id" to id,
                        "title" to title,
                        "body" to body,
                        "when" to System.currentTimeMillis()
                    )
                ).toByteArray(StandardCharsets.UTF_8)

                val connection = target.openConnection() as HttpURLConnection
                try {
                    connection.requestMethod = "POST"
                    connection.doOutput = true
                    connection.setFixedLengthStreamingMode(payload.size)
                    connection.connectTimeout = 8_000
                    connection.readTimeout = 8_000
                    connection.setRequestProperty("Content-Type", "application/json")
                    connection.setRequestProperty("X-Hualo-Token", config.token)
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
