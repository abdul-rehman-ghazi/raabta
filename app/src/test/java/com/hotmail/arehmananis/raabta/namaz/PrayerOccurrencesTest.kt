package com.hotmail.arehmananis.raabta.namaz

import com.hotmail.arehmananis.raabta.prayer.DailyPrayerTimes
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import org.junit.Test

class PrayerOccurrencesTest {

    private val friday = LocalDate.of(2026, 12, 4)
    private val weekend = setOf(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY)

    private fun at(time: String) = Instant.parse("2026-12-04T${time}:00Z")

    private val times = DailyPrayerTimes(
        date = friday, fajr = at("05:40"), sunrise = at("06:50"), dhuhr = at("13:00"),
        asr = at("16:00"), maghrib = at("17:40"), isha = at("19:10"),
    )

    private fun kinds(profile: Profile, ramadan: Boolean = false) =
        PrayerOccurrences.of(times, DayContext(profile, weekend, ramadan)).map { it.kind }

    @Test
    fun weekend_day_type_follows_setting() {
        val saturday = PrayerOccurrences.dayType(friday.plusDays(1), weekend)

        assertEquals(DayType.WEEKEND, saturday)
    }

    @Test
    fun friday_is_weekday_with_saturday_sunday_weekend() {
        assertEquals(DayType.WEEKDAY, PrayerOccurrences.dayType(friday, weekend))
    }

    @Test
    fun male_friday_has_jumuah_not_dhuhr() {
        assertEquals(
            listOf(NamazKind.FAJR, NamazKind.JUMUAH, NamazKind.ASR, NamazKind.MAGHRIB, NamazKind.ISHA),
            kinds(Profile.MALE),
        )
    }

    @Test
    fun female_friday_keeps_dhuhr() {
        assertTrue(NamazKind.DHUHR in kinds(Profile.FEMALE))
    }

    @Test
    fun ramadan_replaces_isha() {
        assertEquals(NamazKind.RAMADAN_ISHA, kinds(Profile.MALE, ramadan = true).last())
    }

    @Test
    fun male_window_spans_minus15_to_plus90() {
        val jumuah = PrayerOccurrences.of(times, DayContext(Profile.MALE, weekend, false))[1]

        val window = PrayerOccurrences.wideWindow(jumuah, Profile.MALE)

        assertEquals(at("12:45") to at("14:30"), window.from to window.until)
    }

    @Test
    fun female_window_spans_start_to_plus60() {
        val dhuhr = PrayerOccurrences.of(times, DayContext(Profile.FEMALE, weekend, false))[1]

        val window = PrayerOccurrences.wideWindow(dhuhr, Profile.FEMALE)

        assertEquals(at("13:00") to at("14:00"), window.from to window.until)
    }

    @Test
    fun fajr_window_capped_at_sunrise() {
        val fajr = PrayerOccurrences.of(times, DayContext(Profile.MALE, weekend, false)).first()

        val window = PrayerOccurrences.wideWindow(fajr, Profile.MALE)

        assertEquals(at("06:50"), window.until)
    }
}
