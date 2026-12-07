package com.hualo.control

import android.app.Application

class HualoApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        if (RelaySettings(this).enabled) {
            RelayService.start(this)
        }
    }
}
