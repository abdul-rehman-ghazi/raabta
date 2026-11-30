package com.hotmail.arehmananis.raabta.storage

import com.hotmail.arehmananis.raabta.calls.ChosenContact
import com.hotmail.arehmananis.raabta.namaz.DayType
import com.hotmail.arehmananis.raabta.namaz.ExpectedChange
import com.hotmail.arehmananis.raabta.namaz.NamazKind
import com.hotmail.arehmananis.raabta.namaz.NamazSession
import com.hotmail.arehmananis.raabta.namaz.NamazStatus
import com.hotmail.arehmananis.raabta.namaz.ObservationRef
import com.hotmail.arehmananis.raabta.namaz.SessionPrayer
import com.hotmail.arehmananis.raabta.prayer.LocationSetting
import com.hotmail.arehmananis.raabta.prayer.PrayerLocation
import com.hotmail.arehmananis.raabta.prayer.PrayerSettings
import com.hotmail.arehmananis.raabta.sound.RingerMode
import java.time.DayOfWeek
import java.time.Instant
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import org.junit.Test

class AppJsonTest {

    @Test
    fun settings_survive_round_trip() {
        val original = AppSettings(
            chosenContacts = listOf(ChosenContact("Ali", listOf("03001234567"))),
            reminderDelay = ReminderDelay.Off,
            prayer = PrayerSettings(location = LocationSetting.Chosen(PrayerLocation("Karachi, Pakistan", 24.86, 67.0))),
            weekendDays = setOf(DayOfWeek.FRIDAY),
        )

        val decoded = AppJson.decodeSettingsOrDefault(AppJson.encodeSettings(original))

        assertEquals(original, decoded)
    }

    @Test
    fun corrupt_settings_fall_back_to_defaults() {
        assertEquals(AppSettings(), AppJson.decodeSettingsOrDefault("not json"))
    }

    @Test
    fun runtime_state_survives_round_trip() {
        val session = NamazSession(
            prayer = SessionPrayer.Known(NamazKind.ASR, DayType.WEEKDAY),
            restoreTo = RingerMode.VIBRATE,
            endsAt = Instant.parse("2026-11-30T11:10:00Z"),
            observation = ObservationRef.Recorded(7),
        )
        val original = RuntimeState(
            namaz = NamazStatus.Active(session),
            expected = ExpectedChange.Pending(RingerMode.SILENT, Instant.parse("2026-11-30T10:50:00Z")),
        )

        val decoded = AppJson.decodeRuntimeOrDefault(AppJson.encodeRuntime(original))

        assertEquals(original, decoded)
    }

    @Test
    fun runtime_json_uses_stable_type_names() {
        val json = AppJson.encodeRuntime(RuntimeState())

        assertTrue("\"type\":\"namaz.inactive\"" in json, json)
    }

    @Test
    fun bad_time_falls_back_to_defaults() {
        assertEquals(AppSettings(), AppJson.decodeSettingsOrDefault("""{"sleep":{"start":"25:99"}}"""))
    }
}
