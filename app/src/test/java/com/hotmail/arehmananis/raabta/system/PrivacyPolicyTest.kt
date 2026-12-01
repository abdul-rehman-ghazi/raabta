package com.hotmail.arehmananis.raabta.system

import android.app.Application
import android.content.Intent
import androidx.test.core.app.ApplicationProvider
import kotlin.test.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowToast

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class PrivacyPolicyTest {

    private val context: Application = ApplicationProvider.getApplicationContext()

    @Test
    fun privacy_policy_opens_the_hosted_page() {
        val intent = privacyPolicyIntent()

        assertEquals(Intent.ACTION_VIEW, intent.action)
        assertEquals("https://abdul-rehman-ghazi.github.io/raabta/privacy/", intent.data.toString())
    }

    @Test
    fun phone_without_a_browser_shows_a_message_instead_of_crashing() {
        shadowOf(context).checkActivities(true)

        context.openOrExplain(privacyPolicyIntent(), "This phone has no web browser.")

        assertEquals("This phone has no web browser.", ShadowToast.getTextOfLatestToast())
    }
}
