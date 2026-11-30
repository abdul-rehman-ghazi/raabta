package com.hotmail.arehmananis.raabta.namaz

import com.hotmail.arehmananis.raabta.sound.RingerMode
import java.time.Duration
import java.time.Instant

sealed interface RingerChange {
    data class UserQuieted(val from: RingerMode) : RingerChange
    data object UserRaised : RingerChange
    data object SelfInduced : RingerChange
    data object Unchanged : RingerChange
}

/** Android doesn't say who changed the ringer, so the app records what it is about to set and matches it here. */
object RingerChangeInterpreter {

    private val SELF_CHANGE_GRACE: Duration = Duration.ofSeconds(5)

    fun interpret(previous: RingerMode, current: RingerMode, expected: ExpectedChange, now: Instant): RingerChange {
        if (current == previous) return RingerChange.Unchanged
        if (isExpected(current, expected, now)) return RingerChange.SelfInduced
        if (current.isQuieterThan(previous)) return RingerChange.UserQuieted(previous)
        // Silent to vibrate is still silent (spec 8.1); only a real "sound on" ends a silence.
        if (current == RingerMode.NORMAL) return RingerChange.UserRaised
        return RingerChange.Unchanged
    }

    /** An expectation is consumed only by the change it predicted; an unrelated broadcast must not wipe it. */
    fun expectationAfter(change: RingerChange, expected: ExpectedChange): ExpectedChange =
        if (change == RingerChange.SelfInduced) ExpectedChange.None else expected

    private fun isExpected(current: RingerMode, expected: ExpectedChange, now: Instant): Boolean {
        if (expected !is ExpectedChange.Pending || expected.mode != current) return false
        return !now.isAfter(expected.at.plus(SELF_CHANGE_GRACE))
    }
}
