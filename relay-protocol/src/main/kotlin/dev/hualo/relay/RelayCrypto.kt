package dev.hualo.relay

import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.Mac
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

data class RelayEnvelope(
    val timestampMillis: Long,
    val nonce: String,
    val body: String,
    val signature: String
)

object RelayCrypto {
    const val MAX_SKEW_MILLIS = 300_000L
    private const val MAC_LABEL = "hualo-relay-mac-v1"
    private const val ENC_LABEL = "hualo-relay-enc-v1"
    private const val IV_BYTES = 12
    private const val GCM_TAG_BITS = 128
    private const val NONCE_BYTES = 16

    fun create(
        token: String,
        plaintext: ByteArray,
        timestampMillis: Long = System.currentTimeMillis(),
        random: SecureRandom = SecureRandom()
    ): RelayEnvelope {
        require(token.isNotBlank()) { "relay token must not be blank" }

        val iv = ByteArray(IV_BYTES)
        random.nextBytes(iv)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(
            Cipher.ENCRYPT_MODE,
            SecretKeySpec(deriveKey(token, ENC_LABEL), "AES"),
            GCMParameterSpec(GCM_TAG_BITS, iv)
        )
        val ciphertext = cipher.doFinal(plaintext)

        val combined = ByteArray(iv.size + ciphertext.size)
        System.arraycopy(iv, 0, combined, 0, iv.size)
        System.arraycopy(ciphertext, 0, combined, iv.size, ciphertext.size)
        val body = Base64.getEncoder().withoutPadding().encodeToString(combined)

        val nonceBytes = ByteArray(NONCE_BYTES)
        random.nextBytes(nonceBytes)
        val nonce = nonceBytes.toHex()
        val signature = sign(token, timestampMillis, nonce, body)
        return RelayEnvelope(timestampMillis, nonce, body, signature)
    }

    fun open(
        token: String,
        envelope: RelayEnvelope,
        nowMillis: Long = System.currentTimeMillis()
    ): ByteArray? {
        if (token.isBlank()) return null
        if (kotlin.math.abs(nowMillis - envelope.timestampMillis) > MAX_SKEW_MILLIS) return null
        if (envelope.nonce.length != NONCE_BYTES * 2) return null
        if (envelope.signature.length != 64) return null

        return try {
            val expected = hexToBytes(sign(token, envelope.timestampMillis, envelope.nonce, envelope.body))
            if (!MessageDigest.isEqual(expected, hexToBytes(envelope.signature))) return null

            val combined = Base64.getDecoder().decode(envelope.body)
            if (combined.size <= IV_BYTES) return null
            val iv = combined.copyOfRange(0, IV_BYTES)
            val ciphertext = combined.copyOfRange(IV_BYTES, combined.size)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(
                Cipher.DECRYPT_MODE,
                SecretKeySpec(deriveKey(token, ENC_LABEL), "AES"),
                GCMParameterSpec(GCM_TAG_BITS, iv)
            )
            cipher.doFinal(ciphertext)
        } catch (_: Exception) {
            null
        }
    }

    private fun sign(token: String, timestampMillis: Long, nonce: String, body: String): String {
        val mac = Mac.getInstance("HmacSHA256")
        mac.init(SecretKeySpec(deriveKey(token, MAC_LABEL), "HmacSHA256"))
        return mac.doFinal(
            "$timestampMillis.$nonce.$body".toByteArray(StandardCharsets.UTF_8)
        ).toHex()
    }

    private fun deriveKey(token: String, label: String): ByteArray {
        val mac = Mac.getInstance("HmacSHA256")
        mac.init(SecretKeySpec(token.toByteArray(StandardCharsets.UTF_8), "HmacSHA256"))
        return mac.doFinal(label.toByteArray(StandardCharsets.UTF_8))
    }

    private fun ByteArray.toHex(): String =
        joinToString("") { "%02x".format(it.toInt() and 0xFF) }

    private fun hexToBytes(value: String): ByteArray {
        require(value.length % 2 == 0) { "invalid hex" }
        return ByteArray(value.length / 2) { index ->
            value.substring(index * 2, index * 2 + 2).toInt(16).toByte()
        }
    }
}
