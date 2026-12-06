package com.hualo.cleanroom.core

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import android.util.Log
import com.hualo.contracts.diagnostics.JsonValue
import com.hualo.contracts.diagnostics.MiniJson
import java.nio.charset.StandardCharsets
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

data class CheckinIdentity(
    val androidId: Long,
    val securityToken: Long,
    val lastCheckinMillis: Long,
    val digest: String
)

class CoreStore(context: Context) {
    private val preferences = context.applicationContext
        .getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)

    @Synchronized
    fun load(): CheckinIdentity? {
        val encoded = preferences.getString(KEY_IDENTITY, null) ?: return null
        return try {
            val root = MiniJson.parse(decrypt(encoded)) as? JsonValue.Obj ?: return null
            val androidId = (root.fields["androidId"] as? JsonValue.Str)?.value?.toLongOrNull() ?: return null
            val securityToken = (root.fields["securityToken"] as? JsonValue.Str)?.value?.toLongOrNull() ?: return null
            val lastCheckin = (root.fields["lastCheckin"] as? JsonValue.Str)?.value?.toLongOrNull() ?: 0L
            val digest = (root.fields["digest"] as? JsonValue.Str)?.value.orEmpty()
            if (androidId == 0L || securityToken == 0L) null
            else CheckinIdentity(androidId, securityToken, lastCheckin, digest)
        } catch (error: Exception) {
            Log.w(TAG, "Could not read the check-in identity", error)
            null
        }
    }

    @Synchronized
    fun save(identity: CheckinIdentity) {
        try {
            val payload = MiniJson.write(
                MiniJson.obj(
                    "androidId" to identity.androidId.toString(),
                    "securityToken" to identity.securityToken.toString(),
                    "lastCheckin" to identity.lastCheckinMillis.toString(),
                    "digest" to identity.digest
                )
            )
            preferences.edit().putString(KEY_IDENTITY, encrypt(payload)).commit()
        } catch (error: Exception) {
            Log.w(TAG, "Could not persist the check-in identity", error)
        }
    }

    @Synchronized
    fun loadPersistentIds(): List<String> {
        val encoded = preferences.getString(KEY_PERSISTENT_IDS, null) ?: return emptyList()
        return encoded.split('\n').filter { it.isNotEmpty() }
    }

    @Synchronized
    fun rememberPersistentId(id: String) {
        if (id.isEmpty()) return
        val current = loadPersistentIds()
        if (current.contains(id)) return
        val next = (current + id).takeLast(MAX_PERSISTENT_IDS)
        preferences.edit().putString(KEY_PERSISTENT_IDS, next.joinToString("\n")).commit()
    }

    private fun encrypt(plaintext: String): String {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, secretKey())
        val iv = cipher.iv
        val ciphertext = cipher.doFinal(plaintext.toByteArray(StandardCharsets.UTF_8))
        val combined = ByteArray(iv.size + ciphertext.size)
        System.arraycopy(iv, 0, combined, 0, iv.size)
        System.arraycopy(ciphertext, 0, combined, iv.size, ciphertext.size)
        return Base64.encodeToString(combined, Base64.NO_WRAP)
    }

    private fun decrypt(encoded: String): String {
        val combined = Base64.decode(encoded, Base64.NO_WRAP)
        require(combined.size > IV_BYTES) { "invalid encrypted identity" }
        val iv = combined.copyOfRange(0, IV_BYTES)
        val ciphertext = combined.copyOfRange(IV_BYTES, combined.size)
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, secretKey(), GCMParameterSpec(128, iv))
        return String(cipher.doFinal(ciphertext), StandardCharsets.UTF_8)
    }

    private fun secretKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE)
        keyStore.load(null)
        val existing = keyStore.getKey(KEY_ALIAS, null) as? SecretKey
        if (existing != null) return existing

        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        generator.init(
            KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build()
        )
        return generator.generateKey()
    }

    private companion object {
        const val TAG = "HualoCoreStore"
        const val PREFERENCES_NAME = "hualo.cleanroom.core"
        const val KEY_IDENTITY = "identity"
        const val KEY_PERSISTENT_IDS = "persistent_ids"
        const val MAX_PERSISTENT_IDS = 128
        const val ANDROID_KEYSTORE = "AndroidKeyStore"
        const val KEY_ALIAS = "hualo.cleanroom.checkin.v1"
        const val TRANSFORMATION = "AES/GCM/NoPadding"
        const val IV_BYTES = 12
    }
}
