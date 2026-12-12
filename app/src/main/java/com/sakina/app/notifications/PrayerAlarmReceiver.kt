package com.sakina.app.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.sakina.app.data.Prayer

class PrayerAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val name = intent.getStringExtra(PrayerScheduler.EXTRA_PRAYER) ?: return
        val prayer = Prayer.fromName(name) ?: return

        NotificationHelper.showPrayerNotification(context, prayer)

        // Schedule the next prayer (one alarm at a time)
        PrayerScheduler.scheduleNext(context)
    }
}
