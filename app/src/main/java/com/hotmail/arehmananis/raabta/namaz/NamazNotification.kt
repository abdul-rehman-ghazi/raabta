package com.hotmail.arehmananis.raabta.namaz

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import com.hotmail.arehmananis.raabta.R
import com.hotmail.arehmananis.raabta.system.Channels
import com.hotmail.arehmananis.raabta.system.NotificationIds
import com.hotmail.arehmananis.raabta.system.cancelNotification
import com.hotmail.arehmananis.raabta.system.openAppIntent
import com.hotmail.arehmananis.raabta.system.postNotification
import com.hotmail.arehmananis.raabta.time.clockStyle
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.Clock
import javax.inject.Inject

class NamazNotification @Inject constructor(
    @ApplicationContext private val context: Context,
    private val clock: Clock,
) : NamazNotice {

    override fun show(session: NamazSession) {
        val notification = NotificationCompat.Builder(context, Channels.NAMAZ)
            .setSmallIcon(R.drawable.ic_stat_raabta)
            .setContentTitle(NamazNoticeText.title(session, clock.zone, context.clockStyle()))
            .setContentText(NamazNoticeText.body(session))
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(openAppIntent(context))
            .addAction(0, "+10 min", action(NamazActionReceiver.EXTEND))
            .addAction(0, "Keep silent", action(NamazActionReceiver.KEEP_SILENT))
            .build()
        postNotification(context, NotificationIds.NAMAZ, notification)
    }

    override fun hide() = cancelNotification(context, NotificationIds.NAMAZ)

    private fun action(name: String): PendingIntent = PendingIntent.getBroadcast(
        context, name.hashCode(), Intent(context, NamazActionReceiver::class.java).setAction(name),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )
}
