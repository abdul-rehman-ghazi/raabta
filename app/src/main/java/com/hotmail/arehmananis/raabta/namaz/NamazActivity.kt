package com.hotmail.arehmananis.raabta.namaz

import java.time.Instant

/** Whether namaz currently blocks ring-through: a running namaz silence, or (later) a learned-slot hold. */
fun interface NamazActivity {
    suspend fun isActiveAt(now: Instant): Boolean
}
