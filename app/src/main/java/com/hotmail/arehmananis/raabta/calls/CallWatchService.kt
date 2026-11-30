package com.hotmail.arehmananis.raabta.calls

import android.app.Notification
import android.content.ComponentName
import android.content.IntentFilter
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.telephony.TelephonyManager
import androidx.core.content.ContextCompat
import android.media.AudioManager
import com.hotmail.arehmananis.raabta.di.ApplicationScope
import com.hotmail.arehmananis.raabta.namaz.RingerModeWatcher
import com.hotmail.arehmananis.raabta.namaz.RingerReactions
import com.hotmail.arehmananis.raabta.storage.RuntimeRepository
import dagger.hilt.android.AndroidEntryPoint
import java.time.Clock
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/**
 * The app's always-on component. Android keeps a notification listener bound, which is what lets Raabta notice
 * WhatsApp calls and host the phone-state receiver without a foreground notification of its own.
 */
@AndroidEntryPoint
class CallWatchService : NotificationListenerService() {

    @Inject lateinit var handler: IncomingCallHandler
    @Inject lateinit var lookup: ContactLookup
    @Inject lateinit var runtime: RuntimeRepository
    @Inject lateinit var clock: Clock
    @Inject lateinit var ringerReactions: RingerReactions
    @Inject lateinit var health: ListenerHealth
    @Inject lateinit var recovery: WatchRecovery
    @Inject @ApplicationScope lateinit var scope: CoroutineScope

    private var phoneStateWatcher: PhoneStateWatcher? = null
    private var ringerModeWatcher: RingerModeWatcher? = null

    override fun onListenerConnected() {
        health.connected = true
        scope.launch {
            runtime.update { it.copy(listenerConnectedAt = clock.instant()) }
            ringerReactions.sync()
            recovery.recover()
        }
        registerPhoneStateWatcher()
        registerRingerModeWatcher()
    }

    override fun onListenerDisconnected() {
        health.connected = false
        unregisterWatchers()
        requestRebind(ComponentName(this, CallWatchService::class.java))
    }

    // Every notification on the device arrives here, so only WhatsApp call signals get a coroutine.
    override fun onNotificationPosted(sbn: StatusBarNotification) {
        val signal = WhatsAppCallDetector.classify(sbn.toCallNotification())
        if (signal == WhatsAppCallSignal.Unrelated) return
        scope.launch { dispatch(signal) }
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification) {
        if (!WhatsAppCallDetector.isWatched(sbn.packageName)) return
        scope.launch { handler.onStopped(WhatsAppCallDetector.callIdFor(sbn.key)) }
    }

    override fun onDestroy() {
        unregisterWatchers()
        super.onDestroy()
    }

    private suspend fun dispatch(signal: WhatsAppCallSignal) = when (signal) {
        is WhatsAppCallSignal.Ringing -> handler.onRinging(signal.callId, signal.caller)
        is WhatsAppCallSignal.NotRinging -> handler.onStopped(signal.callId)
        WhatsAppCallSignal.Unrelated -> Unit
    }

    private fun registerPhoneStateWatcher() {
        if (phoneStateWatcher != null) return
        val watcher = PhoneStateWatcher(handler, lookup, scope)
        val filter = IntentFilter(TelephonyManager.ACTION_PHONE_STATE_CHANGED)
        ContextCompat.registerReceiver(this, watcher, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
        phoneStateWatcher = watcher
    }

    private fun registerRingerModeWatcher() {
        if (ringerModeWatcher != null) return
        val watcher = RingerModeWatcher(ringerReactions, scope)
        val filter = IntentFilter(AudioManager.RINGER_MODE_CHANGED_ACTION)
        ContextCompat.registerReceiver(this, watcher, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
        ringerModeWatcher = watcher
    }

    private fun unregisterWatchers() {
        phoneStateWatcher?.let(::unregisterReceiver)
        ringerModeWatcher?.let(::unregisterReceiver)
        phoneStateWatcher = null
        ringerModeWatcher = null
    }
}

private fun StatusBarNotification.toCallNotification() = CallNotification(
    packageName = packageName,
    key = key,
    category = notification.category.orEmpty(),
    title = notification.extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty(),
    hasFullScreenIntent = notification.fullScreenIntent != null,
)
