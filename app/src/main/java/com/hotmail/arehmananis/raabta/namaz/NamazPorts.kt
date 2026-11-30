package com.hotmail.arehmananis.raabta.namaz

import com.hotmail.arehmananis.raabta.sound.RingerControl
import java.time.Instant
import kotlin.time.Duration

interface NamazStore {
    suspend fun status(): NamazStatus
    suspend fun save(status: NamazStatus)
    suspend fun expect(change: ExpectedChange)
}

interface UnmuteAlarm {
    fun scheduleAt(at: Instant)
    fun cancel()
}

interface NamazNotice {
    fun show(session: NamazSession)
    fun hide()
}

interface NamazContext {
    suspend fun treatsManualSilenceAsNamaz(): Boolean
    suspend fun classifyInput(at: Instant): ClassifyInput
    suspend fun unmuteFor(kind: NamazKind, dayType: DayType): Duration
    suspend fun unmatchedButtonLength(): Duration
}

interface ObservationLog {
    suspend fun record(match: ObservationMatch.Match): ObservationRef
    suspend fun markNotNamaz(ref: ObservationRef)
}

data class NamazPorts(
    val ringer: RingerControl,
    val store: NamazStore,
    val alarm: UnmuteAlarm,
    val notice: NamazNotice,
    val context: NamazContext,
    val log: ObservationLog,
)
