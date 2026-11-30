package com.hotmail.arehmananis.raabta.sound

import java.time.LocalDateTime

enum class SoundState { NAMAZ, NORMAL, SLEEP, USER_SILENT }

data class SoundInputs(val ringerMode: RingerMode, val namazActive: Boolean, val sleep: SleepSchedule)

fun resolveSoundState(inputs: SoundInputs, at: LocalDateTime): SoundState {
    if (inputs.namazActive) return SoundState.NAMAZ
    if (inputs.ringerMode == RingerMode.NORMAL) return SoundState.NORMAL
    if (inputs.sleep.isActiveAt(at)) return SoundState.SLEEP
    return SoundState.USER_SILENT
}
