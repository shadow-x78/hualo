package com.hualo.cleanroom.core

import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log

object CoreServiceStarter {
    private const val TAG = "HualoCoreService"

    fun start(context: Context) {
        val intent = Intent(context, McsService::class.java)
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        } catch (error: Exception) {
            Log.w(TAG, "Could not start the cloud messaging service", error)
        }
    }
}
