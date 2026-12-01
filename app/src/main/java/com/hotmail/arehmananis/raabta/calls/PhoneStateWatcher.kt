package com.hotmail.arehmananis.raabta.calls

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.telephony.TelephonyManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

internal const val NETWORK_CALL_ID = "tel"

/** Registered by [CallWatchService] while it runs; tells the [IncomingCallHandler] when a network call ends. */
class PhoneStateWatcher(
    private val handler: IncomingCallHandler,
    private val scope: CoroutineScope,
) : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val state = intent.getStringExtra(TelephonyManager.EXTRA_STATE) ?: return
        // The number now arrives through call screening, so a ringing broadcast has nothing left to add.
        if (state == TelephonyManager.EXTRA_STATE_RINGING) return
        val pending = goAsync()
        scope.launch {
            try {
                handler.onStopped(NETWORK_CALL_ID)
            } finally {
                pending.finish()
            }
        }
    }
}
