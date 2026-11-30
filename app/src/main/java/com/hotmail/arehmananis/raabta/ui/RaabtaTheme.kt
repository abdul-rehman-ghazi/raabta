package com.hotmail.arehmananis.raabta.ui

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

private val RaabtaGreen = Color(0xFF0E4D3C)
private val RaabtaGreenDark = Color(0xFF08261E)
private val RaabtaGold = Color(0xFFD4A73A)

private val BrandLight = lightColorScheme(
    primary = RaabtaGreen,
    onPrimary = Color.White,
    secondary = RaabtaGold,
    onSecondary = Color(0xFF231A00),
)

private val BrandDark = darkColorScheme(
    primary = Color(0xFF8FD3B8),
    onPrimary = RaabtaGreenDark,
    secondary = RaabtaGold,
    onSecondary = Color(0xFF231A00),
)

@Composable
fun RaabtaTheme(content: @Composable () -> Unit) {
    val dark = isSystemInDarkTheme()
    val colors = when {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && dark -> dynamicDarkColorScheme(LocalContext.current)
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> dynamicLightColorScheme(LocalContext.current)
        dark -> BrandDark
        else -> BrandLight
    }
    MaterialTheme(colorScheme = colors, content = content)
}
