package com.hotmail.arehmananis.raabta.calls

import com.hotmail.arehmananis.raabta.namaz.NamazActivity
import com.hotmail.arehmananis.raabta.sound.RingerControl
import com.hotmail.arehmananis.raabta.sound.SoundInputs
import com.hotmail.arehmananis.raabta.sound.SoundState
import com.hotmail.arehmananis.raabta.sound.resolveSoundState
import com.hotmail.arehmananis.raabta.storage.CallHistoryRepository
import com.hotmail.arehmananis.raabta.storage.SettingsRepository
import java.time.Clock
import java.time.LocalDateTime
import javax.inject.Inject
import kotlin.time.Duration

class AndroidCallEnvironment @Inject constructor(
    private val settings: SettingsRepository,
    private val history: CallHistoryRepository,
    private val sources: SoundSources,
) : CallEnvironment {

    override suspend fun soundState(): SoundState {
        val now = sources.clock.instant()
        val inputs = SoundInputs(
            ringerMode = sources.ringer.currentMode(),
            namazActive = sources.namaz.isActiveAt(now),
            sleep = settings.current().sleep,
        )
        return resolveSoundState(inputs, LocalDateTime.now(sources.clock))
    }

    override suspend fun ringPolicy(): RingPolicy = settings.current().let { RingPolicy(it.chosenContacts, it.sleep) }

    override suspend fun repeatWindow(): Duration = settings.current().repeatWindow

    override suspend fun recentCalls(): RecentCalls = history.recent(sources.clock.instant())

    override suspend fun saveCall(record: CallRecord) = history.save(record)
}

/** What decides the current sound state, bundled to keep constructors small. */
class SoundSources @Inject constructor(
    val ringer: RingerControl,
    val namaz: NamazActivity,
    val clock: Clock,
)
