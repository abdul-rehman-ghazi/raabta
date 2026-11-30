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
