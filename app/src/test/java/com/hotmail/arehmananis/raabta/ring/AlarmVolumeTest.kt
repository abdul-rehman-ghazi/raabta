package com.hotmail.arehmananis.raabta.ring

import kotlin.test.assertEquals
import org.junit.Test

class AlarmVolumeTest {

    @Test
    fun keeps_nonzero_alarm_volume() {
        assertEquals(3, ringVolume(current = 3, max = 7))
    }

    @Test
    fun raises_zero_alarm_volume() {
        assertEquals(5, ringVolume(current = 0, max = 7))
    }
}
