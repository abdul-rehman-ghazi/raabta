package com.hotmail.arehmananis.raabta.namaz

import java.time.LocalDate
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.time.Duration.Companion.minutes
import org.junit.Test

class PatternLearnerTest {

    private val today = LocalDate.of(2026, 11, 30)
    private val asrWeekday = SlotKey(NamazKind.ASR, DayType.WEEKDAY)

    /** One observation per day, on consecutive past days, unless a single [date] is given. */
    private fun observed(
        vararg offsetMinutes: Int,
        slot: SlotKey = asrWeekday,
        date: LocalDate? = null,
        verdict: Verdict = Verdict.NAMAZ,
    ) = offsetMinutes.mapIndexed { day, offset ->
        SilenceObservation(slot, date ?: today.minusDays(day + 1L), offset.minutes, verdict)
    }

    @Test
    fun three_close_observations_learn_a_slot() {
        val slots = PatternLearner.learnedSlots(observed(10, 12, 14), today)

        assertEquals(LearnedSlot(asrWeekday, 12.minutes, sampleCount = 3), slots[asrWeekday])
    }

    @Test
    fun two_observations_are_not_enough() {
        assertFalse(asrWeekday in PatternLearner.learnedSlots(observed(10, 12), today))
    }

    @Test
    fun outlier_meeting_is_ignored() {
        val slots = PatternLearner.learnedSlots(observed(10, 12, 14, 55), today)

        assertEquals(LearnedSlot(asrWeekday, 12.minutes, sampleCount = 3), slots[asrWeekday])
    }

    @Test
    fun spread_wider_than_fifteen_minutes_does_not_learn() {
        assertFalse(asrWeekday in PatternLearner.learnedSlots(observed(0, 10, 20), today))
    }

    @Test
    fun observations_older_than_28_days_are_ignored() {
        val old = observed(10, 12, 14, date = LocalDate.of(2026, 11, 1))

        assertFalse(asrWeekday in PatternLearner.learnedSlots(old, today))
    }

    @Test
    fun not_namaz_observations_are_ignored() {
        val rejected = observed(10, 12, 14, verdict = Verdict.NOT_NAMAZ)

        assertFalse(asrWeekday in PatternLearner.learnedSlots(rejected, today))
    }

    @Test
    fun weekday_and_weekend_learn_separately() {
        val slots = PatternLearner.learnedSlots(observed(10, 12, 14), today)

        assertFalse(SlotKey(NamazKind.ASR, DayType.WEEKEND) in slots)
    }

    @Test
    fun newly_learned_excludes_announced() {
        val slots = PatternLearner.learnedSlots(observed(10, 12, 14), today)

        assertEquals(emptySet(), PatternLearner.newlyLearned(slots, announced = setOf(asrWeekday)))
    }

    @Test
    fun male_announces_newly_learned_slots() {
        val slots = PatternLearner.learnedSlots(observed(10, 12, 14), today)

        assertEquals(setOf(asrWeekday), PatternLearner.slotsToAnnounce(Profile.MALE, slots, announced = emptySet()))
    }

    @Test
    fun female_announces_no_learned_slots() {
        val slots = PatternLearner.learnedSlots(observed(10, 12, 14), today)

        assertEquals(emptySet(), PatternLearner.slotsToAnnounce(Profile.FEMALE, slots, announced = emptySet()))
    }

    @Test
    fun same_day_observations_count_once() {
        val oneDay = observed(10, 11, 12, date = today.minusDays(1))

        assertFalse(asrWeekday in PatternLearner.learnedSlots(oneDay, today))
    }
}
