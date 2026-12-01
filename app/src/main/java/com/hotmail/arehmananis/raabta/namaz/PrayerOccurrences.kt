package com.hotmail.arehmananis.raabta.namaz

import com.hotmail.arehmananis.raabta.prayer.DailyPrayerTimes
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.toJavaDuration

data class DayContext(val profile: Profile, val ramadan: Boolean)

/** One prayer on one day. [cap] is the latest a detection window may reach: the next prayer, or sunrise for Fajr. */
data class PrayerOccurrence(val kind: NamazKind, val start: Instant, val cap: Instant) {
    val slot: SlotKey get() = SlotKey(kind)
}

data class DetectionWindow(val occurrence: PrayerOccurrence, val from: Instant, val until: Instant) {
    val centre: Instant get() = from.plusMillis((until.toEpochMilli() - from.toEpochMilli()) / 2)

    fun contains(at: Instant): Boolean = at >= from && at < until
}

object PrayerOccurrences {

    private val ISHA_CAP = 6.hours

    fun of(times: DailyPrayerTimes, day: DayContext): List<PrayerOccurrence> {
        return listOf(
            PrayerOccurrence(NamazKind.FAJR, times.fajr, times.sunrise),
            PrayerOccurrence(middayKind(times.date, day.profile), times.dhuhr, times.asr),
            PrayerOccurrence(NamazKind.ASR, times.asr, times.maghrib),
            PrayerOccurrence(NamazKind.MAGHRIB, times.maghrib, times.isha),
            PrayerOccurrence(nightKind(day.ramadan), times.isha, times.isha.plus(ISHA_CAP.toJavaDuration())),
        )
    }

    fun wideWindow(occurrence: PrayerOccurrence, profile: Profile): DetectionWindow = when (profile) {
        // Men pray in jamaat, which is usually a little after the calculated start.
        Profile.MALE -> window(occurrence, before = 15.minutes, after = 90.minutes)
        // Women pray at home with no jamaat, so the window starts at the calculated time.
        Profile.FEMALE -> window(occurrence, before = Duration.ZERO, after = 60.minutes)
    }

    private fun window(occurrence: PrayerOccurrence, before: Duration, after: Duration): DetectionWindow {
        val until = minOf(occurrence.start.plus(after.toJavaDuration()), occurrence.cap)
        return DetectionWindow(occurrence, occurrence.start.minus(before.toJavaDuration()), until)
    }

    private fun middayKind(date: LocalDate, profile: Profile): NamazKind =
        if (date.dayOfWeek == DayOfWeek.FRIDAY && profile == Profile.MALE) NamazKind.JUMUAH else NamazKind.DHUHR

    private fun nightKind(ramadan: Boolean): NamazKind = if (ramadan) NamazKind.RAMADAN_ISHA else NamazKind.ISHA
}
