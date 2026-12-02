package com.hotmail.arehmananis.raabta.widget

import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp

enum class WidgetLayout { SMALL, MEDIUM, TALL }

object WidgetSizes {
    val SMALL = DpSize(110.dp, 40.dp)
    val MEDIUM = DpSize(250.dp, 40.dp)
    val TALL = DpSize(250.dp, 140.dp)

    val all: Set<DpSize> = setOf(SMALL, MEDIUM, TALL)
}

fun widgetLayoutFor(size: DpSize): WidgetLayout {
    if (size.width >= WidgetSizes.TALL.width && size.height >= WidgetSizes.TALL.height) return WidgetLayout.TALL
    if (size.width >= WidgetSizes.MEDIUM.width) return WidgetLayout.MEDIUM
    return WidgetLayout.SMALL
}
