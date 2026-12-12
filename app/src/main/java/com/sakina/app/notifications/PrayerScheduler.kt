package com.sakina.app.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.sakina.app.data.Prayer
import com.sakina.app.prayertimes.PrayerTimesCalculator
import com.sakina.app.settings.SettingsStore
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

object PrayerScheduler {
    const val EXTRA_PRAYER = "extra_prayer"
    private const val REQ_CODE = 1001

    fun scheduleNext(context: Context) {
        val settings = SettingsStore(context)
        if (!settings.notificationsEnabled) {
            cancel(context)
            return
        }

        val now = LocalDateTime.now()
        val today = now.toLocalDate()
        val candidates = mutableListOf<Pair<LocalDateTime, Prayer>>()

        fun addFor(date: LocalDate) {
            val times = PrayerTimesCalculator.calculate(
                date = date,
                latitude = settings.latitude,
                longitude = settings.longitude,
                methodName = settings.calculationMethod
            )
            for (pt in times) {
                candidates.add(LocalDateTime.of(date, pt.time) to pt.prayer)
            }
        }

        addFor(today)
        addFor(today.plusDays(1))

        val next = candidates
            .filter { it.first.isAfter(now) }
            .minByOrNull { it.first }
            ?: return

        val triggerAt = next.first.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pending = pendingIntent(context, next.second)

        // FR-1.4/4.1: one alarm at a time. Use exact alarm when allowed.
        val canExact = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else true

        if (canExact) {
            alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pending)
        } else {
            // Fallback when exact alarms aren't granted (FR-4.5)
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pending)
        }
    }

    fun cancel(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        // Cancel any existing scheduled prayer alarm (generic intent)
        val intent = Intent(context, PrayerAlarmReceiver::class.java)
        val pending = PendingIntent.getBroadcast(
            context, REQ_CODE, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.cancel(pending)
    }

    private fun pendingIntent(context: Context, prayer: Prayer): PendingIntent {
        val intent = Intent(context, PrayerAlarmReceiver::class.java).apply {
            putExtra(EXTRA_PRAYER, prayer.name)
        }
        return PendingIntent.getBroadcast(
            context, REQ_CODE, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    fun showTestNotification(context: Context) {
        NotificationHelper.showPrayerNotification(context, Prayer.FAJR, isTest = true)
    }
}
