package com.hotmail.arehmananis.raabta.system

import android.Manifest
import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.core.app.NotificationManagerCompat
import com.hotmail.arehmananis.raabta.ui.MainActivity

object Channels {
    const val NAMAZ = "namaz"
    const val LEARNING = "learning"
    const val REMINDER = "reminder"
    const val ALERTS = "alerts"
}

object NotificationIds {
    const val NAMAZ = 1001
    const val REMINDER = 1002
    const val TRAVEL = 1003
    const val LEARNED_BASE = 2000
}

fun createNotificationChannels(context: Context) {
    val manager = context.getSystemService(NotificationManager::class.java)
    manager.createNotificationChannels(
        listOf(
            NotificationChannel(Channels.NAMAZ, "Namaz silence", NotificationManager.IMPORTANCE_LOW),
            NotificationChannel(Channels.LEARNING, "Learned prayer times", NotificationManager.IMPORTANCE_DEFAULT),
            NotificationChannel(Channels.REMINDER, "Silent reminders", NotificationManager.IMPORTANCE_DEFAULT),
            NotificationChannel(Channels.ALERTS, "Alerts", NotificationManager.IMPORTANCE_DEFAULT),
        ),
    )
}

/** Posting is skipped without the runtime permission; setup asks for it and the home screen flags it. */
@SuppressLint("MissingPermission")
fun postNotification(context: Context, id: Int, notification: Notification) {
    if (context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED &&
        android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU
    ) return
    NotificationManagerCompat.from(context).notify(id, notification)
}

fun cancelNotification(context: Context, id: Int) = NotificationManagerCompat.from(context).cancel(id)

fun openAppIntent(context: Context): PendingIntent = PendingIntent.getActivity(
    context, 0, Intent(context, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
)
