package com.hotmail.arehmananis.raabta.calls

import com.hotmail.arehmananis.raabta.ring.Ringer
import com.hotmail.arehmananis.raabta.sound.SoundState
import java.time.Clock
import kotlin.time.Duration
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

interface CallEnvironment {
    suspend fun soundState(): SoundState
    suspend fun ringPolicy(): RingPolicy
    suspend fun repeatWindow(): Duration
    suspend fun recentCalls(): RecentCalls
    suspend fun saveCall(record: CallRecord)
}

/**
 * Turns ringing/stopped signals from WhatsApp and the phone into ring-through. WhatsApp re-posts its call
 * notification and Android reports a ringing call more than once, so each callId counts once until it stops.
 */
class IncomingCallHandler(
    private val env: CallEnvironment,
    private val ringer: Ringer,
    private val clock: Clock,
) {
    private val mutex = Mutex()
    private val activeCalls = mutableSetOf<String>()
    private var ringingCallId: String? = null

    suspend fun onRinging(callId: String, caller: CallerIdentity) = mutex.withLock {
        if (!activeCalls.add(callId)) return@withLock
        val decision = decide(caller)
        if (decision is RingDecision.RingThrough && ringingCallId == null) {
            ringingCallId = callId
            ringer.start()
        }
    }

    suspend fun onStopped(callId: String) = mutex.withLock {
        activeCalls.remove(callId)
        if (ringingCallId != callId) return@withLock
        ringingCallId = null
        ringer.stop()
    }

    private suspend fun decide(caller: CallerIdentity): RingDecision {
        val now = clock.instant()
        val isRepeat = env.recentCalls().isRepeat(caller, now, env.repeatWindow())
        env.saveCall(CallRecord(caller, now))
        val call = IncomingCall(caller, env.soundState(), isRepeat)
        return RingDecider(env.ringPolicy()).decide(call)
    }
}
