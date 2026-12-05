package dev.hualo.cleanroom

import dev.hualo.cleanroom.checkin.CheckinCodec
import dev.hualo.cleanroom.checkin.CheckinDevice
import dev.hualo.cleanroom.checkin.CheckinHttpClient
import dev.hualo.cleanroom.checkin.CheckinState
import dev.hualo.cleanroom.fis.FirebaseInstallationsClient
import dev.hualo.cleanroom.fis.FisConfig
import dev.hualo.cleanroom.mcs.McsClient
import dev.hualo.cleanroom.mcs.McsDataMessage
import dev.hualo.cleanroom.mcs.McsListener
import dev.hualo.cleanroom.mcs.McsLoginRequest
import dev.hualo.cleanroom.mcs.McsSetting
import dev.hualo.cleanroom.mcs.SocketMcsTransport
import dev.hualo.cleanroom.register.RegisterHttpClient
import dev.hualo.cleanroom.register.RegisterRequest
import dev.hualo.contracts.diagnostics.JsonValue
import dev.hualo.contracts.diagnostics.MiniJson
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.io.File
import java.io.FileInputStream
import java.security.KeyStore
import java.security.MessageDigest
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicReference
import kotlin.random.Random

class LiveMessageReceiveTest {

    @Test
    fun `a message sent to the clean-room token is received over mcs`() {
        assumeTrue(System.getenv("HUALO_LIVE_MESSAGE") == "1")

        val configFile = find("google-services.json", "HUALO_GOOGLE_SERVICES")
        val serviceAccountFile = find("service-account.json", "HUALO_SERVICE_ACCOUNT")
        assumeTrue("google-services.json not found", configFile != null)
        assumeTrue("service-account.json not found", serviceAccountFile != null)

        val config = parseConfig(configFile!!)
        val serviceAccount = ServiceAccount.load(serviceAccountFile!!)
        val certSha1 = debugCertificateSha1()

        val checkin = CheckinHttpClient().checkin(
            CheckinCodec.encodeRequest(
                device = device(),
                state = CheckinState(),
                locale = "en_US",
                timeZone = "Asia/Riyadh",
                loggingId = positiveRandom(),
                fragment = 0
            )
        )

        val installation = FirebaseInstallationsClient().createInstallation(
            config = FisConfig(
                projectId = config.projectId,
                appId = config.appId,
                apiKey = config.apiKey,
                packageName = config.packageName
            ),
            certSha1UppercaseHex = certSha1.toUpperHex()
        )

        val registration = RegisterHttpClient().register(
            RegisterRequest(
                packageName = config.packageName,
                appSignature = certSha1.toLowerHex(),
                appVersion = 1,
                senderId = config.sender,
                androidId = checkin.androidId,
                securityToken = checkin.securityToken,
                targetSdk = 29,
                deviceName = "PPA-LX2",
                buildId = "HUAWEIPPA-LX2",
                firebaseInstallationsAuth = installation.authToken,
                extraParams = mapOf(
                    "scope" to "*",
                    "subtype" to config.sender,
                    "gmp_app_id" to config.appId,
                    "gmsv" to "252432036",
                    "osv" to "29",
                    "app_ver" to "1",
                    "app_ver_name" to "1.0",
                    "firebase-app-name-hash" to firebaseAppNameHash(),
                    "Goog-Api-Key" to config.apiKey,
                    "Goog-Firebase-Installations-Auth" to installation.authToken,
                    "appid" to installation.fid,
                    "cliv" to "fcm-26.0.2"
                )
            )
        )
        assertNull("registration error: ${registration.error}", registration.error)
        val token = registration.token
        assertNotNull(token)

        val accessToken = ServiceAccount.accessToken(serviceAccount)
        val sender = FcmV1Sender(accessToken)
        val transport = SocketMcsTransport(readTimeoutMillis = 90_000)
        val received = AtomicReference<McsDataMessage>()
        val latch = CountDownLatch(1)
        val listener = object : McsListener {
            override fun onMessage(message: McsDataMessage) {
                if (message.appData.any { it.key == "hualo_cleanroom" }) {
                    received.set(message)
                    latch.countDown()
                }
            }
        }

        try {
            val client = McsClient(transport, listener, heartbeatIntervalMillis = 0)
            val login = McsLoginRequest(
                id = "android-29",
                user = checkin.androidId.toString(),
                resource = checkin.androidId.toString(),
                authToken = checkin.securityToken.toString(),
                deviceId = "android-" + java.lang.Long.toHexString(checkin.androidId),
                settings = listOf(McsSetting("new_vc", "1"))
            )
            val loginResponse = client.connect(login)
            assertNull(loginResponse.error)
            client.start()

            sender.sendData(
                projectId = config.projectId,
                token = token!!,
                data = mapOf(
                    "hualo_cleanroom" to "1",
                    "body" to "clean-room message"
                )
            )

            assertTrue(
                "MCS did not deliver the message within 90 seconds",
                latch.await(90, TimeUnit.SECONDS)
            )
            val message = received.get()
            assertNotNull(message)
            assertTrue(message.category == config.packageName)
            assertTrue(message.appData.any { it.key == "hualo_cleanroom" && it.value == "1" })
            client.close()
        } finally {
            transport.close()
        }
    }

