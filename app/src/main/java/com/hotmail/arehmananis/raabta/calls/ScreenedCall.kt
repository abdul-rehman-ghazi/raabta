package com.hotmail.arehmananis.raabta.calls

import android.net.Uri
import android.telecom.Call
import android.telecom.CallScreeningService
import android.telecom.PhoneAccount

/** The number of an incoming phone call; null means this is not a call Raabta handles, which is not an error. */
fun screenedNumber(direction: Int, handle: Uri?): String? {
    if (direction != Call.Details.DIRECTION_INCOMING) return null
    if (handle?.scheme != PhoneAccount.SCHEME_TEL) return null
    return handle.schemeSpecificPart.takeIf { it.isNotBlank() }
}

/** Raabta only observes calls: this response lets every call ring, be logged and be notified as if it were not screened. */
fun allowUnchanged(): CallScreeningService.CallResponse = CallScreeningService.CallResponse.Builder().build()

/**
 * A phone-call ring is only started when Raabta will also be told the call ended: that signal needs the
 * notification listener (which hosts the receiver) and READ_PHONE_STATE (which Android requires to deliver it).
 */
data class PhoneRingReadiness(val listenerConnected: Boolean, val phoneStateGranted: Boolean) {
    fun canRing(): Boolean = listenerConnected && phoneStateGranted
}
