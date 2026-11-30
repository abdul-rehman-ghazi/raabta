package com.hotmail.arehmananis.raabta.calls

import kotlin.test.assertEquals
import org.junit.Test

class ChosenContactTest {

    private val ammiMobile = ChosenContact("Ammi", listOf("+92 300 1234567"))

    @Test
    fun adding_same_name_with_other_numbers_keeps_both() {
        val ammiLandline = ChosenContact("Ammi", listOf("042 35761234"))

        val contacts = listOf(ammiMobile).withAdded(ammiLandline)

        assertEquals(listOf(ammiMobile, ammiLandline), contacts)
    }

    @Test
    fun adding_contact_sharing_a_number_replaces_it() {
        val renamed = ChosenContact("Mother", listOf("0300-1234567"))

        val contacts = listOf(ammiMobile).withAdded(renamed)

        assertEquals(listOf(renamed), contacts)
    }

    @Test
    fun adding_the_same_numberless_contact_twice_keeps_one() {
        val nameOnly = ChosenContact("Boss", emptyList())

        val contacts = listOf(nameOnly).withAdded(nameOnly)

        assertEquals(listOf(nameOnly), contacts)
    }
}
