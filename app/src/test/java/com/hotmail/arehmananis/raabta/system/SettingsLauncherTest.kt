package com.hotmail.arehmananis.raabta.system

import android.app.Application
import android.content.ComponentName
import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.pm.ResolveInfo
import android.provider.Settings
import androidx.test.core.app.ApplicationProvider
import kotlin.test.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowToast

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class SettingsLauncherTest {

    private val context: Application = ApplicationProvider.getApplicationContext()
    private val missingScreen = Intent().setComponent(ComponentName("com.example.gone", "com.example.gone.Screen"))
    private val appDetails = SetupIntents.appDetails(context)

    @Before
    fun failWhenNoActivityHandlesAnIntent() {
        shadowOf(context).checkActivities(true)
        shadowOf(context.packageManager).addResolveInfoForIntent(appDetails, resolveInfoFor())
    }

    @Test
    fun missing_first_screen_opens_the_next_candidate() {
        context.openFirstAvailable(listOf(missingScreen, appDetails))

        assertEquals(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, shadowOf(context).nextStartedActivity.action)
    }

    @Test
    fun no_available_screen_does_not_crash() {
        context.openFirstAvailable(listOf(missingScreen))

        assertEquals("Couldn't open settings on this phone.", ShadowToast.getTextOfLatestToast())
    }

    @Test
    fun available_screen_shows_no_toast() {
        context.openFirstAvailable(listOf(appDetails))

        assertEquals(0, ShadowToast.shownToastCount())
    }

    private fun resolveInfoFor(): ResolveInfo = ResolveInfo().apply {
        activityInfo = ActivityInfo().apply {
            packageName = "com.android.settings"
            name = "Details"
        }
    }
}
