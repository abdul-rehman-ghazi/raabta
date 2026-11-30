package com.hotmail.arehmananis.raabta.sound

interface RingerControl {
    fun currentMode(): RingerMode
    fun setMode(mode: RingerMode)
}
