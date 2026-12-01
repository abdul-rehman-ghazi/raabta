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
import com.hotmail.arehmananis.raabta.namaz.needsPrayerLocation
import com.hotmail.arehmananis.raabta.namaz.recognisesNamazFromSilence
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
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.channels.SendChannel
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

enum class SoundStatus { SOUND_ON, VIBRATE, SILENT }

sealed interface NamazLine {
    data class Running(val prayer: String, val restoresSound: Boolean, val endsAt: LocalTime, val minutesLeft: Long) : NamazLine
    data class Holding(val label: String, val until: LocalTime) : NamazLine
    data object Idle : NamazLine
}

data class HomeUiState(
    val setupCompleted: Boolean,
    val soundStatus: SoundStatus,
    val namazLine: NamazLine,
    val warnings: List<String>,
    val chosenCount: Int,
    val phoneCallsRingThrough: Boolean,
)

sealed interface HomeScreenState {
    data object Loading : HomeScreenState
    data class Loaded(val home: HomeUiState) : HomeScreenState
}

private const val ACTION_FAILED_WARNING = "Couldn't change the ringer. Check Do Not Disturb access in setup."
private const val STOP_TIMEOUT_MILLIS = 5_000L

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val stores: HomeStores,
    private val services: HomeServices,
    private val clock: Clock,
) : ViewModel() {

    // Not UI state: only the ticker needs it, to wake when the shown minutes change.
    @Volatile
    private var runningEndsAt: Instant? = null

    // Carried into every render until the next successful action, so a later render doesn't erase it.
    private val actionWarnings = MutableStateFlow<List<String>>(emptyList())
    private val refreshRequests = MutableSharedFlow<Unit>(extraBufferCapacity = 1, onBufferOverflow = BufferOverflow.DROP_OLDEST)

    // Every read-and-render holds this lock and sends inside it, so an older render can never land after a newer one.
    private val renderLock = Mutex()

    // The collectors (store changes, refresh requests, minute ticker) run only while the UI collects this.
    val state: StateFlow<HomeScreenState> = channelFlow {
        launch { storeChanges().collect { sendRender() } }
        launch { refreshRequests.collect { sendRender() } }
        launch { tickEveryCountdownChange() }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), HomeScreenState.Loading)

    private fun storeChanges(): Flow<Unit> =
        combine(stores.settings.flow, stores.runtime.flow, actionWarnings) { _, _, _ -> }

    private suspend fun SendChannel<HomeScreenState>.tickEveryCountdownChange() {
        while (true) {
            delay(millisUntilNextTick())
            sendRender()
        }
    }

    private suspend fun SendChannel<HomeScreenState>.sendRender() = renderLock.withLock {
        val rendered = renderCurrentResult().getOrElse { return@withLock }
        send(rendered)
    }

    // A failed render must not kill the collectors or crash the app; the next trigger tries again.
    private suspend fun renderCurrentResult(): Result<HomeScreenState> = try {
        Result.success(renderCurrent())
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (failure: Exception) {
        Result.failure(failure)
    }

    private fun millisUntilNextTick(): Long {
        val endsAt = runningEndsAt ?: return MILLIS_PER_MINUTE - clock.millis() % MILLIS_PER_MINUTE
        return millisUntilCountdownChanges(clock.instant(), endsAt)
    }

    fun refresh() {
        refreshRequests.tryEmit(Unit)
    }

    // Without DND access the ringer can't change; say so instead of crashing the screen.
    private val actionFailed = CoroutineExceptionHandler { _, _ ->
        actionWarnings.value = listOf(ACTION_FAILED_WARNING)
    }

    fun startNamaz() = runAction { services.controller.startFromButton() }

    fun endNamaz() = runAction { services.reactions.endNamazNow() }

    private fun runAction(action: suspend () -> Unit) = viewModelScope.launch(actionFailed) {
        action()
        actionWarnings.value = emptyList()
    }

    private suspend fun renderCurrent(): HomeScreenState.Loaded = render(stores.settings.current(), stores.runtime.current())

    private suspend fun render(settings: AppSettings, runtime: RuntimeState): HomeScreenState.Loaded {
        runningEndsAt = (runtime.namaz as? NamazStatus.Active)?.session?.endsAt
        val audit = services.audit.status(settings)
        return HomeScreenState.Loaded(
            HomeUiState(
                setupCompleted = settings.setupCompleted,
                soundStatus = soundStatus(services.ringer.currentMode()),
                namazLine = namazLine(settings, runtime),
                warnings = warnings(audit.missing.size, audit.alarmsBlockedByDnd, settings, runtime) + actionWarnings.value,
                chosenCount = settings.chosenContacts.size,
                phoneCallsRingThrough = audit.phoneCallsRingThrough,
            ),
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
        if (!settings.profile.recognisesNamazFromSilence()) return NamazLine.Idle
        val today = LocalDate.now(clock)
        val input = HoldInput(services.schedule.learnedSlots(today), settings.unmuteTimes)
        val hold = NamazHold.activeAt(clock.instant(), services.schedule.occurrencesAround(today, settings), input)
        if (hold is Hold.Holding) return NamazLine.Holding(hold.kind.label(), localTime(hold.until))
        return NamazLine.Idle
    }

    private fun warnings(missingCount: Int, alarmsBlocked: Boolean, settings: AppSettings, runtime: RuntimeState) = buildList {
        if (missingCount > 0) add("$missingCount setup item(s) still need your attention.")
        if (warnsAboutMissingLocation(settings)) add("Prayer location not set — only the Namaz button works.")
        if (alarmsBlocked) add("Ring-through may be blocked by Do Not Disturb.")
        if (!services.health.connected) add("Call watching not connected.")
    }

    private fun localTime(at: Instant): LocalTime = LocalTime.ofInstant(at, clock.zone).withSecond(0).withNano(0)
}

/** Female works without a location (the button falls back), so only Male is warned. */
internal fun warnsAboutMissingLocation(settings: AppSettings): Boolean =
    settings.profile.needsPrayerLocation() && settings.prayer.location == LocationSetting.NotSet

class HomeStores @Inject constructor(val settings: SettingsRepository, val runtime: RuntimeRepository)

class HomeServices @Inject constructor(
    val controller: NamazController,
    val reactions: RingerReactions,
    val audit: PermissionAudit,
    val ringer: RingerControl,
    val schedule: PrayerSchedule,
    val health: ListenerHealth,
)
