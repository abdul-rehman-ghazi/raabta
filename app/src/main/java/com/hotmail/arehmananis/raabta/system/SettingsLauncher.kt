package com.hotmail.arehmananis.raabta.system

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.activity.result.ActivityResultLauncher

/** Settings screens differ by ROM, so a missing one must fall through to the next candidate instead of crashing. */
fun Context.openFirstAvailable(candidates: List<Intent>) {
    if (candidates.any { startedSuccessfully(it) }) return
    Toast.makeText(this, "Couldn't open settings on this phone.", Toast.LENGTH_LONG).show()
}

/** A phone can lack an app for any intent, such as a web browser, and the user should be told rather than see nothing. */
fun Context.openOrExplain(intent: Intent, missingMessage: String) {
    if (startedSuccessfully(intent)) return
    Toast.makeText(this, missingMessage, Toast.LENGTH_LONG).show()
}

private fun Context.startedSuccessfully(intent: Intent): Boolean = try {
    startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    true
} catch (_: ActivityNotFoundException) {
    false
} catch (_: SecurityException) {
    false
}

/** Stripped and Go-edition ROMs can lack a system picker, and launching it would otherwise crash the app. */
fun <I> ActivityResultLauncher<I>.launchOrExplain(input: I, context: Context, missingMessage: String) {
    try {
        launch(input)
    } catch (_: ActivityNotFoundException) {
        Toast.makeText(context, missingMessage, Toast.LENGTH_LONG).show()
    }
}
