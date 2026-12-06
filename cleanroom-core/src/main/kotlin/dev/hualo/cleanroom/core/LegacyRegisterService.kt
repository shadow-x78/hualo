package dev.hualo.cleanroom.core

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
            val extras = data.getBundle("data") ?: data
            val uid = callingUid
            val packageName = resolvePackage(service, data, extras, message.obj, uid) ?: return
            Log.d(TAG, "resolved legacy package $packageName")
            val delete = extras.getString("delete") == "1" ||
                service.boundAction == ACTION_UNREGISTER
            val replyTo = message.replyTo ?: return
            val what = message.what
            val id = message.arg1

            Thread({
                val outcome = TokenRegistrar.register(service, packageName, extras, delete)
                val result = Bundle()
                when {
                    outcome.delete -> result.putString("unregistered", "1")
                    !outcome.token.isNullOrEmpty() -> result.putString("registration_id", outcome.token)
                    else -> result.putString("error", outcome.error ?: "SERVICE_NOT_AVAILABLE")
                }

                try {
                    if (what == 0) {
                        val intent = Intent(ACTION_LEGACY_REGISTRATION).putExtras(result)
                        val response = Message.obtain()
                        response.obj = intent
                        replyTo.send(response)
                    } else {
                        val wrapper = Bundle()
                        wrapper.putBundle("data", result)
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
    }
}
