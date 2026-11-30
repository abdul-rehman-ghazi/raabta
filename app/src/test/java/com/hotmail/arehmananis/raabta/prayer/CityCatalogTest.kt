package com.hotmail.arehmananis.raabta.prayer

import kotlin.test.assertEquals
import org.junit.Test

class CityCatalogTest {

    private val csv = """
        name,country,latitude,longitude
        Karachi,Pakistan,24.8607,67.0011
        Lahore,Pakistan,31.5204,74.3587
    """.trimIndent()

    @Test
    fun parses_city_rows() {
        val cities = CityCatalog.parse(csv)

        assertEquals(PrayerLocation("Karachi, Pakistan", 24.8607, 67.0011), cities.first())
    }

    @Test
    fun search_ignores_case() {
        val cities = CityCatalog.parse(csv)

        assertEquals(listOf("Lahore, Pakistan"), CityCatalog.search(cities, "LAHO").map { it.label })
    }
}
