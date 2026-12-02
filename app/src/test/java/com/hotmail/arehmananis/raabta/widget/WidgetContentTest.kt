package com.hotmail.arehmananis.raabta.widget

import com.hotmail.arehmananis.raabta.namaz.NamazKind
import com.hotmail.arehmananis.raabta.namaz.NamazNoticeText
import com.hotmail.arehmananis.raabta.namaz.NamazSession
import com.hotmail.arehmananis.raabta.namaz.NamazStatus
import com.hotmail.arehmananis.raabta.namaz.ObservationRef
import com.hotmail.arehmananis.raabta.namaz.SessionPrayer
import com.hotmail.arehmananis.raabta.namaz.at
import com.hotmail.arehmananis.raabta.sound.RingerMode
import com.hotmail.arehmananis.raabta.storage.RuntimeState
import com.hotmail.arehmananis.raabta.time.ClockStyle
import java.time.ZoneOffset
import kotlin.test.assertEquals
import org.junit.Test

class WidgetContentTest {

    private val zone = ZoneOffset.UTC
    private val style = ClockStyle.TWENTY_FOUR_HOUR

    private val asrSession =
        NamazSession(SessionPrayer.Known(NamazKind.ASR), RingerMode.NORMAL, at("16:25"), ObservationRef.NotRecorded)

    private fun idleAt(ringer: RingerMode) = RuntimeState(namaz = NamazStatus.Inactive, lastKnownRinger = ringer)

    private val running = RuntimeState(namaz = NamazStatus.Active(asrSession))

    @Test
    fun idle_with_sound_on_offers_namaz_now() {
        val content = widgetContent(idleAt(RingerMode.NORMAL), zone, style)

        assertEquals(
            WidgetContent("Sound on", "Tap Namaz now to hold calls while you pray.", WidgetAction.START_NAMAZ),
            content,
        )
    }

    @Test
    fun idle_detail_explains_the_namaz_button() {
        val content = widgetContent(idleAt(RingerMode.VIBRATE), zone, style)

        assertEquals("Tap Namaz now to hold calls while you pray.", content.detail)
    }

    @Test
    fun running_namaz_detail_is_the_notice_body() {
        val content = widgetContent(running, zone, style)

        assertEquals(NamazNoticeText.body(asrSession), content.detail)
    }

    @Test
    fun idle_on_vibrate_says_ring_through_on() {
        val content = widgetContent(idleAt(RingerMode.VIBRATE), zone, style)

        assertEquals("Vibrate · ring-through on", content.status)
    }

    @Test
    fun idle_on_silent_says_ring_through_on() {
        val content = widgetContent(idleAt(RingerMode.SILENT), zone, style)

        assertEquals("Silent · ring-through on", content.status)
    }

    @Test
    fun running_namaz_shows_notice_title() {
        val content = widgetContent(running, zone, style)

        assertEquals(NamazNoticeText.title(asrSession, zone, style), content.status)
    }

    @Test
    fun running_namaz_shows_the_end_in_the_given_clock_style() {
        val content = widgetContent(running, zone, ClockStyle.TWELVE_HOUR)

        assertEquals("Asr · sound back at 4:25 PM", content.status)
    }

    @Test
    fun running_namaz_offers_end() {
        val content = widgetContent(running, zone, style)

        assertEquals(WidgetAction.END_NAMAZ, content.action)
    }

    @Test
    fun end_action_is_labelled_end_namaz_now() {
        assertEquals("End namaz now", WidgetAction.END_NAMAZ.label())
    }

    @Test
    fun start_action_is_labelled_namaz_now() {
        assertEquals("Namaz now", WidgetAction.START_NAMAZ.label())
    }

    @Test
    fun tap_on_shown_start_starts_even_when_namaz_is_already_active() {
        val action = actionToRun(WidgetAction.START_NAMAZ.name, NamazStatus.Active(asrSession))

        assertEquals(WidgetAction.START_NAMAZ, action)
    }

    @Test
    fun tap_on_shown_end_ends_even_when_namaz_is_already_inactive() {
        val action = actionToRun(WidgetAction.END_NAMAZ.name, NamazStatus.Inactive)

        assertEquals(WidgetAction.END_NAMAZ, action)
    }

    @Test
    fun tap_without_a_shown_action_ends_an_active_namaz() {
        val action = actionToRun(null, NamazStatus.Active(asrSession))

        assertEquals(WidgetAction.END_NAMAZ, action)
    }

    @Test
    fun tap_without_a_shown_action_starts_when_inactive() {
        val action = actionToRun(null, NamazStatus.Inactive)

        assertEquals(WidgetAction.START_NAMAZ, action)
    }
}
