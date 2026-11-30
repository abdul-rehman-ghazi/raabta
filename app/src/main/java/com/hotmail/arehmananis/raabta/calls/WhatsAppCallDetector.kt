package com.hotmail.arehmananis.raabta.calls

/** The parts of a posted notification the detector needs; missing values are passed as "". */
data class CallNotification(
    val packageName: String,
    val key: String,
    val category: String,
    val title: String,
    val hasFullScreenIntent: Boolean,
    val callStyleType: CallStyleType,
)

/** The platform CallStyle call type; NONE means the notification carries no call type, or one we don't know. */
enum class CallStyleType { INCOMING, ONGOING, SCREENING, NONE }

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

    // Values of Notification.CallStyle's CALL_TYPE_* constants, which are API 31+, so they are repeated here.
    private const val RAW_CALL_TYPE_INCOMING = 1
    private const val RAW_CALL_TYPE_ONGOING = 2
    private const val RAW_CALL_TYPE_SCREENING = 3

    fun classify(notification: CallNotification): WhatsAppCallSignal {
        if (notification.packageName !in watchedPackages) return WhatsAppCallSignal.Unrelated
        val callId = callIdFor(notification.key)
        if (!isRinging(notification)) return WhatsAppCallSignal.NotRinging(callId)
        return WhatsAppCallSignal.Ringing(callId, CallerKeys.fromWhatsAppTitle(notification.title))
    }

    fun callStyleTypeFor(rawExtra: Int?): CallStyleType = when (rawExtra) {
        RAW_CALL_TYPE_INCOMING -> CallStyleType.INCOMING
        RAW_CALL_TYPE_ONGOING -> CallStyleType.ONGOING
        RAW_CALL_TYPE_SCREENING -> CallStyleType.SCREENING
        else -> CallStyleType.NONE
    }

    fun callIdFor(notificationKey: String): String = "wa:$notificationKey"

    fun isWatched(packageName: String): Boolean = packageName in watchedPackages

    // A call notification turning into anything else (a missed call, an in-call notice) means it stopped
    // ringing. WhatsApp also re-posts a still-ringing call without its full-screen intent once its call screen
    // is up, so the CallStyle call type decides; the full-screen intent is only the fallback for posts that
    // carry no call type.
    private fun isRinging(notification: CallNotification): Boolean {
        if (notification.category != CALL_CATEGORY) return false
        return when (notification.callStyleType) {
            CallStyleType.INCOMING -> true
            CallStyleType.ONGOING, CallStyleType.SCREENING -> false
            CallStyleType.NONE -> notification.hasFullScreenIntent
        }
    }
}
