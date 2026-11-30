package com.hotmail.arehmananis.raabta.system

import android.app.Application
import android.content.ActivityNotFoundException
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContract
import androidx.core.app.ActivityOptionsCompat
import androidx.test.core.app.ApplicationProvider
import kotlin.test.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowToast

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class PickerLauncherTest {

    private val context: Application = ApplicationProvider.getApplicationContext()

    @Test
    fun missing_picker_shows_explanation_instead_of_crashing() {
        val launcher = FakeLauncher(missing = true)

        launcher.launchOrExplain("input", context, "This phone has no picker.")

        assertEquals("This phone has no picker.", ShadowToast.getTextOfLatestToast())
    }

    @Test
    fun available_picker_launches_without_explanation() {
        val launcher = FakeLauncher(missing = false)

        launcher.launchOrExplain("input", context, "This phone has no picker.")

        assertEquals(listOf("input"), launcher.launched)
        assertEquals(0, ShadowToast.shownToastCount())
    }

    private class FakeLauncher(private val missing: Boolean) : ActivityResultLauncher<String>() {
        val launched = mutableListOf<String>()

        override fun launch(input: String, options: ActivityOptionsCompat?) {
            if (missing) throw ActivityNotFoundException()
            launched += input
        }

        override fun unregister() = Unit

        override val contract: ActivityResultContract<String, *>
            get() = throw UnsupportedOperationException()
    }
}
