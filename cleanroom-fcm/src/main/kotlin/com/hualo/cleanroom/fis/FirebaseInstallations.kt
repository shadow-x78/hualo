package com.hualo.cleanroom.fis

import com.hualo.contracts.diagnostics.JsonValue
import com.hualo.contracts.diagnostics.MiniJson
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.nio.charset.StandardCharsets
import java.security.SecureRandom
import java.util.Base64
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream

data class FisConfig(
    val projectId: String,
    val appId: String,
    val apiKey: String,
    val packageName: String
)

data class FisInstallation(
    val fid: String,
    val authToken: String,
    val refreshToken: String?
)

class FisException(message: String, val status: Int, val body: String) : IOException(message)

class FirebaseInstallationsClient(
    private val endpoint: String = "https://firebaseinstallations.googleapis.com"
) {
    private val random = SecureRandom()

    fun createInstallation(config: FisConfig, certSha1UppercaseHex: String): FisInstallation {
        val fid = randomFid()
        val body = MiniJson.write(
            MiniJson.obj(
                "fid" to fid,
                "appId" to config.appId,
                "authVersion" to "FIS_v2",
                "sdkVersion" to "a:17.2.0"
            )
        ).toByteArray(StandardCharsets.UTF_8)
        val compressed = ByteArrayOutputStream().also { buffer ->
            GZIPOutputStream(buffer).use { it.write(body) }
        }.toByteArray()

        val url = URL("$endpoint/v1/projects/${config.projectId}/installations")
        val connection = url.openConnection() as HttpURLConnection
        try {
            connection.requestMethod = "POST"
            connection.doOutput = true
            connection.setFixedLengthStreamingMode(compressed.size)
            connection.connectTimeout = 15_000
            connection.readTimeout = 30_000
            connection.setRequestProperty("Content-Type", "application/json")
            connection.setRequestProperty("Accept", "application/json")
            connection.setRequestProperty("Content-Encoding", "gzip")
            connection.setRequestProperty("Cache-Control", "no-cache")
            connection.setRequestProperty("X-Android-Package", config.packageName)
            connection.setRequestProperty("X-Android-Cert", certSha1UppercaseHex)
            connection.setRequestProperty("x-goog-api-key", config.apiKey)

            connection.outputStream.use { it.write(compressed) }

            val status = connection.responseCode
            val stream = if (status in 200..299) connection.inputStream else connection.errorStream
            val text = if (stream == null) {
                ""
            } else {
                val encoding = connection.getHeaderField("Content-Encoding")
                if (encoding.equals("gzip", ignoreCase = true)) {
                    GZIPInputStream(stream).use { it.readBytes() }.toString(StandardCharsets.UTF_8)
                } else {
                    stream.bufferedReader(StandardCharsets.UTF_8).use { it.readText() }
                }
            }

            if (status !in 200..299) {
                throw FisException("FIS installation failed with HTTP $status", status, text)
            }

            return parseInstallation(text)
        } finally {
            connection.disconnect()
        }
    }

    private fun parseInstallation(text: String): FisInstallation {
        val root = MiniJson.parse(text) as? JsonValue.Obj
            ?: throw IOException("FIS returned invalid JSON")
        val fid = (root.fields["fid"] as? JsonValue.Str)?.value
            ?: throw IOException("FIS response has no fid")
        val authTokenObject = root.fields["authToken"] as? JsonValue.Obj
        val token = (authTokenObject?.fields?.get("token") as? JsonValue.Str)?.value
            ?: throw IOException("FIS response has no auth token")
        val refreshToken = (root.fields["refreshToken"] as? JsonValue.Str)?.value
        return FisInstallation(fid, token, refreshToken)
    }

    private fun randomFid(): String {
        val bytes = ByteArray(17)
        random.nextBytes(bytes)
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes)
    }
}
