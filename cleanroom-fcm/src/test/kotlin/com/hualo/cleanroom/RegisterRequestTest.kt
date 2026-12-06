package com.hualo.cleanroom

import com.hualo.cleanroom.register.RegisterRequest
import com.hualo.cleanroom.register.parseRegisterResponse
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RegisterRequestTest {

    @Test
    fun `form body and headers match the gcm registration contract`() {
        val request = RegisterRequest(
            packageName = "com.example.app",
            appSignature = "abc+/=",
            appVersion = 42,
            senderId = "1234567890",
            androidId = 111L,
            securityToken = 222L,
            info = "device-info",
            targetSdk = 29,
            deviceName = "PPA-LX2",
            buildId = "HUAWEIPPA-LX2",
            firebaseInstallationsAuth = "fis-token",
            extraParams = mapOf("appid" to "extra")
        )

        val body = request.formBody()
        assertTrue(body.contains("app=com.example.app"))
        assertTrue(body.contains("cert=abc%2B%2F%3D"))
        assertTrue(body.contains("app_ver=42"))
        assertTrue(body.contains("sender=1234567890"))
        assertTrue(body.contains("device=111"))
        assertTrue(body.contains("target_ver=29"))
        assertTrue(body.contains("X-appid=extra"))

        val headers = request.headers()
        assertEquals("AidLogin 111:222", headers["Authorization"])
        assertEquals("Android-GCM/1.5 (PPA-LX2 HUAWEIPPA-LX2)", headers["User-Agent"])
        assertEquals("fis-token", headers["X-Goog-Firebase-Installations-Auth"])
    }

    @Test
    fun `delete is included for unregistration`() {
        val request = RegisterRequest(
            packageName = "com.example.app",
            appSignature = "sig",
            appVersion = 1,
            senderId = "sender",
            androidId = 1,
            securityToken = 2,
            delete = true,
            deviceName = "device",
            buildId = "build"
        )
        assertTrue(request.formBody().contains("delete=1"))
    }

    @Test
    fun `registration response parses token and error`() {
        assertEquals("token-123", parseRegisterResponse("token=token-123").token)
        assertEquals("SERVICE_NOT_AVAILABLE", parseRegisterResponse("Error=SERVICE_NOT_AVAILABLE").error)
        assertEquals("token-123", parseRegisterResponse("token=token-123\n").token)
    }
}
