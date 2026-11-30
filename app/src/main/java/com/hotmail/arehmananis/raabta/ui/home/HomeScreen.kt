package com.hotmail.arehmananis.raabta.ui.home

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.NavKey
import com.hotmail.arehmananis.raabta.ui.Contacts
import com.hotmail.arehmananis.raabta.ui.NamazTimes
import com.hotmail.arehmananis.raabta.ui.RaabtaScaffold
import com.hotmail.arehmananis.raabta.ui.SectionCard
import com.hotmail.arehmananis.raabta.ui.SettingsScreenKey
import com.hotmail.arehmananis.raabta.ui.Sleep

@Composable
fun HomeScreen(openSetup: () -> Unit, open: (NavKey) -> Unit, viewModel: HomeViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LifecycleResumeEffect(Unit) {
        viewModel.refresh()
        onPauseOrDispose { }
    }
    LaunchedEffect(state.setupCompleted) { if (!state.setupCompleted) openSetup() }
    RaabtaScaffold(title = "Raabta", back = null) {
        Text(soundStatusText(state.soundStatus), style = MaterialTheme.typography.headlineSmall)
        NamazCard(state.namazLine, viewModel::startNamaz, viewModel::endNamaz)
        if (state.warnings.isNotEmpty()) {
            SectionCard("Needs attention") {
                state.warnings.forEach { Text("⚠ $it") }
                OutlinedButton(onClick = openSetup) { Text("Open setup") }
            }
        }
        NavButton("Chosen contacts (${state.chosenCount})") { open(Contacts) }
        NavButton("Namaz & unmute times") { open(NamazTimes) }
        NavButton("Sleep schedule") { open(Sleep) }
        NavButton("Settings") { open(SettingsScreenKey) }
    }
}

@Composable
private fun NamazCard(line: NamazLine, start: () -> Unit, end: () -> Unit) {
    SectionCard("Namaz") {
        when (line) {
            is NamazLine.Running -> {
                Text(runningText(line))
                Button(onClick = end, modifier = Modifier.fillMaxWidth().height(56.dp)) { Text("End namaz now") }
            }
            is NamazLine.Holding -> {
                Text("Calls held for ${line.label} until ${line.until}")
                Button(onClick = start, modifier = Modifier.fillMaxWidth().height(56.dp)) { Text("🕌  Namaz now") }
            }
            NamazLine.Idle ->
                Button(onClick = start, modifier = Modifier.fillMaxWidth().height(56.dp)) { Text("🕌  Namaz now") }
        }
    }
}

@Composable
private fun NavButton(label: String, onClick: () -> Unit) {
    FilledTonalButton(onClick = onClick, modifier = Modifier.fillMaxWidth()) { Text(label) }
}

private fun soundStatusText(status: SoundStatus): String = when (status) {
    SoundStatus.SOUND_ON -> "Sound on"
    SoundStatus.VIBRATE -> "Vibrate · ring-through on"
    SoundStatus.SILENT -> "Silent · ring-through on"
}

private fun runningText(line: NamazLine.Running): String =
    if (line.restoresSound) "${line.prayer} · sound back at ${line.endsAt}" else "${line.prayer} · calls held until ${line.endsAt}"
