package com.hotmail.arehmananis.raabta.system

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import com.hotmail.arehmananis.raabta.calls.CallWatchService

/** Settings screens for the items the user has to switch on by hand. */
object SetupIntents {

    fun notificationAccess(context: Context): Intent {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
        return Intent(Settings.ACTION_NOTIFICATION_LISTENER_DETAIL_SETTINGS)
            .putExtra(
                Settings.EXTRA_NOTIFICATION_LISTENER_COMPONENT_NAME,
                ComponentName(context, CallWatchService::class.java).flattenToString(),
            )
    }

    fun dndAccess(): Intent = Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS)

    fun exactAlarms(context: Context): Intent {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return appDetails(context)
        return Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, packageUri(context))
    }

    fun battery(context: Context): Intent =
        Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, packageUri(context))

    fun appDetails(context: Context): Intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, packageUri(context))

    /** Xiaomi hides Autostart in its Security app; other makers fall back to the app's details page. */
    fun autostart(context: Context): Intent {
        if (Build.MANUFACTURER.lowercase() != "xiaomi") return appDetails(context)
        return Intent().setComponent(
            ComponentName("com.miui.securitycenter", "com.miui.permcenter.autostart.AutoStartManagementActivity"),
        )
    }

    private fun packageUri(context: Context): Uri = Uri.parse("package:${context.packageName}")
}

/** Maker-specific steps that keep Android from killing call watching in the background. */
fun autostartAdvice(manufacturer: String): String = when (manufacturer.lowercase()) {
    "xiaomi", "redmi", "poco" ->
        "Xiaomi: turn Autostart on for Raabta, set Battery saver to \"No restrictions\", and lock Raabta in Recents (pull its card down)."
    "oppo", "realme", "oneplus" ->
        "Oppo/Realme: allow Auto launch and set battery usage to \"Allow background activity\"."
    "vivo" -> "Vivo: allow Autostart and \"High background power consumption\" for Raabta."
    "samsung" -> "Samsung: in Battery, set Raabta to \"Unrestricted\" and keep it off the Sleeping apps list."
    else -> "Set Raabta's battery usage to Unrestricted so call watching keeps running."
}
