package com.hotmail.arehmananis.raabta.namaz

import com.hotmail.arehmananis.raabta.sound.RingerMode
import java.time.ZoneOffset
import kotlin.test.assertEquals
import org.junit.Test

class NamazNoticeTextTest {

    private fun sessionRestoring(mode: RingerMode) =
        NamazSession(SessionPrayer.Known(NamazKind.ASR, DayType.WEEKDAY), mode, at("16:25"), ObservationRef.NotRecorded)

    @Test
    fun title_for_restore_to_normal_says_sound_back() {
        val title = NamazNoticeText.title(sessionRestoring(RingerMode.NORMAL), ZoneOffset.UTC)

        assertEquals("Asr · sound back at 16:25", title)
    }

    @Test
    fun title_for_restore_to_silent_says_calls_held() {
        val title = NamazNoticeText.title(sessionRestoring(RingerMode.SILENT), ZoneOffset.UTC)

        assertEquals("Asr · calls held until 16:25", title)
    }

    @Test
    fun title_for_restore_to_vibrate_says_calls_held() {
        val title = NamazNoticeText.title(sessionRestoring(RingerMode.VIBRATE), ZoneOffset.UTC)

        assertEquals("Asr · calls held until 16:25", title)
    }

    @Test
    fun title_uses_the_given_zone() {
        val title = NamazNoticeText.title(sessionRestoring(RingerMode.NORMAL), ZoneOffset.ofHours(5))

        assertEquals("Asr · sound back at 21:25", title)
    }

    @Test
    fun body_for_restore_to_silent_says_phone_stays_silent() {
        val body = NamazNoticeText.body(sessionRestoring(RingerMode.SILENT))

        assertEquals("The phone stays silent after, and ring-through resumes.", body)
    }
}
