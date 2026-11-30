package com.hotmail.arehmananis.raabta.reminder

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import com.hotmail.arehmananis.raabta.R
import com.hotmail.arehmananis.raabta.namaz.ExpectedChange
import com.hotmail.arehmananis.raabta.sound.RingerControl
import com.hotmail.arehmananis.raabta.sound.RingerMode
import com.hotmail.arehmananis.raabta.storage.RuntimeRepository
import com.hotmail.arehmananis.raabta.storage.SettingsRepository
import com.hotmail.arehmananis.raabta.system.Channels
import com.hotmail.arehmananis.raabta.system.ExactAlarms
import com.hotmail.arehmananis.raabta.system.NotificationIds
import com.hotmail.arehmananis.raabta.system.UserUnlock
import com.hotmail.arehmananis.raabta.system.cancelNotification
import com.hotmail.arehmananis.raabta.system.openAppIntent
import com.hotmail.arehmananis.raabta.system.postNotification
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.Clock
import java.time.LocalDateTime
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.time.Duration

/** Nudges once about a long ordinary silence. It never turns the sound on by itself. */
@Singleton
class SilentReminder @Inject constructor(
    @ApplicationContext private val context: Context,
    private val stores: ReminderStores,
    private val devices: ReminderDevices,
) {

    suspend fun startPeriod() {
        stores.runtime.update { it.copy(reminder = ReminderState.Silent(devices.clock.instant(), reminded = false)) }
        rearm()
    }

    suspend fun endPeriod() {
        stores.runtime.update { it.copy(reminder = ReminderState.NotSilent) }
        devices.alarms.cancel(alarmOperation())
        cancelNotification(context, NotificationIds.REMINDER)
    }

    suspend fun onAlarm() {
        val runtime = stores.runtime.current()
        val alarm = alarmFor(runtime.reminder)
        if (alarm !is ReminderAlarm.At) return
        val check = AlarmCheck(devices.ringer.currentMode(), runtime.namaz, LocalDateTime.now(devices.clock), alarm.due)
        when (SilentReminderPolicy.verdict(check)) {
            AlarmVerdict.Remind -> remind(alarm.delay)
            AlarmVerdict.NotYet -> rearm()
            AlarmVerdict.SilenceOver -> endPeriod()
        }
    }

    /** Also called after the reminder delay or sleep schedule changes, so a pending reminder follows the new settings. */
    suspend fun rearm() {
        // Settings are unreadable until the first unlock; BOOT_COMPLETED re-arms once they are.
        if (!devices.unlock.isUnlocked()) return
        when (val alarm = alarmFor(stores.runtime.current().reminder)) {
            is ReminderAlarm.At -> devices.alarms.setAt(alarm.due.atZone(devices.clock.zone).toInstant(), alarmOperation())
            ReminderAlarm.None -> devices.alarms.cancel(alarmOperation())
        }
    }

    suspend fun turnSoundOn() {
        stores.runtime.update { it.copy(expected = ExpectedChange.Pending(RingerMode.NORMAL, devices.clock.instant())) }
        devices.ringer.setMode(RingerMode.NORMAL)
        endPeriod()
    }

    fun dismiss() = cancelNotification(context, NotificationIds.REMINDER)

    private suspend fun alarmFor(state: ReminderState): ReminderAlarm {
        val settings = stores.settings.current()
        return SilentReminderPolicy.alarmFor(state, ReminderTiming(settings.reminderDelay, settings.sleep), devices.clock.zone)
    }

    private suspend fun remind(delay: Duration) {
        post(delay)
        stores.runtime.update { it.copy(reminder = markReminded(it.reminder)) }
    }

    // The period may have ended while the notification was being posted; an ended period stays ended.
    private fun markReminded(state: ReminderState): ReminderState =
        if (state is ReminderState.Silent) state.copy(reminded = true) else state

    private fun post(delay: Duration) {
        val notification = NotificationCompat.Builder(context, Channels.REMINDER)
            .setSmallIcon(R.drawable.ic_stat_raabta)
            .setContentTitle("Phone has been silent for ${SilentReminderPolicy.describe(delay)}")
            .setContentText("Turn the sound back on?")
            .setContentIntent(openAppIntent(context))
            .addAction(0, "Turn sound on", action(ReminderActionReceiver.TURN_SOUND_ON))
            .addAction(0, "Keep silent", action(ReminderActionReceiver.KEEP_SILENT))
            .setAutoCancel(true)
            .build()
        postNotification(context, NotificationIds.REMINDER, notification)
    }

    private fun alarmOperation(): PendingIntent = PendingIntent.getBroadcast(
        context, 1, Intent(context, ReminderAlarmReceiver::class.java),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    private fun action(name: String): PendingIntent = PendingIntent.getBroadcast(
        context, name.hashCode(), Intent(context, ReminderActionReceiver::class.java).setAction(name),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )
}

class ReminderStores @Inject constructor(val runtime: RuntimeRepository, val settings: SettingsRepository)

class ReminderDevices @Inject constructor(
    val alarms: ExactAlarms,
    val ringer: RingerControl,
    val clock: Clock,
    val unlock: UserUnlock,
)
