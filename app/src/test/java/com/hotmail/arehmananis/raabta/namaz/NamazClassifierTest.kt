package com.hotmail.arehmananis.raabta.namaz

import java.time.Instant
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

    private val lateIsha = occurrence(NamazKind.ISHA, start = "19:40", cap = "23:59")
    private val fajr = occurrence(NamazKind.FAJR, start = "05:00", cap = "06:30")
    private val dhuhr = occurrence(NamazKind.DHUHR, start = "12:10", cap = "15:40")

    private fun pressButton(
        time: String,
        windows: List<DetectionWindow> = maleWindows(fajr, dhuhr, asr, maghrib, lateIsha),
        sleepActive: Boolean = false,
    ) = NamazClassifier.classifyButtonPress(ClassifyInput(at(time), windows, emptyMap(), sleepActive))

    @Test
    fun button_after_isha_window_matches_isha() {
        assertEquals(Classification.Namaz(lateIsha), pressButton("22:25"))
    }

    @Test
    fun button_inside_window_keeps_window_match() {
        assertEquals(Classification.Namaz(maghrib), pressButton("17:30"))
    }

    @Test
    fun button_during_sleep_in_isha_time_matches_isha() {
        assertEquals(Classification.Namaz(lateIsha), pressButton("22:25", sleepActive = true))
    }

    @Test
    fun button_between_sunrise_and_dhuhr_is_unmatched() {
        assertEquals(Classification.Ordinary, pressButton("09:00"))
    }

    @Test
    fun button_after_midnight_matches_yesterdays_isha() {
        val yesterdaysIsha = PrayerOccurrence(
            NamazKind.ISHA, DayType.WEEKDAY, Instant.parse("2026-11-29T19:40:00Z"), Instant.parse("2026-11-30T01:40:00Z"),
        )
        val windows = maleWindows(yesterdaysIsha, fajr)

        assertEquals(Classification.Namaz(yesterdaysIsha), pressButton("00:30", windows))
    }

    @Test
    fun button_with_overlapping_periods_picks_the_latest_start() {
        val overlapping = occurrence(NamazKind.MAGHRIB, start = "22:00", cap = "23:30")

        assertEquals(Classification.Namaz(overlapping), pressButton("22:25", maleWindows(lateIsha, overlapping)))
    }

    @Test
    fun button_with_no_prayers_is_unmatched() {
        assertEquals(Classification.Ordinary, pressButton("22:25", windows = emptyList()))
    }

    @Test
    fun manual_silence_after_isha_window_stays_ordinary() {
        val result = NamazClassifier.classify(ClassifyInput(at("22:25"), maleWindows(lateIsha), emptyMap(), sleepActive = false))

        assertEquals(Classification.Ordinary, result)
    }
}
