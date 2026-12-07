package com.hualo.cleanroom.core

import android.app.Application

class HualoCoreApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        CoreServiceStarter.start(this)
        CoreWatchdog.scheduleRetry(this)
    }
}
