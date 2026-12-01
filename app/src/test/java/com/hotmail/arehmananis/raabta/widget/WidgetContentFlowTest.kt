package com.hotmail.arehmananis.raabta.widget

import androidx.datastore.core.DataStore
import com.hotmail.arehmananis.raabta.namaz.NamazKind
import com.hotmail.arehmananis.raabta.namaz.SlotKey
import com.hotmail.arehmananis.raabta.sound.RingerMode
import com.hotmail.arehmananis.raabta.storage.RuntimeRepository
import com.hotmail.arehmananis.raabta.storage.RuntimeState
import com.hotmail.arehmananis.raabta.time.ClockStyle
import java.time.Clock
import java.time.ZoneOffset
import kotlin.test.assertEquals
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class WidgetContentFlowTest {

    private class InMemoryStore(initial: RuntimeState) : DataStore<RuntimeState> {
        private val state = MutableStateFlow(initial)
        override val data = state
        override suspend fun updateData(transform: suspend (t: RuntimeState) -> RuntimeState): RuntimeState =
            transform(state.value).also { state.value = it }
    }

    private val clock = Clock.system(ZoneOffset.UTC)

    @Test
    fun runtime_change_unrelated_to_the_widget_emits_nothing_new() = runTest(UnconfinedTestDispatcher()) {
        val repository = RuntimeRepository(InMemoryStore(RuntimeState()))
        val emitted = mutableListOf<WidgetContent>()
        val collector = launch { repository.widgetContentFlow(clock) { ClockStyle.TWENTY_FOUR_HOUR }.toList(emitted) }

        repository.update { it.copy(announcedSlots = setOf(SlotKey(NamazKind.ASR))) }
        collector.cancel()

        assertEquals(1, emitted.size)
    }

    @Test
    fun ringer_change_emits_new_content() = runTest(UnconfinedTestDispatcher()) {
        val repository = RuntimeRepository(InMemoryStore(RuntimeState()))
        val emitted = mutableListOf<WidgetContent>()
        val collector = launch { repository.widgetContentFlow(clock) { ClockStyle.TWENTY_FOUR_HOUR }.toList(emitted) }

        repository.update { it.copy(lastKnownRinger = RingerMode.SILENT) }
        collector.cancel()

        assertEquals(listOf("Sound on", "Silent · ring-through on"), emitted.map { it.status })
    }
}
