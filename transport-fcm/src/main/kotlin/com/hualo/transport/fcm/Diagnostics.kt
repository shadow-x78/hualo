package com.hualo.transport.fcm

import android.content.Context
import com.hualo.contracts.Capability
import com.hualo.contracts.diagnostics.MiniJson
import java.nio.charset.StandardCharsets
import java.security.MessageDigest

object Diagnostics {

    fun build(
        context: Context,
        transport: FcmTransport,
        probe: CapabilityProbe,
        extraCapabilities: List<Capability> = emptyList()
    ): String {
        val device = probe.deviceSummary()
        val capabilities = probe.probe(extraCapabilities).capabilities
        val allowlist = transport.allowlistStore.snapshot().sorted()
        val tokens = try {
            transport.tokenStore.all()
        } catch (_: TokenStoreException) {
            null
        }

        return MiniJson.write(
            MiniJson.obj(
                "schema" to 1,
                "generatedAt" to System.currentTimeMillis(),
                "package" to context.packageName,
                "device" to MiniJson.obj(
                    "manufacturer" to device.manufacturer,
                    "model" to device.model,
                    "androidRelease" to device.androidRelease,
                    "sdkInt" to device.sdkInt,
                    "buildId" to device.buildId,
                    "emuiVersion" to device.emuiVersion
                ),
                "transport" to MiniJson.obj(
                    "enabled" to transport.settings.enabled,
                    "fcmBroadcast" to FcmBroadcastContract.ACTION_RECEIVE,
                    "requiredPermission" to FcmBroadcastContract.PERMISSION_SEND
                ),
                "allowlist" to allowlist,
                "capabilities" to capabilities.map { capability ->
                    MiniJson.obj(
                        "id" to capability.id,
                        "status" to capability.status.name,
                        "detail" to capability.detail
                    )
                },
                "tokens" to if (tokens == null) {
                    MiniJson.obj("error" to "token store unavailable")
                } else {
                    MiniJson.obj(
                        "count" to tokens.size,
                        "scopes" to tokens.map { record ->
                            MiniJson.obj(
                                "package" to record.scope.packageName,
                                "project" to record.scope.projectId,
                                "fingerprint" to fingerprint(record.token),
                                "issuedAt" to record.issuedAtMillis,
                                "expiresAt" to record.expiresAtMillis
                            )
                        }
                    )
                }
            )
        )
    }

    fun fingerprint(token: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(token.toByteArray(StandardCharsets.UTF_8))
        val hex = buildString(digest.size * 2) {
            for (byte in digest) {
                append(HEX[(byte.toInt() shr 4) and 0x0F])
                append(HEX[byte.toInt() and 0x0F])
            }
        }
        return "sha256:" + hex.take(16)
    }

    private const val HEX = "0123456789abcdef"
}
