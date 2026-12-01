package com.hotmail.arehmananis.raabta.time

import java.time.LocalTime
import kotlin.test.assertEquals
import org.junit.Test

class ClockStyleTest {

    @Test
    fun twelve_hour_shows_afternoon_with_pm() {
        val text = ClockStyle.TWELVE_HOUR.format(LocalTime.of(13, 45))

        assertEquals("1:45 PM", text)
    }

    @Test
    fun twenty_four_hour_shows_afternoon_without_marker() {
        val text = ClockStyle.TWENTY_FOUR_HOUR.format(LocalTime.of(13, 45))

        assertEquals("13:45", text)
    }

    @Test
    fun twelve_hour_shows_midnight_as_twelve_am() {
        val text = ClockStyle.TWELVE_HOUR.format(LocalTime.MIDNIGHT)

        assertEquals("12:00 AM", text)
    }

    @Test
    fun twelve_hour_shows_just_after_noon_as_twelve_pm() {
        val text = ClockStyle.TWELVE_HOUR.format(LocalTime.of(12, 5))

        assertEquals("12:05 PM", text)
    }

    @Test
    fun twenty_four_hour_pads_early_morning_hours() {
        val text = ClockStyle.TWENTY_FOUR_HOUR.format(LocalTime.of(5, 39))

        assertEquals("05:39", text)
    }
}
