package com.hotmail.arehmananis.raabta.sound

import com.hotmail.arehmananis.raabta.serialization.DayOfWeekAsName
import com.hotmail.arehmananis.raabta.serialization.LocalTimeAsText
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import kotlinx.serialization.Serializable

/** Nightly quiet hours. [days] names the evening a window starts on, so Monday covers Monday 23:00 to Tuesday 07:00. */
@Serializable
data class SleepSchedule(
    @Serializable(with = LocalTimeAsText::class) val start: LocalTime = LocalTime.of(23, 0),
    @Serializable(with = LocalTimeAsText::class) val end: LocalTime = LocalTime.of(7, 0),
    val days: Set<@Serializable(with = DayOfWeekAsName::class) DayOfWeek> = DayOfWeek.entries.toSet(),
    val chosenContactsRing: Boolean = true,
    val repeatCallersRing: Boolean = true,
) {
    val hasWindows: Boolean get() = start != end && days.isNotEmpty()

    private val crossesMidnight: Boolean get() = end < start

    fun isActiveAt(at: LocalDateTime): Boolean {
        if (!hasWindows) return false
        if (!crossesMidnight) return startsOn(at.toLocalDate()) && at.toLocalTime() >= start && at.toLocalTime() < end
        val inEveningPart = at.toLocalTime() >= start && startsOn(at.toLocalDate())
        val inMorningPart = at.toLocalTime() < end && startsOn(at.toLocalDate().minusDays(1))
        return inEveningPart || inMorningPart
    }

    /** Throws when the schedule has no windows; check [hasWindows] first. */
    fun lastEndAtOrBefore(at: LocalDateTime): LocalDateTime =
        windowEndsAround(at).filter { it <= at }.max()

    /** Throws when the schedule has no windows; check [hasWindows] first. */
    fun nextEndAfter(at: LocalDateTime): LocalDateTime =
        windowEndsAround(at).filter { it > at }.min()

    private fun windowEndsAround(at: LocalDateTime): List<LocalDateTime> {
        check(hasWindows) { "Sleep schedule has no windows" }
        return (-8L..8L)
            .map { at.toLocalDate().plusDays(it) }
            .filter { endDay -> startsOn(startDayFor(endDay)) }
            .map { it.atTime(end) }
    }

    private fun startDayFor(endDay: LocalDate): LocalDate = if (crossesMidnight) endDay.minusDays(1) else endDay

    private fun startsOn(day: LocalDate): Boolean = day.dayOfWeek in days
}
