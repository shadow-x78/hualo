package dev.hualo.cleanroom.checkin

import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream

class CheckinHttpClient(
    private val endpoint: String = CheckinCodec.ENDPOINT,
    private val userAgent: String = "Android-Checkin/2.0 (vbox86p JLS36G); gzip"
) {
    fun checkin(request: ByteArray, connectTimeoutMillis: Int = 15_000, readTimeoutMillis: Int = 30_000): CheckinResult {
        val connection = URL(endpoint).openConnection() as HttpURLConnection
        try {
            connection.requestMethod = "POST"
            connection.doOutput = true
            connection.connectTimeout = connectTimeoutMillis
            connection.readTimeout = readTimeoutMillis
            connection.setRequestProperty("Content-type", "application/x-protobuffer")
            connection.setRequestProperty("Content-Encoding", "gzip")
            connection.setRequestProperty("User-Agent", userAgent)
            connection.setRequestProperty("Accept-Encoding", "gzip")

            GZIPOutputStream(connection.outputStream).use { it.write(request) }

            val status = connection.responseCode
            if (status !in 200..299) {
                val errorBody = connection.errorStream?.bufferedReader()?.use { it.readText() }
                throw IOException("Check-in failed with HTTP $status: ${errorBody ?: "no body"}")
            }

            val encoding = connection.getHeaderField("Content-Encoding")
            val responseBytes = if (encoding.equals("gzip", ignoreCase = true)) {
                GZIPInputStream(connection.inputStream).use { it.readBytes() }
            } else {
                connection.inputStream.use { it.readBytes() }
            }
            return CheckinCodec.decodeResponse(responseBytes)
        } finally {
            connection.disconnect()
        }
    }
}
