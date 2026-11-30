package com.hotmail.arehmananis.raabta.namaz

import java.time.Instant
import kotlin.time.toJavaDuration

data class HoldInput(val learned: Map<SlotKey, LearnedSlot>, val unmuteTimes: Map<NamazKind, UnmuteMinutes>)

sealed interface Hold {
    data class Holding(val kind: NamazKind, val until: Instant) : Hold
    data object None : Hold
}

/**
 * When the phone is already silent at prayer time there is no silence to detect, so calls are held during
 * learned slots only. Wide windows would hold calls for hours a day and defeat ring-through.
 */
object NamazHold {

    fun activeAt(at: Instant, occurrences: List<PrayerOccurrence>, input: HoldInput): Hold {
        val span = occurrences
            .filter { it.slot in input.learned && it.kind in input.unmuteTimes }
            .map { spanOf(it, input) }
            .firstOrNull { at >= it.from && at < it.until }
            ?: return Hold.None
        return Hold.Holding(span.kind, span.until)
    }

    private fun spanOf(occurrence: PrayerOccurrence, input: HoldInput): HoldSpan {
        val from = occurrence.start.plus(input.learned.getValue(occurrence.slot).typicalOffset.toJavaDuration())
        val length = input.unmuteTimes.getValue(occurrence.kind).forDay(occurrence.dayType)
        return HoldSpan(occurrence.kind, from, from.plus(length.toJavaDuration()))
    }

    private data class HoldSpan(val kind: NamazKind, val from: Instant, val until: Instant)
}
