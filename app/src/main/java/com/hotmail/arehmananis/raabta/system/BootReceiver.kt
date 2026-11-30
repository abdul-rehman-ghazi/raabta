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

/** Re-arms the unmute and the reminder only. Android 17 blocks audio and volume changes made from BOOT_COMPLETED itself. */
@AndroidEntryPoint
class BootReceiver : BroadcastReceiver() {
    @Inject lateinit var controller: NamazController
    @Inject lateinit var reminder: SilentReminder
    @Inject @ApplicationScope lateinit var scope: CoroutineScope

    override fun onReceive(context: Context, intent: Intent) {
        val handled = setOf(Intent.ACTION_BOOT_COMPLETED, Intent.ACTION_MY_PACKAGE_REPLACED)
        if (intent.action !in handled) return
        runAsync(scope) {
            controller.rearmAfterBoot()
            reminder.rearm()
        }
    }
}
