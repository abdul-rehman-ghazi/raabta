package com.hotmail.arehmananis.raabta.namaz

import com.hotmail.arehmananis.raabta.sound.RingerControl
import com.hotmail.arehmananis.raabta.sound.RingerMode
import com.hotmail.arehmananis.raabta.testing.MutableClock
import java.time.Instant
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.toJavaDuration
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import org.junit.Test

private class FakeStore : NamazStore {
    var status: NamazStatus = NamazStatus.Inactive
    var expected: ExpectedChange = ExpectedChange.None
    override suspend fun status() = status
    override suspend fun save(status: NamazStatus) { this.status = status }
    override suspend fun expect(change: ExpectedChange) { expected = change }
}

private class FakeRingerControl(var current: RingerMode, private val store: FakeStore) : RingerControl {
    var expectedWhenSet: ExpectedChange = ExpectedChange.None
    var failing = false
    var ignoringChanges = false
    override fun currentMode() = current
    override fun setMode(mode: RingerMode) {
        check(!failing) { "DND access not granted" }
        expectedWhenSet = store.expected
        if (!ignoringChanges) current = mode
    }
}

private class FakeAlarm : UnmuteAlarm {
    var scheduledAt: Instant? = null
    override fun scheduleAt(at: Instant) { scheduledAt = at }
    override fun cancel() { scheduledAt = null }
}

private class FakeNotice : NamazNotice {
    var shown: NamazSession? = null
    override fun show(session: NamazSession) { shown = session }
    override fun hide() { shown = null }
}

private class FakeContext(var windows: List<DetectionWindow>) : NamazContext {
    var sleepActive = false
    var manualSilenceIsNamaz = true
    var profile = Profile.MALE
    override suspend fun treatsManualSilenceAsNamaz() = manualSilenceIsNamaz
    override suspend fun classifyInput(at: Instant) = ClassifyInput(at, windows, emptyMap(), sleepActive)
    override suspend fun unmuteFor(kind: NamazKind, dayType: DayType): Duration =
        defaultUnmuteTimes(profile).getValue(kind).forDay(dayType)
    override suspend fun unmatchedButtonLength(): Duration = profile.buttonFallback()
}

private class FakeLog : ObservationLog {
    val recorded = mutableListOf<ObservationMatch.Match>()
    val notNamaz = mutableListOf<ObservationRef>()
    var delayMillis = 0L
    var failing = false
    override suspend fun record(match: ObservationMatch.Match): ObservationRef {
        kotlinx.coroutines.delay(delayMillis)
        check(!failing) { "database unavailable" }
        recorded += match
        return ObservationRef.Recorded(recorded.size.toLong())
    }
    override suspend fun markNotNamaz(ref: ObservationRef) { notNamaz += ref }
}

class NamazControllerTest {

    private val clock = MutableClock(at("15:50"))
    private val store = FakeStore()
    private val ringer = FakeRingerControl(RingerMode.SILENT, store)
    private val alarm = FakeAlarm()
    private val notice = FakeNotice()
    private val context = FakeContext(maleWindows(asr))
    private val log = FakeLog()
    private val controller = NamazController(NamazPorts(ringer, store, alarm, notice, context, log), clock)

    private fun activeSession() = (store.status as NamazStatus.Active).session

    @Test
    fun quiet_near_prayer_starts_session() = runTest {
        val outcome = controller.onUserQuieted(from = RingerMode.NORMAL)

        assertEquals(at("16:10"), (outcome as QuietOutcome.NamazStarted).session.endsAt)
    }

    @Test
    fun quiet_near_prayer_arms_unmute_and_shows_notice() = runTest {
        controller.onUserQuieted(from = RingerMode.NORMAL)

        assertEquals(at("16:10") to activeSession(), alarm.scheduledAt to notice.shown)
    }

    @Test
    fun quiet_near_prayer_records_observation() = runTest {
        controller.onUserQuieted(from = RingerMode.NORMAL)

        assertEquals(listOf(ObservationMatch.Match(asr, 10.minutes)), log.recorded)
    }

    @Test
    fun quiet_away_from_prayer_is_ordinary() = runTest {
        clock.now = at("11:00")

        assertEquals(QuietOutcome.Ordinary, controller.onUserQuieted(from = RingerMode.NORMAL))
    }

    @Test
    fun female_quiet_near_prayer_is_ordinary() = runTest {
        context.manualSilenceIsNamaz = false

        assertEquals(QuietOutcome.Ordinary, controller.onUserQuieted(from = RingerMode.NORMAL))
    }

    @Test
    fun female_quiet_records_no_observation() = runTest {
        context.manualSilenceIsNamaz = false

        controller.onUserQuieted(from = RingerMode.NORMAL)

        assertTrue(log.recorded.isEmpty())
    }

    @Test
    fun female_button_still_starts_session() = runTest {
        context.manualSilenceIsNamaz = false

        assertIs<QuietOutcome.NamazStarted>(controller.startFromButton())
    }

