package com.hotmail.arehmananis.raabta.system

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.Instant
import javax.inject.Inject

class ExactAlarms @Inject constructor(@ApplicationContext context: Context) {

    private val alarmManager = context.getSystemService(AlarmManager::class.java)

    // Without exact-alarm access the unmute may be a few minutes late, which is better than not unmuting at all.
    fun setAt(at: Instant, operation: PendingIntent) {
        if (canScheduleExact()) {
            alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at.toEpochMilli(), operation)
            return
        }
        alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at.toEpochMilli(), operation)
    }

    fun cancel(operation: PendingIntent) = alarmManager.cancel(operation)

    fun canScheduleExact(): Boolean =
        android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.S || alarmManager.canScheduleExactAlarms()
}
