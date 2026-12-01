package com.hotmail.arehmananis.raabta.system

import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import org.junit.Test

class DisclosuresTest {

    private val sensitiveItems =
        listOf(SetupItem.NOTIFICATION_ACCESS, SetupItem.CALLER_ID, SetupItem.CONTACTS, SetupItem.LOCATION)

    @Test
    fun sensitive_items_have_a_disclosure() {
        sensitiveItems.forEach { assertNotNull(disclosureFor(it), "no disclosure for $it") }
    }

    @Test
    fun other_items_have_none() {
        val others = SetupItem.entries - sensitiveItems.toSet()

        others.forEach { assertNull(disclosureFor(it), "unexpected disclosure for $it") }
    }

    @Test
    fun caller_id_disclosure_names_the_trade_off() {
        val body = disclosureFor(SetupItem.CALLER_ID)!!.body

        assertTrue("Truecaller" in body)
        assertTrue("WhatsApp ring-through" in body)
    }

    @Test
    fun notification_disclosure_says_caller_names_are_kept_for_15_minutes() {
        val body = disclosureFor(SetupItem.NOTIFICATION_ACCESS)!!.body

        assertTrue("15 minutes" in body)
    }

    @Test
    fun location_disclosure_says_the_position_is_saved() {
        val body = disclosureFor(SetupItem.LOCATION)!!.body

        assertTrue("position is saved" in body)
    }

    @Test
    fun contacts_disclosure_says_chosen_people_are_saved() {
        val body = disclosureFor(SetupItem.CONTACTS)!!.body

        assertTrue("Only the people you choose are saved" in body)
    }

    @Test
    fun disclosure_titles_name_the_data() {
        val titles = sensitiveItems.map { disclosureFor(it)!!.title }

        assertEquals(listOf("Notification access", "Caller ID & spam app", "Contacts", "Location"), titles)
    }
}
