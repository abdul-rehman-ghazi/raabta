package com.hotmail.arehmananis.raabta.calls

import com.hotmail.arehmananis.raabta.ring.Ringer
import com.hotmail.arehmananis.raabta.sound.SleepSchedule
import com.hotmail.arehmananis.raabta.sound.SoundState
import com.hotmail.arehmananis.raabta.testing.MutableClock
import java.time.Instant
import kotlin.test.assertEquals
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.test.runTest
import org.junit.Test

private class FakeRinger : Ringer {
    var starts = 0
    var stops = 0
    override fun start() { starts++ }
    override fun stop() { stops++ }
}

private class FakeCallEnvironment(var state: SoundState) : CallEnvironment {
    val saved = mutableListOf<CallRecord>()
    override suspend fun soundState() = state
    override suspend fun ringPolicy() = RingPolicy(listOf(ali), SleepSchedule())
    override suspend fun repeatWindow(): Duration = 5.minutes
    override suspend fun recentCalls() = RecentCalls(saved.toList())
    override suspend fun saveCall(record: CallRecord) { saved += record }
}

class IncomingCallHandlerTest {

    private val clock = MutableClock(Instant.parse("2026-11-30T10:00:00Z"))
    private val ringer = FakeRinger()
    private val environment = FakeCallEnvironment(SoundState.USER_SILENT)
    private val handler = IncomingCallHandler(environment, ringer, clock)

    @Test
    fun chosen_contact_call_starts_ring() = runTest {
        handler.onRinging("wa:1", ali.identity())

        assertEquals(1, ringer.starts)
    }

    @Test
    fun reposted_notification_is_not_a_repeat_call() = runTest {
        handler.onRinging("wa:1", stranger)
        handler.onRinging("wa:1", stranger)

        assertEquals(0 to 1, ringer.starts to environment.saved.size)
    }

    @Test
    fun second_separate_call_rings_as_repeat() = runTest {
        handler.onRinging("wa:1", stranger)
        handler.onStopped("wa:1")
        clock.advance(2.minutes)

        handler.onRinging("wa:2", stranger)

        assertEquals(1, ringer.starts)
    }

    @Test
    fun call_during_namaz_counts_toward_repeat_after() = runTest {
        environment.state = SoundState.NAMAZ
        handler.onRinging("tel", stranger)
        handler.onStopped("tel")
        environment.state = SoundState.USER_SILENT
        clock.advance(3.minutes)

        handler.onRinging("wa:9", stranger)

        assertEquals(1, ringer.starts)
    }

    @Test
    fun stopping_other_call_keeps_ring_going() = runTest {
        handler.onRinging("wa:1", ali.identity())

        handler.onStopped("tel")

        assertEquals(0, ringer.stops)
    }

    @Test
    fun stopping_ringing_call_stops_ring() = runTest {
        handler.onRinging("wa:1", ali.identity())

        handler.onStopped("wa:1")

        assertEquals(1, ringer.stops)
    }

    @Test
    fun stale_call_expires_and_frees_the_ringer() = runTest {
        handler.onRinging("wa:1", ali.identity())
        clock.advance(3.minutes)

        handler.onRinging("wa:2", ali.identity())

        assertEquals(2, ringer.starts)
    }

    @Test
    fun reset_clears_stuck_ring_state() = runTest {
        handler.onRinging("wa:1", ali.identity())

        handler.reset()
        handler.onRinging("wa:1", ali.identity())

        assertEquals(2, ringer.starts)
    }

    @Test
    fun same_caller_within_thirty_seconds_is_not_repeat() = runTest {
        handler.onRinging("wa:1", stranger)
        handler.onStopped("wa:1")
        clock.advance(20.seconds)

        handler.onRinging("wa:2", stranger)

        assertEquals(0, ringer.starts)
    }
}
