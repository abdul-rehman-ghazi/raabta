package com.hotmail.arehmananis.raabta.namaz

import com.hotmail.arehmananis.raabta.serialization.DurationAsSeconds
import com.hotmail.arehmananis.raabta.serialization.InstantAsEpochMillis
import com.hotmail.arehmananis.raabta.sound.RingerMode
import java.time.Instant
import java.time.LocalDate
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

enum class Profile { MALE, FEMALE }

/**
 * Female learns nothing from manual silences, so learned slots (which can still come from button presses)
 * must never hold calls, narrow detection, or be announced or listed.
 */
fun Profile.recognisesNamazFromSilence(): Boolean = this == Profile.MALE

/**
 * Only Male matches silences to prayer times, so only Male cannot work without a location.
 * For Female the location just names the prayer for the Namaz button, tile and widget.
 */
fun Profile.needsPrayerLocation(): Boolean = recognisesNamazFromSilence()

/** How long the Namaz button silences when no prayer matches, e.g. when no location is set. */
fun Profile.buttonFallback(): Duration = when (this) {
    Profile.MALE -> 20.minutes
    Profile.FEMALE -> 15.minutes
}

/** A prayer as the app treats it: Jumu'ah replaces Dhuhr on Friday for men; Ramadan Isha replaces Isha in Ramadan. */
enum class NamazKind { FAJR, DHUHR, JUMUAH, ASR, MAGHRIB, ISHA, RAMADAN_ISHA }

enum class DayType { WEEKDAY, WEEKEND }

@Serializable
data class SlotKey(val kind: NamazKind, val dayType: DayType) {
    /** A small, stable number per slot; unlike hashCode it never changes between processes. */
    val index: Int get() = kind.ordinal * DayType.entries.size + dayType.ordinal
}

@Serializable
data class UnmuteMinutes(
    @Serializable(with = DurationAsSeconds::class) val weekday: Duration,
    @Serializable(with = DurationAsSeconds::class) val weekend: Duration,
) {
    fun forDay(dayType: DayType): Duration = if (dayType == DayType.WEEKEND) weekend else weekday
}

fun defaultUnmuteTimes(profile: Profile): Map<NamazKind, UnmuteMinutes> =
    when (profile) {
        Profile.MALE -> maleDefaults
        Profile.FEMALE -> femaleDefaults
    }.mapValues { (_, minutes) -> UnmuteMinutes(minutes.minutes, minutes.minutes) }

private val maleDefaults = mapOf(
    NamazKind.FAJR to 20, NamazKind.DHUHR to 25, NamazKind.JUMUAH to 50, NamazKind.ASR to 20,
    NamazKind.MAGHRIB to 15, NamazKind.ISHA to 25, NamazKind.RAMADAN_ISHA to 90,
)

private val femaleDefaults = mapOf(
    NamazKind.FAJR to 15, NamazKind.DHUHR to 15, NamazKind.ASR to 15,
    NamazKind.MAGHRIB to 15, NamazKind.ISHA to 15, NamazKind.RAMADAN_ISHA to 60,
)

enum class Verdict { NAMAZ, NOT_NAMAZ }

data class SilenceObservation(val slot: SlotKey, val date: LocalDate, val offset: Duration, val verdict: Verdict)

enum class RamadanMode { AUTO, ON, OFF }

@Serializable
sealed interface SessionPrayer {
    @Serializable @SerialName("session.known") data class Known(val kind: NamazKind, val dayType: DayType) : SessionPrayer
    @Serializable @SerialName("session.unmatched") data object Unmatched : SessionPrayer
}

@Serializable
sealed interface ObservationRef {
    @Serializable @SerialName("observation.recorded") data class Recorded(val id: Long) : ObservationRef
    @Serializable @SerialName("observation.none") data object NotRecorded : ObservationRef
}

@Serializable
data class NamazSession(
    val prayer: SessionPrayer,
    val restoreTo: RingerMode,
    @Serializable(with = InstantAsEpochMillis::class) val endsAt: Instant,
    val observation: ObservationRef,
)

@Serializable
sealed interface NamazStatus {
    @Serializable @SerialName("namaz.inactive") data object Inactive : NamazStatus
    @Serializable @SerialName("namaz.active") data class Active(val session: NamazSession) : NamazStatus
}

/** A ringer change the app itself is about to make, so the resulting broadcast isn't mistaken for the user's. */
@Serializable
sealed interface ExpectedChange {
    @Serializable @SerialName("expected.none") data object None : ExpectedChange
    @Serializable @SerialName("expected.pending") data class Pending(
        val mode: RingerMode,
        @Serializable(with = InstantAsEpochMillis::class) val at: Instant,
    ) : ExpectedChange
}
