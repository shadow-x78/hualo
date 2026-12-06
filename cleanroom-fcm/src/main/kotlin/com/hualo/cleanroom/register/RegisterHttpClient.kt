package com.hualo.cleanroom.register

import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.nio.charset.StandardCharsets

class RegisterHttpClient(
    private val endpoint: String = RegisterRequest.ENDPOINT
) {
    fun register(
        request: RegisterRequest,
        connectTimeoutMillis: Int = 15_000,
        readTimeoutMillis: Int = 30_000
    ): RegisterResponse {
        val body = request.formBody().toByteArray(StandardCharsets.UTF_8)
        var target = URL(endpoint)
        var redirects = 0

        while (true) {
            val connection = target.openConnection() as HttpURLConnection
            try {
                connection.requestMethod = "POST"
                connection.doOutput = true
                connection.setFixedLengthStreamingMode(body.size)
                connection.connectTimeout = connectTimeoutMillis
                connection.readTimeout = readTimeoutMillis
                for ((name, value) in request.headers()) {
                    connection.setRequestProperty(name, value)
                }
                connection.outputStream.use { it.write(body) }

                val status = connection.responseCode
                if (status in 300..399) {
                    val location = connection.getHeaderField("Location")
                        ?: throw IOException("Registration returned HTTP $status without Location")
                    if (++redirects > 3) {
                        throw IOException("Registration exceeded the redirect limit")
                    }
                    target = URL(target, location)
                    continue
                }

                val stream = if (status in 200..299) connection.inputStream else connection.errorStream
                val text = stream?.bufferedReader(StandardCharsets.UTF_8)?.use { it.readText() }.orEmpty()
                if (text.isEmpty() && status !in 200..299) {
                    throw IOException("Registration failed with HTTP $status")
                }
                return parseRegisterResponse(text)
            } finally {
                connection.disconnect()
            }
        }
    }
}
