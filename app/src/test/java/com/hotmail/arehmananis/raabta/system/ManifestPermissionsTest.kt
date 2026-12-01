package com.hotmail.arehmananis.raabta.system

import android.content.Context
import android.content.pm.PackageManager
import androidx.test.core.app.ApplicationProvider
import kotlin.test.assertContains
import kotlin.test.assertFalse
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ManifestPermissionsTest {

    private val context: Context = ApplicationProvider.getApplicationContext()

    @Test
    fun manifest_does_not_request_call_log() {
        assertNotRequested("android.permission.READ_CALL_LOG")
    }

    @Test
    fun manifest_does_not_request_use_exact_alarm() {
        assertNotRequested("android.permission.USE_EXACT_ALARM")
    }

    @Test
    fun manifest_does_not_request_battery_exemption() {
        assertNotRequested("android.permission.REQUEST_IGNORE_BATTERY_OPTIMIZATIONS")
    }

    @Test
    fun manifest_does_not_request_internet() {
        assertNotRequested("android.permission.INTERNET")
    }

    @Test
    fun schedule_exact_alarm_is_requested_on_every_api() {
        assertContains(requestedPermissions(), "android.permission.SCHEDULE_EXACT_ALARM")
    }

    private fun assertNotRequested(permission: String) {
        assertFalse(permission in requestedPermissions(), "$permission must not be requested")
    }

    private fun requestedPermissions(): List<String> =
        context.packageManager
            .getPackageInfo(context.packageName, PackageManager.GET_PERMISSIONS)
            .requestedPermissions
            .orEmpty()
            .toList()
}
