package com.hotmail.arehmananis.raabta.namaz

fun NamazKind.label(): String = when (this) {
    NamazKind.FAJR -> "Fajr"
    NamazKind.DHUHR -> "Dhuhr"
    NamazKind.JUMUAH -> "Jumu'ah"
    NamazKind.ASR -> "Asr"
    NamazKind.MAGHRIB -> "Maghrib"
    NamazKind.ISHA -> "Isha"
    NamazKind.RAMADAN_ISHA -> "Isha (Ramadan)"
}

fun DayType.label(): String = when (this) {
    DayType.WEEKDAY -> "weekdays"
    DayType.WEEKEND -> "weekends"
}

fun SessionPrayer.label(): String = when (this) {
    is SessionPrayer.Known -> kind.label()
    SessionPrayer.Unmatched -> "Namaz"
}
