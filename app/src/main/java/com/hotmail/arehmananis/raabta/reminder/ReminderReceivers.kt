package com.hotmail.arehmananis.raabta.reminder

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.hotmail.arehmananis.raabta.di.ApplicationScope
import com.hotmail.arehmananis.raabta.namaz.runAsync
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope

@AndroidEntryPoint
class ReminderAlarmReceiver : BroadcastReceiver() {
    @Inject lateinit var reminder: SilentReminder
    @Inject @ApplicationScope lateinit var scope: CoroutineScope

    override fun onReceive(context: Context, intent: Intent) = runAsync(scope) { reminder.onAlarm() }
}

@AndroidEntryPoint
class ReminderActionReceiver : BroadcastReceiver() {
    @Inject lateinit var reminder: SilentReminder
    @Inject @ApplicationScope lateinit var scope: CoroutineScope

    override fun onReceive(context: Context, intent: Intent) = runAsync(scope) {
        when (intent.action) {
            TURN_SOUND_ON -> reminder.turnSoundOn()
            KEEP_SILENT -> reminder.dismiss()
        }
    }

    companion object {
        const val TURN_SOUND_ON = "com.hotmail.arehmananis.raabta.action.TURN_SOUND_ON"
        const val KEEP_SILENT = "com.hotmail.arehmananis.raabta.action.KEEP_SILENT_REMINDER"
    }
}
