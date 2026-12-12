package com.sakina.app.prayertimes

import com.batoulapps.adhan.CalculationMethod
import com.batoulapps.adhan.Coordinates
import com.batoulapps.adhan.Madhab
import com.batoulapps.adhan.PrayerTimes
import com.batoulapps.adhan.data.DateComponents
import com.sakina.app.data.Prayer
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Date

data class PrayerTime(val prayer: Prayer, val time: LocalTime)

object PrayerTimesCalculator {

    val methodOptions: List<Pair<String, String>> = listOf(
        "EGYPTIAN" to "Egyptian General Authority",
        "MUSLIM_WORLD_LEAGUE" to "Muslim World League",
        "UMM_AL_QURA" to "Umm al-Qura (Makkah)",
        "KARACHI" to "Karachi",
        "NORTH_AMERICA" to "ISNA (North America)",
        "DUBAI" to "Dubai",
        "KUWAIT" to "Kuwait",
        "QATAR" to "Qatar",
        "SINGAPORE" to "Singapore"
    )

    fun calculate(
        date: LocalDate = LocalDate.now(),
        latitude: Double,
        longitude: Double,
        methodName: String
    ): List<PrayerTime> {
        val coordinates = Coordinates(latitude, longitude)
        val params = methodFor(methodName).parameters
        params.madhab = Madhab.SHAFI
        val components = DateComponents(date.year, date.monthValue, date.dayOfMonth)
        val times = PrayerTimes(coordinates, components, params)
        val zone = ZoneId.systemDefault()

        fun toLocal(d: Date?): LocalTime =
            d?.toInstant()?.atZone(zone)?.toLocalTime()?.withSecond(0)?.withNano(0)
                ?: LocalTime.MIDNIGHT

        return listOf(
            PrayerTime(Prayer.FAJR, toLocal(times.fajr)),
            PrayerTime(Prayer.DHUHR, toLocal(times.dhuhr)),
            PrayerTime(Prayer.ASR, toLocal(times.asr)),
            PrayerTime(Prayer.MAGHRIB, toLocal(times.maghrib)),
            PrayerTime(Prayer.ISHA, toLocal(times.isha))
        )
    }

    fun methodFor(name: String): CalculationMethod = when (name) {
        "MUSLIM_WORLD_LEAGUE" -> CalculationMethod.MUSLIM_WORLD_LEAGUE
        "UMM_AL_QURA" -> CalculationMethod.UMM_AL_QURA
        "KARACHI" -> CalculationMethod.KARACHI
        "NORTH_AMERICA" -> CalculationMethod.NORTH_AMERICA
        "DUBAI" -> CalculationMethod.DUBAI
        "KUWAIT" -> CalculationMethod.KUWAIT
        "QATAR" -> CalculationMethod.QATAR
        "SINGAPORE" -> CalculationMethod.SINGAPORE
        else -> CalculationMethod.EGYPTIAN
    }

    private val timeFmt: DateTimeFormatter = DateTimeFormatter.ofPattern("h:mm a")

    fun format(time: LocalTime): String = time.format(timeFmt)
}
