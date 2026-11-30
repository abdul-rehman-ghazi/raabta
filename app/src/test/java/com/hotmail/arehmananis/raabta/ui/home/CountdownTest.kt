package com.hotmail.arehmananis.raabta.ui.home

import java.time.Instant
import org.junit.Test
import kotlin.test.assertEquals

class CountdownTest {
    private val now = Instant.parse("2026-11-30T12:00:00Z")

    @Test
    fun partial_minute_rounds_up() {
        val end = Instant.parse("2026-11-30T12:12:30Z")

        assertEquals(13, minutesLeft(now, end))
    }

    @Test
    fun whole_minutes_stay_exact() {
        val end = Instant.parse("2026-11-30T12:12:00Z")

        assertEquals(12, minutesLeft(now, end))
    }

    @Test
    fun past_end_is_zero() {
        val end = Instant.parse("2026-11-30T11:58:00Z")

        assertEquals(0, minutesLeft(now, end))
    }

    @Test
    fun countdown_label_counts_minutes() {
        assertEquals("12 min left", countdownLabel(12))
    }

    @Test
    fun countdown_label_singular_minute() {
        assertEquals("1 min left", countdownLabel(1))
    }

    @Test
    fun countdown_label_after_end_says_ending_now() {
        assertEquals("Ending now", countdownLabel(0))
    }

    @Test
    fun countdown_changes_when_a_whole_minute_remains() {
        val end = Instant.parse("2026-11-30T12:12:30Z")

        assertEquals(30_000, millisUntilCountdownChanges(now, end))
    }

    @Test
    fun countdown_on_a_whole_minute_waits_a_full_minute() {
        val end = Instant.parse("2026-11-30T12:12:00Z")

        assertEquals(60_000, millisUntilCountdownChanges(now, end))
    }

    @Test
    fun countdown_past_end_waits_a_full_minute() {
        val end = Instant.parse("2026-11-30T11:58:00Z")

        assertEquals(60_000, millisUntilCountdownChanges(now, end))
    }
}
