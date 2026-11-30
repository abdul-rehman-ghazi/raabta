package com.hotmail.arehmananis.raabta.storage

import java.time.DateTimeException
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

object AppJson {

    val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun encodeSettings(settings: AppSettings): String = json.encodeToString(AppSettings.serializer(), settings)

    // A damaged file must not brick the app; falling back to defaults is recoverable from the settings screens.
    fun decodeSettingsOrDefault(text: String): AppSettings =
        decodeOr(AppSettings()) { json.decodeFromString(AppSettings.serializer(), text) }

    fun encodeRuntime(state: RuntimeState): String = json.encodeToString(RuntimeState.serializer(), state)

    fun decodeRuntimeOrDefault(text: String): RuntimeState =
        decodeOr(RuntimeState()) { json.decodeFromString(RuntimeState.serializer(), text) }

    private fun <T> decodeOr(fallback: T, decode: () -> T): T =
        try {
            decode()
        } catch (_: SerializationException) {
            fallback
        } catch (_: IllegalArgumentException) {
            fallback
        } catch (_: DateTimeException) {
            fallback
        }
}
