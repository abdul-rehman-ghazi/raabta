package com.hotmail.arehmananis.raabta.namaz

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import com.hotmail.arehmananis.raabta.R
import com.hotmail.arehmananis.raabta.system.Channels
import com.hotmail.arehmananis.raabta.system.NotificationIds
import com.hotmail.arehmananis.raabta.system.openAppIntent
import com.hotmail.arehmananis.raabta.system.postNotification

/** Prayer times depend on where the owner is; a timezone change is the cheap signal that they travelled. */
class TimezoneReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_TIMEZONE_CHANGED) return
        val notification = NotificationCompat.Builder(context, Channels.ALERTS)
            .setSmallIcon(R.drawable.ic_stat_raabta)
            .setContentTitle("Looks like you've travelled")
            .setContentText("Update prayer location?")
            .setContentIntent(openAppIntent(context))
            .setAutoCancel(true)
            .build()
        postNotification(context, NotificationIds.TRAVEL, notification)
    }
}
