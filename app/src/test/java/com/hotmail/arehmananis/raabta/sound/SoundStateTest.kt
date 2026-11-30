package com.hotmail.arehmananis.raabta.sound

import kotlin.test.assertEquals
import org.junit.Test

class SoundStateTest {

    private val sleep = SleepSchedule()

    @Test
    fun namaz_wins_over_sleep() {
        val inputs = SoundInputs(RingerMode.SILENT, namazActive = true, sleep = sleep)

        assertEquals(SoundState.NAMAZ, resolveSoundState(inputs, mon(23, 30)))
    }

    @Test
    fun normal_ringer_is_normal_in_sleep() {
        val inputs = SoundInputs(RingerMode.NORMAL, namazActive = false, sleep = sleep)

        assertEquals(SoundState.NORMAL, resolveSoundState(inputs, mon(23, 30)))
    }

    @Test
    fun silent_in_sleep_window_is_sleep() {
        val inputs = SoundInputs(RingerMode.SILENT, namazActive = false, sleep = sleep)

        assertEquals(SoundState.SLEEP, resolveSoundState(inputs, mon(23, 30)))
    }

    @Test
    fun vibrate_by_day_is_user_silent() {
        val inputs = SoundInputs(RingerMode.VIBRATE, namazActive = false, sleep = sleep)

        assertEquals(SoundState.USER_SILENT, resolveSoundState(inputs, mon(12, 0)))
    }

    @Test
    fun vibrate_is_quieter_than_normal() {
        kotlin.test.assertTrue(RingerMode.VIBRATE.isQuieterThan(RingerMode.NORMAL))
    }

    @Test
    fun silent_is_quieter_than_vibrate() {
        kotlin.test.assertTrue(RingerMode.SILENT.isQuieterThan(RingerMode.VIBRATE))
    }
}
