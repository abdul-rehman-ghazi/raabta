package com.hotmail.arehmananis.raabta.calls

import kotlin.test.assertFalse
import kotlin.test.assertTrue
import org.junit.Test

class PhoneRingReadinessTest {

    @Test
    fun rings_when_listener_connected_and_phone_state_granted() {
        val readiness = PhoneRingReadiness(listenerConnected = true, phoneStateGranted = true)

        assertTrue(readiness.canRing())
    }

    @Test
    fun does_not_ring_without_phone_state() {
        val readiness = PhoneRingReadiness(listenerConnected = true, phoneStateGranted = false)

        assertFalse(readiness.canRing())
    }

    @Test
    fun does_not_ring_without_listener() {
        val readiness = PhoneRingReadiness(listenerConnected = false, phoneStateGranted = true)

        assertFalse(readiness.canRing())
    }
}
