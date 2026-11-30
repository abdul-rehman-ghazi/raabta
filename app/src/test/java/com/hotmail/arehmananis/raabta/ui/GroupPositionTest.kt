package com.hotmail.arehmananis.raabta.ui

import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class GroupPositionTest {
    @Test
    fun single_item_is_only() {
        assertEquals(GroupPosition.ONLY, groupPosition(0, 1))
    }

    @Test
    fun first_of_many_is_first() {
        assertEquals(GroupPosition.FIRST, groupPosition(0, 4))
    }

    @Test
    fun inner_item_is_middle() {
        assertEquals(GroupPosition.MIDDLE, groupPosition(2, 4))
    }

    @Test
    fun last_of_many_is_last() {
        assertEquals(GroupPosition.LAST, groupPosition(3, 4))
    }

    @Test
    fun index_outside_count_is_rejected() {
        assertFailsWith<IllegalArgumentException> { groupPosition(4, 4) }
    }
}
