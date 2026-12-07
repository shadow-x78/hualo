package com.hualo.manager

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import java.io.File

object Installer {
    const val ACTION_RESULT = "com.hualo.manager.INSTALL_RESULT"

    fun install(context: Context, apk: VerifiedApk) {
        val installer = context.packageManager.packageInstaller
        val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL)
        params.setAppPackageName(apk.packageName)
        val sessionId = installer.createSession(params)
        installer.openSession(sessionId).use { session ->
            File(apk.path).inputStream().use { input ->
                session.openWrite("base.apk", 0, File(apk.path).length()).use { output ->
                    input.copyTo(output)
                    session.fsync(output)
                }
            }
            val intent = Intent(context, InstallResultReceiver::class.java)
                .putExtra("session", sessionId)
            val pending = PendingIntent.getBroadcast(
                context,
                sessionId,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            session.commit(pending.intentSender)
        }
    }
}
