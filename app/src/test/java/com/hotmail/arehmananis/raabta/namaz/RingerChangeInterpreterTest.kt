package com.hotmail.arehmananis.raabta.namaz

import com.hotmail.arehmananis.raabta.sound.RingerMode
import kotlin.test.assertEquals
import org.junit.Test

class RingerChangeInterpreterTest {

    private val now = at("12:00")

    @Test
    fun normal_to_vibrate_is_user_quieted() {
        val change = RingerChangeInterpreter.interpret(RingerMode.NORMAL, RingerMode.VIBRATE, ExpectedChange.None, now)

        assertEquals(RingerChange.UserQuieted(RingerMode.NORMAL), change)
    }

    @Test
    fun vibrate_to_silent_is_user_quieted() {
        val change = RingerChangeInterpreter.interpret(RingerMode.VIBRATE, RingerMode.SILENT, ExpectedChange.None, now)

        assertEquals(RingerChange.UserQuieted(RingerMode.VIBRATE), change)
    }

    @Test
    fun silent_to_normal_is_user_raised() {
        val change = RingerChangeInterpreter.interpret(RingerMode.SILENT, RingerMode.NORMAL, ExpectedChange.None, now)

        assertEquals(RingerChange.UserRaised, change)
    }

    @Test
    fun own_change_within_five_seconds_is_self_induced() {
        val expected = ExpectedChange.Pending(RingerMode.SILENT, now.minusSeconds(3))

        val change = RingerChangeInterpreter.interpret(RingerMode.NORMAL, RingerMode.SILENT, expected, now)

        assertEquals(RingerChange.SelfInduced, change)
    }

    @Test
    fun stale_expectation_is_ignored() {
        val expected = ExpectedChange.Pending(RingerMode.SILENT, now.minusSeconds(10))

        val change = RingerChangeInterpreter.interpret(RingerMode.NORMAL, RingerMode.SILENT, expected, now)

        assertEquals(RingerChange.UserQuieted(RingerMode.NORMAL), change)
    }

    @Test
    fun same_mode_is_unchanged() {
        val change = RingerChangeInterpreter.interpret(RingerMode.SILENT, RingerMode.SILENT, ExpectedChange.None, now)

        assertEquals(RingerChange.Unchanged, change)
    }

    @Test
    fun silent_to_vibrate_is_not_a_raise() {
        val change = RingerChangeInterpreter.interpret(RingerMode.SILENT, RingerMode.VIBRATE, ExpectedChange.None, now)

        assertEquals(RingerChange.Unchanged, change)
    }

    @Test
    fun unrelated_change_keeps_pending_expectation() {
        val pending = ExpectedChange.Pending(RingerMode.NORMAL, now)

        val remaining = RingerChangeInterpreter.expectationAfter(RingerChange.UserQuieted(RingerMode.NORMAL), pending)

        assertEquals(pending, remaining)
    }

    @Test
    fun matched_expectation_is_consumed() {
        val pending = ExpectedChange.Pending(RingerMode.NORMAL, now)

        assertEquals(ExpectedChange.None, RingerChangeInterpreter.expectationAfter(RingerChange.SelfInduced, pending))
    }
}
