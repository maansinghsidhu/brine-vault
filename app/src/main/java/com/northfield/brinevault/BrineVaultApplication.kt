package com.northfield.brinevault

import android.app.Application
import com.northfield.brinevault.notifications.BurpReminderWorker

class BrineVaultApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        BurpReminderWorker.ensureChannel(this)
    }
}
