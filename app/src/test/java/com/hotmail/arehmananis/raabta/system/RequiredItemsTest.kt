package com.hotmail.arehmananis.raabta.system

import kotlin.test.assertEquals
import org.junit.Test

class RequiredItemsTest {

    @Test
    fun missing_items_keep_setup_order() {
        val granted = setOf(SetupItem.DND_ACCESS, SetupItem.CONTACTS, SetupItem.BATTERY)

        val missing = requiredItems(granted)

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
        assertEquals(emptyList(), requiredItems(SetupItem.entries.toSet()))
    }
}
