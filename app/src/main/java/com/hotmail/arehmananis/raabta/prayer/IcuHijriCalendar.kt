package com.hotmail.arehmananis.raabta.prayer

import android.icu.util.IslamicCalendar
import java.time.LocalDate
import java.time.ZoneOffset
import java.util.Date
import javax.inject.Inject

class IcuHijriCalendar @Inject constructor() : HijriCalendar {

    override fun isRamadan(date: LocalDate): Boolean {
        val calendar = IslamicCalendar().apply {
            calculationType = IslamicCalendar.CalculationType.ISLAMIC_UMALQURA
            time = Date.from(date.atStartOfDay().toInstant(ZoneOffset.UTC))
        }
        return calendar.get(IslamicCalendar.MONTH) == IslamicCalendar.RAMADAN
    }
}
