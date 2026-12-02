package com.hotmail.arehmananis.raabta.widget

import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import kotlin.test.assertEquals
import org.junit.Test

class WidgetLayoutTest {

    @Test
    fun two_by_one_gets_small() {
        val size = DpSize(130.dp, 60.dp)

        val layout = widgetLayoutFor(size)

        assertEquals(WidgetLayout.SMALL, layout)
    }

    @Test
    fun four_by_one_gets_medium() {
        val size = DpSize(276.dp, 60.dp)

        val layout = widgetLayoutFor(size)

        assertEquals(WidgetLayout.MEDIUM, layout)
    }

    @Test
    fun four_by_two_gets_tall() {
        val size = DpSize(276.dp, 160.dp)

        val layout = widgetLayoutFor(size)

        assertEquals(WidgetLayout.TALL, layout)
    }

    @Test
    fun just_under_tall_height_gets_medium() {
        val size = DpSize(276.dp, 139.dp)

        val layout = widgetLayoutFor(size)

        assertEquals(WidgetLayout.MEDIUM, layout)
    }

    @Test
    fun wide_one_row_gets_medium() {
        val size = DpSize(350.dp, 60.dp)

        val layout = widgetLayoutFor(size)

        assertEquals(WidgetLayout.MEDIUM, layout)
    }

    @Test
    fun narrow_but_tall_gets_small() {
        val size = DpSize(130.dp, 160.dp)

        val layout = widgetLayoutFor(size)

        assertEquals(WidgetLayout.SMALL, layout)
    }

    @Test
    fun smaller_than_small_still_gets_small() {
        val size = DpSize(80.dp, 30.dp)

        val layout = widgetLayoutFor(size)

        assertEquals(WidgetLayout.SMALL, layout)
    }

    @Test
    fun each_declared_size_maps_to_its_own_layout() {
        val declaredSizes = listOf(WidgetSizes.SMALL, WidgetSizes.MEDIUM, WidgetSizes.TALL)

        val layouts = declaredSizes.map(::widgetLayoutFor)

        assertEquals(listOf(WidgetLayout.SMALL, WidgetLayout.MEDIUM, WidgetLayout.TALL), layouts)
    }
}
