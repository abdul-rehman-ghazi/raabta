package com.hotmail.arehmananis.raabta.di

import android.content.Context
import androidx.datastore.core.DataStoreFactory
import androidx.datastore.dataStoreFile
import androidx.room.Room
import com.hotmail.arehmananis.raabta.storage.CALLS_DATABASE_NAME
import com.hotmail.arehmananis.raabta.storage.CallHistoryRepository
import com.hotmail.arehmananis.raabta.storage.CallsDatabase
import com.hotmail.arehmananis.raabta.storage.MIGRATION_1_2
import com.hotmail.arehmananis.raabta.storage.MIGRATION_2_3
import com.hotmail.arehmananis.raabta.storage.ObservationRepository
import com.hotmail.arehmananis.raabta.storage.RaabtaDatabase
import com.hotmail.arehmananis.raabta.storage.RuntimeRepository
import com.hotmail.arehmananis.raabta.storage.RuntimeSerializer
import com.hotmail.arehmananis.raabta.storage.SettingsRepository
import com.hotmail.arehmananis.raabta.storage.SettingsSerializer
import com.hotmail.arehmananis.raabta.storage.deviceProtectedRuntimeFile
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object StorageModule {

    @Provides
    @Singleton
    fun settingsRepository(@ApplicationContext context: Context): SettingsRepository =
        SettingsRepository(DataStoreFactory.create(SettingsSerializer) { context.dataStoreFile("settings.json") })

    @Provides
    @Singleton
    fun runtimeRepository(@ApplicationContext context: Context): RuntimeRepository =
        RuntimeRepository(DataStoreFactory.create(RuntimeSerializer) { deviceProtectedRuntimeFile(context) })

    @Provides
    @Singleton
    fun database(@ApplicationContext context: Context): RaabtaDatabase =
        Room.databaseBuilder(context, RaabtaDatabase::class.java, "raabta.db").addMigrations(MIGRATION_1_2, MIGRATION_2_3).build()

    @Provides
    @Singleton
    fun callsDatabase(@ApplicationContext context: Context): CallsDatabase =
        Room.databaseBuilder(context, CallsDatabase::class.java, CALLS_DATABASE_NAME).build()

    @Provides
    @Singleton
    fun callHistory(database: CallsDatabase) = CallHistoryRepository(database.callRecordDao())

    @Provides
    @Singleton
    fun observations(database: RaabtaDatabase) = ObservationRepository(database.observationDao())
}
