package com.hualo.manager

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.widget.Toast

class InstallResultReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val status = intent.getIntExtra(PackageInstaller.EXTRA_STATUS, -1)
        val message = intent.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE)
        val text = if (status == PackageInstaller.STATUS_SUCCESS) {
            "Installation completed"
        } else {
            "Installation failed: ${message ?: status}"
        }
        Toast.makeText(context, text, Toast.LENGTH_LONG).show()
        context.sendBroadcast(Intent(Installer.ACTION_RESULT).setPackage(context.packageName).putExtra("message", text))
    }
}
