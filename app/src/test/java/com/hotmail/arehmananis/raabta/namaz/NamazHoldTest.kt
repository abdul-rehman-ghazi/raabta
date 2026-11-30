package com.hotmail.arehmananis.raabta.namaz

import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.minutes
import org.junit.Test

class NamazHoldTest {

    private val unmuteTimes = defaultUnmuteTimes(Profile.MALE)

    @Test
    fun hold_runs_for_unmute_minutes_from_typical_time() {
        val input = HoldInput(mapOf(asr.slot to LearnedSlot(asr.slot, 12.minutes, 3)), unmuteTimes)

        val hold = NamazHold.activeAt(at("16:00"), listOf(asr, maghrib), input)

        assertEquals(Hold.Holding(NamazKind.ASR, at("16:12")), hold)
    }

    @Test
    fun hold_ends_after_unmute_minutes() {
        val input = HoldInput(mapOf(asr.slot to LearnedSlot(asr.slot, 12.minutes, 3)), unmuteTimes)

        assertEquals(Hold.None, NamazHold.activeAt(at("16:12"), listOf(asr), input))
    }

    @Test
    fun no_hold_without_learned_slot() {
        assertEquals(Hold.None, NamazHold.activeAt(at("15:50"), listOf(asr), HoldInput(emptyMap(), unmuteTimes)))
    }
}
