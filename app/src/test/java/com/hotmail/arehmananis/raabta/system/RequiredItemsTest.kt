package com.hotmail.arehmananis.raabta.system

import com.hotmail.arehmananis.raabta.namaz.Profile
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import org.junit.Test

class RequiredItemsTest {

    private val everythingButLocation = SetupItem.entries.toSet() - SetupItem.LOCATION

    @Test
    fun missing_items_keep_setup_order() {
        val granted = setOf(SetupItem.DND_ACCESS, SetupItem.CONTACTS, SetupItem.BATTERY)

        val missing = requiredItems(granted, Profile.MALE)

        assertEquals(
            listOf(
                SetupItem.NOTIFICATION_ACCESS, SetupItem.PHONE_AND_CALL_LOG, SetupItem.NOTIFICATIONS,
                SetupItem.EXACT_ALARMS, SetupItem.LOCATION,
            ),
            missing,
        )
    }

    @Test
    fun all_granted_needs_nothing() {
        assertEquals(emptyList(), requiredItems(SetupItem.entries.toSet(), Profile.MALE))
    }

    @Test
    fun female_without_location_has_no_required_location() {
        val missing = requiredItems(everythingButLocation, Profile.FEMALE)

        assertEquals(emptyList(), missing)
    }

    @Test
    fun female_without_location_lists_location_as_optional() {
        val optional = optionalItems(everythingButLocation, Profile.FEMALE)

        assertEquals(listOf(SetupItem.LOCATION), optional)
    }

    @Test
    fun male_without_location_requires_location() {
        val missing = requiredItems(everythingButLocation, Profile.MALE)

        assertEquals(listOf(SetupItem.LOCATION), missing)
    }

    @Test
    fun male_has_no_optional_items() {
        val optional = optionalItems(emptySet(), Profile.MALE)

        assertTrue(optional.isEmpty())
    }

    @Test
    fun female_with_location_has_no_optional_items() {
        val optional = optionalItems(SetupItem.entries.toSet(), Profile.FEMALE)

        assertTrue(optional.isEmpty())
    }

    @Test
    fun female_still_requires_every_other_missing_item() {
        val missing = requiredItems(emptySet(), Profile.FEMALE)

        assertEquals(SetupItem.entries - SetupItem.LOCATION, missing)
    }
}
