package com.hotmail.arehmananis.raabta.namaz

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.hotmail.arehmananis.raabta.di.ApplicationScope
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlin.time.Duration.Companion.minutes
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/** Runs [work] off the main thread while keeping the broadcast alive until it finishes. */
fun BroadcastReceiver.runAsync(scope: CoroutineScope, work: suspend () -> Unit) {
    val pending = goAsync()
    scope.launch {
        try {
            work()
        } catch (error: Exception) {
            Log.e("Raabta", "Broadcast work failed", error)
        } finally {
            pending.finish()
        }
    }
}

@AndroidEntryPoint
class UnmuteAlarmReceiver : BroadcastReceiver() {
    @Inject lateinit var controller: NamazController
    @Inject @ApplicationScope lateinit var scope: CoroutineScope

    override fun onReceive(context: Context, intent: Intent) = runAsync(scope) { controller.unmuteIfDue() }
}

@AndroidEntryPoint
class NamazActionReceiver : BroadcastReceiver() {
    @Inject lateinit var controller: NamazController
    @Inject lateinit var reactions: RingerReactions
    @Inject @ApplicationScope lateinit var scope: CoroutineScope

    override fun onReceive(context: Context, intent: Intent) = runAsync(scope) {
        when (intent.action) {
            EXTEND -> controller.extendBy(10.minutes)
            KEEP_SILENT -> reactions.keepSilent()
        }
    }

    companion object {
        const val EXTEND = "com.hotmail.arehmananis.raabta.action.EXTEND"
        const val KEEP_SILENT = "com.hotmail.arehmananis.raabta.action.KEEP_SILENT"
    }
}
