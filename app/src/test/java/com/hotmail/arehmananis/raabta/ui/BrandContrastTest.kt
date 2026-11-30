package com.hotmail.arehmananis.raabta.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import org.junit.Test
import kotlin.test.assertTrue

private const val AA_NORMAL_TEXT_RATIO = 4.5f

private fun contrastRatio(foreground: Color, background: Color): Float {
    val lighter = maxOf(foreground.luminance(), background.luminance())
    val darker = minOf(foreground.luminance(), background.luminance())
    return (lighter + 0.05f) / (darker + 0.05f)
}

class BrandContrastTest {
    @Test
    fun namaz_header_gold_meets_aa_on_light_brand_green() {
        val ratio = contrastRatio(GoldTextOnBrandGreen, BrandLight.primary)

        assertTrue(ratio >= AA_NORMAL_TEXT_RATIO, "contrast was $ratio")
    }

    @Test
    fun brand_secondary_gold_misses_aa_on_light_brand_green() {
        val ratio = contrastRatio(BrandLight.secondary, BrandLight.primary)

        assertTrue(ratio < AA_NORMAL_TEXT_RATIO, "contrast was $ratio")
    }
}
