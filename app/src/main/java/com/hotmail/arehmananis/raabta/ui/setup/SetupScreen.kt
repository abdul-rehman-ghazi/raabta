package com.hotmail.arehmananis.raabta.ui.setup

import android.Manifest
import android.app.role.RoleManager
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.activity.compose.ManagedActivityResultLauncher
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.ActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hotmail.arehmananis.raabta.namaz.Profile
import com.hotmail.arehmananis.raabta.namaz.buttonFallback
import com.hotmail.arehmananis.raabta.namaz.needsPrayerLocation
import com.hotmail.arehmananis.raabta.system.Disclosure
import com.hotmail.arehmananis.raabta.system.SetupIntents
import com.hotmail.arehmananis.raabta.system.SetupItem
import com.hotmail.arehmananis.raabta.system.autostartAdvice
import com.hotmail.arehmananis.raabta.system.disclosureFor
import com.hotmail.arehmananis.raabta.system.openFirstAvailable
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
            FilledTonalButton(onClick = { context.openFirstAvailable(SetupIntents.autostart(context)) }) { Text("Open settings") }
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
    val requestCallerIdRole = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        requestPhoneStateIfRoleHeld(context, requestPermissions)
    }
    val actions = SetupActions(context, SetupLaunchers(requestPermissions, requestCallerIdRole), openNamazTimes)
    val disclosureGate = remember { DisclosureGate() }
    DisclosureHost(disclosureGate)
    SectionCard(title(item, profile)) {
        Explanation(item, profile)
        FilledTonalButton(onClick = { disclosureGate.requestOrRun(setupDisclosure(item)) { actions.run(item) } }) {
            Text(if (item == SetupItem.LOCATION) "Set location" else "Allow")
        }
        if (item == SetupItem.CALLER_ID) {
            TextButton(onClick = { disclosureGate.requestOrRun(disclosureFor(item), actions::openDefaultApps) }) {
                Text("Open Default apps")
            }
        }
    }
}

// Location is skipped here: its disclosure is shown on the Namaz times screen, right before the permission request.
private fun setupDisclosure(item: SetupItem): Disclosure? = if (item == SetupItem.LOCATION) null else disclosureFor(item)

// Re-checks the role instead of trusting the result code, which varies by maker; a refusal must not be followed by another prompt.
private fun requestPhoneStateIfRoleHeld(
    context: Context,
    requestPermissions: ManagedActivityResultLauncher<Array<String>, Map<String, Boolean>>,
) {
    val roleHeld = context.getSystemService(RoleManager::class.java).isRoleHeld(RoleManager.ROLE_CALL_SCREENING)
    if (!roleHeld) return
    requestPermissions.launch(arrayOf(Manifest.permission.READ_PHONE_STATE))
}

private class SetupLaunchers(
    val requestPermissions: ManagedActivityResultLauncher<Array<String>, Map<String, Boolean>>,
    val requestCallerIdRole: ManagedActivityResultLauncher<Intent, ActivityResult>,
)

private class SetupActions(
    private val context: Context,
    private val launchers: SetupLaunchers,
    private val openNamazTimes: () -> Unit,
) {
    fun run(item: SetupItem) = when (item) {
        SetupItem.NOTIFICATION_ACCESS -> context.openFirstAvailable(SetupIntents.notificationAccess(context))
        SetupItem.DND_ACCESS -> context.openFirstAvailable(SetupIntents.dndAccess(context))
        SetupItem.CALLER_ID -> if (holdsCallerIdRole()) openPhonePermission() else requestCallerIdRole()
        SetupItem.CONTACTS -> launchers.requestPermissions.launch(arrayOf(Manifest.permission.READ_CONTACTS))
        SetupItem.NOTIFICATIONS -> launchers.requestPermissions.launch(notificationPermission())
        SetupItem.EXACT_ALARMS -> context.openFirstAvailable(SetupIntents.exactAlarms(context))
        SetupItem.BATTERY -> context.openFirstAvailable(SetupIntents.battery(context))
        SetupItem.LOCATION -> openNamazTimes()
    }

    fun openDefaultApps() = context.openFirstAvailable(SetupIntents.callerIdApp(context))

    // The role is held, so this row is only shown because Phone is off; a role dialog or permission prompt would do nothing.
    private fun openPhonePermission() = context.openFirstAvailable(listOf(SetupIntents.appDetails(context)))

    private fun holdsCallerIdRole(): Boolean =
        context.getSystemService(RoleManager::class.java).isRoleHeld(RoleManager.ROLE_CALL_SCREENING)

    private fun requestCallerIdRole() {
        val roleManager = context.getSystemService(RoleManager::class.java)
        if (!roleManager.isRoleAvailable(RoleManager.ROLE_CALL_SCREENING)) return openDefaultApps()
        launchers.requestCallerIdRole.launch(roleManager.createRequestRoleIntent(RoleManager.ROLE_CALL_SCREENING))
    }
}

private fun title(item: SetupItem, profile: Profile): String = when (item) {
    SetupItem.NOTIFICATION_ACCESS -> "Notification access (WhatsApp calls)"
    SetupItem.DND_ACCESS -> "Do Not Disturb access (to unmute after namaz)"
    SetupItem.CALLER_ID -> "Caller ID & spam app (phone-call ring-through)"
    SetupItem.CONTACTS -> "Contacts (who is calling)"
    SetupItem.NOTIFICATIONS -> "Notifications"
    SetupItem.EXACT_ALARMS -> "Alarms & reminders (unmute on time)"
    SetupItem.BATTERY -> "Battery: no restrictions"
    SetupItem.LOCATION -> if (profile.needsPrayerLocation()) "Prayer location" else "Prayer location (optional)"
}

@Composable
private fun Explanation(item: SetupItem, profile: Profile) = when (item) {
    SetupItem.NOTIFICATION_ACCESS ->
        Hint("If the switch is greyed out: App info → ⋮ → Allow restricted settings, then come back.")
    SetupItem.CALLER_ID ->
        Hint("Without it, phone calls won't ring through. WhatsApp ring-through, namaz unmute, learning and sleep all still work.")
    SetupItem.CONTACTS -> Hint("Android only shows Raabta calls from saved contacts if it can read contacts.")
    SetupItem.BATTERY -> Hint("Find Raabta in the list (choose All apps if it isn't shown) and pick \"Unrestricted\" or \"Don't optimise\", whichever your phone shows.")
    SetupItem.LOCATION -> Hint(locationHint(profile))
    SetupItem.EXACT_ALARMS -> Hint("Lets Raabta unmute exactly on time. Without it, the sound may come back a few minutes late.")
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
