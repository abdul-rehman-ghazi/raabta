package com.hotmail.arehmananis.raabta.namaz

import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.minutes
import org.junit.Test

class NamazClassifierTest {

    private val asrLearned = mapOf(asr.slot to LearnedSlot(asr.slot, 12.minutes, 3))

    private fun classify(time: String, learned: Map<SlotKey, LearnedSlot> = emptyMap()) =
        NamazClassifier.classify(ClassifyInput(at(time), maleWindows(asr, maghrib, isha), learned, sleepActive = false))

    @Test
    fun silence_in_wide_window_is_namaz() {
        assertEquals(Classification.Namaz(asr), classify("15:50"))
    }

    @Test
    fun silence_outside_all_windows_is_ordinary() {
        assertEquals(Classification.Ordinary, classify("11:00"))
    }

    @Test
    fun learned_slot_narrows_window() {
        assertEquals(Classification.Ordinary, classify("16:30", asrLearned))
    }

    @Test
    fun learned_slot_matches_near_typical_time() {
        assertEquals(Classification.Namaz(asr), classify("15:55", asrLearned))
    }

    @Test
    fun sleep_window_only_matches_fajr() {
        val lateIsha = occurrence(NamazKind.ISHA, start = "23:00", cap = "23:59")
        val windows = listOf(PrayerOccurrences.wideWindow(lateIsha, Profile.FEMALE))

        val result = NamazClassifier.classify(ClassifyInput(at("23:10"), windows, emptyMap(), sleepActive = true))

        assertEquals(Classification.Ordinary, result)
    }

    @Test
    fun nearest_centre_wins_on_overlap() {
        assertEquals(Classification.Namaz(maghrib), classify("19:00"))
    }

    @Test
    fun observation_uses_wide_window_even_when_learned() {
        val match = NamazClassifier.observationFor(at("16:30"), maleWindows(asr, maghrib))

        assertEquals(ObservationMatch.Match(asr, 50.minutes), match)
    }

    @Test
    fun observation_outside_windows_is_no_match() {
        assertEquals(ObservationMatch.NoMatch, NamazClassifier.observationFor(at("11:00"), maleWindows(asr)))
    }
}
