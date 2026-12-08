package com.hualo.cleanroom.core

import android.app.Activity
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.os.Message
import android.os.Messenger
import android.util.Log
import com.hualo.cleanroom.register.RegisterHttpClient
import com.hualo.cleanroom.register.RegisterRequest
import java.security.MessageDigest

data class RegistrationOutcome(
    val token: String?,
    val error: String?,
    val delete: Boolean
)

object TokenRegistrar {
    private const val TAG = "HualoCoreRegister"
    const val ACTION_TOKEN_REQUEST = "com.google.iid.TOKEN_REQUEST"
    private const val ACTION_LEGACY_REGISTRATION = "com.google.android.c2dm.intent.REGISTRATION"
    private val SKIP_PARAMS = setOf(
        "app",
        "google.messenger",
        "kid",
        "sender",
        "delete",
        "app_ver"
    )

    fun handle(context: Context, intent: Intent) {
        val app = intent.getParcelableExtra<PendingIntent>("app")
        val messenger = intent.getParcelableExtra<Messenger>("google.messenger")
        val packageName = app?.creatorPackage
        if (packageName == null) {
            Log.w(TAG, "Token request without a creator package")
            return
        }
        val extras = intent.extras ?: Bundle.EMPTY
        val outcome = register(context, packageName, extras)
        replyOutcome(context, packageName, app, messenger, extras, outcome)
    }

    fun register(
        context: Context,
        packageName: String,
        extras: Bundle,
        deleteOverride: Boolean? = null
    ): RegistrationOutcome {
        RegistrationLedger.record(context, packageName)
        val delete = deleteOverride ?: (extras.getString("delete") == "1")

        val identity = CheckinManager.ensure(context)
            ?: return RegistrationOutcome(null, "SERVICE_NOT_AVAILABLE", delete)

        val packageInfo = try {
            context.packageManager.getPackageInfo(packageName, PackageManager.GET_SIGNATURES)
        } catch (error: Exception) {
            Log.w(TAG, "Could not read package $packageName", error)
            return RegistrationOutcome(null, "PHONE_REGISTRATION_ERROR", delete)
        }

        val signature = packageInfo.signatures?.firstOrNull()?.toByteArray()?.let(::sha1LowerHex)
            ?: return RegistrationOutcome(null, "PHONE_REGISTRATION_ERROR", delete)
        val sender = extras.getString("sender") ?: extras.getString("subtype")
        if (sender.isNullOrEmpty()) {
            return RegistrationOutcome(null, "PHONE_REGISTRATION_ERROR", delete)
        }

        val appVersion = extras.getString("app_ver")?.toIntOrNull()
            ?: packageInfo.longVersionCode.toInt()
        val firebaseInstallationsAuth =
            extras.getString("Goog-Firebase-Installations-Auth")
                ?: extras.getString("X-Goog-Firebase-Installations-Auth")

        val extraParams = LinkedHashMap<String, String>()
        for (key in extras.keySet()) {
            if (key in SKIP_PARAMS) continue
            val value = extras.getString(key) ?: continue
            if (value.isEmpty()) continue
            extraParams[key] = value
        }

        val request = RegisterRequest(
            packageName = packageName,
            appSignature = signature,
            appVersion = appVersion,
            senderId = sender,
            androidId = identity.androidId,
            securityToken = identity.securityToken,
            info = extras.getString("info"),
            delete = delete,
            targetSdk = packageInfo.applicationInfo?.targetSdkVersion ?: 29,
            deviceName = Build.DEVICE.orEmpty(),
            buildId = Build.ID.orEmpty(),
            firebaseInstallationsAuth = firebaseInstallationsAuth,
            extraParams = extraParams
        )

        return try {
            val response = RegisterHttpClient().register(request)
            RegistrationOutcome(response.token, response.error, delete)
        } catch (error: Exception) {
            Log.w(TAG, "Token registration failed for $packageName", error)
            RegistrationOutcome(null, "SERVICE_NOT_AVAILABLE", delete)
        }
    }

    fun replyFailure(context: Context, intent: Intent, error: String) {
        val app = intent.getParcelableExtra<PendingIntent>("app")
        val messenger = intent.getParcelableExtra<Messenger>("google.messenger")
        val packageName = app?.creatorPackage ?: return
        val extras = intent.extras ?: Bundle.EMPTY
        reply(context, packageName, app, messenger, extras, "error", error)
    }

    fun replyOutcome(
        context: Context,
        packageName: String,
        app: PendingIntent?,
        messenger: Messenger?,
        extras: Bundle,
        outcome: RegistrationOutcome
    ) {
        replyBundle(context, packageName, app, messenger, extras, outcomeExtras(outcome))
    }

    fun outcomeExtras(outcome: RegistrationOutcome): Bundle {
        val result = Bundle()
        when {
            outcome.delete -> result.putString("unregistered", "1")
            !outcome.token.isNullOrEmpty() -> result.putString("registration_id", outcome.token)
            else -> result.putString("error", outcome.error ?: "SERVICE_NOT_AVAILABLE")
        }
        return result
    }

    fun reply(
        context: Context,
        packageName: String,
        app: PendingIntent?,
        messenger: Messenger?,
        extras: Bundle,
        key: String,
        value: String
    ) {
        val result = Bundle()
        result.putString(key, value)
        replyBundle(context, packageName, app, messenger, extras, result)
    }

    fun replyBundle(
        context: Context,
        packageName: String,
        app: PendingIntent?,
        messenger: Messenger?,
        extras: Bundle,
        result: Bundle
    ) {
        val reply = Intent().putExtras(result)
        extras.getString("kid")?.let { reply.putExtra("kid", it) }

        if (messenger != null) {
            try {
                val message = Message.obtain()
                message.obj = reply
                messenger.send(message)
                return
            } catch (error: Exception) {
                Log.w(TAG, "Could not reply through the caller messenger", error)
            }
        }

        if (app != null) {
            try {
                app.send(context, Activity.RESULT_OK, reply)
                return
            } catch (error: Exception) {
                Log.w(TAG, "Could not reply through the caller PendingIntent", error)
            }
        }

        try {
            context.sendBroadcast(
                reply.setPackage(packageName).setAction(ACTION_LEGACY_REGISTRATION)
            )
        } catch (error: Exception) {
            Log.w(TAG, "Could not broadcast the registration reply", error)
        }
    }

    private fun sha1LowerHex(value: ByteArray): String {
        val digest = MessageDigest.getInstance("SHA-1").digest(value)
        return digest.joinToString("") { "%02x".format(it.toInt() and 0xFF) }
    }
}
