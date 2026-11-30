package com.hotmail.arehmananis.raabta.namaz

import com.hotmail.arehmananis.raabta.sound.RingerMode
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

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

/** Ending a namaz silence only brings sound back when the phone was ringing before it. */
object NamazNoticeText {

    private val hourMinute = DateTimeFormatter.ofPattern("HH:mm")

    fun title(session: NamazSession, zone: ZoneId): String {
        val endsAt = LocalTime.ofInstant(session.endsAt, zone).format(hourMinute)
        val prayer = session.prayer.label()
        return when (session.restoreTo) {
            RingerMode.NORMAL -> "$prayer · sound back at $endsAt"
            RingerMode.VIBRATE, RingerMode.SILENT -> "$prayer · calls held until $endsAt"
        }
    }

    fun body(session: NamazSession): String = when (session.restoreTo) {
        RingerMode.NORMAL -> "Calls are held until then."
        RingerMode.VIBRATE -> "The phone goes back to vibrate after, and ring-through resumes."
        RingerMode.SILENT -> "The phone stays silent after, and ring-through resumes."
    }
}
