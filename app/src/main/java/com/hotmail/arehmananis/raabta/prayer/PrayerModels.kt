package com.hotmail.arehmananis.raabta.prayer

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class PrayerLocation(val label: String, val latitude: Double, val longitude: Double)

@Serializable
sealed interface LocationSetting {
    @Serializable @SerialName("location.not_set") data object NotSet : LocationSetting
    @Serializable @SerialName("location.chosen") data class Chosen(val location: PrayerLocation) : LocationSetting
}

enum class CalcMethod {
    KARACHI, MUSLIM_WORLD_LEAGUE, EGYPTIAN, UMM_AL_QURA, DUBAI, QATAR, KUWAIT,
    MOON_SIGHTING_COMMITTEE, NORTH_AMERICA, SINGAPORE,
}

enum class AsrMethod { HANAFI, SHAFI }

@Serializable
data class PrayerSettings(
    val location: LocationSetting = LocationSetting.NotSet,
    val method: CalcMethod = CalcMethod.KARACHI,
    val asr: AsrMethod = AsrMethod.HANAFI,
)
