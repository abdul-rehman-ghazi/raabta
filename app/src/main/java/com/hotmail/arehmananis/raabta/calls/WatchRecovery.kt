package com.hotmail.arehmananis.raabta.calls

import com.hotmail.arehmananis.raabta.namaz.NamazController
import com.hotmail.arehmananis.raabta.reminder.SilentReminder
import javax.inject.Inject

/**
 * Runs whenever call watching (re)connects. A force-stop or OEM kill cancels the app's alarms and drops stop
 * signals, so pending unmutes and reminders are re-armed and stale call state is cleared.
 */
class WatchRecovery @Inject constructor(
    private val handler: IncomingCallHandler,
    private val controller: NamazController,
    private val reminder: SilentReminder,
) {
    suspend fun recover() {
        handler.reset()
        controller.rearmAfterBoot()
        reminder.rearm()
    }
}
