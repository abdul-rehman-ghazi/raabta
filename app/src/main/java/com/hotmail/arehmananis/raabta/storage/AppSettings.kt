package com.hotmail.arehmananis.raabta.storage

import com.hotmail.arehmananis.raabta.calls.ChosenContact
import com.hotmail.arehmananis.raabta.namaz.NamazKind
import com.hotmail.arehmananis.raabta.namaz.Profile
import com.hotmail.arehmananis.raabta.namaz.RamadanMode
import com.hotmail.arehmananis.raabta.namaz.UnmuteMinutes
import com.hotmail.arehmananis.raabta.namaz.defaultUnmuteTimes
import com.hotmail.arehmananis.raabta.prayer.PrayerSettings
import com.hotmail.arehmananis.raabta.serialization.DayOfWeekAsName
import com.hotmail.arehmananis.raabta.serialization.DurationAsSeconds
import com.hotmail.arehmananis.raabta.sound.SleepSchedule
import java.time.DayOfWeek
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
sealed interface ReminderDelay {
    @Serializable @SerialName("reminder_delay.off") data object Off : ReminderDelay
    @Serializable @SerialName("reminder_delay.after") data class After(@Serializable(with = DurationAsSeconds::class) val delay: Duration) : ReminderDelay
}

@Serializable
sealed interface RingtoneChoice {
    @Serializable @SerialName("ringtone.default") data object SystemDefault : RingtoneChoice
    @Serializable @SerialName("ringtone.picked") data class Picked(val uri: String) : RingtoneChoice
}

@Serializable
data class AppSettings(
    val setupCompleted: Boolean = false,
    val profile: Profile = Profile.MALE,
    val unmuteTimes: Map<NamazKind, UnmuteMinutes> = defaultUnmuteTimes(Profile.MALE),
    val weekendDays: Set<@Serializable(with = DayOfWeekAsName::class) DayOfWeek> =
        setOf(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY),
    val ramadanMode: RamadanMode = RamadanMode.AUTO,
    val prayer: PrayerSettings = PrayerSettings(),
    @Serializable(with = DurationAsSeconds::class) val repeatWindow: Duration = 5.minutes,
    val reminderDelay: ReminderDelay = ReminderDelay.After(60.minutes),
    val ringtone: RingtoneChoice = RingtoneChoice.SystemDefault,
    val sleep: SleepSchedule = SleepSchedule(),
    val chosenContacts: List<ChosenContact> = emptyList(),
)
