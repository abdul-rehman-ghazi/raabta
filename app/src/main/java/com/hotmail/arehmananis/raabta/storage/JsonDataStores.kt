package com.hotmail.arehmananis.raabta.storage

import androidx.datastore.core.DataStore
import androidx.datastore.core.Serializer
import java.io.InputStream
import java.io.OutputStream
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first

object SettingsSerializer : Serializer<AppSettings> {
    override val defaultValue = AppSettings()
    override suspend fun readFrom(input: InputStream) = AppJson.decodeSettingsOrDefault(input.readBytes().decodeToString())
    override suspend fun writeTo(t: AppSettings, output: OutputStream) = output.write(AppJson.encodeSettings(t).encodeToByteArray())
}

object RuntimeSerializer : Serializer<RuntimeState> {
    override val defaultValue = RuntimeState()
    override suspend fun readFrom(input: InputStream) = AppJson.decodeRuntimeOrDefault(input.readBytes().decodeToString())
    override suspend fun writeTo(t: RuntimeState, output: OutputStream) = output.write(AppJson.encodeRuntime(t).encodeToByteArray())
}

class SettingsRepository(private val store: DataStore<AppSettings>) {
    val flow: Flow<AppSettings> = store.data
    suspend fun current(): AppSettings = store.data.first()
    suspend fun update(change: (AppSettings) -> AppSettings) {
        store.updateData(change)
    }
}

class RuntimeRepository(private val store: DataStore<RuntimeState>) {
    val flow: Flow<RuntimeState> = store.data
    suspend fun current(): RuntimeState = store.data.first()
    suspend fun update(change: (RuntimeState) -> RuntimeState) {
        store.updateData(change)
    }
}
