package com.hotmail.arehmananis.raabta.calls

import android.telecom.Call
import android.telecom.CallScreeningService
import com.hotmail.arehmananis.raabta.di.ApplicationScope
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/**
 * Receives the caller's number for incoming phone calls, which the phone-state broadcast no longer carries.
 * It never blocks, silences or rejects a call.
 */
@AndroidEntryPoint
class RingThroughScreeningService : CallScreeningService() {

    @Inject lateinit var handler: IncomingCallHandler
    @Inject lateinit var lookup: ContactLookup
    @Inject @ApplicationScope lateinit var scope: CoroutineScope

    override fun onScreenCall(callDetails: Call.Details) {
        // Answering first guarantees the call is never delayed, whatever happens below.
        respondToCall(callDetails, allowUnchanged())
        val number = screenedNumber(callDetails.callDirection, callDetails.handle) ?: return
        scope.launch {
            handler.onRinging(NETWORK_CALL_ID, CallerKeys.networkCaller(number, lookup.namesFor(number)))
        }
    }
}
