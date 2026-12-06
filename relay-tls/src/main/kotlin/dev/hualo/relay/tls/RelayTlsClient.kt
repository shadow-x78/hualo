package dev.hualo.relay.tls

import java.security.MessageDigest
import java.security.SecureRandom
import java.security.cert.CertificateException
import java.security.cert.X509Certificate
import java.util.concurrent.ConcurrentHashMap
import javax.net.ssl.HostnameVerifier
import javax.net.ssl.SSLContext
import javax.net.ssl.SSLSocketFactory
import javax.net.ssl.X509TrustManager

object RelayTlsClient {
    private val factories = ConcurrentHashMap<String, SSLSocketFactory>()
    val pinnedHostnameVerifier: HostnameVerifier = HostnameVerifier { _, _ -> true }

    fun socketFactory(fingerprint: String): SSLSocketFactory {
        val expected = normalize(fingerprint)
        require(expected.length == 64 && expected.all { it in '0'..'9' || it in 'a'..'f' }) {
            "invalid TLS fingerprint"
        }
        return factories.computeIfAbsent(expected, ::build)
    }

    private fun build(expected: String): SSLSocketFactory {
        val trustManager = object : X509TrustManager {
            override fun checkClientTrusted(chain: Array<out X509Certificate>?, authType: String?) {
                throw CertificateException("client certificates are not accepted")
            }

            override fun checkServerTrusted(chain: Array<out X509Certificate>?, authType: String?) {
                val certificate = chain?.firstOrNull()
                    ?: throw CertificateException("server certificate is missing")
                val actual = normalize(RelayTlsIdentity.fingerprintOf(certificate))
                if (!MessageDigest.isEqual(expected.toByteArray(), actual.toByteArray())) {
                    throw CertificateException("server certificate pin mismatch")
                }
            }

            override fun getAcceptedIssuers(): Array<X509Certificate> = emptyArray()
        }
        return SSLContext.getInstance("TLS").apply {
            init(null, arrayOf(trustManager), SecureRandom())
        }.socketFactory
    }

    private fun normalize(value: String): String =
        value.replace(":", "").replace(" ", "").lowercase()
}
