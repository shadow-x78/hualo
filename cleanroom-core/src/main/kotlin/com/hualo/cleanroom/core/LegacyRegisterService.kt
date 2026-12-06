package com.hualo.cleanroom.core

import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.os.Binder
import android.os.Bundle
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.Message
import android.os.Messenger
import android.util.Log
import java.lang.ref.WeakReference

class LegacyRegisterService : Service() {
    private var boundAction: String? = null

    override fun onBind(intent: Intent?): IBinder? {
        boundAction = intent?.action
        return if (intent?.action == ACTION_REGISTER || intent?.action == ACTION_UNREGISTER) {
            Messenger(RegisterHandler(this)).binder
        } else {
            null
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_REGISTER || intent?.action == ACTION_UNREGISTER) {
            Thread({ TokenRegistrar.handle(this, intent) }, "hualo-legacy-start").start()
        }
        return START_NOT_STICKY
    }

    private class RegisterHandler(service: LegacyRegisterService) : Handler(Looper.getMainLooper()) {
        private val serviceRef = WeakReference(service)
        private var callingUid = 0

        override fun sendMessageAtTime(message: Message, uptimeMillis: Long): Boolean {
            callingUid = Binder.getCallingUid()
            return super.sendMessageAtTime(message, uptimeMillis)
        }

        override fun handleMessage(message: Message) {
            val service = serviceRef.get() ?: return
            val data = message.data ?: return
            val replyTo = message.replyTo

            // Firebase's Messenger IPC (play-services-cloud-messaging) sends the request
            // bundle in data."data" with the caller package in data."pkg".
            if (message.what in CALL_REGISTER..CALL_GET_PROXIED &&
                message.obj == null &&
                replyTo != null &&
                data.getBundle("data") != null
            ) {
                handleMessengerCall(service, message, data, replyTo)
                return
            }

            val extras = data.getBundle("data") ?: data
            val uid = callingUid
            val packageName = resolvePackage(service, data, extras, message.obj, uid) ?: return
            Log.d(TAG, "resolved legacy package $packageName")
            val delete = extras.getString("delete") == "1" ||
                service.boundAction == ACTION_UNREGISTER
            if (replyTo == null) return
            val what = message.what
            val id = message.arg1

            Thread({
                val outcome = TokenRegistrar.register(service, packageName, extras, delete)
                try {
                    if (what == 0) {
                        val intent = Intent(ACTION_LEGACY_REGISTRATION)
                            .putExtras(TokenRegistrar.outcomeExtras(outcome))
                        val response = Message.obtain()
                        response.obj = intent
                        replyTo.send(response)
                    } else {
                        val wrapper = Bundle()
                        wrapper.putBundle("data", TokenRegistrar.outcomeExtras(outcome))
                        val response = Message.obtain()
                        response.what = what
                        response.arg1 = id
                        response.data = wrapper
                        replyTo.send(response)
                    }
                } catch (error: Exception) {
                    Log.w(TAG, "Could not send the legacy registration reply", error)
                }
            }, "hualo-legacy-register").start()
        }

        private fun handleMessengerCall(
            service: LegacyRegisterService,
            message: Message,
            data: Bundle,
            replyTo: Messenger
        ) {
            val request = data.getBundle("data") ?: Bundle.EMPTY
            val what = message.what
            val id = message.arg1

            when (what) {
                CALL_REGISTER -> {
                    val claimed = data.getString("pkg")
                    val packageName = when {
                        claimed != null && isPackageForUid(service, callingUid, claimed) -> claimed
                        callingUid > 0 ->
                            service.packageManager.getPackagesForUid(callingUid)
                                .orEmpty()
                                .firstOrNull { it != service.packageName }
                        else -> null
                    }
                    if (packageName == null) {
                        replyMessenger(replyTo, what, id, errorBundle("PHONE_REGISTRATION_ERROR"))
                        return
                    }
                    Log.d(TAG, "resolved messenger package $packageName")
                    val delete = request.getString("delete") == "1"
                    Thread({
                        val outcome = TokenRegistrar.register(service, packageName, request, delete)
                        val dataBundle = Bundle()
                        dataBundle.putBundle("data", TokenRegistrar.outcomeExtras(outcome))
                        replyMessenger(replyTo, what, id, dataBundle)
                    }, "hualo-messenger-register").start()
                }
                CALL_MESSAGE_HANDLED, CALL_RETAIN_PROXIED -> {
                    val ack = Bundle()
                    ack.putBoolean("ack", true)
                    replyMessenger(replyTo, what, id, ack)
                }
                CALL_GET_PROXIED -> {
                    // Retained proxy notifications are not produced by Hualo; an empty
                    // data bundle is the valid "nothing retained" answer.
                    val empty = Bundle()
                    empty.putBundle("data", Bundle.EMPTY)
                    replyMessenger(replyTo, what, id, empty)
                }
                else -> {
                    val unsupported = Bundle()
                    unsupported.putBoolean("unsupported", true)
                    replyMessenger(replyTo, what, id, unsupported)
                }
            }
        }

        private fun errorBundle(error: String): Bundle {
            val outcome = Bundle()
            outcome.putString("error", error)
            val wrapper = Bundle()
            wrapper.putBundle("data", outcome)
            return wrapper
        }

        private fun replyMessenger(replyTo: Messenger, what: Int, id: Int, data: Bundle) {
            try {
                val response = Message.obtain()
                response.what = what
                response.arg1 = id
                response.data = data
                replyTo.send(response)
            } catch (error: Exception) {
                Log.w(TAG, "Could not send the messenger reply", error)
            }
        }

        private fun resolvePackage(
            service: LegacyRegisterService,
            data: Bundle,
            extras: Bundle,
            obj: Any?,
            uid: Int
        ): String? {
            (extras.getParcelable<PendingIntent>("app"))?.creatorPackage?.let { return it }
            (data.getParcelable<PendingIntent>("app"))?.creatorPackage?.let { return it }
            if (obj is Intent) {
                (obj.getParcelableExtra<PendingIntent>("app"))?.creatorPackage?.let { return it }
            }

            val claimed = data.getString("pkg") ?: extras.getString("pkg")
            if (claimed != null && isPackageForUid(service, uid, claimed)) {
                return claimed
            }

            if (uid > 0) {
                val packages = service.packageManager.getPackagesForUid(uid).orEmpty()
                packages.firstOrNull { it != service.packageName }?.let { return it }
            }
            return null
        }

        private fun isPackageForUid(
            service: LegacyRegisterService,
            uid: Int,
            packageName: String
        ): Boolean {
            if (uid <= 0) return false
            return service.packageManager.getPackagesForUid(uid).orEmpty().contains(packageName)
        }
    }

    private companion object {
        const val TAG = "HualoCoreLegacy"
        const val ACTION_REGISTER = "com.google.android.c2dm.intent.REGISTER"
        const val ACTION_UNREGISTER = "com.google.android.c2dm.intent.UNREGISTER"
        const val ACTION_LEGACY_REGISTRATION = "com.google.android.c2dm.intent.REGISTRATION"

        // Message.what values of the Firebase Messenger IPC contract
        // (play-services-cloud-messaging: Rpc.CALL_REGISTER, CALL_MESSAGE_HANDLED, ...).
        const val CALL_REGISTER = 1
        const val CALL_MESSAGE_HANDLED = 3
        const val CALL_RETAIN_PROXIED = 4
        const val CALL_GET_PROXIED = 5
    }
}
