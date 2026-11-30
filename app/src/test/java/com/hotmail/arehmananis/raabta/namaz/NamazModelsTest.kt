package com.hotmail.arehmananis.raabta.namaz

import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes
import org.junit.Test

class NamazModelsTest {

    @Test
    fun male_defaults_match_spec() {
        val weekdayMinutes = defaultUnmuteTimes(Profile.MALE).mapValues { it.value.weekday.inWholeMinutes }

        val expected = mapOf(
            NamazKind.FAJR to 20L, NamazKind.DHUHR to 25L, NamazKind.JUMUAH to 50L, NamazKind.ASR to 20L,
            NamazKind.MAGHRIB to 15L, NamazKind.ISHA to 25L, NamazKind.RAMADAN_ISHA to 90L,
        )
        assertEquals(expected, weekdayMinutes)
    }

    @Test
    fun female_defaults_match_spec() {
        val weekendMinutes = defaultUnmuteTimes(Profile.FEMALE).mapValues { it.value.weekend.inWholeMinutes }

        val expected = mapOf(
            NamazKind.FAJR to 15L, NamazKind.DHUHR to 15L, NamazKind.ASR to 15L,
            NamazKind.MAGHRIB to 15L, NamazKind.ISHA to 15L, NamazKind.RAMADAN_ISHA to 60L,
        )
        assertEquals(expected, weekendMinutes)
    }

    @Test
    fun female_has_no_jumuah() {
        assertFalse(NamazKind.JUMUAH in defaultUnmuteTimes(Profile.FEMALE))
    }

    @Test
    fun unmute_minutes_pick_day_type() {
        val minutes = UnmuteMinutes(weekday = 20.minutes, weekend = 30.minutes)

        assertEquals(30.minutes, minutes.forDay(DayType.WEEKEND))
    }

    @Test
    fun slot_indices_number_every_slot_once_from_zero() {
        val slots = NamazKind.entries.flatMap { kind -> DayType.entries.map { SlotKey(kind, it) } }

        val indices = slots.map(SlotKey::index).sorted()

        assertEquals(slots.indices.toList(), indices)
    }

    @Test
    fun female_profile_recognises_no_namaz_from_silence() {
        assertFalse(Profile.FEMALE.recognisesNamazFromSilence())
    }

    @Test
    fun male_profile_recognises_namaz_from_silence() {
        assertTrue(Profile.MALE.recognisesNamazFromSilence())
    }

    @Test
    fun only_male_needs_prayer_location() {
        assertEquals(listOf(Profile.MALE), Profile.entries.filter { it.needsPrayerLocation() })
    }

    @Test
    fun male_button_fallback_is_20_minutes() {
        assertEquals(20.minutes, Profile.MALE.buttonFallback())
    }

    @Test
    fun female_button_fallback_is_15_minutes() {
        assertEquals(15.minutes, Profile.FEMALE.buttonFallback())
    }
}
