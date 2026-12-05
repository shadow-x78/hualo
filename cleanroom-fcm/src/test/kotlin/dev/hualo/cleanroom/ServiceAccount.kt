package dev.hualo.cleanroom

import dev.hualo.contracts.diagnostics.JsonValue
import dev.hualo.contracts.diagnostics.MiniJson
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.security.KeyFactory
import java.security.Signature
import java.security.spec.PKCS8EncodedKeySpec
import java.util.Base64

data class ServiceAccountCredentials(
    val projectId: String,
    val clientEmail: String,
    val privateKeyPem: String,
    val tokenUri: String
)

object ServiceAccount {
    fun load(file: File): ServiceAccountCredentials {
        val root = MiniJson.parse(file.readText()) as? JsonValue.Obj
            ?: error("invalid service account JSON")
        fun string(name: String): String =
            (root.fields[name] as? JsonValue.Str)?.value ?: error("missing $name")
        return ServiceAccountCredentials(
            projectId = string("project_id"),
            clientEmail = string("client_email"),
            privateKeyPem = string("private_key"),
            tokenUri = string("token_uri")
        )
    }

    fun accessToken(credentials: ServiceAccountCredentials): String {
        val now = System.currentTimeMillis() / 1000L
        val header = base64Url("""{"alg":"RS256","typ":"JWT"}""".toByteArray(StandardCharsets.UTF_8))
        val claims = base64Url(
            MiniJson.write(
                MiniJson.obj(
                    "iss" to credentials.clientEmail,
                    "scope" to "https://www.googleapis.com/auth/firebase.messaging",
                    "aud" to credentials.tokenUri,
                    "iat" to now,
                    "exp" to now + 3600
                )
            ).toByteArray(StandardCharsets.UTF_8)
        )
        val signingInput = "$header.$claims"
        val signature = Signature.getInstance("SHA256withRSA").apply {
            initSign(privateKey(credentials.privateKeyPem))
            update(signingInput.toByteArray(StandardCharsets.UTF_8))
        }.sign()
        val assertion = "$signingInput.${base64Url(signature)}"

        val form = "grant_type=" +
            URLEncoder.encode("urn:ietf:params:oauth:grant-type:jwt-bearer", StandardCharsets.UTF_8.name()) +
            "&assertion=" + URLEncoder.encode(assertion, StandardCharsets.UTF_8.name())
        val body = form.toByteArray(StandardCharsets.UTF_8)

        val connection = URL(credentials.tokenUri).openConnection() as HttpURLConnection
        try {
            connection.requestMethod = "POST"
            connection.doOutput = true
            connection.setFixedLengthStreamingMode(body.size)
            connection.setRequestProperty("Content-Type", "application/x-www-form-urlencoded")
            connection.outputStream.use { it.write(body) }
            val status = connection.responseCode
            val text = (if (status in 200..299) connection.inputStream else connection.errorStream)
                ?.bufferedReader(StandardCharsets.UTF_8)?.use { it.readText() }.orEmpty()
            if (status !in 200..299) {
                throw IllegalStateException("OAuth token exchange failed with HTTP $status: $text")
            }
            val parsed = MiniJson.parse(text) as? JsonValue.Obj
                ?: error("invalid OAuth response")
            return (parsed.fields["access_token"] as? JsonValue.Str)?.value
                ?: error("OAuth response has no access_token")
        } finally {
            connection.disconnect()
        }
    }

    private fun privateKey(pem: String): java.security.PrivateKey {
        val cleaned = pem
            .replace("-----BEGIN PRIVATE KEY-----", "")
            .replace("-----END PRIVATE KEY-----", "")
            .filterNot { it.isWhitespace() }
        val der = Base64.getDecoder().decode(cleaned)
        return KeyFactory.getInstance("RSA").generatePrivate(PKCS8EncodedKeySpec(der))
    }

    private fun base64Url(bytes: ByteArray): String =
        Base64.getUrlEncoder().withoutPadding().encodeToString(bytes)
}

class FcmV1Sender(private val accessToken: String) {
    fun sendData(
        projectId: String,
        token: String,
        data: Map<String, String>,
        priority: String = "high"
    ): String {
        val payload = MiniJson.write(
            MiniJson.obj(
                "message" to MiniJson.obj(
                    "token" to token,
                    "data" to data,
                    "android" to MiniJson.obj("priority" to priority)
                )
            )
        ).toByteArray(StandardCharsets.UTF_8)

        val connection = URL(
            "https://fcm.googleapis.com/v1/projects/$projectId/messages:send"
        ).openConnection() as HttpURLConnection
        try {
            connection.requestMethod = "POST"
            connection.doOutput = true
            connection.setFixedLengthStreamingMode(payload.size)
            connection.setRequestProperty("Authorization", "Bearer $accessToken")
            connection.setRequestProperty("Content-Type", "application/json")
            connection.outputStream.use { it.write(payload) }
            val status = connection.responseCode
            val text = (if (status in 200..299) connection.inputStream else connection.errorStream)
                ?.bufferedReader(StandardCharsets.UTF_8)?.use { it.readText() }.orEmpty()
            if (status !in 200..299) {
                throw IllegalStateException("FCM send failed with HTTP $status: $text")
            }
            return text
        } finally {
            connection.disconnect()
        }
    }
}
