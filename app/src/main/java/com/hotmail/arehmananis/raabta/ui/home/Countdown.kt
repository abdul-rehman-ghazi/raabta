package com.hotmail.arehmananis.raabta.ui.home

import java.time.Duration
import java.time.Instant

internal const val MILLIS_PER_MINUTE = 60_000L

fun minutesLeft(now: Instant, endsAt: Instant): Long {
    val remainingMillis = Duration.between(now, endsAt).toMillis()
    if (remainingMillis <= 0) return 0
    return (remainingMillis + MILLIS_PER_MINUTE - 1) / MILLIS_PER_MINUTE
}

fun millisUntilCountdownChanges(now: Instant, endsAt: Instant): Long {
    val remainingMillis = Duration.between(now, endsAt).toMillis()
    if (remainingMillis <= 0) return MILLIS_PER_MINUTE
    val untilNextWholeMinute = remainingMillis % MILLIS_PER_MINUTE
    if (untilNextWholeMinute == 0L) return MILLIS_PER_MINUTE
    return untilNextWholeMinute
}

fun countdownLabel(minutesLeft: Long): String {
    if (minutesLeft <= 0) return "Ending now"
    return "$minutesLeft min left"
}
