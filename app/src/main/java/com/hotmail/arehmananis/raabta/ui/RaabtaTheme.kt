package com.hotmail.arehmananis.raabta.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// Gold `secondary` on brand green is ~4.4:1; this lighter gold reaches ~6:1 for small text on `primary` in light theme.
internal val GoldTextOnBrandGreen = Color(0xFFF2C75C)

internal val BrandLight = lightColorScheme(
    primary = Color(0xFF0E4D3C),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFDCEFE5),
    onPrimaryContainer = Color(0xFF0E4D3C),
    secondary = Color(0xFFD4A73A),
    onSecondary = Color(0xFF231A00),
    secondaryContainer = Color(0xFFFCE9B5),
    onSecondaryContainer = Color(0xFF3A2C00),
    tertiary = Color(0xFF2F6B58),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFB8EBD5),
    onTertiaryContainer = Color(0xFF002117),
    background = Color(0xFFF4F7F4),
    surface = Color(0xFFF4F7F4),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFEEF3EF),
    surfaceContainer = Color(0xFFE6ECE8),
    surfaceContainerHigh = Color(0xFFE0E7E2),
    surfaceContainerHighest = Color(0xFFDAE1DC),
    surfaceVariant = Color(0xFFDCE5DF),
    onSurface = Color(0xFF191C1A),
    onSurfaceVariant = Color(0xFF404944),
    outline = Color(0xFF707973),
    outlineVariant = Color(0xFFBFC9C2),
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),
)

private val BrandDark = darkColorScheme(
    primary = Color(0xFF8FD3B8),
    onPrimary = Color(0xFF003827),
    primaryContainer = Color(0xFF0E4D3C),
    onPrimaryContainer = Color(0xFFFFFFFF),
    secondary = Color(0xFFF2C75C),
    onSecondary = Color(0xFF3A2C00),
    secondaryContainer = Color(0xFF574500),
    onSecondaryContainer = Color(0xFFFCE9B5),
    tertiary = Color(0xFF9FD3C0),
    onTertiary = Color(0xFF00382A),
    tertiaryContainer = Color(0xFF1F5141),
    onTertiaryContainer = Color(0xFFB8EBD5),
    background = Color(0xFF0F1512),
    surface = Color(0xFF0F1512),
    surfaceContainerLowest = Color(0xFF0A0F0D),
    surfaceContainerLow = Color(0xFF161C19),
    surfaceContainer = Color(0xFF1B221E),
    surfaceContainerHigh = Color(0xFF252C28),
    surfaceContainerHighest = Color(0xFF303733),
    surfaceVariant = Color(0xFF404944),
    onSurface = Color(0xFFDFE4DF),
    onSurfaceVariant = Color(0xFFBFC9C2),
    outline = Color(0xFF89938C),
    outlineVariant = Color(0xFF404944),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
)

@Composable
private fun brandColorScheme(): ColorScheme =
    if (isSystemInDarkTheme()) BrandDark else BrandLight

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun RaabtaTheme(content: @Composable () -> Unit) {
    MaterialExpressiveTheme(
        colorScheme = brandColorScheme(),
        motionScheme = MotionScheme.expressive(),
        content = content,
    )
}
