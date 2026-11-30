package com.hotmail.arehmananis.raabta.ui.namaz

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.location.Location
import android.location.LocationManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hotmail.arehmananis.raabta.namaz.LearnedSlot
import com.hotmail.arehmananis.raabta.namaz.NamazKind
import com.hotmail.arehmananis.raabta.namaz.RamadanMode
import com.hotmail.arehmananis.raabta.namaz.label
import com.hotmail.arehmananis.raabta.namaz.recognisesNamazFromSilence
import com.hotmail.arehmananis.raabta.prayer.AsrMethod
import com.hotmail.arehmananis.raabta.prayer.CalcMethod
import com.hotmail.arehmananis.raabta.prayer.LocationSetting
import com.hotmail.arehmananis.raabta.prayer.PrayerLocation
import com.hotmail.arehmananis.raabta.ui.ChoiceGroup
import com.hotmail.arehmananis.raabta.ui.Choices
import com.hotmail.arehmananis.raabta.ui.MinutesStepper
import com.hotmail.arehmananis.raabta.ui.RaabtaScaffold
import com.hotmail.arehmananis.raabta.ui.SectionCard
import java.time.DayOfWeek
import java.time.format.TextStyle
import java.util.Locale
import java.util.function.Consumer
import kotlin.time.Duration.Companion.minutes

@Composable
fun NamazTimesScreen(back: () -> Unit, viewModel: NamazTimesViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val settings = state.settings
    RaabtaScaffold(title = "Namaz & unmute times", back = back) {
        LocationSection(settings.prayer.location, state.cities, viewModel)
        MethodSection(settings.prayer.method, settings.prayer.asr, viewModel)
        WeekendAndRamadan(settings.weekendDays, settings.ramadanMode, viewModel)
        SectionCard("Today") {
            if (state.today.isEmpty()) Text("Set a location to see prayer times.")
            state.today.forEach { TodayRow(it) }
        }
        SectionCard("Unmute after (minutes)") {
            kindsFor(settings.profile).forEach { kind ->
                val minutes = settings.unmuteTimes[kind] ?: fallbackMinutes()
                Text(kind.label(), style = MaterialTheme.typography.titleSmall)
                MinutesStepper("Weekdays", minutes.weekday.inWholeMinutes, 5L..120L, 5L) { viewModel.setMinutes(kind, minutes.copy(weekday = it.minutes)) }
                MinutesStepper("Weekends", minutes.weekend.inWholeMinutes, 5L..120L, 5L) { viewModel.setMinutes(kind, minutes.copy(weekend = it.minutes)) }
            }
        }
        if (settings.profile.recognisesNamazFromSilence()) LearnedTimesSection(state.learned, viewModel)
    }
}

@Composable
private fun LearnedTimesSection(learned: List<LearnedSlot>, viewModel: NamazTimesViewModel) {
    SectionCard("Learned times") {
        if (learned.isEmpty()) Text("Nothing learned yet. Raabta learns after about 3 similar namaz silences.")
        learned.forEach { slot -> LearnedRow(slot) { viewModel.resetSlot(slot.key) } }
    }
}

@Composable
private fun TodayRow(prayer: TodayPrayer) {
    Row(Modifier.fillMaxWidth().heightIn(min = 40.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(prayer.label, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
        Text("${prayer.time}", style = MaterialTheme.typography.titleMedium)
    }
}

@Composable
private fun LearnedRow(slot: LearnedSlot, reset: () -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(
            "${slot.key.kind.label()} · ${slot.key.dayType.name.lowercase()} · +${slot.typicalOffset.inWholeMinutes} min · ${slot.sampleCount} samples",
            modifier = Modifier.weight(1f),
        )
        TextButton(onClick = reset) { Text("Reset") }
    }
}

@Composable
private fun LocationSection(location: LocationSetting, cities: List<PrayerLocation>, viewModel: NamazTimesViewModel) {
    val context = LocalContext.current
    var query by remember { mutableStateOf("") }
    val askLocation = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) currentLocation(context) { viewModel.setLocation(it) }
    }
    SectionCard("Location") {
        Text(if (location is LocationSetting.Chosen) location.location.label else "Not set")
        Button(onClick = { askLocation.launch(Manifest.permission.ACCESS_COARSE_LOCATION) }, modifier = Modifier.fillMaxWidth()) {
            Text("Use current location")
        }
        OutlinedTextField(
            value = query,
            onValueChange = { query = it; viewModel.search(it) },
            label = { Text("Or search a city") },
            modifier = Modifier.fillMaxWidth(),
        )
        if (query.isNotBlank()) {
            cities.take(6).forEach { city ->
                CityRow(city) { viewModel.setLocation(city); query = "" }
            }
        }
    }
}

@Composable
private fun CityRow(city: PrayerLocation, choose: () -> Unit) {
    Text(
        city.label,
        style = MaterialTheme.typography.bodyLarge,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clickable(role = Role.Button, onClick = choose)
            .padding(horizontal = 8.dp, vertical = 12.dp),
    )
}

@Composable
private fun MethodSection(method: CalcMethod, asr: AsrMethod, viewModel: NamazTimesViewModel) {
    var open by remember { mutableStateOf(false) }
    SectionCard("Calculation") {
        OutlinedButton(onClick = { open = true }) { Text("Method: ${method.name.lowercase().replace('_', ' ')}") }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            CalcMethod.entries.forEach { option ->
                DropdownMenuItem(
                    text = { Text(option.name.lowercase().replace('_', ' ')) },
                    onClick = { viewModel.updatePrayer { it.copy(method = option) }; open = false },
                )
            }
        }
        ChoiceGroup(Choices(AsrMethod.entries, asr) { "Asr: ${it.name.lowercase()}" }) { option -> viewModel.updatePrayer { it.copy(asr = option) } }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WeekendAndRamadan(weekend: Set<DayOfWeek>, ramadan: RamadanMode, viewModel: NamazTimesViewModel) {
    SectionCard("Weekend days") {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            DayOfWeek.entries.forEach { day ->
                FilterChip(
                    selected = day in weekend,
                    onClick = { viewModel.update { it.copy(weekendDays = if (day in weekend) weekend - day else weekend + day) } },
                    label = { Text(day.getDisplayName(TextStyle.SHORT, Locale.getDefault())) },
                )
            }
        }
    }
    SectionCard("Ramadan (longer Isha for Taraweeh)") {
        ChoiceGroup(Choices(RamadanMode.entries, ramadan) { it.name.lowercase() }) { mode -> viewModel.update { it.copy(ramadanMode = mode) } }
    }
}

/** One coarse fix, never background tracking: prayer times only need the city-level position. */
@SuppressLint("MissingPermission")
private fun currentLocation(context: Context, onFound: (PrayerLocation) -> Unit) {
    val manager = context.getSystemService(LocationManager::class.java)
    val deliver = { location: Location? ->
        location?.let { onFound(PrayerLocation("Current location", it.latitude, it.longitude)) }
        Unit
    }
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) {
        deliver(manager.getLastKnownLocation(LocationManager.NETWORK_PROVIDER) ?: manager.getLastKnownLocation(LocationManager.GPS_PROVIDER))
        return
    }
    val provider = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) LocationManager.FUSED_PROVIDER else LocationManager.NETWORK_PROVIDER
    manager.getCurrentLocation(provider, null, context.mainExecutor, Consumer { deliver(it) })
}
