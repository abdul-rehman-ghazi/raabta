package com.hotmail.arehmananis.raabta.calls

import java.time.Instant
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes
import org.junit.Test

class RecentCallsTest {

    private val window = 5.minutes
    private val tenOClock = Instant.parse("2026-11-30T10:00:00Z")
    private val calls = RecentCalls(listOf(CallRecord(stranger, tenOClock)))

    @Test
    fun second_call_inside_window_is_repeat() {
        val now = Instant.parse("2026-11-30T10:04:59Z")

        assertTrue(calls.isRepeat(stranger, now, window))
    }

    @Test
    fun call_after_window_is_not_repeat() {
        val now = Instant.parse("2026-11-30T10:05:01Z")

        assertFalse(calls.isRepeat(stranger, now, window))
    }

    @Test
    fun different_caller_is_not_repeat() {
        val now = Instant.parse("2026-11-30T10:01:00Z")

        assertFalse(calls.isRepeat(ali.identity(), now, window))
    }

    @Test
    fun call_seconds_after_previous_call_is_repeat() {
        val now = Instant.parse("2026-11-30T10:00:03Z")

        assertTrue(calls.isRepeat(stranger, now, window))
    }

    @Test
    fun record_at_the_same_instant_is_not_repeat() {
        assertFalse(calls.isRepeat(stranger, tenOClock, window))
    }
}
