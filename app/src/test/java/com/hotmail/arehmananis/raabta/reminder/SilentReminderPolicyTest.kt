package com.hotmail.arehmananis.raabta.reminder

import com.hotmail.arehmananis.raabta.sound.SleepSchedule
import com.hotmail.arehmananis.raabta.sound.mon
import com.hotmail.arehmananis.raabta.sound.tue
import java.time.Instant
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes
import org.junit.Test

class SilentReminderPolicyTest {

    private val sleep = SleepSchedule()

    @Test
    fun due_one_hour_after_silencing() {
        assertEquals(mon(13, 0), SilentReminderPolicy.dueAt(mon(12, 0), sleep, 60.minutes))
    }

    @Test
    fun overnight_silence_counts_from_sleep_end() {
        assertEquals(tue(8, 0), SilentReminderPolicy.dueAt(mon(22, 30), sleep, 60.minutes))
    }

    @Test
    fun due_inside_sleep_moves_to_after_sleep() {
        assertEquals(tue(7, 30), SilentReminderPolicy.dueAt(mon(22, 30), sleep, 30.minutes))
    }

    @Test
    fun silence_started_in_sleep_counts_from_sleep_end() {
        assertEquals(tue(8, 0), SilentReminderPolicy.dueAt(tue(6, 30), sleep, 60.minutes))
    }

    @Test
    fun no_sleep_windows_counts_from_silencing() {
        val noSleep = SleepSchedule(days = emptySet())

        assertEquals(tue(0, 0), SilentReminderPolicy.dueAt(mon(23, 0), noSleep, 60.minutes))
    }

    @Test
    fun due_unreminded_silence_reminds() {
        val state = ReminderState.Silent(Instant.EPOCH, reminded = false)

        assertTrue(SilentReminderPolicy.shouldRemind(state, now = mon(13, 0), due = mon(13, 0)))
    }

    @Test
    fun reminded_period_is_not_reminded_again() {
        val state = ReminderState.Silent(Instant.EPOCH, reminded = true)

        assertFalse(SilentReminderPolicy.shouldRemind(state, now = mon(14, 0), due = mon(13, 0)))
    }

    @Test
    fun not_silent_never_reminds() {
        assertFalse(SilentReminderPolicy.shouldRemind(ReminderState.NotSilent, now = mon(14, 0), due = mon(13, 0)))
    }

    @Test
    fun not_yet_due_does_not_remind() {
        val state = ReminderState.Silent(Instant.EPOCH, reminded = false)

        assertFalse(SilentReminderPolicy.shouldRemind(state, now = mon(12, 59), due = mon(13, 0)))
    }

    @Test
    fun one_minute_is_singular() {
        assertEquals("1 minute", SilentReminderPolicy.describe(1.minutes))
    }

    @Test
    fun whole_hours_read_as_hours() {
        assertEquals("2 hours", SilentReminderPolicy.describe(120.minutes))
    }
}
