package com.hotmail.arehmananis.raabta.storage

import com.hotmail.arehmananis.raabta.namaz.ExpectedChange
import com.hotmail.arehmananis.raabta.namaz.NamazStatus
import com.hotmail.arehmananis.raabta.namaz.SlotKey
import com.hotmail.arehmananis.raabta.reminder.ReminderState
import com.hotmail.arehmananis.raabta.serialization.InstantAsEpochMillis
import com.hotmail.arehmananis.raabta.sound.RingerMode
import java.time.Instant
import kotlinx.serialization.Serializable

@Serializable
data class RuntimeState(
    val namaz: NamazStatus = NamazStatus.Inactive,
    val lastKnownRinger: RingerMode = RingerMode.NORMAL,
    val expected: ExpectedChange = ExpectedChange.None,
    val reminder: ReminderState = ReminderState.NotSilent,
    val announcedSlots: Set<SlotKey> = emptySet(),
    @Serializable(with = InstantAsEpochMillis::class) val listenerConnectedAt: Instant = Instant.EPOCH,
)
