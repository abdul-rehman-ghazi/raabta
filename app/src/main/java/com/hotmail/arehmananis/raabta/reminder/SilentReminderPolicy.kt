package com.hotmail.arehmananis.raabta.reminder

import com.hotmail.arehmananis.raabta.namaz.NamazStatus
import com.hotmail.arehmananis.raabta.serialization.InstantAsEpochMillis
import com.hotmail.arehmananis.raabta.sound.RingerMode
import com.hotmail.arehmananis.raabta.sound.SleepSchedule
import com.hotmail.arehmananis.raabta.storage.ReminderDelay
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import kotlin.time.Duration
import kotlin.time.toJavaDuration
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
sealed interface ReminderState {
    @Serializable @SerialName("reminder.not_silent") data object NotSilent : ReminderState
    @Serializable @SerialName("reminder.silent") data class Silent(
        @Serializable(with = InstantAsEpochMillis::class) val startedAt: Instant,
        val reminded: Boolean,
    ) : ReminderState
}

data class ReminderTiming(val delay: ReminderDelay, val sleep: SleepSchedule)

sealed interface ReminderAlarm {
    data class At(val due: LocalDateTime, val delay: Duration) : ReminderAlarm
    data object None : ReminderAlarm
}

/** What the phone looks like when the reminder alarm fires; the period may have ended without anyone telling us. */
data class AlarmCheck(val ringer: RingerMode, val namaz: NamazStatus, val now: LocalDateTime, val due: LocalDateTime)

sealed interface AlarmVerdict {
    data object Remind : AlarmVerdict
    data object NotYet : AlarmVerdict
    data object SilenceOver : AlarmVerdict
}

/** When to nudge about an ordinary (non-namaz) silence. Sleep hours never count toward the delay. */
object SilentReminderPolicy {

    fun dueAt(startedAt: LocalDateTime, sleep: SleepSchedule, delay: Duration): LocalDateTime {
        val counted = afterSleep(startedAt, sleep)
        val candidate = counted.plus(delay.toJavaDuration())
        if (!isAsleep(candidate, sleep)) return candidate
        return sleep.nextEndAfter(candidate).plus(delay.toJavaDuration())
    }

    fun alarmFor(state: ReminderState, timing: ReminderTiming, zone: ZoneId): ReminderAlarm {
        if (state !is ReminderState.Silent || state.reminded) return ReminderAlarm.None
        val delay = timing.delay
        if (delay !is ReminderDelay.After) return ReminderAlarm.None
        val startedAt = LocalDateTime.ofInstant(state.startedAt, zone)
        return ReminderAlarm.At(dueAt(startedAt, timing.sleep, delay.delay), delay.delay)
    }

    // A namaz session owns the silence while it runs; its unmute starts a fresh period if the phone stays silent.
    fun verdict(check: AlarmCheck): AlarmVerdict {
        if (check.ringer == RingerMode.NORMAL || check.namaz is NamazStatus.Active) return AlarmVerdict.SilenceOver
        if (check.now < check.due) return AlarmVerdict.NotYet
        return AlarmVerdict.Remind
    }

    fun describe(delay: Duration): String {
        val minutes = delay.inWholeMinutes
        if (minutes % 60 != 0L) return if (minutes == 1L) "1 minute" else "$minutes minutes"
        val hours = minutes / 60
        return if (hours == 1L) "1 hour" else "$hours hours"
    }

    private fun afterSleep(at: LocalDateTime, sleep: SleepSchedule): LocalDateTime =
        if (isAsleep(at, sleep)) sleep.nextEndAfter(at) else at

    private fun isAsleep(at: LocalDateTime, sleep: SleepSchedule): Boolean = sleep.hasWindows && sleep.isActiveAt(at)
}
