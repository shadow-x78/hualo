package com.hualo.cleanroom

import com.hualo.cleanroom.checkin.CheckinCodec
import com.hualo.cleanroom.checkin.CheckinDevice
import com.hualo.cleanroom.checkin.CheckinHttpClient
import com.hualo.cleanroom.checkin.CheckinState
import com.hualo.cleanroom.fis.FirebaseInstallationsClient
import com.hualo.cleanroom.fis.FisConfig
import com.hualo.cleanroom.register.RegisterHttpClient
import com.hualo.cleanroom.register.RegisterRequest
import com.hualo.contracts.diagnostics.JsonValue
import com.hualo.contracts.diagnostics.MiniJson
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.io.File
import java.io.FileInputStream
import java.security.KeyStore
import java.security.MessageDigest
import kotlin.random.Random

class LiveRegisterTest {

    @Test
    fun `live register3 obtains a push token`() {
        assumeTrue(System.getenv("HUALO_LIVE_REGISTER") == "1")

        val configFile = findConfig()
        assumeTrue("google-services.json not found", configFile != null)

        val root = MiniJson.parse(configFile!!.readText()) as? JsonValue.Obj
            ?: error("invalid google-services.json")
        val projectInfo = root.fields["project_info"] as? JsonValue.Obj
            ?: error("missing project_info")
        val sender = (projectInfo.fields["project_number"] as? JsonValue.Str)?.value
            ?: error("missing project_number")
        val projectId = (projectInfo.fields["project_id"] as? JsonValue.Str)?.value
            ?: error("missing project_id")
        val clients = (root.fields["client"] as? JsonValue.Arr)?.items.orEmpty()
        val client = clients.firstOrNull() as? JsonValue.Obj
            ?: error("missing client")
        val clientInfo = client.fields["client_info"] as? JsonValue.Obj
            ?: error("missing client_info")
        val androidClient = clientInfo.fields["android_client_info"] as? JsonValue.Obj
            ?: error("missing android_client_info")
        val packageName = (androidClient.fields["package_name"] as? JsonValue.Str)?.value
            ?: error("missing package_name")
        val appId = (clientInfo.fields["mobilesdk_app_id"] as? JsonValue.Str)?.value
            ?: error("missing mobilesdk_app_id")
        val apiKey = ((client.fields["api_key"] as? JsonValue.Arr)?.items?.firstOrNull() as? JsonValue.Obj)
            ?.let { it.fields["current_key"] as? JsonValue.Str }
            ?.value
            ?: error("missing api_key")

        val device = CheckinDevice(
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

        var loggingId = Random.nextLong()
        if (loggingId == 0L) loggingId = 1L

        val checkin = CheckinHttpClient().checkin(
            CheckinCodec.encodeRequest(
                device = device,
                state = CheckinState(),
                locale = "en_US",
                timeZone = "Asia/Riyadh",
                loggingId = loggingId,
                fragment = 0
            )
        )
        assertTrue(checkin.androidId != 0L)
        assertTrue(checkin.securityToken != 0L)

        val certSha1 = debugCertificateSha1()
        val installation = FirebaseInstallationsClient().createInstallation(
            config = FisConfig(
                projectId = projectId,
                appId = appId,
                apiKey = apiKey,
                packageName = packageName
            ),
            certSha1UppercaseHex = certSha1.toUpperHex()
        )

        val request = RegisterRequest(
            packageName = packageName,
            appSignature = certSha1.toLowerHex(),
            appVersion = 1,
            senderId = sender,
            androidId = checkin.androidId,
            securityToken = checkin.securityToken,
            targetSdk = 29,
            deviceName = "PPA-LX2",
            buildId = "HUAWEIPPA-LX2",
            firebaseInstallationsAuth = installation.authToken,
            extraParams = mapOf(
                "scope" to "*",
                "subtype" to sender,
                "gmp_app_id" to appId,
                "gmsv" to "252432036",
                "osv" to "29",
                "app_ver" to "1",
                "app_ver_name" to "1.0",
                "firebase-app-name-hash" to firebaseAppNameHash(),
                "Goog-Api-Key" to apiKey,
                "Goog-Firebase-Installations-Auth" to installation.authToken,
                "appid" to installation.fid,
                "cliv" to "fcm-26.0.2"
            )
        )

        val response = RegisterHttpClient().register(request)
        assertNull("registration error: ${response.error}", response.error)
        assertNotNull(response.token)
        assertTrue(response.token!!.isNotEmpty())
    }

    private fun findConfig(): File? {
        val candidates = listOf(
            System.getenv("HUALO_GOOGLE_SERVICES")?.let(::File),
            File("google-services.json"),
            File("../google-services.json"),
            File("../../google-services.json")
        ).filterNotNull()
        return candidates.firstOrNull { it.isFile }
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
