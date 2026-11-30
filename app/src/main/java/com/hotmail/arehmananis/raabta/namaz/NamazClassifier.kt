package com.hotmail.arehmananis.raabta.namaz

import java.time.Instant
import kotlin.math.abs
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.toJavaDuration

data class ClassifyInput(
    val at: Instant,
    val wideWindows: List<DetectionWindow>,
    val learned: Map<SlotKey, LearnedSlot>,
    val sleepActive: Boolean,
)

sealed interface Classification {
    data class Namaz(val occurrence: PrayerOccurrence) : Classification
    data object Ordinary : Classification
}

sealed interface ObservationMatch {
    data class Match(val occurrence: PrayerOccurrence, val offset: Duration) : ObservationMatch
    data object NoMatch : ObservationMatch
}

object NamazClassifier {

    private val LEARNED_HALF_WIDTH = 15.minutes

    fun classify(input: ClassifyInput): Classification {
        val nearest = input.wideWindows
            .map { effectiveWindow(it, input.learned) }
            .filter { it.contains(input.at) }
            // A bedtime silence must never be read as Isha and unmuted in the night; only Fajr happens during sleep.
            .filter { !input.sleepActive || it.occurrence.kind == NamazKind.FAJR }
            .minByOrNull { distance(it.centre, input.at) }
            ?: return Classification.Ordinary
        return Classification.Namaz(nearest.occurrence)
    }

    /**
     * The button is the owner's explicit intent, so after the detection windows it falls back to the prayer whose
     * time it is (Isha lasts until Fajr), and the sleep filter does not apply.
     */
    fun classifyButtonPress(input: ClassifyInput): Classification {
        val byWindow = classify(input)
        if (byWindow is Classification.Namaz) return byWindow
        val current = input.wideWindows
            .map { it.occurrence }
            .filter { input.at >= it.start && input.at < it.cap }
            .maxByOrNull { it.start }
            ?: return Classification.Ordinary
        return Classification.Namaz(current)
    }

    /** What to learn from a silence: bedtime silences are never evidence of namaz, except at Fajr. */
    fun observationFor(input: ClassifyInput): ObservationMatch {
        val match = observationFor(input.at, input.wideWindows)
        if (!input.sleepActive || match !is ObservationMatch.Match) return match
        return if (match.occurrence.kind == NamazKind.FAJR) match else ObservationMatch.NoMatch
    }

    /** Learning always looks at the wide window, so a learned slot can follow a mosque's change of jamaat time. */
    fun observationFor(at: Instant, wideWindows: List<DetectionWindow>): ObservationMatch {
        val nearest = wideWindows.filter { it.contains(at) }.minByOrNull { distance(it.centre, at) }
            ?: return ObservationMatch.NoMatch
        val offset = (at.toEpochMilli() - nearest.occurrence.start.toEpochMilli()).milliseconds
        return ObservationMatch.Match(nearest.occurrence, offset)
    }

    private fun effectiveWindow(wide: DetectionWindow, learned: Map<SlotKey, LearnedSlot>): DetectionWindow {
        val slot = learned[wide.occurrence.slot] ?: return wide
        val centre = wide.occurrence.start.plus(slot.typicalOffset.toJavaDuration())
        val halfWidth = LEARNED_HALF_WIDTH.toJavaDuration()
        return DetectionWindow(wide.occurrence, centre.minus(halfWidth), centre.plus(halfWidth))
    }

    private fun distance(a: Instant, b: Instant): Long = abs(a.toEpochMilli() - b.toEpochMilli())
}
