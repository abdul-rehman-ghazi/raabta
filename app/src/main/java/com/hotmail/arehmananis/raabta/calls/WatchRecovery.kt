package com.hotmail.arehmananis.raabta.calls

import com.hotmail.arehmananis.raabta.namaz.NamazController
import com.hotmail.arehmananis.raabta.reminder.SilentReminder
import javax.inject.Inject

/** What a restart can leave without its alarm, bundled to keep [WatchRecovery]'s constructor small. */
class RestartedWork @Inject constructor(
    val controller: NamazController,
    val reminder: SilentReminder,
    val callMemory: CallMemory,
)

/**
 * Runs whenever call watching (re)connects. A force-stop or OEM kill cancels the app's alarms and drops stop
 * signals, so pending unmutes, reminders and recent-call purges are re-armed and stale call state is cleared.
 */
class WatchRecovery @Inject constructor(
    private val handler: IncomingCallHandler,
    private val restarted: RestartedWork,
) {
    suspend fun recover() {
        handler.reset()
        restarted.controller.rearmAfterBoot()
        restarted.reminder.rearm()
        restarted.callMemory.purgeAfterRestart()
    }
}