    private data class Config(
        val projectId: String,
        val appId: String,
        val apiKey: String,
        val packageName: String,
        val sender: String
    )

    private fun parseConfig(file: File): Config {
        val root = MiniJson.parse(file.readText()) as? JsonValue.Obj
            ?: error("invalid google-services.json")
        val projectInfo = root.fields["project_info"] as? JsonValue.Obj
            ?: error("missing project_info")
        val client = (root.fields["client"] as? JsonValue.Arr)?.items?.firstOrNull() as? JsonValue.Obj
            ?: error("missing client")
        val clientInfo = client.fields["client_info"] as? JsonValue.Obj
            ?: error("missing client_info")
        val androidClient = clientInfo.fields["android_client_info"] as? JsonValue.Obj
            ?: error("missing android_client_info")
        return Config(
            projectId = (projectInfo.fields["project_id"] as? JsonValue.Str)?.value
                ?: error("missing project_id"),
            sender = (projectInfo.fields["project_number"] as? JsonValue.Str)?.value
                ?: error("missing project_number"),
            appId = (clientInfo.fields["mobilesdk_app_id"] as? JsonValue.Str)?.value
                ?: error("missing mobilesdk_app_id"),
            apiKey = ((client.fields["api_key"] as? JsonValue.Arr)?.items?.firstOrNull() as? JsonValue.Obj)
                ?.let { it.fields["current_key"] as? JsonValue.Str }
                ?.value
                ?: error("missing api_key"),
            packageName = (androidClient.fields["package_name"] as? JsonValue.Str)?.value
                ?: error("missing package_name")
        )
    }

    private fun find(name: String, env: String): File? = listOfNotNull(
        System.getenv(env)?.let(::File),
        File(name),
        File("../$name"),
        File("../../$name")
    ).firstOrNull { it.isFile }

    private fun device() = CheckinDevice(
        fingerprint = "HUAWEI/PPAH-L22/HWPPA-H:10/HUAWEIPPA-LX2/10.1.1.280C185:user/release-keys",
        hardware = "kirin710",
        brand = "HUAWEI",
        radio = "unknown",
        bootloader = "unknown",
        clientId = "android-google",
        timeSeconds = 1_710_995_530L,
        packageVersionCode = 252_432_036,
        device = "HWPPA-H",
        sdkVersion = 29,
        model = "PPA-LX2",
        manufacturer = "HUAWEI",
        product = "PPAH-L22",
        otaInstalled = false
    )

    private fun positiveRandom(): Long {
        var value = Random.nextLong()
        if (value == 0L) value = 1L
        return value
    }

    private fun debugCertificateSha1(): ByteArray {
        val keystore = File(System.getProperty("user.home"), ".android/debug.keystore")
        val keyStore = KeyStore.getInstance("JKS")
        FileInputStream(keystore).use { keyStore.load(it, "android".toCharArray()) }
        val certificate = keyStore.getCertificate("androiddebugkey")
            ?: error("debug certificate not found")
        return MessageDigest.getInstance("SHA-1").digest(certificate.encoded)
    }

    private fun ByteArray.toLowerHex(): String =
        joinToString("") { "%02x".format(it.toInt() and 0xFF) }

    private fun ByteArray.toUpperHex(): String =
        joinToString("") { "%02X".format(it.toInt() and 0xFF) }

    private fun firebaseAppNameHash(): String {
        val digest = MessageDigest.getInstance("SHA-1").digest("[DEFAULT]".toByteArray())
        return java.util.Base64.getUrlEncoder().withoutPadding().encodeToString(digest)
    }
}
