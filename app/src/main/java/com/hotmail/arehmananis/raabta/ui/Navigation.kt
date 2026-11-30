package com.hotmail.arehmananis.raabta.ui

import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.IntOffset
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

private const val SLIDE_FRACTION_DENOMINATOR = 3

// Specs are read in composable scope because the transition lambdas are not composable.
private class SharedAxisMotion(
    private val spatialSpec: FiniteAnimationSpec<IntOffset>,
    private val effectsSpec: FiniteAnimationSpec<Float>,
) {
    fun forward(): ContentTransform = slideAndFade(incomingFrom = 1)

    fun backward(): ContentTransform = slideAndFade(incomingFrom = -1)

    private fun slideAndFade(incomingFrom: Int): ContentTransform {
        val enter = slideInHorizontally(spatialSpec) { width -> incomingFrom * width / SLIDE_FRACTION_DENOMINATOR } +
            fadeIn(effectsSpec)
        val exit = slideOutHorizontally(spatialSpec) { width -> -incomingFrom * width / SLIDE_FRACTION_DENOMINATOR } +
            fadeOut(effectsSpec)
        return ContentTransform(enter, exit)
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun rememberSharedAxisMotion(): SharedAxisMotion {
    val motionScheme = MaterialTheme.motionScheme
    return SharedAxisMotion(motionScheme.defaultSpatialSpec(), motionScheme.defaultEffectsSpec())
}

@Composable
fun RaabtaNavigation() {
    val backStack = rememberNavBackStack(Home)
    val back: () -> Unit = { backStack.removeLastOrNull() }
    val motion = rememberSharedAxisMotion()
    NavDisplay(
        backStack = backStack,
        onBack = back,
        transitionSpec = { motion.forward() },
        popTransitionSpec = { motion.backward() },
        predictivePopTransitionSpec = { _ -> motion.backward() },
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
