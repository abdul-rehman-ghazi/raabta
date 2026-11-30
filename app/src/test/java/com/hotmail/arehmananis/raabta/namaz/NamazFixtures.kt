package com.hotmail.arehmananis.raabta.namaz

import java.time.Instant

fun at(time: String): Instant = Instant.parse("2026-11-30T${time}:00Z")

fun occurrence(kind: NamazKind, start: String, cap: String) =
    PrayerOccurrence(kind, DayType.WEEKDAY, at(start), at(cap))

val maghrib = occurrence(NamazKind.MAGHRIB, start = "17:40", cap = "19:10")
val asr = occurrence(NamazKind.ASR, start = "15:40", cap = "17:40")
val isha = occurrence(NamazKind.ISHA, start = "19:10", cap = "23:59")

fun maleWindows(vararg occurrences: PrayerOccurrence) =
    occurrences.map { PrayerOccurrences.wideWindow(it, Profile.MALE) }
