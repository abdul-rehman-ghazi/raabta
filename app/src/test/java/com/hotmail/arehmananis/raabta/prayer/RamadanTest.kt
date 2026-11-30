package com.hotmail.arehmananis.raabta.prayer

import com.hotmail.arehmananis.raabta.namaz.RamadanMode
import java.time.LocalDate
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import org.junit.Test

class RamadanTest {

    private val date = LocalDate.of(2027, 2, 15)
    private val neverRamadan = HijriCalendar { false }
    private val alwaysRamadan = HijriCalendar { true }

    @Test
    fun ramadan_on_overrides_calendar() {
        assertTrue(isRamadan(RamadanMode.ON, date, neverRamadan))
    }

    @Test
    fun ramadan_off_overrides_calendar() {
        assertFalse(isRamadan(RamadanMode.OFF, date, alwaysRamadan))
    }

    @Test
    fun ramadan_auto_follows_calendar() {
        assertTrue(isRamadan(RamadanMode.AUTO, date, alwaysRamadan))
    }

    @Test
    fun isha_on_ramadan_eve_counts_as_ramadan() {
        val firstOfRamadan = LocalDate.of(2027, 2, 8)
        val calendar = HijriCalendar { it >= firstOfRamadan }

        assertTrue(isRamadanNight(RamadanMode.AUTO, firstOfRamadan.minusDays(1), calendar))
    }

    @Test
    fun isha_on_eid_eve_is_not_ramadan() {
        val eid = LocalDate.of(2027, 3, 10)
        val calendar = HijriCalendar { it < eid }

        assertFalse(isRamadanNight(RamadanMode.AUTO, eid.minusDays(1), calendar))
    }
}
