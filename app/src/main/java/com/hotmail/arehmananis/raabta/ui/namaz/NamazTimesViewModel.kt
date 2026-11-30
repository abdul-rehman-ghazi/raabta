package com.hotmail.arehmananis.raabta.ui.namaz

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hotmail.arehmananis.raabta.namaz.LearnedSlot
import com.hotmail.arehmananis.raabta.namaz.NamazKind
import com.hotmail.arehmananis.raabta.namaz.PrayerSchedule
import com.hotmail.arehmananis.raabta.namaz.Profile
import com.hotmail.arehmananis.raabta.namaz.SlotKey
import com.hotmail.arehmananis.raabta.namaz.UnmuteMinutes
import com.hotmail.arehmananis.raabta.namaz.label
import com.hotmail.arehmananis.raabta.prayer.CityCatalog
import com.hotmail.arehmananis.raabta.prayer.LocationSetting
import com.hotmail.arehmananis.raabta.prayer.PrayerLocation
import com.hotmail.arehmananis.raabta.prayer.PrayerSettings
import com.hotmail.arehmananis.raabta.storage.AppSettings
import com.hotmail.arehmananis.raabta.storage.ObservationRepository
import com.hotmail.arehmananis.raabta.storage.RuntimeRepository
import com.hotmail.arehmananis.raabta.storage.SettingsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.Clock
import java.time.LocalDate
import java.time.LocalTime
import javax.inject.Inject
import kotlin.time.Duration.Companion.minutes
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class TodayPrayer(val label: String, val time: LocalTime)

data class NamazTimesUiState(
    val settings: AppSettings = AppSettings(),
    val today: List<TodayPrayer> = emptyList(),
    val learned: List<LearnedSlot> = emptyList(),
    val cities: List<PrayerLocation> = emptyList(),
)

@HiltViewModel
class NamazTimesViewModel @Inject constructor(
    @ApplicationContext context: Context,
    private val stores: NamazTimesStores,
    private val schedule: PrayerSchedule,
) : ViewModel() {

    private val allCities = context.assets.open("cities.csv").bufferedReader().use { CityCatalog.parse(it.readText()) }
    private val mutableState = MutableStateFlow(NamazTimesUiState(cities = allCities))
    val state: StateFlow<NamazTimesUiState> = mutableState.asStateFlow()

    init {
        viewModelScope.launch { stores.settings.flow.collect { render(it) } }
    }

    fun search(query: String) {
        mutableState.value = mutableState.value.copy(cities = CityCatalog.search(allCities, query))
    }

    fun setLocation(location: PrayerLocation) = updatePrayer { it.copy(location = LocationSetting.Chosen(location)) }

    fun updatePrayer(change: (PrayerSettings) -> PrayerSettings) = update { it.copy(prayer = change(it.prayer)) }

    fun update(change: (AppSettings) -> AppSettings) = viewModelScope.launch { stores.settings.update(change) }

    fun setMinutes(kind: NamazKind, minutes: UnmuteMinutes) = update { it.copy(unmuteTimes = it.unmuteTimes + (kind to minutes)) }

    fun resetSlot(key: SlotKey) = viewModelScope.launch {
        stores.observations.resetSlot(key)
        stores.runtime.update { it.copy(announcedSlots = it.announcedSlots - key) }
        render(stores.settings.current())
    }

    private suspend fun render(settings: AppSettings) {
        val today = LocalDate.now(stores.clock)
        val occurrences = schedule.occurrencesAround(today, settings).takeLast(5)
        mutableState.value = mutableState.value.copy(
            settings = settings,
            today = occurrences.map { TodayPrayer(it.kind.label(), LocalTime.ofInstant(it.start, stores.clock.zone).withSecond(0).withNano(0)) },
            learned = schedule.learnedSlots(today).values.sortedBy { it.key.kind },
        )
    }
}

class NamazTimesStores @Inject constructor(
    val settings: SettingsRepository,
    val runtime: RuntimeRepository,
    val observations: ObservationRepository,
    val clock: Clock,
)

fun kindsFor(profile: Profile): List<NamazKind> =
    NamazKind.entries.filter { profile == Profile.MALE || it != NamazKind.JUMUAH }

fun fallbackMinutes(): UnmuteMinutes = UnmuteMinutes(20.minutes, 20.minutes)
