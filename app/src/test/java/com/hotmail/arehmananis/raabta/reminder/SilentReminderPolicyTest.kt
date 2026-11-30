package com.hotmail.arehmananis.raabta.reminder

import com.hotmail.arehmananis.raabta.sound.SleepSchedule
import com.hotmail.arehmananis.raabta.sound.mon
import com.hotmail.arehmananis.raabta.sound.tue
import com.hotmail.arehmananis.raabta.namaz.NamazSession
import com.hotmail.arehmananis.raabta.namaz.NamazStatus
import com.hotmail.arehmananis.raabta.namaz.ObservationRef
import com.hotmail.arehmananis.raabta.namaz.SessionPrayer
import com.hotmail.arehmananis.raabta.sound.RingerMode
import com.hotmail.arehmananis.raabta.storage.ReminderDelay
import java.time.Instant
import java.time.ZoneOffset
import kotlin.test.assertEquals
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
    fun alarm_for_silent_period_is_at_due_time() {
        val state = ReminderState.Silent(mon(12, 0).toInstant(ZoneOffset.UTC), reminded = false)

        val alarm = SilentReminderPolicy.alarmFor(state, ReminderTiming(ReminderDelay.After(60.minutes), sleep), ZoneOffset.UTC)

        assertEquals(ReminderAlarm.At(mon(13, 0), 60.minutes), alarm)
    }

    @Test
    fun alarm_for_reminded_period_is_none() {
        val state = ReminderState.Silent(mon(12, 0).toInstant(ZoneOffset.UTC), reminded = true)

        val alarm = SilentReminderPolicy.alarmFor(state, ReminderTiming(ReminderDelay.After(60.minutes), sleep), ZoneOffset.UTC)

        assertEquals(ReminderAlarm.None, alarm)
    }

    @Test
    fun alarm_with_reminder_off_is_none() {
        val state = ReminderState.Silent(mon(12, 0).toInstant(ZoneOffset.UTC), reminded = false)

        val alarm = SilentReminderPolicy.alarmFor(state, ReminderTiming(ReminderDelay.Off, sleep), ZoneOffset.UTC)

        assertEquals(ReminderAlarm.None, alarm)
    }

    @Test
    fun alarm_when_not_silent_is_none() {
        val alarm = SilentReminderPolicy.alarmFor(ReminderState.NotSilent, ReminderTiming(ReminderDelay.After(60.minutes), sleep), ZoneOffset.UTC)

        assertEquals(ReminderAlarm.None, alarm)
    }

    @Test
    fun alarm_follows_changed_sleep_schedule() {
        val state = ReminderState.Silent(mon(22, 30).toInstant(ZoneOffset.UTC), reminded = false)
        val noSleep = SleepSchedule(days = emptySet())

        val alarm = SilentReminderPolicy.alarmFor(state, ReminderTiming(ReminderDelay.After(60.minutes), noSleep), ZoneOffset.UTC)

        assertEquals(ReminderAlarm.At(mon(23, 30), 60.minutes), alarm)
    }

    @Test
    fun due_alarm_while_silent_reminds() {
        val check = AlarmCheck(RingerMode.SILENT, NamazStatus.Inactive, now = mon(13, 0), due = mon(13, 0))

        assertEquals(AlarmVerdict.Remind, SilentReminderPolicy.verdict(check))
    }

    @Test
    fun due_alarm_on_vibrate_reminds() {
        val check = AlarmCheck(RingerMode.VIBRATE, NamazStatus.Inactive, now = mon(13, 0), due = mon(13, 0))

        assertEquals(AlarmVerdict.Remind, SilentReminderPolicy.verdict(check))
    }

    @Test
    fun early_alarm_waits() {
        val check = AlarmCheck(RingerMode.SILENT, NamazStatus.Inactive, now = mon(12, 59), due = mon(13, 0))

        assertEquals(AlarmVerdict.NotYet, SilentReminderPolicy.verdict(check))
    }

    @Test
    fun alarm_with_sound_on_ends_period() {
        val check = AlarmCheck(RingerMode.NORMAL, NamazStatus.Inactive, now = mon(13, 0), due = mon(13, 0))

        assertEquals(AlarmVerdict.SilenceOver, SilentReminderPolicy.verdict(check))
    }

    @Test
    fun alarm_during_namaz_ends_period() {
        val session = NamazSession(SessionPrayer.Unmatched, RingerMode.SILENT, Instant.EPOCH, ObservationRef.NotRecorded)
        val check = AlarmCheck(RingerMode.SILENT, NamazStatus.Active(session), now = mon(13, 0), due = mon(13, 0))

        assertEquals(AlarmVerdict.SilenceOver, SilentReminderPolicy.verdict(check))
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
