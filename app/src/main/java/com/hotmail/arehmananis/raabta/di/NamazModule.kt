package com.hotmail.arehmananis.raabta.di

import com.hotmail.arehmananis.raabta.namaz.AlarmUnmute
import com.hotmail.arehmananis.raabta.namaz.HoldingNamazActivity
import com.hotmail.arehmananis.raabta.namaz.NamazActivity
import com.hotmail.arehmananis.raabta.namaz.NamazContext
import com.hotmail.arehmananis.raabta.namaz.NamazController
import com.hotmail.arehmananis.raabta.namaz.NamazNotice
import com.hotmail.arehmananis.raabta.namaz.NamazNotification
import com.hotmail.arehmananis.raabta.namaz.NamazPorts
import com.hotmail.arehmananis.raabta.namaz.NamazStore
import com.hotmail.arehmananis.raabta.namaz.ObservationLog
import com.hotmail.arehmananis.raabta.namaz.RoomObservationLog
import com.hotmail.arehmananis.raabta.namaz.RuntimeNamazStore
import com.hotmail.arehmananis.raabta.namaz.SettingsNamazContext
import com.hotmail.arehmananis.raabta.namaz.UnmuteAlarm
import com.hotmail.arehmananis.raabta.prayer.HijriCalendar
import com.hotmail.arehmananis.raabta.prayer.IcuHijriCalendar
import com.hotmail.arehmananis.raabta.prayer.PrayerTimesCalculator
import com.hotmail.arehmananis.raabta.sound.RingerControl
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import java.time.Clock
import javax.inject.Inject
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class NamazBindings {
    @Binds abstract fun store(store: RuntimeNamazStore): NamazStore
    @Binds abstract fun alarm(alarm: AlarmUnmute): UnmuteAlarm
    @Binds abstract fun notice(notice: NamazNotification): NamazNotice
    @Binds abstract fun context(context: SettingsNamazContext): NamazContext
    @Binds abstract fun log(log: RoomObservationLog): ObservationLog
    @Binds abstract fun activity(activity: HoldingNamazActivity): NamazActivity
    @Binds abstract fun hijri(calendar: IcuHijriCalendar): HijriCalendar
}

@Module
@InstallIn(SingletonComponent::class)
object NamazModule {

    @Provides
    fun prayerTimesCalculator() = PrayerTimesCalculator()

    @Provides
    @Singleton
    fun namazController(ringer: RingerControl, adapters: NamazAdapters, clock: Clock): NamazController =
        NamazController(
            NamazPorts(ringer, adapters.store, adapters.alarm, adapters.notice, adapters.context, adapters.log),
            clock,
        )
}

class NamazAdapters @Inject constructor(
    val store: NamazStore,
    val alarm: UnmuteAlarm,
    val notice: NamazNotice,
    val context: NamazContext,
    val log: ObservationLog,
)
