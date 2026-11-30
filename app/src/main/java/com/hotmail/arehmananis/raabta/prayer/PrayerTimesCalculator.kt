package com.hotmail.arehmananis.raabta.prayer

import com.batoulapps.adhan.CalculationMethod
import com.batoulapps.adhan.Coordinates
import com.batoulapps.adhan.Madhab
import com.batoulapps.adhan.PrayerTimes
import com.batoulapps.adhan.data.DateComponents
import java.time.Instant
import java.time.LocalDate

data class PrayerSetup(val location: PrayerLocation, val method: CalcMethod, val asr: AsrMethod)

data class DailyPrayerTimes(
    val date: LocalDate,
    val fajr: Instant,
    val sunrise: Instant,
    val dhuhr: Instant,
    val asr: Instant,
    val maghrib: Instant,
    val isha: Instant,
)

class PrayerTimesCalculator {

    fun timesFor(date: LocalDate, setup: PrayerSetup): DailyPrayerTimes {
        val parameters = setup.method.toAdhan().parameters.apply { madhab = setup.asr.toAdhan() }
        val coordinates = Coordinates(setup.location.latitude, setup.location.longitude)
        val times = PrayerTimes(coordinates, DateComponents(date.year, date.monthValue, date.dayOfMonth), parameters)
        return DailyPrayerTimes(
            date = date,
            fajr = times.fajr.toInstant(),
            sunrise = times.sunrise.toInstant(),
            dhuhr = times.dhuhr.toInstant(),
            asr = times.asr.toInstant(),
            maghrib = times.maghrib.toInstant(),
            isha = times.isha.toInstant(),
        )
    }
}

private fun CalcMethod.toAdhan(): CalculationMethod = when (this) {
    CalcMethod.KARACHI -> CalculationMethod.KARACHI
    CalcMethod.MUSLIM_WORLD_LEAGUE -> CalculationMethod.MUSLIM_WORLD_LEAGUE
    CalcMethod.EGYPTIAN -> CalculationMethod.EGYPTIAN
    CalcMethod.UMM_AL_QURA -> CalculationMethod.UMM_AL_QURA
    CalcMethod.DUBAI -> CalculationMethod.DUBAI
    CalcMethod.QATAR -> CalculationMethod.QATAR
    CalcMethod.KUWAIT -> CalculationMethod.KUWAIT
    CalcMethod.MOON_SIGHTING_COMMITTEE -> CalculationMethod.MOON_SIGHTING_COMMITTEE
    CalcMethod.NORTH_AMERICA -> CalculationMethod.NORTH_AMERICA
    CalcMethod.SINGAPORE -> CalculationMethod.SINGAPORE
}

private fun AsrMethod.toAdhan(): Madhab = when (this) {
    AsrMethod.HANAFI -> Madhab.HANAFI
    AsrMethod.SHAFI -> Madhab.SHAFI
}
