package com.hotmail.arehmananis.raabta.namaz

import com.hotmail.arehmananis.raabta.sound.RingerMode
import java.time.Clock
import java.time.Instant
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.toJavaDuration

sealed interface QuietOutcome {
    data class NamazStarted(val session: NamazSession) : QuietOutcome
    data object Ordinary : QuietOutcome
}

/** Runs namaz silences: recognises them, unmutes after the prayer's minutes, and never silences on its own. */
class NamazController(private val ports: NamazPorts, private val clock: Clock) {

    private val buttonFallback = 20.minutes
    // Android 17 blocks audio and volume calls made while handling BOOT_COMPLETED, so the unmute waits a moment.
    private val afterBootDelay = 5.seconds

    suspend fun onUserQuieted(from: RingerMode): QuietOutcome {
        val current = ports.store.status()
        if (current is NamazStatus.Active) return QuietOutcome.NamazStarted(current.session)
        val now = clock.instant()
        val input = ports.context.classifyInput(now)
        val observation = record(now, input)
        val classification = NamazClassifier.classify(input)
        if (classification !is Classification.Namaz) return QuietOutcome.Ordinary
        return start(sessionFor(classification.occurrence, from, now, observation))
    }

    suspend fun startFromButton(): QuietOutcome.NamazStarted {
        val current = ports.store.status()
        if (current is NamazStatus.Active) return QuietOutcome.NamazStarted(current.session)
        val now = clock.instant()
        val from = ports.ringer.currentMode()
        setRinger(RingerMode.SILENT, now)
        val input = ports.context.classifyInput(now)
        val observation = record(now, input)
        val classification = NamazClassifier.classify(input)
        if (classification is Classification.Namaz) return start(sessionFor(classification.occurrence, from, now, observation))
        return start(NamazSession(SessionPrayer.Unmatched, from, now.plus(buttonFallback.toJavaDuration()), observation))
    }

    suspend fun extendBy(extra: Duration) = whenActive { session ->
        start(session.copy(endsAt = session.endsAt.plus(extra.toJavaDuration())))
    }

    suspend fun keepSilent() = whenActive { session ->
        finish()
        ports.log.markNotNamaz(session.observation)
    }

    suspend fun endNow() = whenActive { session -> unmute(session) }

    suspend fun onUserRaised() = whenActive { finish() }

    suspend fun unmuteIfDue() = whenActive { session ->
        if (clock.instant() >= session.endsAt) unmute(session)
    }

    suspend fun rearmAfterBoot() = whenActive { session ->
        val earliest = clock.instant().plus(afterBootDelay.toJavaDuration())
        ports.alarm.scheduleAt(maxOf(session.endsAt, earliest))
    }

    private suspend fun whenActive(action: suspend (NamazSession) -> Unit) {
        val status = ports.store.status()
        if (status is NamazStatus.Active) action(status.session)
    }

    private suspend fun record(now: Instant, input: ClassifyInput): ObservationRef =
        when (val match = NamazClassifier.observationFor(now, input.wideWindows)) {
            is ObservationMatch.Match -> ports.log.record(match)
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

    private suspend fun unmute(session: NamazSession) {
        finish()
        setRinger(session.restoreTo, clock.instant())
    }

    private suspend fun finish() {
        ports.store.save(NamazStatus.Inactive)
        ports.alarm.cancel()
        ports.notice.hide()
    }

    private suspend fun setRinger(mode: RingerMode, now: Instant) {
        ports.store.expect(ExpectedChange.Pending(mode, now))
        ports.ringer.setMode(mode)
    }
}
