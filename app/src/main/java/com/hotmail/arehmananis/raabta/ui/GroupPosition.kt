package com.hotmail.arehmananis.raabta.ui

enum class GroupPosition { ONLY, FIRST, MIDDLE, LAST }

fun groupPosition(index: Int, count: Int): GroupPosition {
    require(index in 0 until count) { "index $index is outside 0 until $count" }
    return when {
        count == 1 -> GroupPosition.ONLY
        index == 0 -> GroupPosition.FIRST
        index == count - 1 -> GroupPosition.LAST
        else -> GroupPosition.MIDDLE
    }
}
