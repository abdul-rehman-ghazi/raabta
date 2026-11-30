package com.hotmail.arehmananis.raabta.calls

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.telephony.TelephonyManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

private const val NETWORK_CALL_ID = "tel"

/** Registered by [CallWatchService] while it runs; reports network calls to the [IncomingCallHandler]. */
class PhoneStateWatcher(
    private val handler: IncomingCallHandler,
    private val lookup: ContactLookup,
    private val scope: CoroutineScope,
) : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val state = intent.getStringExtra(TelephonyManager.EXTRA_STATE) ?: return
        @Suppress("DEPRECATION") // Still delivered to holders of READ_CALL_LOG; the only number source for a sideloaded app.
        val number = intent.getStringExtra(TelephonyManager.EXTRA_INCOMING_NUMBER).orEmpty()
        val pending = goAsync()
        scope.launch {
            try {
                handle(state, number)
            } finally {
                pending.finish()
            }
        }
    }

    private suspend fun handle(state: String, number: String) {
        if (state == TelephonyManager.EXTRA_STATE_RINGING) return ringing(number)
        handler.onStopped(NETWORK_CALL_ID)
    }

    // Android sends RINGING twice: once without the number, then again with it. Only the second one counts.
    private suspend fun ringing(number: String) {
        if (number.isBlank()) return
        handler.onRinging(NETWORK_CALL_ID, CallerKeys.networkCaller(number, lookup.namesFor(number)))
    }
}
