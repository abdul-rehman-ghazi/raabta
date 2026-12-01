package com.hotmail.arehmananis.raabta.time

import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

/** English markers are fixed because every other string in the app is English. */
enum class ClockStyle(private val formatter: DateTimeFormatter) {
    TWELVE_HOUR(DateTimeFormatter.ofPattern("h:mm a", Locale.ENGLISH)),
    TWENTY_FOUR_HOUR(DateTimeFormatter.ofPattern("HH:mm", Locale.ENGLISH));

    fun format(time: LocalTime): String = time.format(formatter)
}
