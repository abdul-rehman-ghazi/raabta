package com.hotmail.arehmananis.raabta.ui.sleep

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.hotmail.arehmananis.raabta.reminder.SilentReminder
import com.hotmail.arehmananis.raabta.sound.SleepSchedule
import com.hotmail.arehmananis.raabta.storage.SettingsRepository
import com.hotmail.arehmananis.raabta.time.ClockStyle
import com.hotmail.arehmananis.raabta.time.currentClockStyle
import com.hotmail.arehmananis.raabta.ui.RaabtaScaffold
import com.hotmail.arehmananis.raabta.ui.SectionCard
import com.hotmail.arehmananis.raabta.ui.SwitchRow
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.DayOfWeek
import java.time.LocalTime
import java.time.format.TextStyle
import java.util.Locale
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class SleepViewModel @Inject constructor(
    private val settings: SettingsRepository,
    private val reminder: SilentReminder,
) : ViewModel() {

    val sleep = settings.flow.map { it.sleep }.stateIn(viewModelScope, SharingStarted.Eagerly, SleepSchedule())

    fun update(change: (SleepSchedule) -> SleepSchedule) = viewModelScope.launch {
        settings.update { it.copy(sleep = change(it.sleep)) }
        reminder.rearm()
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SleepScreen(back: () -> Unit, viewModel: SleepViewModel = hiltViewModel()) {
    val sleep by viewModel.sleep.collectAsStateWithLifecycle()
    val style = currentClockStyle()
    RaabtaScaffold(title = "Sleep schedule", back = back) {
        Text("Silence during these hours is normal. Raabta never changes the ringer for sleep.")
        SectionCard("Hours") {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TimeButton("Start ${style.format(sleep.start)}", sleep.start) { time -> viewModel.update { it.copy(start = time) } }
                TimeButton("End ${style.format(sleep.end)}", sleep.end) { time -> viewModel.update { it.copy(end = time) } }
            }
        }
        SectionCard("Nights (the evening it starts)") {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                DayOfWeek.entries.forEach { day ->
                    FilterChip(
                        selected = day in sleep.days,
                        onClick = { viewModel.update { it.copy(days = toggle(it.days, day)) } },
                        label = { Text(day.getDisplayName(TextStyle.SHORT, Locale.getDefault())) },
                    )
                }
            }
        }
        SectionCard("During sleep") {
            SwitchRow("Chosen contacts ring", sleep.chosenContactsRing) { on -> viewModel.update { it.copy(chosenContactsRing = on) } }
            SwitchRow("Repeat callers ring", sleep.repeatCallersRing) { on -> viewModel.update { it.copy(repeatCallersRing = on) } }
        }
    }
}

private fun toggle(days: Set<DayOfWeek>, day: DayOfWeek): Set<DayOfWeek> = if (day in days) days - day else days + day

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RowScope.TimeButton(label: String, initial: LocalTime, onPicked: (LocalTime) -> Unit) {
    var open by remember { mutableStateOf(false) }
    FilledTonalButton(onClick = { open = true }, modifier = Modifier.weight(1f)) { Text(label) }
    if (!open) return
    val state = rememberTimePickerState(initial.hour, initial.minute, is24Hour = currentClockStyle() == ClockStyle.TWENTY_FOUR_HOUR)
    AlertDialog(
        onDismissRequest = { open = false },
        confirmButton = {
            TextButton(onClick = {
                onPicked(LocalTime.of(state.hour, state.minute))
                open = false
            }) { Text("OK") }
        },
        dismissButton = { TextButton(onClick = { open = false }) { Text("Cancel") } },
        text = { TimePicker(state = state) },
    )
}
