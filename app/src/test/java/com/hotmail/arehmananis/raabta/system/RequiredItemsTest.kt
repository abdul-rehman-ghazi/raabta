package com.hotmail.arehmananis.raabta.system

import com.hotmail.arehmananis.raabta.namaz.Profile
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import org.junit.Test

class RequiredItemsTest {

    private val everythingButLocation = SetupItem.entries.toSet() - SetupItem.LOCATION

    @Test
    fun missing_items_keep_setup_order() {
        val granted = setOf(SetupItem.DND_ACCESS, SetupItem.CONTACTS, SetupItem.BATTERY)

        val missing = requiredItems(granted, Profile.MALE)

        assertEquals(
            listOf(SetupItem.NOTIFICATION_ACCESS, SetupItem.NOTIFICATIONS, SetupItem.EXACT_ALARMS, SetupItem.LOCATION),
            missing,
        )
    }

    @Test
    fun caller_id_is_never_required() {
        val missing = requiredItems(emptySet(), Profile.MALE)

        assertFalse(SetupItem.CALLER_ID in missing)
    }

    @Test
    fun contacts_is_never_required() {
        val missing = requiredItems(emptySet(), Profile.MALE)

        assertFalse(SetupItem.CONTACTS in missing)
    }

    @Test
    fun caller_id_and_contacts_are_listed_as_optional_when_missing() {
        val optional = optionalItems(emptySet(), Profile.MALE)

        assertEquals(listOf(SetupItem.CALLER_ID, SetupItem.CONTACTS), optional)
    }

    @Test
    fun exact_alarms_stay_required() {
        val missing = requiredItems(emptySet(), Profile.FEMALE)

        assertTrue(SetupItem.EXACT_ALARMS in missing)
    }

    @Test
    fun phone_calls_ring_through_needs_caller_id_contacts_and_notification_access() {
        val granted = setOf(SetupItem.CALLER_ID, SetupItem.CONTACTS, SetupItem.NOTIFICATION_ACCESS)

        assertTrue(phoneCallsRingThrough(granted))
    }

    @Test
    fun phone_calls_do_not_ring_through_without_contacts() {
        val granted = setOf(SetupItem.CALLER_ID, SetupItem.NOTIFICATION_ACCESS)

        assertFalse(phoneCallsRingThrough(granted))
    }

    @Test
    fun phone_calls_do_not_ring_through_without_caller_id() {
        val granted = setOf(SetupItem.CONTACTS, SetupItem.NOTIFICATION_ACCESS)

        assertFalse(phoneCallsRingThrough(granted))
    }

    @Test
    fun phone_calls_do_not_ring_through_without_notification_access() {
        val granted = setOf(SetupItem.CALLER_ID, SetupItem.CONTACTS)

        assertFalse(phoneCallsRingThrough(granted))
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
    fun male_with_everything_granted_has_no_optional_items() {
        val optional = optionalItems(SetupItem.entries.toSet(), Profile.MALE)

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

        assertEquals(SetupItem.entries - SetupItem.LOCATION - SetupItem.CALLER_ID - SetupItem.CONTACTS, missing)
    }
}
