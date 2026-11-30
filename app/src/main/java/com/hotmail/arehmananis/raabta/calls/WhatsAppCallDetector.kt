package com.hotmail.arehmananis.raabta.calls

/** The parts of a posted notification the detector needs; missing values are passed as "". */
data class CallNotification(
    val packageName: String,
    val key: String,
    val category: String,
    val title: String,
    val hasFullScreenIntent: Boolean,
)

sealed interface WhatsAppCallSignal {
    data class Ringing(val callId: String, val caller: CallerIdentity) : WhatsAppCallSignal
    data class NotRinging(val callId: String) : WhatsAppCallSignal
    data object Unrelated : WhatsAppCallSignal
}

/**
 * WhatsApp has no call API, so we read its notifications. All format assumptions live here so a WhatsApp
 * update only ever needs this file changed.
 */
object WhatsAppCallDetector {

    private val watchedPackages = setOf("com.whatsapp", "com.whatsapp.w4b")
    private const val CALL_CATEGORY = "call"

    fun classify(notification: CallNotification): WhatsAppCallSignal {
        if (notification.packageName !in watchedPackages) return WhatsAppCallSignal.Unrelated
        val callId = callIdFor(notification.key)
        // A call notification turning into anything else (a missed call, an in-call notice) means it stopped
        // ringing; only the ringing state is a "call" post that launches a full-screen UI.
        val ringing = notification.category == CALL_CATEGORY && notification.hasFullScreenIntent
        if (!ringing) return WhatsAppCallSignal.NotRinging(callId)
        return WhatsAppCallSignal.Ringing(callId, CallerKeys.fromWhatsAppTitle(notification.title))
    }

    fun callIdFor(notificationKey: String): String = "wa:$notificationKey"

    fun isWatched(packageName: String): Boolean = packageName in watchedPackages
}
