package com.hotmail.arehmananis.raabta.ui.setup

import android.Manifest
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hotmail.arehmananis.raabta.namaz.Profile
import com.hotmail.arehmananis.raabta.system.SetupIntents
import com.hotmail.arehmananis.raabta.system.SetupItem
import com.hotmail.arehmananis.raabta.system.autostartAdvice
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
        SectionCard("Permissions") {
            if (state.missing.isEmpty()) Text("Everything is set.")
            state.missing.forEach { SetupRow(it, openNamazTimes) }
        }
        SectionCard("Keep Raabta running") {
            Text(autostartAdvice(Build.MANUFACTURER))
            val context = LocalContext.current
            OutlinedButton(onClick = { context.launch(SetupIntents.autostart(context)) }) { Text("Open settings") }
        }
        Button(onClick = { viewModel.finish(done) }, modifier = Modifier.fillMaxWidth()) { Text("Done") }
    }
}

@Composable
private fun ProfileCard(selected: Profile, choose: (Profile) -> Unit) {
    SectionCard("Who uses this phone?") {
        ProfileOption("Male — prays at the mosque", Profile.MALE, selected, choose)
        ProfileOption("Female — prays at home", Profile.FEMALE, selected, choose)
        Text(
            "This sets the default unmute minutes for each prayer. You can change them later.",
            style = MaterialTheme.typography.bodySmall,
        )
    }
}

@Composable
private fun ProfileOption(label: String, profile: Profile, selected: Profile, choose: (Profile) -> Unit) {
    Row(
        Modifier.fillMaxWidth().selectable(selected = profile == selected, onClick = { choose(profile) }),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected = profile == selected, onClick = { choose(profile) })
        Text(label)
    }
}

@Composable
private fun SetupRow(item: SetupItem, openNamazTimes: () -> Unit) {
    val context = LocalContext.current
    val requestPermissions = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { }
    Text(title(item), style = MaterialTheme.typography.bodyLarge)
    Explanation(item)
    OutlinedButton(onClick = {
        when (item) {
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
    }) { Text(if (item == SetupItem.LOCATION) "Set location" else "Allow") }
}

private fun title(item: SetupItem): String = when (item) {
    SetupItem.NOTIFICATION_ACCESS -> "Notification access (WhatsApp calls)"
    SetupItem.DND_ACCESS -> "Do Not Disturb access (to unmute after namaz)"
    SetupItem.PHONE_AND_CALL_LOG -> "Phone and call log (who is calling)"
    SetupItem.CONTACTS -> "Contacts (chosen contacts and caller names)"
    SetupItem.NOTIFICATIONS -> "Notifications"
    SetupItem.EXACT_ALARMS -> "Alarms and reminders (unmute on time)"
    SetupItem.BATTERY -> "Unrestricted battery"
    SetupItem.LOCATION -> "Prayer location"
}

@Composable
private fun Explanation(item: SetupItem) = when (item) {
    SetupItem.NOTIFICATION_ACCESS ->
        Hint("If the switch is greyed out: App info → ⋮ → Allow restricted settings, then come back.")
    SetupItem.LOCATION -> Hint("Until it's set, only the Namaz button works. You can set it later.")
    else -> Unit
}

@Composable
private fun Hint(text: String) = Text(text, style = MaterialTheme.typography.bodySmall)

private fun notificationPermission(): Array<String> =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) arrayOf(Manifest.permission.POST_NOTIFICATIONS) else emptyArray()

private fun Context.launch(intent: Intent) = startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
