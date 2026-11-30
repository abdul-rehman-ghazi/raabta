package com.hotmail.arehmananis.raabta.time

import java.time.ZoneId
import java.time.ZoneOffset
import kotlin.test.assertEquals
import org.junit.Test

class SystemZoneClockTest {

    private val karachi = ZoneId.of("Asia/Karachi")

    @Test
    fun zone_follows_a_zone_change_after_creation() {
        var deviceZone: ZoneId = ZoneOffset.UTC
        val clock = SystemZoneClock { deviceZone }

        deviceZone = karachi

        assertEquals(karachi, clock.zone)
    }

    @Test
    fun with_zone_pins_the_given_zone() {
        val clock = SystemZoneClock { ZoneOffset.UTC }

        assertEquals(karachi, clock.withZone(karachi).zone)
    }
}
