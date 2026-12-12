package com.sakina.app.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface PrayerDao {
    @Query("SELECT * FROM prayer_log WHERE date = :date")
    fun observeForDate(date: String): Flow<List<PrayerLog>>

    @Query("SELECT * FROM prayer_log WHERE date = :date")
    suspend fun getForDate(date: String): List<PrayerLog>

    @Query("SELECT * FROM prayer_log WHERE date >= :fromDate ORDER BY date DESC")
    fun observeSince(fromDate: String): Flow<List<PrayerLog>>

    @Query("SELECT * FROM prayer_log WHERE date >= :fromDate ORDER BY date DESC")
    suspend fun getSince(fromDate: String): List<PrayerLog>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(log: PrayerLog)

    @Query("DELETE FROM prayer_log WHERE date = :date AND prayer = :prayer")
    suspend fun delete(date: String, prayer: String)

    @Query("SELECT COUNT(*) FROM prayer_log WHERE date = :date AND prayer = :prayer")
    suspend fun isPrayed(date: String, prayer: String): Int
}