    @Test
    fun quiet_with_no_location_is_ordinary() = runTest {
        context.windows = emptyList()

        assertEquals(QuietOutcome.Ordinary, controller.onUserQuieted(from = RingerMode.NORMAL))
    }

    @Test
    fun unmute_restores_mode_before_silence() = runTest {
        controller.onUserQuieted(from = RingerMode.VIBRATE)
        clock.now = at("16:10")

        controller.unmuteIfDue()

        assertEquals(RingerMode.VIBRATE to NamazStatus.Inactive, ringer.current to store.status)
    }

    @Test
    fun unmute_marks_change_as_expected() = runTest {
        controller.onUserQuieted(from = RingerMode.VIBRATE)
        clock.now = at("16:10")

        controller.unmuteIfDue()

        assertEquals(ExpectedChange.Pending(RingerMode.VIBRATE, at("16:10")), ringer.expectedWhenSet)
    }

    @Test
    fun unmute_before_end_does_nothing() = runTest {
        controller.onUserQuieted(from = RingerMode.NORMAL)
        clock.now = at("16:00")

        controller.unmuteIfDue()

        assertIs<NamazStatus.Active>(store.status)
    }

    @Test
    fun button_silences_and_starts_session() = runTest {
        ringer.current = RingerMode.NORMAL

        val outcome = controller.startFromButton()

        assertEquals(RingerMode.SILENT to SessionPrayer.Known(NamazKind.ASR, DayType.WEEKDAY), ringer.current to outcome.session.prayer)
    }

    @Test
    fun late_isha_button_uses_isha_unmute_minutes() = runTest {
        context.windows = maleWindows(occurrence(NamazKind.ISHA, start = "19:40", cap = "23:59"))
        clock.now = at("22:25")

        val outcome = controller.startFromButton()

        val ishaMinutes = defaultUnmuteTimes(Profile.MALE).getValue(NamazKind.ISHA).forDay(DayType.WEEKDAY)
        assertEquals(
            SessionPrayer.Known(NamazKind.ISHA, DayType.WEEKDAY) to at("22:25").plus(ishaMinutes.toJavaDuration()),
            outcome.session.prayer to outcome.session.endsAt,
        )
    }

    @Test
    fun late_isha_button_records_no_observation() = runTest {
        context.windows = maleWindows(occurrence(NamazKind.ISHA, start = "19:40", cap = "23:59"))
        clock.now = at("22:25")

        controller.startFromButton()

        assertTrue(log.recorded.isEmpty())
    }

    @Test
    fun male_unmatched_button_unmutes_after_20_minutes() = runTest {
        clock.now = at("11:00")
        context.profile = Profile.MALE

        val outcome = controller.startFromButton()

        assertEquals(at("11:20") to SessionPrayer.Unmatched, outcome.session.endsAt to outcome.session.prayer)
    }

    @Test
    fun female_unmatched_button_unmutes_after_15_minutes() = runTest {
        clock.now = at("11:00")
        context.profile = Profile.FEMALE

        val outcome = controller.startFromButton()

        assertEquals(at("11:15") to SessionPrayer.Unmatched, outcome.session.endsAt to outcome.session.prayer)
    }

    @Test
    fun extend_moves_end_later() = runTest {
        controller.onUserQuieted(from = RingerMode.NORMAL)

        controller.extendBy(10.minutes)

        assertEquals(at("16:20") to at("16:20"), activeSession().endsAt to alarm.scheduledAt)
    }

    @Test
    fun keep_silent_cancels_unmute_and_marks_not_namaz() = runTest {
        controller.onUserQuieted(from = RingerMode.NORMAL)

        controller.keepSilent()

        assertEquals(listOf<ObservationRef>(ObservationRef.Recorded(1)), log.notNamaz)
    }

    @Test
    fun keep_silent_leaves_ringer_silent() = runTest {
        controller.onUserQuieted(from = RingerMode.NORMAL)

        controller.keepSilent()

        assertEquals(RingerMode.SILENT to NamazStatus.Inactive, ringer.current to store.status)
    }

    @Test
    fun user_raise_ends_session_without_touching_ringer() = runTest {
        controller.onUserQuieted(from = RingerMode.VIBRATE)
        ringer.current = RingerMode.NORMAL

        controller.onUserRaised()

        assertEquals(RingerMode.NORMAL to NamazStatus.Inactive, ringer.current to store.status)
    }

    @Test
    fun end_now_restores_immediately() = runTest {
        controller.onUserQuieted(from = RingerMode.NORMAL)
        clock.now = at("15:55")

        controller.endNow()

        assertEquals(RingerMode.NORMAL to null, ringer.current to alarm.scheduledAt)
    }

    @Test
    fun second_quiet_keeps_existing_session() = runTest {
        controller.onUserQuieted(from = RingerMode.NORMAL)
        clock.now = at("15:58")

        controller.onUserQuieted(from = RingerMode.VIBRATE)

        assertEquals(RingerMode.NORMAL, activeSession().restoreTo)
    }

