package dev.hualo.relay.tls

import org.bouncycastle.asn1.x500.X500Name
import org.bouncycastle.asn1.x509.BasicConstraints
import org.bouncycastle.asn1.x509.ExtendedKeyUsage
import org.bouncycastle.asn1.x509.Extension
import org.bouncycastle.asn1.x509.GeneralName
import org.bouncycastle.asn1.x509.GeneralNames
import org.bouncycastle.asn1.x509.KeyPurposeId
import org.bouncycastle.asn1.x509.KeyUsage
import org.bouncycastle.cert.jcajce.JcaX509CertificateConverter
import org.bouncycastle.cert.jcajce.JcaX509v3CertificateBuilder
import org.bouncycastle.operator.jcajce.JcaContentSignerBuilder
import java.io.ByteArrayInputStream
import java.math.BigInteger
import java.security.KeyFactory
import java.security.KeyPairGenerator
import java.security.KeyStore
import java.security.MessageDigest
import java.security.PrivateKey
import java.security.SecureRandom
import java.security.cert.CertificateFactory
import java.security.cert.X509Certificate
import java.security.spec.ECGenParameterSpec
import java.security.spec.PKCS8EncodedKeySpec
import java.util.Base64
import java.util.Date
import java.util.concurrent.TimeUnit
import javax.net.ssl.KeyManagerFactory
import javax.net.ssl.SSLContext

class RelayTlsIdentity private constructor(
    val privateKey: PrivateKey,
    val certificate: X509Certificate
) {
    val fingerprint: String = fingerprintOf(certificate)

    fun privateKeyBase64(): String =
        Base64.getEncoder().withoutPadding().encodeToString(privateKey.encoded)

    fun certificateBase64(): String =
        Base64.getEncoder().withoutPadding().encodeToString(certificate.encoded)

    fun serverContext(): SSLContext {
        val keyStore = KeyStore.getInstance("PKCS12")
        keyStore.load(null, null)
        keyStore.setKeyEntry(KEY_ALIAS, privateKey, PASSWORD, arrayOf(certificate))
        val keyManagers = KeyManagerFactory.getInstance(KeyManagerFactory.getDefaultAlgorithm()).apply {
            init(keyStore, PASSWORD)
        }
        return SSLContext.getInstance("TLS").apply {
            init(keyManagers.keyManagers, null, SecureRandom())
        }
    }

    companion object {
        private const val KEY_ALIAS = "hualo-relay"
        private val PASSWORD = "hualo-relay".toCharArray()

        fun generate(): RelayTlsIdentity {
            val generator = KeyPairGenerator.getInstance("EC").apply {
                initialize(ECGenParameterSpec("secp256r1"))
            }
            val pair = generator.generateKeyPair()
            val name = X500Name("CN=Hualo Relay")
            val now = System.currentTimeMillis()
            val builder = JcaX509v3CertificateBuilder(
                name,
                BigInteger(96, SecureRandom()).abs(),
                Date(now - 60_000L),
                Date(now + TimeUnit.DAYS.toMillis(3650L)),
                name,
                pair.public
            )
            builder.addExtension(Extension.basicConstraints, true, BasicConstraints(false))
            builder.addExtension(Extension.keyUsage, true, KeyUsage(KeyUsage.digitalSignature))
            builder.addExtension(
                Extension.extendedKeyUsage,
                false,
                ExtendedKeyUsage(KeyPurposeId.id_kp_serverAuth)
            )
            builder.addExtension(
                Extension.subjectAlternativeName,
                false,
                GeneralNames(GeneralName(GeneralName.dNSName, "hualo-relay.local"))
            )
            val signer = JcaContentSignerBuilder("SHA256withECDSA").build(pair.private)
            val certificate = JcaX509CertificateConverter().getCertificate(builder.build(signer))
            return RelayTlsIdentity(pair.private, certificate)
        }

        fun restore(privateKeyBase64: String, certificateBase64: String): RelayTlsIdentity {
            val keyBytes = Base64.getDecoder().decode(privateKeyBase64)
            val key = KeyFactory.getInstance("EC").generatePrivate(PKCS8EncodedKeySpec(keyBytes))
            val certificateBytes = Base64.getDecoder().decode(certificateBase64)
            val certificate = CertificateFactory.getInstance("X.509").generateCertificate(
                ByteArrayInputStream(certificateBytes)
            ) as X509Certificate
            return RelayTlsIdentity(key, certificate)
        }

        fun fingerprintOf(certificate: X509Certificate): String {
            val digest = MessageDigest.getInstance("SHA-256").digest(certificate.encoded)
            return digest.joinToString(":") { "%02X".format(it.toInt() and 0xFF) }
        }
    }
}
