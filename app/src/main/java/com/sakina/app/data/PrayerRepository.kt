package com.sakina.app.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import java.time.format.DateTimeFormatter

class PrayerRepository(private val dao: PrayerDao) {
    private val fmt = DateTimeFormatter.ISO_LOCAL_DATE

    fun today(): String = LocalDate.now().format(fmt)

    fun observeToday(): Flow<Set<Prayer>> = dao.observeForDate(today()).map { rows ->
        rows.mapNotNull { Prayer.fromName(it.prayer) }.toSet()
    }

    fun observeForDate(date: String): Flow<Set<Prayer>> = dao.observeForDate(date).map { rows ->
        rows.mapNotNull { Prayer.fromName(it.prayer) }.toSet()
    }

    fun observeHistory(days: Long = 14): Flow<Map<String, Set<Prayer>>> {
        val from = LocalDate.now().minusDays(days - 1).format(fmt)
        return dao.observeSince(from).map { rows ->
            rows.groupBy { it.date }
                .mapValues { (_, list) -> list.mapNotNull { Prayer.fromName(it.prayer) }.toSet() }
        }
    }

    suspend fun toggle(date: String, prayer: Prayer) {
        val prayed = dao.isPrayed(date, prayer.name) > 0
        if (prayed) dao.delete(date, prayer.name) else dao.insert(PrayerLog(date, prayer.name))
    }

    suspend fun markPrayed(date: String, prayer: Prayer) {
        dao.insert(PrayerLog(date, prayer.name))
    }

    suspend fun isPrayed(date: String, prayer: Prayer): Boolean =
        dao.isPrayed(date, prayer.name) > 0

    suspend fun getHistory(days: Long = 14): Map<String, Set<Prayer>> {
        val from = LocalDate.now().minusDays(days - 1).format(fmt)
        return dao.getSince(from).groupBy { it.date }
            .mapValues { (_, list) -> list.mapNotNull { Prayer.fromName(it.prayer) }.toSet() }
    }

    suspend fun getForDateCompleted(date: String): Set<Prayer> =
        dao.getForDate(date).mapNotNull { Prayer.fromName(it.prayer) }.toSet()

    companion object {
        fun computeStreak(history: Map<String, Set<Prayer>>, today: LocalDate = LocalDate.now()): Int {
            var streak = 0
            var day = today
            val todayDone = (history[day.format(DateTimeFormatter.ISO_LOCAL_DATE)]?.size ?: 0) == 5
            // An unfinished current day does not break the streak (FR-2.2)
            if (!todayDone) day = day.minusDays(1)
            while (true) {
                val key = day.format(DateTimeFormatter.ISO_LOCAL_DATE)
                val count = history[key]?.size ?: 0
                if (count == 5) {
                    streak++
                    day = day.minusDays(1)
                } else {
                    break
                }
            }
            return streak
        }
    }
}
