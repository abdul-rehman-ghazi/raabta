package com.hotmail.arehmananis.raabta.ui

import androidx.compose.runtime.Composable
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import com.hotmail.arehmananis.raabta.ui.contacts.ContactsScreen
import com.hotmail.arehmananis.raabta.ui.home.HomeScreen
import com.hotmail.arehmananis.raabta.ui.namaz.NamazTimesScreen
import com.hotmail.arehmananis.raabta.ui.settings.SettingsScreen
import com.hotmail.arehmananis.raabta.ui.setup.SetupScreen
import com.hotmail.arehmananis.raabta.ui.sleep.SleepScreen
import kotlinx.serialization.Serializable

@Serializable data object Setup : NavKey
@Serializable data object Home : NavKey
@Serializable data object Contacts : NavKey
@Serializable data object Sleep : NavKey
@Serializable data object SettingsScreenKey : NavKey
@Serializable data object NamazTimes : NavKey

@Composable
fun RaabtaNavigation() {
    val backStack = rememberNavBackStack(Home)
    val back: () -> Unit = { backStack.removeLastOrNull() }
    NavDisplay(
        backStack = backStack,
        onBack = back,
        entryDecorators = listOf(rememberSaveableStateHolderNavEntryDecorator(), rememberViewModelStoreNavEntryDecorator()),
        entryProvider = entryProvider {
            entry<Home> { HomeScreen(openSetup = { backStack.add(Setup) }, open = { key -> backStack.add(key) }) }
            entry<Setup> { SetupScreen(openNamazTimes = { backStack.add(NamazTimes) }, done = back) }
            entry<Contacts> { ContactsScreen(back) }
            entry<Sleep> { SleepScreen(back) }
            entry<SettingsScreenKey> { SettingsScreen(back) }
            entry<NamazTimes> { NamazTimesScreen(back) }
        },
    )
}
