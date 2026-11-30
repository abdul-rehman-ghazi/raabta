package com.hotmail.arehmananis.raabta.calls

import com.hotmail.arehmananis.raabta.ring.Ringer
import com.hotmail.arehmananis.raabta.sound.SoundState
import java.time.Clock
import java.time.Duration as JavaDuration
import java.time.Instant
import kotlin.time.Duration
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

private val CALL_LIFETIME: JavaDuration = JavaDuration.ofMinutes(2)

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
    private val activeCalls = mutableMapOf<String, Instant>()
    private var ringingCallId: String? = null

    suspend fun onRinging(callId: String, caller: CallerIdentity) = mutex.withLock {
        forgetStaleCalls(clock.instant())
        if (callId in activeCalls) return@withLock
        activeCalls[callId] = clock.instant()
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

    /** Called when watching (re)connects: any stop signal sent while disconnected was missed. */
    suspend fun reset() = mutex.withLock {
        activeCalls.clear()
        ringingCallId = null
    }

    // A lost stop signal (listener restart, WhatsApp turning the call into a missed-call post) must not
    // block every later call, so calls are forgotten once they could no longer still be ringing.
    private fun forgetStaleCalls(now: Instant) {
        val cutoff = now.minus(CALL_LIFETIME)
        activeCalls.entries.removeAll { it.value < cutoff }
        if (ringingCallId != null && ringingCallId !in activeCalls) ringingCallId = null
    }

    private suspend fun decide(caller: CallerIdentity): RingDecision {
        val now = clock.instant()
        val isRepeat = env.recentCalls().isRepeat(caller, now, env.repeatWindow())
        env.saveCall(CallRecord(caller, now))
        val call = IncomingCall(caller, env.soundState(), isRepeat)
        return RingDecider(env.ringPolicy()).decide(call)
    }
}
