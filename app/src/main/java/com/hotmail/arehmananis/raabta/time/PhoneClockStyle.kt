package com.hotmail.arehmananis.raabta.time

import android.content.Context
import android.text.format.DateFormat
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext

fun Context.clockStyle(): ClockStyle =
    if (DateFormat.is24HourFormat(this)) ClockStyle.TWENTY_FOUR_HOUR else ClockStyle.TWELVE_HOUR

@Composable
fun currentClockStyle(): ClockStyle = LocalContext.current.clockStyle()
