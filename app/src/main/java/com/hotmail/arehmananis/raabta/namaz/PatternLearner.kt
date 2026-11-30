package com.hotmail.arehmananis.raabta.namaz

import java.time.LocalDate
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes

data class LearnedSlot(val key: SlotKey, val typicalOffset: Duration, val sampleCount: Int)

/**
 * Learns when the owner usually silences for each prayer, as an offset from the calculated prayer start.
 * Offsets rather than clock times keep a learned slot correct as prayer times drift through the seasons.
 */
object PatternLearner {

    private const val LEARNING_DAYS = 28L
    private const val MIN_SAMPLES = 3
    // Inliers lie within ±7.5 min of the median, i.e. a 15-minute spread; anything further is a meeting, not namaz.
    private val INLIER_DISTANCE = 7.5.minutes

    fun learnedSlots(observations: List<SilenceObservation>, today: LocalDate): Map<SlotKey, LearnedSlot> {
        val firstDay = today.minusDays(LEARNING_DAYS - 1)
        return observations
            .filter { it.verdict == Verdict.NAMAZ && it.date >= firstDay }
            // A habit is about days, not presses: several silences on one day are one piece of evidence.
            .distinctBy { it.slot to it.date }
            .groupBy({ it.slot }, { it.offset })
            .mapValues { (_, offsets) -> inliers(offsets) }
            .filterValues { it.size >= MIN_SAMPLES }
            .mapValues { (slot, inliers) -> LearnedSlot(slot, median(inliers), inliers.size) }
    }

    fun slotsToAnnounce(profile: Profile, slots: Map<SlotKey, LearnedSlot>, announced: Set<SlotKey>): Set<SlotKey> {
        if (!profile.recognisesNamazFromSilence()) return emptySet()
        return newlyLearned(slots, announced)
    }

    fun newlyLearned(slots: Map<SlotKey, LearnedSlot>, announced: Set<SlotKey>): Set<SlotKey> = slots.keys - announced

    private fun inliers(offsets: List<Duration>): List<Duration> {
        val centre = median(offsets)
        return offsets.filter { (it - centre).absoluteValue <= INLIER_DISTANCE }
    }

    private fun median(values: List<Duration>): Duration {
        val sorted = values.sorted()
        val middle = sorted.size / 2
        if (sorted.size % 2 == 1) return sorted[middle]
        return (sorted[middle - 1] + sorted[middle]) / 2
    }
}
