package com.hotmail.arehmananis.raabta.namaz

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.hotmail.arehmananis.raabta.reminder.SilentReminder
import com.hotmail.arehmananis.raabta.sound.RingerControl
import com.hotmail.arehmananis.raabta.sound.RingerMode
import com.hotmail.arehmananis.raabta.storage.RuntimeRepository
import java.time.Clock
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** Decides what a ringer change means and routes it to namaz handling. */
class RingerReactions @Inject constructor(
    private val controller: NamazController,
    private val reminder: SilentReminder,
    private val sources: RingerSources,
) {
    private val runtime: RuntimeRepository get() = sources.runtime
    private val lock = Mutex()

    /** Called when watching starts, so the first change is compared against the real current mode. */
    suspend fun sync() = lock.withLock { runtime.update { it.copy(lastKnownRinger = sources.ringer.currentMode()) } }

    suspend fun onRingerChanged() = lock.withLock {
        val current = sources.ringer.currentMode()
        val state = runtime.current()
        val change = RingerChangeInterpreter.interpret(state.lastKnownRinger, current, state.expected, sources.clock.instant())
        runtime.update {
            it.copy(lastKnownRinger = current, expected = RingerChangeInterpreter.expectationAfter(change, it.expected))
        }
        when (change) {
            is RingerChange.UserQuieted -> onQuieted(change.from)
            RingerChange.UserRaised -> onRaised()
            RingerChange.SelfInduced, RingerChange.Unchanged -> Unit
        }
    }

    suspend fun unmuteIfDue() = startReminderIfStillSilent(controller.unmuteIfDue())

    suspend fun endNamazNow() = startReminderIfStillSilent(controller.endNow())

    /** A silence the owner says is not namaz becomes an ordinary one, so the reminder clock starts now. */
    suspend fun keepSilent() {
        controller.keepSilent()
        reminder.startPeriod()
    }

    private suspend fun onQuieted(from: RingerMode) {
        val outcome = controller.onUserQuieted(from)
        if (outcome == QuietOutcome.Ordinary) reminder.startPeriod()
    }

    private suspend fun onRaised() {
        controller.onUserRaised()
        reminder.endPeriod()
    }

    // The restoring broadcast is the app's own change, so nothing else would notice the silence carrying on.
    private suspend fun startReminderIfStillSilent(outcome: UnmuteOutcome) {
        if (outcome == UnmuteOutcome.StillSilent) reminder.startPeriod()
    }
}

class RingerSources @Inject constructor(val ringer: RingerControl, val clock: Clock, val runtime: RuntimeRepository)

class RingerModeWatcher(
    private val reactions: RingerReactions,
    private val scope: CoroutineScope,
) : BroadcastReceiver() {
    // Registering replays the last (sticky) ringer broadcast. sync() already records the current mode, so judging
    // the replay would treat a change made while nobody was watching as if the owner had just made it.
    override fun onReceive(context: Context, intent: Intent) {
        if (isInitialStickyBroadcast) return
        runAsync(scope) { reactions.onRingerChanged() }
    }
}
