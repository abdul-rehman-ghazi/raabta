package com.hotmail.arehmananis.raabta.ui.setup

import android.Manifest
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.activity.compose.ManagedActivityResultLauncher
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hotmail.arehmananis.raabta.namaz.Profile
import com.hotmail.arehmananis.raabta.namaz.buttonFallback
import com.hotmail.arehmananis.raabta.namaz.needsPrayerLocation
import com.hotmail.arehmananis.raabta.system.SetupIntents
import com.hotmail.arehmananis.raabta.system.SetupItem
import com.hotmail.arehmananis.raabta.system.autostartAdvice
import com.hotmail.arehmananis.raabta.ui.ChoiceGroup
import com.hotmail.arehmananis.raabta.ui.Choices
import com.hotmail.arehmananis.raabta.ui.RaabtaScaffold
import com.hotmail.arehmananis.raabta.ui.SectionCard

@Composable
fun SetupScreen(openNamazTimes: () -> Unit, done: () -> Unit, viewModel: SetupViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LifecycleResumeEffect(Unit) {
        viewModel.refresh()
        onPauseOrDispose { }
    }
    RaabtaScaffold(title = "Set up Raabta", back = null) {
        ProfileCard(state.profile, viewModel::chooseProfile)
        SetupChecklist(state, openNamazTimes)
        SectionCard("Keep Raabta running") {
            Text(autostartAdvice(Build.MANUFACTURER))
            val context = LocalContext.current
            FilledTonalButton(onClick = { context.launch(SetupIntents.autostart(context)) }) { Text("Open settings") }
        }
        Button(onClick = { viewModel.finish(done) }, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)) { Text("Done") }
    }
}

@Composable
private fun SetupChecklist(state: SetupUiState, openNamazTimes: () -> Unit) {
    if (state.missing.isEmpty()) SectionCard("Permissions") { Text(allSetMessage(state.optional)) }
    state.missing.forEach { SetupRow(it, state.profile, openNamazTimes) }
    state.optional.forEach { SetupRow(it, state.profile, openNamazTimes) }
}

internal fun allSetMessage(optional: List<SetupItem>): String =
    if (optional.isEmpty()) "Everything is set." else "All required items are set."

@Composable
private fun ProfileCard(selected: Profile, choose: (Profile) -> Unit) {
    SectionCard("Who uses this phone?") {
        ChoiceGroup(Choices(Profile.entries, selected, ::profileLabel), choose)
        Text(
            "This sets the default unmute minutes for each prayer. You can change them later.",
            style = MaterialTheme.typography.bodySmall,
        )
    }
}

private fun profileLabel(profile: Profile): String = when (profile) {
    Profile.MALE -> "Male — prays at the mosque"
    Profile.FEMALE -> "Female — prays at home"
}

@Composable
private fun SetupRow(item: SetupItem, profile: Profile, openNamazTimes: () -> Unit) {
    val context = LocalContext.current
    val requestPermissions = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { }
    val actions = SetupActions(context, requestPermissions, openNamazTimes)
    SectionCard(title(item, profile)) {
        Explanation(item, profile)
        FilledTonalButton(onClick = { actions.run(item) }) { Text(if (item == SetupItem.LOCATION) "Set location" else "Allow") }
    }
}

private class SetupActions(
    private val context: Context,
    private val requestPermissions: ManagedActivityResultLauncher<Array<String>, Map<String, Boolean>>,
    private val openNamazTimes: () -> Unit,
) {
    fun run(item: SetupItem) = when (item) {
        SetupItem.NOTIFICATION_ACCESS -> context.launch(SetupIntents.notificationAccess(context))
        SetupItem.DND_ACCESS -> context.launch(SetupIntents.dndAccess())
        SetupItem.PHONE_AND_CALL_LOG ->
            requestPermissions.launch(arrayOf(Manifest.permission.READ_PHONE_STATE, Manifest.permission.READ_CALL_LOG))
        SetupItem.CONTACTS -> requestPermissions.launch(arrayOf(Manifest.permission.READ_CONTACTS))
        SetupItem.NOTIFICATIONS -> requestPermissions.launch(notificationPermission())
        SetupItem.EXACT_ALARMS -> context.launch(SetupIntents.exactAlarms(context))
        SetupItem.BATTERY -> context.launch(SetupIntents.battery(context))
        SetupItem.LOCATION -> openNamazTimes()
    }
}

private fun title(item: SetupItem, profile: Profile): String = when (item) {
    SetupItem.NOTIFICATION_ACCESS -> "Notification access (WhatsApp calls)"
    SetupItem.DND_ACCESS -> "Do Not Disturb access (to unmute after namaz)"
    SetupItem.PHONE_AND_CALL_LOG -> "Phone and call log (who is calling)"
    SetupItem.CONTACTS -> "Contacts (chosen contacts and caller names)"
    SetupItem.NOTIFICATIONS -> "Notifications"
    SetupItem.EXACT_ALARMS -> "Alarms and reminders (unmute on time)"
    SetupItem.BATTERY -> "Unrestricted battery"
    SetupItem.LOCATION -> if (profile.needsPrayerLocation()) "Prayer location" else "Prayer location (optional)"
}

@Composable
private fun Explanation(item: SetupItem, profile: Profile) = when (item) {
    SetupItem.NOTIFICATION_ACCESS ->
        Hint("If the switch is greyed out: App info → ⋮ → Allow restricted settings, then come back.")
    SetupItem.LOCATION -> Hint(locationHint(profile))
    else -> Unit
}

private fun locationHint(profile: Profile): String {
    if (profile.needsPrayerLocation()) return "Until it's set, only the Namaz button works. You can set it later."
    val fallbackMinutes = profile.buttonFallback().inWholeMinutes
    return "Without it, the Namaz button silences for $fallbackMinutes minutes. You can set it later."
}

@Composable
private fun Hint(text: String) = Text(text, style = MaterialTheme.typography.bodySmall)

private fun notificationPermission(): Array<String> =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) arrayOf(Manifest.permission.POST_NOTIFICATIONS) else emptyArray()

private fun Context.launch(intent: Intent) = startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
