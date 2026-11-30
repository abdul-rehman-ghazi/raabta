package com.hotmail.arehmananis.raabta.calls

import java.time.Instant
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlin.time.toJavaDuration

data class CallRecord(val caller: CallerIdentity, val at: Instant)

class RecentCalls(val records: List<CallRecord>) {

    // A call can't be redialled within 30 s of starting; anything closer is the same call being re-reported.
    private val minimumGap = 30.seconds

    fun isRepeat(caller: CallerIdentity, now: Instant, window: Duration): Boolean {
        val windowStart = now.minus(window.toJavaDuration())
        val latestEarlierCall = now.minus(minimumGap.toJavaDuration())
        return records.any { it.caller.matches(caller) && it.at >= windowStart && it.at <= latestEarlierCall }
    }
}
