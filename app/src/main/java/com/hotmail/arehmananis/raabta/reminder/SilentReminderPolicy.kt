package com.hotmail.arehmananis.raabta.reminder

import com.hotmail.arehmananis.raabta.serialization.InstantAsEpochMillis
import com.hotmail.arehmananis.raabta.sound.SleepSchedule
import java.time.Instant
import java.time.LocalDateTime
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

/** When to nudge about an ordinary (non-namaz) silence. Sleep hours never count toward the delay. */
object SilentReminderPolicy {

    fun dueAt(startedAt: LocalDateTime, sleep: SleepSchedule, delay: Duration): LocalDateTime {
        val counted = afterSleep(startedAt, sleep)
        val candidate = counted.plus(delay.toJavaDuration())
        if (!isAsleep(candidate, sleep)) return candidate
        return sleep.nextEndAfter(candidate).plus(delay.toJavaDuration())
    }

    fun shouldRemind(state: ReminderState, now: LocalDateTime, due: LocalDateTime): Boolean =
        state is ReminderState.Silent && !state.reminded && now >= due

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
