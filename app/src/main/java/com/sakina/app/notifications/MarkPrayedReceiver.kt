package com.sakina.app.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationManagerCompat
import com.sakina.app.data.AppDatabase
import com.sakina.app.data.Prayer
import com.sakina.app.data.PrayerRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter

class MarkPrayedReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val name = intent.getStringExtra(PrayerScheduler.EXTRA_PRAYER) ?: return
        val prayer = Prayer.fromName(name) ?: return
        val pendingResult = goAsync()

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val repo = PrayerRepository(AppDatabase.get(context).prayerDao())
                val today = LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE)
                repo.markPrayed(today, prayer)
                NotificationManagerCompat.from(context).cancel(prayer.ordinal + 1)
            } finally {
                pendingResult.finish()
            }
        }
    }
}
