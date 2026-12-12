package com.sakina.app.notifications

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.sakina.app.MainActivity
import com.sakina.app.R
import com.sakina.app.data.Prayer

object NotificationHelper {
    const val CHANNEL_ID = "prayer_reminders"

    fun ensureChannel(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channel = NotificationChannel(
            CHANNEL_ID,
            context.getString(R.string.notification_channel_name),
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = context.getString(R.string.notification_channel_desc)
        }
        manager.createNotificationChannel(channel)
    }

    fun showPrayerNotification(context: Context, prayer: Prayer, isTest: Boolean = false) {
        ensureChannel(context)

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openPending = PendingIntent.getActivity(
            context, 2000 + prayer.ordinal, openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val markIntent = Intent(context, MarkPrayedReceiver::class.java).apply {
            putExtra(PrayerScheduler.EXTRA_PRAYER, prayer.name)
        }
        val markPending = PendingIntent.getBroadcast(
            context, 3000 + prayer.ordinal, markIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val title = if (isTest) "Test: ${prayer.displayName} time" else "It's time for ${prayer.displayName}"
        val text = if (isTest) "Prayer notifications are working. (${prayer.arabicName})"
        else "Time to pray ${prayer.displayName} (${prayer.arabicName})."

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(text)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setContentIntent(openPending)
            .addAction(0, context.getString(R.string.mark_prayed), markPending)
            .build()

        try {
            NotificationManagerCompat.from(context).notify(prayer.ordinal + 1, notification)
        } catch (_: SecurityException) {
            // POST_NOTIFICATIONS not granted; ignore.
        }
    }
}
