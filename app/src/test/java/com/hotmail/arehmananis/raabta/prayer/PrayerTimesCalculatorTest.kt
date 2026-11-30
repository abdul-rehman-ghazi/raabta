package com.hotmail.arehmananis.raabta.prayer

import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import kotlin.test.assertTrue
import org.junit.Test

class PrayerTimesCalculatorTest {

    private val karachi = PrayerLocation("Karachi, Pakistan", 24.8607, 67.0011)
    private val zone = ZoneId.of("Asia/Karachi")
    private val date = LocalDate.of(2026, 1, 16)
    private val calculator = PrayerTimesCalculator()

    private fun times(asr: AsrMethod = AsrMethod.HANAFI) =
        calculator.timesFor(date, PrayerSetup(karachi, CalcMethod.KARACHI, asr))

    @Test
    fun prayers_come_in_order() {
        val t = times()

        assertTrue(t.fajr < t.sunrise && t.sunrise < t.dhuhr && t.dhuhr < t.asr && t.asr < t.maghrib && t.maghrib < t.isha)
    }

    @Test
    fun dhuhr_is_around_midday() {
        val localDhuhr = times().dhuhr.atZone(zone).toLocalTime()

        assertTrue(localDhuhr in LocalTime.of(12, 0)..LocalTime.of(13, 30), "dhuhr was $localDhuhr")
    }

    @Test
    fun hanafi_asr_is_later_than_shafi() {
        assertTrue(times(AsrMethod.HANAFI).asr > times(AsrMethod.SHAFI).asr)
    }
}
