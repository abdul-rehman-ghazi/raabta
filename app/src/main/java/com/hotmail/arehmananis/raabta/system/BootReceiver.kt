package com.hotmail.arehmananis.raabta.system

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.hotmail.arehmananis.raabta.di.ApplicationScope
import com.hotmail.arehmananis.raabta.namaz.NamazController
import com.hotmail.arehmananis.raabta.namaz.runAsync
import com.hotmail.arehmananis.raabta.reminder.SilentReminder
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope

/**
 * Re-arms the unmute and the reminder only. Android 17 blocks audio and volume changes made from BOOT_COMPLETED
 * itself. LOCKED_BOOT_COMPLETED arrives before the first unlock, when only the unmute (device-protected runtime
 * state) can be re-armed; the reminder needs settings and waits for BOOT_COMPLETED after the unlock.
 */
@AndroidEntryPoint
class BootReceiver : BroadcastReceiver() {
    @Inject lateinit var controller: NamazController
    @Inject lateinit var reminder: SilentReminder
    @Inject @ApplicationScope lateinit var scope: CoroutineScope

    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            Intent.ACTION_LOCKED_BOOT_COMPLETED -> runAsync(scope) { controller.rearmAfterBoot() }
            Intent.ACTION_BOOT_COMPLETED, Intent.ACTION_MY_PACKAGE_REPLACED -> runAsync(scope) { rearmAll() }
        }
    }

    private suspend fun rearmAll() {
        controller.rearmAfterBoot()
        reminder.rearm()
    }
}
