package dev.hualo.cleanroom

import com.sun.net.httpserver.HttpServer
import dev.hualo.cleanroom.checkin.CheckinCodec
import dev.hualo.cleanroom.checkin.CheckinDevice
import dev.hualo.cleanroom.checkin.CheckinHttpClient
import dev.hualo.cleanroom.checkin.CheckinState
import dev.hualo.cleanroom.proto.ProtoReader
import dev.hualo.cleanroom.proto.ProtoWriter
import dev.hualo.cleanroom.register.RegisterHttpClient
import dev.hualo.cleanroom.register.RegisterRequest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.net.InetSocketAddress
import java.net.URLDecoder
import java.nio.charset.StandardCharsets
import java.util.concurrent.atomic.AtomicReference

class CleanroomHttpTest {

    private val device = CheckinDevice(
        fingerprint = "HUAWEI/PPA-LX2/HWPPA-H:10/HUAWEIL22/10.1.1:user/release-keys",
        hardware = "HWPPA-H",
        brand = "HUAWEI",
        radio = "unknown",
        bootloader = "unknown",
        clientId = "android-google",
        timeSeconds = 1_700_000_000L,
        packageVersionCode = 1,
        device = "HWPPA-H",
        sdkVersion = 29,
        model = "PPA-LX2",
        manufacturer = "HUAWEI",
        product = "PPAH-L22",
        otaInstalled = false
    )

    @Test
    fun `checkin and registration work against a local contract server`() {
        val capturedFingerprint = AtomicReference<String>()
        val capturedApp = AtomicReference<String>()
        val capturedSender = AtomicReference<String>()
        val capturedAuth = AtomicReference<String>()

        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        server.createContext("/checkin") { exchange ->
            val rawBytes = exchange.requestBody.readBytes()
            val bytes = if (exchange.requestHeaders.getFirst("Content-Encoding")
                    .equals("gzip", ignoreCase = true)
            ) {
                java.util.zip.GZIPInputStream(rawBytes.inputStream()).use { it.readBytes() }
            } else {
                rawBytes
            }
            val reader = ProtoReader(bytes)
            while (reader.hasMore()) {
                val tag = reader.readTag()
                when (reader.field(tag)) {
                    4 -> {
                        val checkin = reader.readSubReader()
                        while (checkin.hasMore()) {
                            val checkinTag = checkin.readTag()
                            when (checkin.field(checkinTag)) {
                                1 -> {
                                    val build = checkin.readSubReader()
                                    while (build.hasMore()) {
                                        val buildTag = build.readTag()
                                        when (build.field(buildTag)) {
                                            1 -> capturedFingerprint.set(build.readString())
                                            else -> build.skip(build.wireType(buildTag))
                                        }
                                    }
                                }
                                else -> checkin.skip(checkin.wireType(checkinTag))
                            }
                        }
                    }
                    else -> reader.skip(reader.wireType(tag))
                }
            }

            val response = ProtoWriter().apply {
                fixed64(7, 111_222_333L)
                fixed64(8, 444_555_666L)
                string(4, "digest")
            }.toByteArray()
            exchange.responseHeaders.add("Content-Type", "application/x-protobuf")
            exchange.sendResponseHeaders(200, response.size.toLong())
            exchange.responseBody.use { it.write(response) }
        }
        server.createContext("/register3") { exchange ->
            val body = exchange.requestBody.bufferedReader().readText()
            val params = body.split("&").filter { it.isNotEmpty() }.associate { part ->
                val pieces = part.split("=", limit = 2)
                val key = URLDecoder.decode(pieces[0], StandardCharsets.UTF_8.name())
                val value = if (pieces.size > 1) URLDecoder.decode(pieces[1], StandardCharsets.UTF_8.name()) else ""
                key to value
            }
            capturedApp.set(params["app"].orEmpty())
            capturedSender.set(params["sender"].orEmpty())
            capturedAuth.set(exchange.requestHeaders.getFirst("Authorization").orEmpty())

            val response = "token=contract-token".toByteArray()
            exchange.sendResponseHeaders(200, response.size.toLong())
            exchange.responseBody.use { it.write(response) }
        }
        server.start()

        try {
            val port = server.address.port
            val checkin = CheckinHttpClient(
                endpoint = "http://127.0.0.1:$port/checkin"
            ).checkin(
                CheckinCodec.encodeRequest(
                    device = device,
                    state = CheckinState(),
                    locale = "en_US",
                    timeZone = "Asia/Riyadh",
                    loggingId = 1L
                )
            )
            assertEquals(111_222_333L, checkin.androidId)
            assertEquals(444_555_666L, checkin.securityToken)
            assertEquals(device.fingerprint, capturedFingerprint.get())

            val registration = RegisterHttpClient(
                endpoint = "http://127.0.0.1:$port/register3"
            ).register(
                RegisterRequest(
                    packageName = "com.example.app",
                    appSignature = "cert",
                    appVersion = 3,
                    senderId = "sender-1",
                    androidId = checkin.androidId,
                    securityToken = checkin.securityToken,
                    deviceName = device.device,
                    buildId = "build-1"
                )
            )

            assertEquals("contract-token", registration.token)
            assertEquals("com.example.app", capturedApp.get())
            assertEquals("sender-1", capturedSender.get())
            assertEquals("AidLogin 111222333:444555666", capturedAuth.get())
            assertTrue(registration.error == null)
        } finally {
            server.stop(0)
        }
    }
}
