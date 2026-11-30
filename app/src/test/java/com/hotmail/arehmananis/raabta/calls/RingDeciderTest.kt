package com.hotmail.arehmananis.raabta.calls

import com.hotmail.arehmananis.raabta.sound.SleepSchedule
import com.hotmail.arehmananis.raabta.sound.SoundState
import kotlin.test.assertEquals
import org.junit.Test

class RingDeciderTest {

    private val decider = RingDecider(RingPolicy(listOf(ali), SleepSchedule()))

    @Test
    fun chosen_contact_rings_through_when_silent() {
        val decision = decider.decide(IncomingCall(ali.identity(), SoundState.USER_SILENT, isRepeat = false))

        assertEquals(RingDecision.RingThrough(RingReason.CHOSEN_CONTACT), decision)
    }

    @Test
    fun stranger_first_call_stays_silent() {
        val decision = decider.decide(IncomingCall(stranger, SoundState.USER_SILENT, isRepeat = false))

        assertEquals(RingDecision.NoRing, decision)
    }

    @Test
    fun repeat_stranger_rings_through_when_silent() {
        val decision = decider.decide(IncomingCall(stranger, SoundState.USER_SILENT, isRepeat = true))

        assertEquals(RingDecision.RingThrough(RingReason.REPEAT_CALLER), decision)
    }

    @Test
    fun nothing_rings_during_namaz() {
        val decision = decider.decide(IncomingCall(ali.identity(), SoundState.NAMAZ, isRepeat = true))

        assertEquals(RingDecision.NoRing, decision)
    }

    @Test
    fun normal_ringer_needs_no_ring_through() {
        val decision = decider.decide(IncomingCall(ali.identity(), SoundState.NORMAL, isRepeat = false))

        assertEquals(RingDecision.NoRing, decision)
    }

    @Test
    fun chosen_contact_silent_in_sleep_when_switched_off() {
        val sleepBlocksChosen = RingDecider(RingPolicy(listOf(ali), SleepSchedule(chosenContactsRing = false)))

        val decision = sleepBlocksChosen.decide(IncomingCall(ali.identity(), SoundState.SLEEP, isRepeat = false))

        assertEquals(RingDecision.NoRing, decision)
    }

    @Test
    fun repeat_caller_rings_in_sleep_by_default() {
        val decision = decider.decide(IncomingCall(stranger, SoundState.SLEEP, isRepeat = true))

        assertEquals(RingDecision.RingThrough(RingReason.REPEAT_CALLER), decision)
    }
}
