package com.hotmail.arehmananis.raabta.di

import com.hotmail.arehmananis.raabta.ring.RingPlayer
import com.hotmail.arehmananis.raabta.ring.Ringer
import com.hotmail.arehmananis.raabta.sound.AndroidRingerControl
import com.hotmail.arehmananis.raabta.sound.RingerControl
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
abstract class SoundModule {
    @Binds abstract fun ringer(player: RingPlayer): Ringer
    @Binds abstract fun ringerControl(control: AndroidRingerControl): RingerControl
}
