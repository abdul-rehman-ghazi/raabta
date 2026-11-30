package com.hotmail.arehmananis.raabta.ring

import kotlin.math.ceil

private const val RAISED_FRACTION = 0.7

/** A ring-through at volume 0 would be silent, defeating its purpose, so a muted alarm stream is raised for the ring. */
fun ringVolume(current: Int, max: Int): Int {
    if (current > 0) return current
    return ceil(max * RAISED_FRACTION).toInt().coerceAtLeast(1)
}
