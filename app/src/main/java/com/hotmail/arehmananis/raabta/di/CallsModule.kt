package com.hotmail.arehmananis.raabta.di

import com.hotmail.arehmananis.raabta.calls.AndroidCallEnvironment
import com.hotmail.arehmananis.raabta.calls.IncomingCallHandler
import com.hotmail.arehmananis.raabta.ring.Ringer
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import java.time.Clock
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object CallsModule {

    @Provides
    @Singleton
    fun incomingCallHandler(environment: AndroidCallEnvironment, ringer: Ringer, clock: Clock) =
        IncomingCallHandler(environment, ringer, clock)
}

