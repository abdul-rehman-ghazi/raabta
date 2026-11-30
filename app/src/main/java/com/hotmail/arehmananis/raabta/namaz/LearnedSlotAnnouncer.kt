package com.hotmail.arehmananis.raabta.namaz

import android.content.Context
import androidx.core.app.NotificationCompat
import com.hotmail.arehmananis.raabta.R
import com.hotmail.arehmananis.raabta.storage.RuntimeRepository
import com.hotmail.arehmananis.raabta.storage.SettingsRepository
import com.hotmail.arehmananis.raabta.system.Channels
import com.hotmail.arehmananis.raabta.system.NotificationIds
import com.hotmail.arehmananis.raabta.system.openAppIntent
import com.hotmail.arehmananis.raabta.system.postNotification
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.Clock
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import javax.inject.Inject
import kotlin.time.toJavaDuration

/** Tells the owner once when a prayer slot is learned, so automatic behaviour never arrives as a surprise. */
class LearnedSlotAnnouncer @Inject constructor(
    @ApplicationContext private val context: Context,
    private val schedule: PrayerSchedule,
    private val stores: AnnouncerStores,
    private val clock: Clock,
) {

    suspend fun announceNewSlots() {
        val today = LocalDate.now(clock)
        val slots = schedule.learnedSlots(today)
        val settings = stores.settings.current()
        val fresh = PatternLearner.slotsToAnnounce(settings.profile, slots, stores.runtime.current().announcedSlots)
        if (fresh.isEmpty()) return
        val occurrences = schedule.occurrencesAround(today, settings)
        fresh.forEach { post(slots.getValue(it), occurrences) }
        stores.runtime.update { it.copy(announcedSlots = it.announcedSlots + fresh) }
    }

    private fun post(slot: LearnedSlot, occurrences: List<PrayerOccurrence>) {
        val text = "Learned: ${slot.key.kind.label()} on ${slot.key.dayType.label()}, ${whenText(slot, occurrences)}"
        val notification = NotificationCompat.Builder(context, Channels.LEARNING)
            .setSmallIcon(R.drawable.ic_stat_raabta)
            .setContentTitle(text)
            .setContentText("Raabta will recognise this namaz silence and hold calls at that time.")
            .setContentIntent(openAppIntent(context))
            .setAutoCancel(true)
            .build()
        postNotification(context, NotificationIds.LEARNED_BASE + slot.key.index, notification)
    }

    private fun whenText(slot: LearnedSlot, occurrences: List<PrayerOccurrence>): String {
        val today = occurrences.lastOrNull { it.kind == slot.key.kind }
            ?: return "about ${slot.typicalOffset.inWholeMinutes} min after it begins"
        val typical = LocalTime.ofInstant(today.start.plus(slot.typicalOffset.toJavaDuration()), clock.zone)
        return "about ${typical.format(DateTimeFormatter.ofPattern("HH:mm"))}"
    }
}

class AnnouncerStores @Inject constructor(val runtime: RuntimeRepository, val settings: SettingsRepository)
