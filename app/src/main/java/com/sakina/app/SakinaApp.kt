package com.sakina.app

import android.app.Application
import com.sakina.app.notifications.NotificationHelper
import com.sakina.app.notifications.PrayerScheduler

class SakinaApp : Application() {
    override fun onCreate() {
        super.onCreate()
        NotificationHelper.ensureChannel(this)
        PrayerScheduler.scheduleNext(this)
    }
}
