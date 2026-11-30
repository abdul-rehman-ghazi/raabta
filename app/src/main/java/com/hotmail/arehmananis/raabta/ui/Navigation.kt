package com.hotmail.arehmananis.raabta.ui

import androidx.compose.runtime.Composable
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import com.hotmail.arehmananis.raabta.ui.home.HomeScreen
import com.hotmail.arehmananis.raabta.ui.setup.SetupScreen
import kotlinx.serialization.Serializable

@Serializable data object Setup : NavKey
@Serializable data object Home : NavKey
@Serializable data object Contacts : NavKey
@Serializable data object Sleep : NavKey
@Serializable data object SettingsScreenKey : NavKey
@Serializable data object NamazTimes : NavKey

@Composable
fun RaabtaNavigation(extraEntries: ExtraEntries = ExtraEntries.None) {
    val backStack = rememberNavBackStack(Home)
    NavDisplay(
        backStack = backStack,
        onBack = { backStack.removeLastOrNull() },
        entryDecorators = listOf(rememberSaveableStateHolderNavEntryDecorator(), rememberViewModelStoreNavEntryDecorator()),
        entryProvider = entryProvider {
            entry<Home> {
                HomeScreen(
                    openSetup = { backStack.add(Setup) },
                    open = { key -> backStack.add(key) },
                )
            }
            entry<Setup> {
                SetupScreen(
                    openNamazTimes = { backStack.add(NamazTimes) },
                    done = { backStack.removeLastOrNull() },
                )
            }
            extraEntries.register(this, back = { backStack.removeLastOrNull() })
        },
    )
}

/** Screens added by later features; keeps this file's wiring stable as screens arrive. */
fun interface ExtraEntries {
    fun register(scope: androidx.navigation3.runtime.EntryProviderScope<NavKey>, back: () -> Unit)

    companion object {
        val None = ExtraEntries { _, _ -> }
    }
}
