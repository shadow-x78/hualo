package com.hualo.control

import android.app.Application

class HualoApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        HualoApp.init(this)
        if (RelaySettings(this).enabled) {
            RelayService.start(this)
        }
    }
}
