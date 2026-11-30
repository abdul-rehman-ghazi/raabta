package com.hotmail.arehmananis.raabta.prayer

import android.icu.util.IslamicCalendar
import java.time.LocalDate
import java.time.Clock
import java.util.Date
import javax.inject.Inject

class IcuHijriCalendar @Inject constructor(private val clock: Clock) : HijriCalendar {

    override fun isRamadan(date: LocalDate): Boolean {
        val calendar = IslamicCalendar().apply {
            calculationType = IslamicCalendar.CalculationType.ISLAMIC_UMALQURA
            // Midday in the phone's own zone can't slip onto a neighbouring civil day.
            time = Date.from(date.atTime(12, 0).atZone(clock.zone).toInstant())
        }
        return calendar.get(IslamicCalendar.MONTH) == IslamicCalendar.RAMADAN
    }
}
