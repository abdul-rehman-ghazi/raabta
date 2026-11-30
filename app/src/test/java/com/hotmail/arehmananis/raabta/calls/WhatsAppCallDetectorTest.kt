package com.hotmail.arehmananis.raabta.calls

import kotlin.test.assertEquals
import org.junit.Test

class WhatsAppCallDetectorTest {

    private fun notification(
        packageName: String = "com.whatsapp",
        category: String = "call",
        hasFullScreenIntent: Boolean = true,
        callStyleType: CallStyleType = CallStyleType.NONE,
    ) = CallNotification(
        packageName,
        key = "k1",
        category = category,
        title = "Ali",
        hasFullScreenIntent = hasFullScreenIntent,
        callStyleType = callStyleType,
    )

    private val ringingAli = WhatsAppCallSignal.Ringing("wa:k1", CallerKeys.fromWhatsAppTitle("Ali"))
    private val notRinging = WhatsAppCallSignal.NotRinging("wa:k1")

    @Test
    fun incoming_whatsapp_call_is_ringing() {
        val signal = WhatsAppCallDetector.classify(notification())

        assertEquals(ringingAli, signal)
    }

    @Test
    fun whatsapp_business_call_is_ringing() {
        val signal = WhatsAppCallDetector.classify(notification(packageName = "com.whatsapp.w4b"))

        assertEquals(ringingAli, signal)
    }

    @Test
    fun whatsapp_non_call_post_stops_matching_call() {
        val signal = WhatsAppCallDetector.classify(notification(category = "missed_call"))

        assertEquals(notRinging, signal)
    }

    @Test
    fun other_app_call_is_unrelated() {
        val signal = WhatsAppCallDetector.classify(notification(packageName = "org.telegram.messenger"))

        assertEquals(WhatsAppCallSignal.Unrelated, signal)
    }

    @Test
    fun incoming_call_without_full_screen_intent_still_rings() {
        val signal = WhatsAppCallDetector.classify(
            notification(hasFullScreenIntent = false, callStyleType = CallStyleType.INCOMING),
        )

        assertEquals(ringingAli, signal)
    }

    @Test
    fun incoming_call_with_full_screen_intent_rings() {
        val signal = WhatsAppCallDetector.classify(
            notification(hasFullScreenIntent = true, callStyleType = CallStyleType.INCOMING),
        )

        assertEquals(ringingAli, signal)
    }

    @Test
    fun ongoing_call_does_not_ring() {
        val signal = WhatsAppCallDetector.classify(
            notification(hasFullScreenIntent = true, callStyleType = CallStyleType.ONGOING),
        )

        assertEquals(notRinging, signal)
    }

    @Test
    fun screening_call_does_not_ring() {
        val signal = WhatsAppCallDetector.classify(
            notification(hasFullScreenIntent = true, callStyleType = CallStyleType.SCREENING),
        )

        assertEquals(notRinging, signal)
    }

    @Test
    fun call_without_call_type_rings_only_with_full_screen_intent() {
        val signal = WhatsAppCallDetector.classify(
            notification(hasFullScreenIntent = true, callStyleType = CallStyleType.NONE),
        )

        assertEquals(ringingAli, signal)
    }

    @Test
    fun call_without_call_type_and_full_screen_intent_does_not_ring() {
        val signal = WhatsAppCallDetector.classify(
            notification(hasFullScreenIntent = false, callStyleType = CallStyleType.NONE),
        )

        assertEquals(notRinging, signal)
    }

    @Test
    fun non_call_category_with_incoming_type_does_not_ring() {
        val signal = WhatsAppCallDetector.classify(
            notification(category = "msg", callStyleType = CallStyleType.INCOMING),
        )

        assertEquals(notRinging, signal)
    }

    @Test
    fun raw_call_type_1_maps_to_incoming() {
        assertEquals(CallStyleType.INCOMING, WhatsAppCallDetector.callStyleTypeFor(1))
    }

    @Test
    fun raw_call_type_2_maps_to_ongoing() {
        assertEquals(CallStyleType.ONGOING, WhatsAppCallDetector.callStyleTypeFor(2))
    }

    @Test
    fun raw_call_type_3_maps_to_screening() {
        assertEquals(CallStyleType.SCREENING, WhatsAppCallDetector.callStyleTypeFor(3))
    }

    @Test
    fun absent_raw_call_type_maps_to_none() {
        assertEquals(CallStyleType.NONE, WhatsAppCallDetector.callStyleTypeFor(null))
    }

    @Test
    fun unknown_raw_call_type_maps_to_none() {
        assertEquals(CallStyleType.NONE, WhatsAppCallDetector.callStyleTypeFor(99))
    }
}
