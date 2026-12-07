package com.hualo.manager

import android.content.Context
import android.content.pm.PackageManager
import java.security.MessageDigest

data class VerifiedApk(
    val path: String,
    val packageName: String,
    val versionCode: Long,
    val versionName: String?,
    val signer: String
)

object ApkVerifier {
    const val RELEASE_CERT_SHA256 = "24e1c60ac70d2c62cc32719c9f5928d552ac53f8b75da8802fc8226d2f69d374"

    fun digest(bytes: ByteArray): String =
        MessageDigest.getInstance("SHA-256").digest(bytes)
            .joinToString("") { "%02x".format(it) }

    fun verify(context: Context, path: String, checksum: String): VerifiedApk {
        val actual = digest(java.io.File(path).readBytes())
        require(actual.equals(checksum.trim().substringBefore(' '), ignoreCase = true)) {
            "checksum mismatch"
        }
        @Suppress("DEPRECATION")
        val info = context.packageManager.getPackageArchiveInfo(
            path,
            PackageManager.GET_SIGNING_CERTIFICATES
        ) ?: error("unreadable APK")
        val signer = info.signingInfo?.apkContentsSigners?.firstOrNull()?.toByteArray()
            ?: error("unsigned APK")
        val signerDigest = digest(signer)
        require(signerDigest.equals(RELEASE_CERT_SHA256, ignoreCase = true)) {
            "unexpected signing certificate"
        }
        return VerifiedApk(
            path = path,
            packageName = info.packageName,
            versionCode = info.longVersionCode,
            versionName = info.versionName,
            signer = signerDigest
        )
    }
}