    @Test
    fun rearm_after_boot_schedules_overdue_unmute_five_seconds_out() = runTest {
        controller.onUserQuieted(from = RingerMode.NORMAL)
        clock.now = at("16:30")

        controller.rearmAfterBoot()

        assertEquals(at("16:30").plusSeconds(5), alarm.scheduledAt)
    }

    @Test
    fun rearm_after_boot_keeps_future_end() = runTest {
        controller.onUserQuieted(from = RingerMode.NORMAL)
        clock.now = at("16:00")

        controller.rearmAfterBoot()

        assertEquals(at("16:10"), alarm.scheduledAt)
    }

    @Test
    fun rearm_without_session_schedules_nothing() = runTest {
        controller.rearmAfterBoot()

        assertTrue(alarm.scheduledAt == null)
    }

    @Test
    fun concurrent_quiets_start_one_session_restoring_first_mode() = runTest {
        log.delayMillis = 100
        val first = launch { controller.onUserQuieted(from = RingerMode.NORMAL) }
        val second = launch { controller.onUserQuieted(from = RingerMode.VIBRATE) }

        first.join()
        second.join()

        assertEquals(RingerMode.NORMAL to 1, activeSession().restoreTo to log.recorded.size)
    }

    @Test
    fun unmute_failure_keeps_session_and_retries_in_a_minute() = runTest {
        controller.onUserQuieted(from = RingerMode.NORMAL)
        clock.now = at("16:10")
        ringer.failing = true

        controller.unmuteIfDue()

        assertEquals(at("16:11"), (store.status as NamazStatus.Active).let { alarm.scheduledAt })
    }

    @Test
    fun unmute_ignored_by_system_keeps_session() = runTest {
        controller.onUserQuieted(from = RingerMode.NORMAL)
        clock.now = at("16:10")
        ringer.ignoringChanges = true

        controller.unmuteIfDue()

        assertIs<NamazStatus.Active>(store.status)
    }

    @Test
    fun unmute_ignored_by_system_retries_in_a_minute() = runTest {
        controller.onUserQuieted(from = RingerMode.NORMAL)
        clock.now = at("16:10")
        ringer.ignoringChanges = true

        controller.unmuteIfDue()

        assertEquals(at("16:11"), alarm.scheduledAt)
    }

    @Test
    fun unmute_ignored_by_system_reports_not_unmuted() = runTest {
        controller.onUserQuieted(from = RingerMode.NORMAL)
        clock.now = at("16:10")
        ringer.ignoringChanges = true

        assertEquals(UnmuteOutcome.NotUnmuted, controller.unmuteIfDue())
    }

    @Test
    fun button_with_failing_log_still_starts_session() = runTest {
        ringer.current = RingerMode.NORMAL
        log.failing = true

        val outcome = controller.startFromButton()

        assertEquals(ObservationRef.NotRecorded, outcome.session.observation)
    }

    @Test
    fun bedtime_silence_records_no_isha_observation() = runTest {
        context.windows = maleWindows(isha)
        context.sleepActive = true
        clock.now = at("20:00")

        controller.onUserQuieted(from = RingerMode.NORMAL)

        assertEquals(emptyList(), log.recorded)
    }

    @Test
    fun unmute_into_vibrate_reports_phone_still_silent() = runTest {
        controller.onUserQuieted(from = RingerMode.VIBRATE)
        clock.now = at("16:10")

        assertEquals(UnmuteOutcome.StillSilent, controller.unmuteIfDue())
    }

    @Test
    fun unmute_into_silent_reports_phone_still_silent() = runTest {
        ringer.current = RingerMode.SILENT
        controller.startFromButton()
        clock.now = at("16:10")

        assertEquals(UnmuteOutcome.StillSilent, controller.unmuteIfDue())
    }

    @Test
    fun unmute_into_normal_reports_sound_back() = runTest {
        controller.onUserQuieted(from = RingerMode.NORMAL)
        clock.now = at("16:10")

        assertEquals(UnmuteOutcome.SoundBack, controller.unmuteIfDue())
    }

    @Test
    fun unmute_before_end_reports_not_unmuted() = runTest {
        controller.onUserQuieted(from = RingerMode.VIBRATE)
        clock.now = at("16:00")

        assertEquals(UnmuteOutcome.NotUnmuted, controller.unmuteIfDue())
    }

    @Test
    fun failed_unmute_reports_not_unmuted() = runTest {
        controller.onUserQuieted(from = RingerMode.VIBRATE)
        clock.now = at("16:10")
        ringer.failing = true

        assertEquals(UnmuteOutcome.NotUnmuted, controller.unmuteIfDue())
    }

    @Test
    fun unmute_without_session_reports_not_unmuted() = runTest {
        assertEquals(UnmuteOutcome.NotUnmuted, controller.unmuteIfDue())
    }

    @Test
    fun end_now_into_vibrate_reports_phone_still_silent() = runTest {
        controller.onUserQuieted(from = RingerMode.VIBRATE)
        clock.now = at("15:55")

        assertEquals(UnmuteOutcome.StillSilent, controller.endNow())
    }
}
