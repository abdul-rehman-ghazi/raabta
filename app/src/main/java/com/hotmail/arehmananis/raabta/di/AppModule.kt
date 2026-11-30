package com.hotmail.arehmananis.raabta.di

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import com.hotmail.arehmananis.raabta.time.SystemZoneClock
import java.time.Clock
import javax.inject.Qualifier
import javax.inject.Singleton
import android.util.Log
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class ApplicationScope

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun clock(): Clock = SystemZoneClock()

    @Provides
    @Singleton
    @ApplicationScope
    fun applicationScope(): CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default + loggingHandler)

    // A failure in one background reaction (e.g. DND access revoked) must be logged, not crash the process.
    private val loggingHandler = CoroutineExceptionHandler { _, error -> Log.e("Raabta", "Background work failed", error) }
}
