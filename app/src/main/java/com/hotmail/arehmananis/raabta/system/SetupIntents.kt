package com.hotmail.arehmananis.raabta.system

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import com.hotmail.arehmananis.raabta.calls.CallWatchService

/**
 * Settings screens for the items the user has to switch on by hand. Each function returns the screens to try in
 * order, ending with the app's details page, which every phone has. Pass the list to [openFirstAvailable].
 */
object SetupIntents {

    fun notificationAccess(context: Context): List<Intent> = listOf(notificationAccessScreen(context), appDetails(context))

    fun dndAccess(context: Context): List<Intent> =
        listOf(Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS), appDetails(context))

    fun exactAlarms(context: Context): List<Intent> {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return listOf(appDetails(context))
        return listOf(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, packageUri(context)), appDetails(context))
    }

    fun battery(context: Context): List<Intent> =
        listOf(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS), appDetails(context))

    /** Android stops showing the Caller ID role dialog after repeated refusals; Default apps still lets the user pick Raabta. */
    fun callerIdApp(context: Context): List<Intent> =
        listOf(Intent(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS), appDetails(context))

    fun appDetails(context: Context): Intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, packageUri(context))

    /**
     * Xiaomi hides Autostart in its Security app, and HyperOS moved it, so try the old screen, then the Security app's
     * page for Raabta; other makers go straight to the app's details page.
     */
    fun autostart(context: Context, manufacturer: String = Build.MANUFACTURER): List<Intent> {
        if (!isXiaomi(manufacturer)) return listOf(appDetails(context))
        return listOf(miuiAutostart(), hyperOsAppPage(context), appDetails(context))
    }

    private fun notificationAccessScreen(context: Context): Intent {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
        return Intent(Settings.ACTION_NOTIFICATION_LISTENER_DETAIL_SETTINGS)
            .putExtra(
                Settings.EXTRA_NOTIFICATION_LISTENER_COMPONENT_NAME,
                ComponentName(context, CallWatchService::class.java).flattenToString(),
            )
    }

    private fun isXiaomi(manufacturer: String): Boolean = manufacturer.lowercase() in XIAOMI_BRANDS

    private fun miuiAutostart(): Intent = Intent().setComponent(
        ComponentName(SECURITY_CENTER, "com.miui.permcenter.autostart.AutoStartManagementActivity"),
    )

    private fun hyperOsAppPage(context: Context): Intent = Intent()
        .setComponent(ComponentName(SECURITY_CENTER, "com.miui.appmanager.ApplicationsDetailsActivity"))
        .putExtra("package_name", context.packageName)
        .putExtra("package_label", "Raabta")

    private fun packageUri(context: Context): Uri = Uri.parse("package:${context.packageName}")

    private const val SECURITY_CENTER = "com.miui.securitycenter"
    private val XIAOMI_BRANDS = setOf("xiaomi", "redmi", "poco")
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
