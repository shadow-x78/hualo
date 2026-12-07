package com.hualo.cleanroom.core

import com.hualo.contracts.diagnostics.JsonValue
import com.hualo.contracts.diagnostics.MiniJson
import java.nio.ByteBuffer
import java.nio.charset.StandardCharsets
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

object IdentityBackup {
    private val MAGIC = "HUALOID1".toByteArray(StandardCharsets.US_ASCII)
    private const val SALT_BYTES = 16
    private const val IV_BYTES = 12
    private const val TAG_BITS = 128
    private const val ITERATIONS = 210_000
    private const val KEY_BITS = 256
    private const val MAX_BYTES = 64 * 1024

    fun export(identity: CheckinIdentity, passphrase: String): ByteArray {
        require(passphrase.length >= 8) { "passphrase too short" }
        val salt = ByteArray(SALT_BYTES).also(SecureRandom()::nextBytes)
        val key = derive(passphrase, salt)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key)
        val payload = MiniJson.write(
            MiniJson.obj(
                "androidId" to identity.androidId.toString(),
                "securityToken" to identity.securityToken.toString(),
                "lastCheckin" to identity.lastCheckinMillis.toString(),
                "digest" to identity.digest
            )
        ).toByteArray(StandardCharsets.UTF_8)
        val ciphertext = cipher.doFinal(payload)
        val buffer = ByteBuffer.allocate(MAGIC.size + 4 + SALT_BYTES + IV_BYTES + ciphertext.size)
        buffer.put(MAGIC)
        buffer.putInt(ITERATIONS)
        buffer.put(salt)
        buffer.put(cipher.iv)
        buffer.put(ciphertext)
        return buffer.array()
    }

    fun import(bytes: ByteArray, passphrase: String): CheckinIdentity {
        require(bytes.size <= MAX_BYTES) { "backup too large" }
        val buffer = ByteBuffer.wrap(bytes)
        val magic = ByteArray(MAGIC.size).also(buffer::get)
        require(magic.contentEquals(MAGIC)) { "unsupported backup" }
        require(buffer.int == ITERATIONS) { "unsupported backup" }
        val salt = ByteArray(SALT_BYTES).also(buffer::get)
        val iv = ByteArray(IV_BYTES).also(buffer::get)
        val ciphertext = ByteArray(buffer.remaining()).also(buffer::get)
        require(ciphertext.isNotEmpty()) { "empty backup" }
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(
            Cipher.DECRYPT_MODE,
            derive(passphrase, salt),
            GCMParameterSpec(TAG_BITS, iv)
        )
        val payload = String(cipher.doFinal(ciphertext), StandardCharsets.UTF_8)
        val root = MiniJson.parse(payload) as? JsonValue.Obj ?: error("invalid backup")
        val androidId = (root.fields["androidId"] as? JsonValue.Str)?.value?.toLongOrNull()
            ?: error("invalid backup")
        val securityToken = (root.fields["securityToken"] as? JsonValue.Str)?.value?.toLongOrNull()
            ?: error("invalid backup")
        val lastCheckin = (root.fields["lastCheckin"] as? JsonValue.Str)?.value?.toLongOrNull() ?: 0L
        val digest = (root.fields["digest"] as? JsonValue.Str)?.value.orEmpty()
        require(androidId != 0L && securityToken != 0L) { "invalid backup" }
        return CheckinIdentity(androidId, securityToken, lastCheckin, digest)
    }

    private fun derive(passphrase: String, salt: ByteArray): SecretKeySpec {
        val spec = PBEKeySpec(passphrase.toCharArray(), salt, ITERATIONS, KEY_BITS)
        val encoded = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
            .generateSecret(spec)
            .encoded
        spec.clearPassword()
        return SecretKeySpec(encoded, "AES")
    }
}
