package com.hotmail.arehmananis.raabta.namaz

import com.hotmail.arehmananis.raabta.prayer.HijriCalendar
import com.hotmail.arehmananis.raabta.prayer.LocationSetting
import com.hotmail.arehmananis.raabta.prayer.PrayerSetup
import com.hotmail.arehmananis.raabta.prayer.PrayerTimesCalculator
import com.hotmail.arehmananis.raabta.prayer.isRamadanNight
import com.hotmail.arehmananis.raabta.storage.AppSettings
import com.hotmail.arehmananis.raabta.storage.ObservationRepository
import java.time.LocalDate
import javax.inject.Inject

/** Today's and yesterday's prayers and the learned slots, built from the owner's settings. */
class PrayerSchedule @Inject constructor(
    private val calculator: PrayerTimesCalculator,
    private val hijri: HijriCalendar,
    private val observations: ObservationRepository,
) {

    /** Empty when no prayer location is set yet: nothing can be detected until it is. */
    fun occurrencesAround(today: LocalDate, settings: AppSettings): List<PrayerOccurrence> {
        val location = settings.prayer.location as? LocationSetting.Chosen ?: return emptyList()
        val setup = PrayerSetup(location.location, settings.prayer.method, settings.prayer.asr)
        return listOf(today.minusDays(1), today).flatMap { date ->
            val day = DayContext(settings.profile, settings.weekendDays, isRamadanNight(settings.ramadanMode, date, hijri))
            PrayerOccurrences.of(calculator.timesFor(date, setup), day)
        }
    }

    suspend fun learnedSlots(today: LocalDate): Map<SlotKey, LearnedSlot> =
        PatternLearner.learnedSlots(observations.recent(today), today)
}
