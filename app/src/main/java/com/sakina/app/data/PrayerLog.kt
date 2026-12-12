package com.sakina.app.data

import androidx.room.Entity

@Entity(tableName = "prayer_log", primaryKeys = ["date", "prayer"])
data class PrayerLog(
    val date: String,   // ISO date yyyy-MM-dd
    val prayer: String  // Prayer enum name
)
