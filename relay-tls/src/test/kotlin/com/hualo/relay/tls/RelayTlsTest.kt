package com.hualo.relay.tls

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import javax.net.ssl.SSLException
import javax.net.ssl.SSLServerSocket
import javax.net.ssl.SSLSocket

class RelayTlsTest {

    @Test
    fun `pinned client accepts the server certificate`() {
        val identity = RelayTlsIdentity.generate()
        val server = identity.serverContext().serverSocketFactory.createServerSocket(0) as SSLServerSocket
        val executor = acceptOnce(server)
        try {
            RelayTlsClient.socketFactory(identity.fingerprint)
                .createSocket("127.0.0.1", server.localPort)
                .use { (it as SSLSocket).startHandshake() }
        } finally {
            server.close()
            executor.shutdownNow()
        }
    }

    @Test
    fun `wrong pin rejects the server certificate`() {
        val identity = RelayTlsIdentity.generate()
        val server = identity.serverContext().serverSocketFactory.createServerSocket(0) as SSLServerSocket
        val executor = acceptOnce(server)
        var rejected = false
        try {
            val wrong = identity.fingerprint.replaceRange(0, 2, if (identity.fingerprint.startsWith("00")) "11" else "00")
            RelayTlsClient.socketFactory(wrong)
                .createSocket("127.0.0.1", server.localPort)
                .use { (it as SSLSocket).startHandshake() }
        } catch (_: SSLException) {
            rejected = true
        } finally {
            server.close()
            executor.shutdownNow()
        }
        assertTrue(rejected)
    }

    @Test
    fun `identity round trips through encoded key material`() {
        val identity = RelayTlsIdentity.generate()
        val restored = RelayTlsIdentity.restore(
            identity.privateKeyBase64(),
            identity.certificateBase64()
        )
        assertEquals(identity.fingerprint, restored.fingerprint)
    }

    private fun acceptOnce(server: SSLServerSocket): ExecutorService {
        val executor = Executors.newSingleThreadExecutor()
        executor.execute {
            try {
                server.accept().use { (it as SSLSocket).startHandshake() }
            } catch (_: Exception) {
            }
        }
        return executor
    }
}
