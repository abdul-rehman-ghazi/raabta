package com.hotmail.arehmananis.raabta.sound

import java.time.LocalDate
import java.time.LocalDateTime

/** 2026-11-30 is a Monday; these build times in that fixed week. */
private val MONDAY = LocalDate.of(2026, 11, 30)

fun mon(hour: Int, minute: Int): LocalDateTime = MONDAY.atTime(hour, minute)

fun tue(hour: Int, minute: Int): LocalDateTime = MONDAY.plusDays(1).atTime(hour, minute)
