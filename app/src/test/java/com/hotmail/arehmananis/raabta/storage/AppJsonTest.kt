package com.hotmail.arehmananis.raabta.storage

import com.hotmail.arehmananis.raabta.calls.ChosenContact
import com.hotmail.arehmananis.raabta.namaz.ExpectedChange
import com.hotmail.arehmananis.raabta.namaz.NamazKind
import com.hotmail.arehmananis.raabta.namaz.NamazSession
import com.hotmail.arehmananis.raabta.namaz.NamazStatus
import com.hotmail.arehmananis.raabta.namaz.ObservationRef
import com.hotmail.arehmananis.raabta.namaz.SessionPrayer
import com.hotmail.arehmananis.raabta.namaz.SlotKey
import com.hotmail.arehmananis.raabta.prayer.LocationSetting
import com.hotmail.arehmananis.raabta.prayer.PrayerLocation
import com.hotmail.arehmananis.raabta.prayer.PrayerSettings
import com.hotmail.arehmananis.raabta.sound.RingerMode
import java.time.Instant
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes
import org.junit.Test

class AppJsonTest {

    @Test
    fun settings_survive_round_trip() {
        val original = AppSettings(
            chosenContacts = listOf(ChosenContact("Ali", listOf("03001234567"))),
            reminderDelay = ReminderDelay.Off,
            prayer = PrayerSettings(location = LocationSetting.Chosen(PrayerLocation("Karachi, Pakistan", 24.86, 67.0))),
            unmuteTimes = mapOf(NamazKind.ASR to 25.minutes, NamazKind.FAJR to 20.minutes),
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
            prayer = SessionPrayer.Known(NamazKind.ASR),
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

    @Test
    fun unmute_minutes_encode_as_plain_seconds() {
        val json = AppJson.encodeSettings(AppSettings(unmuteTimes = mapOf(NamazKind.ASR to 25.minutes)))

        assertTrue("\"unmuteTimes\":{\"ASR\":1500}" in json, json)
    }

    @Test
    fun legacy_unmute_minutes_decode_to_the_weekday_value() {
        val decoded = AppJson.decodeSettingsOrDefault(LEGACY_SETTINGS)

        assertEquals(mapOf(NamazKind.ASR to 25.minutes, NamazKind.ISHA to 30.minutes), decoded.unmuteTimes)
    }

    @Test
    fun legacy_unmute_minutes_without_a_weekday_value_fall_back_to_defaults() {
        val damaged = """{"unmuteTimes":{"ASR":{"weekend":2400}}}"""

        assertEquals(AppSettings(), AppJson.decodeSettingsOrDefault(damaged))
    }

    @Test
    fun legacy_settings_keep_the_chosen_contacts() {
        val decoded = AppJson.decodeSettingsOrDefault(LEGACY_SETTINGS)

        assertEquals(listOf(ChosenContact("Ali", listOf("03001234567"))), decoded.chosenContacts)
    }

    @Test
    fun legacy_running_namaz_session_with_a_day_type_still_decodes() {
        val endsAt = Instant.parse("2026-11-30T11:10:00Z")
        val legacy = """
            {"namaz":{"type":"namaz.active","session":{
              "prayer":{"type":"session.known","kind":"ASR","dayType":"WEEKEND"},
              "restoreTo":"VIBRATE","endsAt":${endsAt.toEpochMilli()},
              "observation":{"type":"observation.recorded","id":7}}}}
        """.trimIndent()

        val decoded = AppJson.decodeRuntimeOrDefault(legacy)

        val expected = NamazSession(SessionPrayer.Known(NamazKind.ASR), RingerMode.VIBRATE, endsAt, ObservationRef.Recorded(7))
        assertEquals(NamazStatus.Active(expected), decoded.namaz)
    }

    @Test
    fun legacy_announced_slots_for_both_day_types_collapse_into_one() {
        val legacy = """{"announcedSlots":[{"kind":"ASR","dayType":"WEEKDAY"},{"kind":"ASR","dayType":"WEEKEND"}]}"""

        val decoded = AppJson.decodeRuntimeOrDefault(legacy)

        assertEquals(setOf(SlotKey(NamazKind.ASR)), decoded.announcedSlots)
    }

    private companion object {
        const val LEGACY_SETTINGS = """
            {"setupCompleted":true,
             "unmuteTimes":{"ASR":{"weekday":1500,"weekend":2400},"ISHA":{"weekday":1800,"weekend":1800}},
             "chosenContacts":[{"displayName":"Ali","numbers":["03001234567"]}]}
        """
    }
}
