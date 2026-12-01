package com.hotmail.arehmananis.raabta.system

import com.hotmail.arehmananis.raabta.namaz.Profile
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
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
    fun notice_names_notification_access_when_listener_is_off() {
        val granted = SetupItem.entries.toSet() - SetupItem.NOTIFICATION_ACCESS

        assertEquals("Calls won't ring through · Notification access is off", ringThroughNotice(granted))
    }

    @Test
    fun notice_says_whatsapp_still_rings_when_only_caller_id_is_missing() {
        val granted = SetupItem.entries.toSet() - SetupItem.CALLER_ID

        assertEquals("Phone calls won't ring through · WhatsApp still does", ringThroughNotice(granted))
    }

    @Test
    fun notice_names_saved_contacts_when_only_contacts_is_missing() {
        val granted = SetupItem.entries.toSet() - SetupItem.CONTACTS

        assertEquals("Saved contacts' phone calls won't ring through · WhatsApp still does", ringThroughNotice(granted))
    }

    @Test
    fun no_notice_when_everything_is_granted() {
        assertNull(ringThroughNotice(SetupItem.entries.toSet()))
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
