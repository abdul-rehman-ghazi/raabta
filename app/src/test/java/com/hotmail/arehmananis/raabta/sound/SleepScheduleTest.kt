package com.hotmail.arehmananis.raabta.sound

import java.time.DayOfWeek.MONDAY
import java.time.LocalTime
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import org.junit.Test

class SleepScheduleTest {

    @Test
    fun active_late_on_scheduled_evening() {
        assertTrue(SleepSchedule().isActiveAt(mon(23, 30)))
    }

    @Test
    fun active_next_morning_after_scheduled_evening() {
        val mondayNightsOnly = SleepSchedule(days = setOf(MONDAY))

        assertTrue(mondayNightsOnly.isActiveAt(tue(6, 59)))
    }

    @Test
    fun inactive_morning_after_unscheduled_evening() {
        val mondayNightsOnly = SleepSchedule(days = setOf(MONDAY))

        assertFalse(mondayNightsOnly.isActiveAt(mon(6, 0)))
    }

    @Test
    fun inactive_exactly_at_end_time() {
        assertFalse(SleepSchedule().isActiveAt(tue(7, 0)))
    }

    @Test
    fun same_day_window_works() {
        val afternoonNap = SleepSchedule(start = LocalTime.of(13, 0), end = LocalTime.of(15, 0))

        assertTrue(afternoonNap.isActiveAt(mon(14, 0)))
    }

    @Test
    fun equal_start_and_end_is_never_active() {
        val empty = SleepSchedule(start = LocalTime.of(7, 0), end = LocalTime.of(7, 0))

        assertFalse(empty.isActiveAt(mon(7, 0)))
    }

    @Test
    fun last_end_is_this_morning() {
        assertEquals(tue(7, 0), SleepSchedule().lastEndAtOrBefore(tue(9, 0)))
    }

    @Test
    fun next_end_is_tomorrow_morning() {
        assertEquals(tue(7, 0), SleepSchedule().nextEndAfter(mon(23, 30)))
    }
}
