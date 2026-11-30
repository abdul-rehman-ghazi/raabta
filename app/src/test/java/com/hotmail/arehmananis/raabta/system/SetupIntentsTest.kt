package com.hotmail.arehmananis.raabta.system

import android.app.Application
import android.content.ComponentName
import android.provider.Settings
import androidx.test.core.app.ApplicationProvider
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class SetupIntentsTest {

    private val context: Application = ApplicationProvider.getApplicationContext()
    private val appDetails = SetupIntents.appDetails(context)

    @Test
    fun xiaomi_autostart_ends_with_app_details() {
        val candidates = SetupIntents.autostart(context, "Xiaomi")

        assertTrue(candidates.last().filterEquals(appDetails))
    }

    @Test
    fun xiaomi_autostart_tries_miui_then_hyperos_security_app() {
        val candidates = SetupIntents.autostart(context, "Xiaomi")

        assertEquals(
            listOf(
                ComponentName("com.miui.securitycenter", "com.miui.permcenter.autostart.AutoStartManagementActivity"),
                ComponentName("com.miui.securitycenter", "com.miui.appmanager.ApplicationsDetailsActivity"),
                null,
            ),
            candidates.map { it.component },
        )
    }

    @Test
    fun hyperos_page_names_this_app() {
        val hyperOsPage = SetupIntents.autostart(context, "Xiaomi")[1]

        assertEquals(listOf(context.packageName, "Raabta"), listOf("package_name", "package_label").map { hyperOsPage.getStringExtra(it) })
    }

    @Test
    fun redmi_and_poco_count_as_xiaomi() {
        val sizes = listOf("Redmi", "POCO").map { SetupIntents.autostart(context, it).size }

        assertEquals(listOf(3, 3), sizes)
    }

    @Test
    fun other_makers_get_app_details_only() {
        val candidates = SetupIntents.autostart(context, "samsung")

        assertEquals(listOf(Settings.ACTION_APPLICATION_DETAILS_SETTINGS), candidates.map { it.action })
    }

    @Test
    fun battery_falls_back_to_app_details() {
        assertTrue(SetupIntents.battery(context).last().filterEquals(appDetails))
    }
}
