package com.hotmail.arehmananis.raabta.calls

import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import org.junit.Test

class CallerKeysTest {

    @Test
    fun local_and_international_numbers_give_same_key() {
        val international = CallerKeys.fromNumber("+92 300 1234567")

        val local = CallerKeys.fromNumber("0300-1234567")

        assertEquals(international, local)
    }

    @Test
    fun names_ignore_case_and_extra_spaces() {
        val messy = CallerKeys.fromName("  Ali   Khan ")

        val clean = CallerKeys.fromName("ali khan")

        assertEquals(messy, clean)
    }

    @Test
    fun number_without_enough_digits_is_rejected() {
        assertFailsWith<IllegalArgumentException> { CallerKeys.fromNumber("Private") }
    }

    @Test
    fun whatsapp_title_with_digits_becomes_number_key() {
        val caller = CallerKeys.fromWhatsAppTitle("+92 300 1234567")

        assertEquals(setOf(CallerKeys.fromNumber("03001234567")), caller.keys)
    }

    @Test
    fun whatsapp_title_with_letters_becomes_name_key() {
        val caller = CallerKeys.fromWhatsAppTitle("Ali Khan")

        assertEquals(setOf(CallerKeys.fromName("Ali Khan")), caller.keys)
    }

    @Test
    fun network_caller_matches_whatsapp_caller_by_contact_name() {
        val networkCaller = CallerKeys.networkCaller("03001234567", listOf("Ali Khan"))

        val matches = networkCaller.matches(CallerKeys.fromWhatsAppTitle("Ali Khan"))

        assertTrue(matches)
    }

    @Test
    fun private_number_gives_unknown_caller() {
        val caller = CallerKeys.networkCaller("", emptyList())

        assertEquals(CallerIdentity.UNKNOWN, caller)
    }

    @Test
    fun unknown_caller_never_matches() {
        assertFalse(CallerIdentity.UNKNOWN.matches(CallerIdentity.UNKNOWN))
    }
}
