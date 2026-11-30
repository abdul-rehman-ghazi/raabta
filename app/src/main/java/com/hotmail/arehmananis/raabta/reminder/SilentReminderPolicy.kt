package com.hotmail.arehmananis.raabta.reminder

import com.hotmail.arehmananis.raabta.serialization.InstantAsEpochMillis
import java.time.Instant
import kotlinx.serialization.Serializable

@Serializable
sealed interface ReminderState {
    @Serializable data object NotSilent : ReminderState
    @Serializable data class Silent(
        @Serializable(with = InstantAsEpochMillis::class) val startedAt: Instant,
        val reminded: Boolean,
    ) : ReminderState
}
