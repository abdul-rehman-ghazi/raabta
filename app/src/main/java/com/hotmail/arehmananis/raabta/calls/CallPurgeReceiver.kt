package com.hotmail.arehmananis.raabta.calls

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.hotmail.arehmananis.raabta.di.ApplicationScope
import com.hotmail.arehmananis.raabta.namaz.runAsync
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope

@AndroidEntryPoint
class CallPurgeReceiver : BroadcastReceiver() {
    @Inject lateinit var callMemory: CallMemory
    @Inject @ApplicationScope lateinit var scope: CoroutineScope

    override fun onReceive(context: Context, intent: Intent) = runAsync(scope) { callMemory.purgeExpired() }
}
