package dev.hualo.cleanroom.register

import java.net.URLEncoder
import java.nio.charset.StandardCharsets

data class RegisterRequest(
    val packageName: String,
    val appSignature: String,
    val appVersion: Int,
    val senderId: String,
    val androidId: Long,
    val securityToken: Long,
    val info: String? = null,
    val delete: Boolean = false,
    val targetSdk: Int? = null,
    val deviceName: String,
    val buildId: String,
    val firebaseInstallationsAuth: String? = null,
    val extraParams: Map<String, String> = emptyMap()
) {
    fun formBody(): String {
        val fields = LinkedHashMap<String, String>()
        fields["app"] = packageName
        fields["cert"] = appSignature
        fields["app_ver"] = appVersion.toString()
        fields["sender"] = senderId
        fields["device"] = androidId.toString()
        if (delete) fields["delete"] = "1"
        info?.takeIf { it.isNotEmpty() }?.let { fields["info"] = it }
        targetSdk?.let { fields["target_ver"] = it.toString() }
        for ((key, value) in extraParams) {
            if (value.isNotEmpty()) fields["X-$key"] = value
        }
        return fields.entries.joinToString("&") { (key, value) ->
            "${encode(key)}=${encode(value)}"
        }
    }

    fun headers(): Map<String, String> {
        val result = LinkedHashMap<String, String>()
        result["Authorization"] = "AidLogin $androidId:$securityToken"
        result["User-Agent"] = "Android-GCM/1.5 ($deviceName $buildId)"
        result["Content-Type"] = "application/x-www-form-urlencoded"
        result["X-Android-Package"] = packageName
        result["X-Android-Cert"] = appSignature.uppercase()
        firebaseInstallationsAuth?.let {
            result["X-Goog-Firebase-Installations-Auth"] = it
        }
        return result
    }

    private fun encode(value: String): String =
        URLEncoder.encode(value, StandardCharsets.UTF_8.name())

    companion object {
        const val ENDPOINT = "https://android.clients.google.com/c2dm/register3"
    }
}

data class RegisterResponse(
    val token: String?,
    val error: String?
)

fun parseRegisterResponse(body: String): RegisterResponse {
    var token: String? = null
    var error: String? = null
    for (line in body.lineSequence()) {
        val trimmed = line.trim()
        when {
            trimmed.startsWith("token=") -> token = trimmed.removePrefix("token=")
            trimmed.startsWith("Error=") -> error = trimmed.removePrefix("Error=")
        }
    }
    return RegisterResponse(token, error)
}
