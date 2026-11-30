package com.hotmail.arehmananis.raabta.calls

import java.time.Instant
import kotlin.time.Duration
import kotlin.time.toJavaDuration

data class CallRecord(val caller: CallerIdentity, val at: Instant)

class RecentCalls(val records: List<CallRecord>) {

    // Strictly before `now`, so a record can never make its own call a repeat.
    fun isRepeat(caller: CallerIdentity, now: Instant, window: Duration): Boolean {
        val windowStart = now.minus(window.toJavaDuration())
        return records.any { it.caller.matches(caller) && it.at >= windowStart && it.at < now }
    }
}
