package dev.hualo.control

import android.content.Context
import dev.hualo.relay.tls.RelayTlsIdentity
import dev.hualo.secureprefs.SecretPrefs

class RelayTlsStore(context: Context) {
    private val secrets = SecretPrefs(
        context.applicationContext,
        "hualo.relay.tls",
        "hualo.relay.tls.identity.v1"
    )

    @Synchronized
    fun identity(): RelayTlsIdentity {
        val stored = secrets.get(KEY_IDENTITY)
        if (!stored.isNullOrBlank()) {
            val parts = stored.split('\n', limit = 2)
            if (parts.size == 2) {
                runCatching { return RelayTlsIdentity.restore(parts[0], parts[1]) }
            }
        }
        val generated = RelayTlsIdentity.generate()
        secrets.put(
            KEY_IDENTITY,
            generated.privateKeyBase64() + "\n" + generated.certificateBase64()
        )
        return generated
    }

    private companion object {
        const val KEY_IDENTITY = "identity"
    }
}
