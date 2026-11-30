package com.hotmail.arehmananis.raabta.calls

import kotlin.test.assertEquals
import org.junit.Test

class WhatsAppCallDetectorTest {

    private fun notification(
        packageName: String = "com.whatsapp",
        category: String = "call",
        hasFullScreenIntent: Boolean = true,
    ) = CallNotification(packageName, key = "k1", category = category, title = "Ali", hasFullScreenIntent = hasFullScreenIntent)

    @Test
    fun incoming_whatsapp_call_is_ringing() {
        val signal = WhatsAppCallDetector.classify(notification())

        assertEquals(WhatsAppCallSignal.Ringing("wa:k1", CallerKeys.fromWhatsAppTitle("Ali")), signal)
    }

    @Test
    fun whatsapp_business_call_is_ringing() {
        val signal = WhatsAppCallDetector.classify(notification(packageName = "com.whatsapp.w4b"))

        assertEquals(WhatsAppCallSignal.Ringing("wa:k1", CallerKeys.fromWhatsAppTitle("Ali")), signal)
    }

    @Test
    fun ongoing_call_notification_is_not_ringing() {
        val signal = WhatsAppCallDetector.classify(notification(hasFullScreenIntent = false))

        assertEquals(WhatsAppCallSignal.NotRinging("wa:k1"), signal)
    }

    @Test
    fun whatsapp_non_call_post_stops_matching_call() {
        val signal = WhatsAppCallDetector.classify(notification(category = "missed_call"))

        assertEquals(WhatsAppCallSignal.NotRinging("wa:k1"), signal)
    }

    @Test
    fun other_app_call_is_unrelated() {
        val signal = WhatsAppCallDetector.classify(notification(packageName = "org.telegram.messenger"))

        assertEquals(WhatsAppCallSignal.Unrelated, signal)
    }
}
