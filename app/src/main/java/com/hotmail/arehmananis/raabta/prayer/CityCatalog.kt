package com.hotmail.arehmananis.raabta.prayer

/** A bundled city list so prayer times work without granting location access. */
object CityCatalog {

    fun parse(csv: String): List<PrayerLocation> =
        csv.lineSequence()
            .drop(1)
            .map(String::trim)
            .filter(String::isNotEmpty)
            .map { it.split(",") }
            .map { (name, country, latitude, longitude) ->
                PrayerLocation("$name, $country", latitude.toDouble(), longitude.toDouble())
            }
            .toList()

    fun search(cities: List<PrayerLocation>, query: String): List<PrayerLocation> =
        cities.filter { it.label.contains(query.trim(), ignoreCase = true) }
}
