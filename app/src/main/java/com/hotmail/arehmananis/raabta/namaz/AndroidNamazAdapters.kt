package com.hotmail.arehmananis.raabta.namaz

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.hotmail.arehmananis.raabta.storage.ObservationRepository
import com.hotmail.arehmananis.raabta.storage.RuntimeRepository
import com.hotmail.arehmananis.raabta.storage.SettingsRepository
import com.hotmail.arehmananis.raabta.system.ExactAlarms
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import javax.inject.Inject
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes

class RuntimeNamazStore @Inject constructor(private val runtime: RuntimeRepository) : NamazStore {
    override suspend fun status(): NamazStatus = runtime.current().namaz
    override suspend fun save(status: NamazStatus) = runtime.update { it.copy(namaz = status) }
    override suspend fun expect(change: ExpectedChange) = runtime.update { it.copy(expected = change) }
}

class AlarmUnmute @Inject constructor(
    @ApplicationContext private val context: Context,
    private val alarms: ExactAlarms,
) : UnmuteAlarm {
    override fun scheduleAt(at: Instant) = alarms.setAt(at, operation())
    override fun cancel() = alarms.cancel(operation())

    private fun operation(): PendingIntent = PendingIntent.getBroadcast(
        context, 0, Intent(context, UnmuteAlarmReceiver::class.java),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )
}

class SettingsNamazContext @Inject constructor(
    private val settings: SettingsRepository,
    private val schedule: PrayerSchedule,
    private val clock: Clock,
) : NamazContext {

    private val unknownPrayerFallback = 20.minutes

    override suspend fun treatsManualSilenceAsNamaz(): Boolean = settings.current().profile.recognisesNamazFromSilence()

    override suspend fun classifyInput(at: Instant): ClassifyInput {
        val current = settings.current()
        val today = LocalDate.now(clock)
        val profile = current.profile
        val windows = schedule.occurrencesAround(today, current).map { PrayerOccurrences.wideWindow(it, profile) }
        val sleepActive = current.sleep.isActiveAt(LocalDateTime.ofInstant(at, clock.zone))
        val slots = if (profile.recognisesNamazFromSilence()) schedule.learnedSlots(today) else emptyMap()
        return ClassifyInput(at, windows, slots, sleepActive)
    }

    override suspend fun unmuteFor(kind: NamazKind, dayType: DayType): Duration =
        settings.current().unmuteTimes[kind]?.forDay(dayType) ?: unknownPrayerFallback

    override suspend fun unmatchedButtonLength(): Duration = settings.current().profile.buttonFallback()
}

class RoomObservationLog @Inject constructor(
    private val observations: ObservationRepository,
    private val announcer: LearnedSlotAnnouncer,
    private val clock: Clock,
) : ObservationLog {

    override suspend fun record(match: ObservationMatch.Match): ObservationRef {
        val date = LocalDate.ofInstant(match.occurrence.start, clock.zone)
        val id = observations.record(SilenceObservation(match.occurrence.slot, date, match.offset, Verdict.NAMAZ))
        observations.prune(LocalDate.now(clock))
        announcer.announceNewSlots()
        return ObservationRef.Recorded(id)
    }

    override suspend fun markNotNamaz(ref: ObservationRef) {
        if (ref is ObservationRef.Recorded) observations.markNotNamaz(ref.id)
    }
}

/** Calls are blocked during a running namaz silence, and during learned slots when the phone was already silent. */
class HoldingNamazActivity @Inject constructor(
    private val store: NamazStore,
    private val settings: SettingsRepository,
    private val schedule: PrayerSchedule,
    private val clock: Clock,
) : NamazActivity {

    override suspend fun isActiveAt(now: Instant): Boolean {
        if (store.status() is NamazStatus.Active) return true
        val current = settings.current()
        if (!current.profile.recognisesNamazFromSilence()) return false
        val today = LocalDate.ofInstant(now, clock.zone)
        val input = HoldInput(schedule.learnedSlots(today), current.unmuteTimes)
        return NamazHold.activeAt(now, schedule.occurrencesAround(today, current), input) is Hold.Holding
    }
}
