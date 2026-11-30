package com.hotmail.arehmananis.raabta.system

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.widget.Toast

/** Settings screens differ by ROM, so a missing one must fall through to the next candidate instead of crashing. */
fun Context.openFirstAvailable(candidates: List<Intent>) {
    if (candidates.any { startedSuccessfully(it) }) return
    Toast.makeText(this, "Couldn't open settings on this phone.", Toast.LENGTH_LONG).show()
}

private fun Context.startedSuccessfully(intent: Intent): Boolean = try {
    startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    true
} catch (_: ActivityNotFoundException) {
    false
} catch (_: SecurityException) {
    false
}
