package com.hotmail.arehmananis.raabta.ui.setup

import com.hotmail.arehmananis.raabta.system.Disclosure
import kotlin.test.assertEquals
import kotlin.test.assertNull
import org.junit.Test

class DisclosureGateTest {

    private val disclosure = Disclosure("Contacts", "Raabta reads names and numbers.")
    private var grantCount = 0
    private val grant = { grantCount++; Unit }
    private val gate = DisclosureGate()

    @Test
    fun requesting_shows_the_disclosure_without_granting() {
        gate.request(disclosure, grant)

        assertEquals(disclosure, gate.pending.value)
        assertEquals(0, grantCount)
    }

    @Test
    fun accepting_runs_the_grant_once() {
        gate.request(disclosure, grant)

        gate.accept()
        gate.accept()

        assertEquals(1, grantCount)
    }

    @Test
    fun accepting_clears_the_disclosure() {
        gate.request(disclosure, grant)

        gate.accept()

        assertNull(gate.pending.value)
    }

    @Test
    fun declining_does_not_grant() {
        gate.request(disclosure, grant)

        gate.decline()

        assertEquals(0, grantCount)
    }

    @Test
    fun declining_clears_the_disclosure() {
        gate.request(disclosure, grant)

        gate.decline()

        assertNull(gate.pending.value)
    }

    @Test
    fun accepting_after_declining_does_not_grant() {
        gate.request(disclosure, grant)
        gate.decline()

        gate.accept()

        assertEquals(0, grantCount)
    }

    @Test
    fun requestOrRun_grants_immediately_when_there_is_nothing_to_disclose() {
        gate.requestOrRun(null, grant)

        assertEquals(1, grantCount)
    }

    @Test
    fun requestOrRun_holds_the_grant_when_there_is_a_disclosure() {
        gate.requestOrRun(disclosure, grant)

        assertEquals(0, grantCount)
        assertEquals(disclosure, gate.pending.value)
    }
}
