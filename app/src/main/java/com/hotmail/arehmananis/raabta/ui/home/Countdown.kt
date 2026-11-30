package com.hotmail.arehmananis.raabta.ui.home

import java.time.Duration
import java.time.Instant

internal const val MILLIS_PER_MINUTE = 60_000L

fun minutesLeft(now: Instant, endsAt: Instant): Long {
    val remainingMillis = Duration.between(now, endsAt).toMillis()
    if (remainingMillis <= 0) return 0
    return (remainingMillis + MILLIS_PER_MINUTE - 1) / MILLIS_PER_MINUTE
}

fun countdownLabel(minutesLeft: Long): String {
    if (minutesLeft <= 0) return "Ending now"
    return "$minutesLeft min left"
}
