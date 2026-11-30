package com.hotmail.arehmananis.raabta.namaz

import com.hotmail.arehmananis.raabta.sound.RingerMode
import java.time.Clock
import java.time.Instant
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.toJavaDuration
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

sealed interface QuietOutcome {
    data class NamazStarted(val session: NamazSession) : QuietOutcome
    data object Ordinary : QuietOutcome
}

sealed interface UnmuteOutcome {
    data object SoundBack : UnmuteOutcome
    /** Restored to Vibrate or Silent: the phone is still silent, now as an ordinary silence (spec 8.7). */
    data object StillSilent : UnmuteOutcome
    data object NotUnmuted : UnmuteOutcome
}

/**
 * Runs namaz silences: recognises them, unmutes after the prayer's minutes, and never silences on its own.
 * Every entry point holds one lock: ringer broadcasts, alarms, the tile and the notification all arrive
 * concurrently, and an unserialised read-then-save could restore the wrong mode.
 */
class NamazController(private val ports: NamazPorts, private val clock: Clock) {

    private val lock = Mutex()
    private val buttonFallback = 20.minutes
    // Android 17 blocks audio and volume calls made while handling BOOT_COMPLETED, so the unmute waits a moment.
    private val afterBootDelay = 5.seconds
    private val unmuteRetry = 1.minutes

    suspend fun onUserQuieted(from: RingerMode): QuietOutcome = lock.withLock {
        val current = ports.store.status()
        if (current is NamazStatus.Active) return@withLock QuietOutcome.NamazStarted(current.session)
        // Female profile: the owner decided a manual silence is never namaz, so nothing is recorded or learned.
        if (!ports.context.treatsManualSilenceAsNamaz()) return@withLock QuietOutcome.Ordinary
        val now = clock.instant()
        val input = ports.context.classifyInput(now)
        val observation = record(input)
        val classification = NamazClassifier.classify(input)
        if (classification !is Classification.Namaz) return@withLock QuietOutcome.Ordinary
        start(sessionFor(classification.occurrence, from, now, observation))
    }

    suspend fun startFromButton(): QuietOutcome.NamazStarted = lock.withLock {
        val current = ports.store.status()
        if (current is NamazStatus.Active) return@withLock QuietOutcome.NamazStarted(current.session)
        val now = clock.instant()
        val from = ports.ringer.currentMode()
        setRinger(RingerMode.SILENT, now)
        val input = ports.context.classifyInput(now)
        val observation = record(input)
        val classification = NamazClassifier.classify(input)
        if (classification is Classification.Namaz) return@withLock start(sessionFor(classification.occurrence, from, now, observation))
        start(NamazSession(SessionPrayer.Unmatched, from, now.plus(buttonFallback.toJavaDuration()), observation))
    }

    suspend fun extendBy(extra: Duration) = whenActive { session ->
        start(session.copy(endsAt = session.endsAt.plus(extra.toJavaDuration())))
    }

    suspend fun keepSilent() = whenActive { session ->
        finish()
        ports.log.markNotNamaz(session.observation)
    }

    suspend fun endNow(): UnmuteOutcome = activeOr(UnmuteOutcome.NotUnmuted) { session -> unmute(session) }

    suspend fun onUserRaised() = whenActive { finish() }

    suspend fun unmuteIfDue(): UnmuteOutcome = activeOr(UnmuteOutcome.NotUnmuted) { session ->
        if (clock.instant() < session.endsAt) UnmuteOutcome.NotUnmuted else unmute(session)
    }

    suspend fun rearmAfterBoot() = whenActive { session ->
        val earliest = clock.instant().plus(afterBootDelay.toJavaDuration())
        ports.alarm.scheduleAt(maxOf(session.endsAt, earliest))
    }

    private suspend fun whenActive(action: suspend (NamazSession) -> Unit) = activeOr(Unit, action)

    private suspend fun <T> activeOr(inactive: T, action: suspend (NamazSession) -> T): T = lock.withLock {
        val status = ports.store.status()
        if (status !is NamazStatus.Active) return@withLock inactive
        action(status.session)
    }

    // Learning is a side benefit; a database failure must never stop the silence from being tracked and undone.
    private suspend fun record(input: ClassifyInput): ObservationRef =
        when (val match = NamazClassifier.observationFor(input)) {
            is ObservationMatch.Match -> runCatching { ports.log.record(match) }.getOrDefault(ObservationRef.NotRecorded)
            ObservationMatch.NoMatch -> ObservationRef.NotRecorded
        }

    private suspend fun sessionFor(
        occurrence: PrayerOccurrence,
        from: RingerMode,
        now: Instant,
        observation: ObservationRef,
    ): NamazSession {
        val length = ports.context.unmuteFor(occurrence.kind, occurrence.dayType)
        val prayer = SessionPrayer.Known(occurrence.kind, occurrence.dayType)
        return NamazSession(prayer, from, now.plus(length.toJavaDuration()), observation)
    }

    private suspend fun start(session: NamazSession): QuietOutcome.NamazStarted {
        ports.store.save(NamazStatus.Active(session))
        ports.alarm.scheduleAt(session.endsAt)
        ports.notice.show(session)
        return QuietOutcome.NamazStarted(session)
    }

    // The session is only closed once the sound is really back; a failed restore retries instead of leaving
    // the phone silent with nothing pending.
    private suspend fun unmute(session: NamazSession): UnmuteOutcome {
        val now = clock.instant()
        val restored = runCatching { restoreRinger(session.restoreTo, now) }
        if (restored.isFailure) {
            ports.alarm.scheduleAt(now.plus(unmuteRetry.toJavaDuration()))
            return UnmuteOutcome.NotUnmuted
        }
        finish()
        if (session.restoreTo == RingerMode.NORMAL) return UnmuteOutcome.SoundBack
        return UnmuteOutcome.StillSilent
    }

    private suspend fun finish() {
        ports.store.save(NamazStatus.Inactive)
        ports.alarm.cancel()
        ports.notice.hide()
    }

    // Android 17 audio hardening drops a ringer change from a background process without throwing, as it does
    // before the first unlock after a reboot. Ending the session then would leave the phone silent for good.
    private suspend fun restoreRinger(mode: RingerMode, now: Instant) {
        setRinger(mode, now)
        check(ports.ringer.currentMode() == mode) { "Ringer change to $mode was ignored" }
    }

    private suspend fun setRinger(mode: RingerMode, now: Instant) {
        ports.store.expect(ExpectedChange.Pending(mode, now))
        ports.ringer.setMode(mode)
    }
}
