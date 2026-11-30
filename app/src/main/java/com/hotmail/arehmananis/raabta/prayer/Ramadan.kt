package com.hotmail.arehmananis.raabta.prayer

import com.hotmail.arehmananis.raabta.namaz.RamadanMode
import java.time.LocalDate

fun interface HijriCalendar {
    fun isRamadan(date: LocalDate): Boolean
}

/** Local moon sighting can differ from the calculated calendar by a day, so the owner can force it on or off. */
fun isRamadan(mode: RamadanMode, date: LocalDate, calendar: HijriCalendar): Boolean = when (mode) {
    RamadanMode.ON -> true
    RamadanMode.OFF -> false
    RamadanMode.AUTO -> calendar.isRamadan(date)
}

/** The Islamic day begins at Maghrib, so Isha (and Taraweeh) on a given evening belongs to the next day. */
fun isRamadanNight(mode: RamadanMode, date: LocalDate, calendar: HijriCalendar): Boolean =
    isRamadan(mode, date.plusDays(1), calendar)
