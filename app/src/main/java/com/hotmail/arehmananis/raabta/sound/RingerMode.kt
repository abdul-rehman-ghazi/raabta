package com.hotmail.arehmananis.raabta.sound

import kotlinx.serialization.Serializable

@Serializable
enum class RingerMode(private val loudness: Int) {
    NORMAL(2),
    VIBRATE(1),
    SILENT(0);

    val isSilent: Boolean get() = this != NORMAL

    fun isQuieterThan(other: RingerMode): Boolean = loudness < other.loudness
}
