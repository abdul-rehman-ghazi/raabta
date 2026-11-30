package com.hotmail.arehmananis.raabta.ui.setup

import com.hotmail.arehmananis.raabta.system.SetupItem
import kotlin.test.assertEquals
import org.junit.Test

class AllSetMessageTest {

    @Test
    fun nothing_listed_says_everything_is_set() {
        assertEquals("Everything is set.", allSetMessage(optional = emptyList()))
    }

    @Test
    fun optional_item_listed_says_only_required_items_are_set() {
        assertEquals("All required items are set.", allSetMessage(optional = listOf(SetupItem.LOCATION)))
    }
}
