package com.hotmail.arehmananis.raabta.widget

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import androidx.glance.material3.ColorProviders

object WidgetColors {
    val green = Color(0xFF0E4D3C)
    val gold = Color(0xFFD4A73A)
    val lightGold = Color(0xFFF2C75C)
    val lightSurface = Color(0xFFF4F7F4)
    val darkSurface = Color(0xFF1B221E)
}

internal val RaabtaLightScheme = lightColorScheme(
    primary = WidgetColors.green,
    onPrimary = Color.White,
    surface = WidgetColors.lightSurface,
    onSurface = WidgetColors.darkSurface,
    background = WidgetColors.lightSurface,
    onBackground = WidgetColors.darkSurface,
)

internal val RaabtaDarkScheme = darkColorScheme(
    primary = WidgetColors.lightGold,
    onPrimary = WidgetColors.green,
    surface = WidgetColors.darkSurface,
    onSurface = WidgetColors.lightSurface,
    background = WidgetColors.darkSurface,
    onBackground = WidgetColors.lightSurface,
)

val RaabtaWidgetColors = ColorProviders(light = RaabtaLightScheme, dark = RaabtaDarkScheme)
