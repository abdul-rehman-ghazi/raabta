package com.hotmail.arehmananis.raabta.ui.settings

import android.app.Activity
import android.content.Intent
import android.media.RingtoneManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.hotmail.arehmananis.raabta.BuildConfig
import com.hotmail.arehmananis.raabta.namaz.Profile
import com.hotmail.arehmananis.raabta.namaz.defaultUnmuteTimes
import com.hotmail.arehmananis.raabta.reminder.SilentReminder
import com.hotmail.arehmananis.raabta.ring.RingPlayer
import com.hotmail.arehmananis.raabta.storage.AppSettings
import com.hotmail.arehmananis.raabta.storage.ReminderDelay
import com.hotmail.arehmananis.raabta.storage.RingtoneChoice
import com.hotmail.arehmananis.raabta.storage.SettingsRepository
import com.hotmail.arehmananis.raabta.system.launchOrExplain
import com.hotmail.arehmananis.raabta.system.openOrExplain
import com.hotmail.arehmananis.raabta.system.privacyPolicyIntent
import com.hotmail.arehmananis.raabta.ui.ChoiceGroup
import com.hotmail.arehmananis.raabta.ui.Choices
import com.hotmail.arehmananis.raabta.ui.RaabtaScaffold
import com.hotmail.arehmananis.raabta.ui.SectionCard
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlin.math.roundToInt
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val settings: SettingsRepository,
    private val player: RingPlayer,
    private val reminder: SilentReminder,
) : ViewModel() {

    val state = settings.flow.stateIn(viewModelScope, SharingStarted.Eagerly, AppSettings())

    fun update(change: (AppSettings) -> AppSettings) = viewModelScope.launch { settings.update(change) }

    fun chooseReminderDelay(delay: ReminderDelay) = viewModelScope.launch {
        settings.update { it.copy(reminderDelay = delay) }
        reminder.rearm()
    }

    fun switchProfile(profile: Profile) = update { it.copy(profile = profile, unmuteTimes = defaultUnmuteTimes(profile)) }

    fun testRing() = player.testRing()

    fun chooseRepeatWindow(window: Duration) = update { it.copy(repeatWindow = window) }
}

@Composable
fun SettingsScreen(back: () -> Unit, viewModel: SettingsViewModel = hiltViewModel()) {
    val settings by viewModel.state.collectAsStateWithLifecycle()
    RaabtaScaffold(title = "Settings", back = back) {
        ProfileSection(settings.profile, viewModel::switchProfile)
        RepeatWindowSection(settings.repeatWindow, viewModel::chooseRepeatWindow)
        ReminderSection(settings.reminderDelay, viewModel::chooseReminderDelay)
        RingtoneSection(settings.ringtone, viewModel::testRing) { choice -> viewModel.update { it.copy(ringtone = choice) } }
        AboutSection()
    }
}

@Composable
private fun AboutSection() {
    val context = LocalContext.current
    SectionCard("About") {
        Text("Raabta ${BuildConfig.VERSION_NAME}")
        OutlinedButton(onClick = { context.openOrExplain(privacyPolicyIntent(), "This phone has no web browser.") }) {
            Text("Privacy policy")
        }
    }
}

// The slider moves locally while dragging and saves once on release, not on every frame.
@Composable
private fun RepeatWindowSection(saved: Duration, save: (Duration) -> Unit) {
    var dragged by remember(saved) { mutableFloatStateOf(saved.inWholeMinutes.toFloat()) }
    SectionCard("Repeat callers") {
        Text("A second call within ${dragged.roundToInt()} min rings through.")
        Slider(
            value = dragged,
            onValueChange = { dragged = it },
            onValueChangeFinished = { save(dragged.roundToInt().minutes) },
            valueRange = 1f..15f,
            steps = 13,
        )
    }
}

@Composable
private fun ProfileSection(profile: Profile, switchTo: (Profile) -> Unit) {
    var pending by remember { mutableStateOf<Profile?>(null) }
    SectionCard("Profile") {
        ChoiceGroup(Choices(Profile.entries, profile, ::profileLabel)) { pending = it }
    }
    val target = pending ?: return
    AlertDialog(
        onDismissRequest = { pending = null },
        title = { Text("Switch to ${profileLabel(target)}?") },
        text = { Text("Unmute times will reset to the ${profileLabel(target)} defaults.") },
        confirmButton = { TextButton(onClick = { switchTo(target); pending = null }) { Text("Switch") } },
        dismissButton = { TextButton(onClick = { pending = null }) { Text("Cancel") } },
    )
}

private fun profileLabel(profile: Profile) = when (profile) {
    Profile.MALE -> "Male"
    Profile.FEMALE -> "Female"
}

@Composable
private fun ReminderSection(current: ReminderDelay, choose: (ReminderDelay) -> Unit) {
    val options = listOf(ReminderDelay.Off) + listOf(30, 60, 120).map { ReminderDelay.After(it.minutes) }
    SectionCard("Remind me when silent for") {
        ChoiceGroup(Choices(options, current, ::reminderLabel), choose)
    }
}

private fun reminderLabel(delay: ReminderDelay): String = when (delay) {
    ReminderDelay.Off -> "Off"
    is ReminderDelay.After -> if (delay.delay.inWholeMinutes >= 60) "${delay.delay.inWholeHours} h" else "${delay.delay.inWholeMinutes} min"
}

@Composable
private fun RingtoneSection(current: RingtoneChoice, testRing: () -> Unit, choose: (RingtoneChoice) -> Unit) {
    val context = LocalContext.current
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode != Activity.RESULT_OK) return@rememberLauncherForActivityResult
        @Suppress("DEPRECATION")
        val uri = result.data?.getParcelableExtra<Uri>(RingtoneManager.EXTRA_RINGTONE_PICKED_URI)
        choose(uri?.let { RingtoneChoice.Picked(it.toString()) } ?: RingtoneChoice.SystemDefault)
    }
    SectionCard("Ring-through sound") {
        Text(if (current is RingtoneChoice.Picked) "Custom ringtone" else "Phone's default ringtone")
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilledTonalButton(onClick = {
                picker.launchOrExplain(
                    Intent(RingtoneManager.ACTION_RINGTONE_PICKER)
                        .putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE, RingtoneManager.TYPE_RINGTONE)
                        .putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_DEFAULT, true),
                    context,
                    "This phone has no ringtone picker.",
                )
            }, modifier = Modifier.weight(1f)) { Text("Choose ringtone") }
            OutlinedButton(onClick = testRing, modifier = Modifier.weight(1f)) {
                Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(ButtonDefaults.IconSize))
                Spacer(Modifier.width(ButtonDefaults.IconSpacing))
                Text("Test ring (5 s)")
            }
        }
    }
}
