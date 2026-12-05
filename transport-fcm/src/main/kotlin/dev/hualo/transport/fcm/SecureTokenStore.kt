package dev.hualo.transport.fcm

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import dev.hualo.contracts.diagnostics.JsonValue
import dev.hualo.contracts.diagnostics.MiniJson
import dev.hualo.contracts.tokens.TokenRecord
import dev.hualo.contracts.tokens.TokenRegistry
import dev.hualo.contracts.tokens.TokenScope
import java.nio.charset.StandardCharsets
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

class TokenStoreException(message: String, cause: Throwable? = null) : Exception(message, cause)

class SecureTokenStore(context: Context) {
    private val preferences = context.applicationContext
        .getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)

    @Synchronized
    fun put(record: TokenRecord) {
        try {
            val registry = loadRegistry()
            registry.put(record)
            persist(registry)
        } catch (error: TokenStoreException) {
            throw error
        } catch (error: Exception) {
            throw TokenStoreException("failed to persist token", error)
        }
    }

    @Synchronized
    fun get(scope: TokenScope): TokenRecord? = try {
        loadRegistry().get(scope)
    } catch (error: TokenStoreException) {
        throw error
    } catch (error: Exception) {
        throw TokenStoreException("failed to read token", error)
    }

    @Synchronized
    fun all(): List<TokenRecord> = try {
        loadRegistry().snapshot()
    } catch (error: TokenStoreException) {
        throw error
    } catch (error: Exception) {
        throw TokenStoreException("failed to read tokens", error)
    }

    @Synchronized
    fun revoke(scope: TokenScope): Boolean {
        val registry = loadRegistry()
        val removed = registry.revoke(scope)
        if (removed) persist(registry)
        return removed
    }

    @Synchronized
    fun revokePackage(packageName: String): Int {
        val registry = loadRegistry()
        val removed = registry.revokePackage(packageName)
        if (removed > 0) persist(registry)
        return removed
    }

    @Synchronized
    fun reset() {
        preferences.edit().remove(KEY_PAYLOAD).commit()
        try {
            val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE)
            keyStore.load(null)
            keyStore.deleteEntry(KEY_ALIAS)
        } catch (_: Exception) {
        }
    }

    private fun loadRegistry(): TokenRegistry {
        val payload = preferences.getString(KEY_PAYLOAD, null) ?: return TokenRegistry()
        val decoded = decrypt(payload)
        val root = try {
            MiniJson.parse(decoded) as? JsonValue.Obj
                ?: throw TokenStoreException("corrupt token payload")
        } catch (error: IllegalArgumentException) {
            throw TokenStoreException("corrupt token payload", error)
        }
        val storedRecords = (root.fields["records"] as? JsonValue.Arr)?.items ?: emptyList()
        val records = storedRecords.map { item ->
            val record = item as? JsonValue.Obj ?: throw TokenStoreException("corrupt token record")
            val packageName = record.requiredString("package")
            val projectId = record.requiredString("project")
            TokenRecord(
                scope = TokenScope(packageName, projectId),
                token = record.requiredString("token"),
                appVersionCode = record.requiredLong("appVersionCode"),
                issuedAtMillis = record.requiredLong("issuedAt"),
                expiresAtMillis = record.optionalLong("expiresAt")
            )
        }
        return TokenRegistry(records)
    }

    private fun persist(registry: TokenRegistry) {
        val payload = MiniJson.write(
            MiniJson.obj(
                "version" to 1,
                "records" to registry.snapshot().map { record ->
                    MiniJson.obj(
                        "package" to record.scope.packageName,
                        "project" to record.scope.projectId,
                        "token" to record.token,
                        "appVersionCode" to record.appVersionCode,
                        "issuedAt" to record.issuedAtMillis,
                        "expiresAt" to record.expiresAtMillis
                    )
                }
            )
        )
        val stored = encrypt(payload)
        if (!preferences.edit().putString(KEY_PAYLOAD, stored).commit()) {
            throw TokenStoreException("failed to commit token payload")
        }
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

    private fun decrypt(payload: String): String {
        val combined = Base64.decode(payload, Base64.NO_WRAP)
        if (combined.size <= IV_BYTES) throw TokenStoreException("corrupt encrypted payload")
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
        const val PREFERENCES_NAME = "hualo.tokens"
        const val KEY_PAYLOAD = "payload"
        const val ANDROID_KEYSTORE = "AndroidKeyStore"
        const val KEY_ALIAS = "hualo.token.v1"
        const val TRANSFORMATION = "AES/GCM/NoPadding"
        const val IV_BYTES = 12
    }
}

private fun JsonValue.Obj.requiredString(name: String): String =
    (fields[name] as? JsonValue.Str)?.value
        ?: throw TokenStoreException("corrupt token record: missing $name")

private fun JsonValue.Obj.requiredLong(name: String): Long =
    (fields[name] as? JsonValue.Num)?.value?.toLong()
        ?: throw TokenStoreException("corrupt token record: missing $name")

private fun JsonValue.Obj.optionalLong(name: String): Long? =
    (fields[name] as? JsonValue.Num)?.value?.toLong()
