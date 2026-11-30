package com.hotmail.arehmananis.raabta.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hotmail.arehmananis.raabta.calls.ListenerHealth
import com.hotmail.arehmananis.raabta.namaz.Hold
import com.hotmail.arehmananis.raabta.namaz.HoldInput
import com.hotmail.arehmananis.raabta.namaz.NamazController
import com.hotmail.arehmananis.raabta.namaz.NamazHold
import com.hotmail.arehmananis.raabta.namaz.NamazStatus
import com.hotmail.arehmananis.raabta.namaz.PrayerSchedule
import com.hotmail.arehmananis.raabta.namaz.RingerReactions
import com.hotmail.arehmananis.raabta.namaz.NamazSession
import com.hotmail.arehmananis.raabta.namaz.label
import com.hotmail.arehmananis.raabta.prayer.LocationSetting
import com.hotmail.arehmananis.raabta.sound.RingerControl
import com.hotmail.arehmananis.raabta.sound.RingerMode
import com.hotmail.arehmananis.raabta.storage.AppSettings
import com.hotmail.arehmananis.raabta.storage.RuntimeRepository
import com.hotmail.arehmananis.raabta.storage.RuntimeState
import com.hotmail.arehmananis.raabta.storage.SettingsRepository
import com.hotmail.arehmananis.raabta.system.PermissionAudit
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import javax.inject.Inject
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

enum class SoundStatus { SOUND_ON, VIBRATE, SILENT }

sealed interface NamazLine {
    data class Running(val prayer: String, val restoresSound: Boolean, val endsAt: LocalTime, val minutesLeft: Long) : NamazLine
    data class Holding(val label: String, val until: LocalTime) : NamazLine
    data object Idle : NamazLine
}

data class HomeUiState(
    val setupCompleted: Boolean = true,
    val soundStatus: SoundStatus = SoundStatus.SOUND_ON,
    val namazLine: NamazLine = NamazLine.Idle,
    val warnings: List<String> = emptyList(),
    val chosenCount: Int = 0,
)

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val stores: HomeStores,
    private val services: HomeServices,
    private val clock: Clock,
) : ViewModel() {

    // Not UI state: only the ticker needs it, to wake when the shown minutes change.
    private var runningEndsAt: Instant? = null

    private val mutableState = MutableStateFlow(HomeUiState())
    val state: StateFlow<HomeUiState> = mutableState.asStateFlow()

    init {
        viewModelScope.launch {
            combine(stores.settings.flow, stores.runtime.flow, ::Pair).collect { (settings, runtime) -> render(settings, runtime) }
        }
        viewModelScope.launch { refreshEveryMinute() }
    }

    private suspend fun refreshEveryMinute() {
        while (true) {
            delay(millisUntilNextTick())
            renderCurrentSkippingFailure()
        }
    }

    // A failed render must not escape viewModelScope and crash the app; the next tick tries again.
    private suspend fun renderCurrentSkippingFailure() {
        try {
            renderCurrent()
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
        }
    }

    private fun millisUntilNextTick(): Long {
        val endsAt = runningEndsAt ?: return MILLIS_PER_MINUTE - clock.millis() % MILLIS_PER_MINUTE
        return millisUntilCountdownChanges(clock.instant(), endsAt)
    }

    fun refresh() = viewModelScope.launch { renderCurrent() }

    private suspend fun renderCurrent() = render(stores.settings.current(), stores.runtime.current())

    // Without DND access the ringer can't change; say so instead of crashing the screen.
    private val actionFailed = CoroutineExceptionHandler { _, _ ->
        mutableState.value = mutableState.value.copy(warnings = mutableState.value.warnings + "Couldn't change the ringer. Check Do Not Disturb access in setup.")
    }

    fun startNamaz() = viewModelScope.launch(actionFailed) { services.controller.startFromButton() }

    fun endNamaz() = viewModelScope.launch(actionFailed) { services.reactions.endNamazNow() }

    private suspend fun render(settings: AppSettings, runtime: RuntimeState) {
        runningEndsAt = (runtime.namaz as? NamazStatus.Active)?.session?.endsAt
        val audit = services.audit.status(settings)
        mutableState.value = HomeUiState(
            setupCompleted = settings.setupCompleted,
            soundStatus = soundStatus(services.ringer.currentMode()),
            namazLine = namazLine(settings, runtime),
            warnings = warnings(audit.missing.size, audit.alarmsBlockedByDnd, settings, runtime),
            chosenCount = settings.chosenContacts.size,
        )
    }

    private fun soundStatus(mode: RingerMode): SoundStatus = when (mode) {
        RingerMode.NORMAL -> SoundStatus.SOUND_ON
        RingerMode.VIBRATE -> SoundStatus.VIBRATE
        RingerMode.SILENT -> SoundStatus.SILENT
    }

    private fun runningLine(session: NamazSession): NamazLine.Running = NamazLine.Running(
        prayer = session.prayer.label(),
        restoresSound = session.restoreTo == RingerMode.NORMAL,
        endsAt = localTime(session.endsAt),
        minutesLeft = minutesLeft(clock.instant(), session.endsAt),
    )

    private suspend fun namazLine(settings: AppSettings, runtime: RuntimeState): NamazLine {
        val namaz = runtime.namaz
        if (namaz is NamazStatus.Active) return runningLine(namaz.session)
        val today = LocalDate.now(clock)
        val input = HoldInput(services.schedule.learnedSlots(today), settings.unmuteTimes)
        val hold = NamazHold.activeAt(clock.instant(), services.schedule.occurrencesAround(today, settings), input)
        if (hold is Hold.Holding) return NamazLine.Holding(hold.kind.label(), localTime(hold.until))
        return NamazLine.Idle
    }

    private fun warnings(missingCount: Int, alarmsBlocked: Boolean, settings: AppSettings, runtime: RuntimeState) = buildList {
        if (missingCount > 0) add("$missingCount setup item(s) still need your attention.")
        if (settings.prayer.location == LocationSetting.NotSet) add("Prayer location not set — only the Namaz button works.")
        if (alarmsBlocked) add("Ring-through may be blocked by Do Not Disturb.")
        if (!services.health.connected) add("Call watching not connected.")
    }

    private fun localTime(at: Instant): LocalTime = LocalTime.ofInstant(at, clock.zone).withSecond(0).withNano(0)
}

class HomeStores @Inject constructor(val settings: SettingsRepository, val runtime: RuntimeRepository)

class HomeServices @Inject constructor(
    val controller: NamazController,
    val reactions: RingerReactions,
    val audit: PermissionAudit,
    val ringer: RingerControl,
    val schedule: PrayerSchedule,
    val health: ListenerHealth,
)
