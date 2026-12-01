package com.hotmail.arehmananis.raabta.system

import android.Manifest
import android.app.NotificationManager
import android.app.role.RoleManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.PowerManager
import androidx.core.app.NotificationManagerCompat
import com.hotmail.arehmananis.raabta.prayer.LocationSetting
import com.hotmail.arehmananis.raabta.storage.AppSettings
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

data class SetupStatus(
    val missing: List<SetupItem>,
    val optional: List<SetupItem>,
    val alarmsBlockedByDnd: Boolean,
    val phoneCallsRingThrough: Boolean,
)

class PermissionAudit @Inject constructor(
    @ApplicationContext private val context: Context,
    private val alarms: ExactAlarms,
) {
    private val notificationManager = context.getSystemService(NotificationManager::class.java)

    fun status(settings: AppSettings): SetupStatus {
        val granted = granted(settings)
        return SetupStatus(
            missing = requiredItems(granted, settings.profile),
            optional = optionalItems(granted, settings.profile),
            alarmsBlockedByDnd = alarmsBlockedByDnd(),
            phoneCallsRingThrough = phoneCallsRingThrough(granted),
        )
    }

    private fun granted(settings: AppSettings): Set<SetupItem> = buildSet {
        if (context.packageName in NotificationManagerCompat.getEnabledListenerPackages(context)) add(SetupItem.NOTIFICATION_ACCESS)
        if (notificationManager.isNotificationPolicyAccessGranted) add(SetupItem.DND_ACCESS)
        if (holdsCallerIdRole() && has(Manifest.permission.READ_PHONE_STATE)) add(SetupItem.CALLER_ID)
        if (has(Manifest.permission.READ_CONTACTS)) add(SetupItem.CONTACTS)
        if (canPostNotifications()) add(SetupItem.NOTIFICATIONS)
        if (alarms.canScheduleExact()) add(SetupItem.EXACT_ALARMS)
        if (ignoresBatteryOptimisation()) add(SetupItem.BATTERY)
        if (settings.prayer.location is LocationSetting.Chosen) add(SetupItem.LOCATION)
    }

    private fun alarmsBlockedByDnd(): Boolean {
        val filter = notificationManager.currentInterruptionFilter
        if (filter == NotificationManager.INTERRUPTION_FILTER_NONE) return true
        if (filter != NotificationManager.INTERRUPTION_FILTER_PRIORITY) return false
        val alarmsAllowed = notificationManager.notificationPolicy.priorityCategories and
            NotificationManager.Policy.PRIORITY_CATEGORY_ALARMS != 0
        return !alarmsAllowed
    }

    private fun holdsCallerIdRole(): Boolean =
        context.getSystemService(RoleManager::class.java).isRoleHeld(RoleManager.ROLE_CALL_SCREENING)

    private fun canPostNotifications(): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU || has(Manifest.permission.POST_NOTIFICATIONS)

    private fun ignoresBatteryOptimisation(): Boolean =
        context.getSystemService(PowerManager::class.java).isIgnoringBatteryOptimizations(context.packageName)

    private fun has(permission: String): Boolean =
        context.checkSelfPermission(permission) == PackageManager.PERMISSION_GRANTED
}
