package com.hotmail.arehmananis.raabta.calls

import com.hotmail.arehmananis.raabta.sound.SleepSchedule
import com.hotmail.arehmananis.raabta.sound.SoundState

data class RingPolicy(val chosenContacts: List<ChosenContact>, val sleep: SleepSchedule)

data class IncomingCall(val caller: CallerIdentity, val state: SoundState, val isRepeat: Boolean)

enum class RingReason { CHOSEN_CONTACT, REPEAT_CALLER }

sealed interface RingDecision {
    data class RingThrough(val reason: RingReason) : RingDecision
    data object NoRing : RingDecision
}

class RingDecider(private val policy: RingPolicy) {

    fun decide(call: IncomingCall): RingDecision {
        if (call.state == SoundState.NAMAZ || call.state == SoundState.NORMAL) return RingDecision.NoRing
        if (isChosen(call.caller) && allowsChosen(call.state)) return RingDecision.RingThrough(RingReason.CHOSEN_CONTACT)
        if (call.isRepeat && allowsRepeat(call.state)) return RingDecision.RingThrough(RingReason.REPEAT_CALLER)
        return RingDecision.NoRing
    }

    private fun isChosen(caller: CallerIdentity): Boolean =
        policy.chosenContacts.any { it.identity().matches(caller) }

    private fun allowsChosen(state: SoundState): Boolean =
        state != SoundState.SLEEP || policy.sleep.chosenContactsRing

    private fun allowsRepeat(state: SoundState): Boolean =
        state != SoundState.SLEEP || policy.sleep.repeatCallersRing
}
