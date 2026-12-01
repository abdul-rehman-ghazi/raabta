package com.hotmail.arehmananis.raabta.calls

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.hotmail.arehmananis.raabta.storage.CallHistoryRepository
import com.hotmail.arehmananis.raabta.system.ExactAlarms
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.Clock
import java.time.Duration
import java.time.Instant
import javax.inject.Inject

// A minute after the 15-minute window, so the purge never runs before the oldest call has expired.
private val PURGE_DELAY: Duration = Duration.ofMinutes(16)

/**
 * The recent-caller window. Calls are only deleted when something runs, so every save arms one alarm that purges
 * them once the window has passed; otherwise the last caller's number would stay until the next call.
 */
class CallMemory @Inject constructor(
    @ApplicationContext private val context: Context,
    private val history: CallHistoryRepository,
    private val clock: Clock,
    private val alarms: ExactAlarms,
) {
    suspend fun recent(): RecentCalls = history.recent(clock.instant())

    suspend fun save(record: CallRecord) {
        history.save(record)
        armPurge(record.at)
    }

    suspend fun purgeExpired() = history.prune(clock.instant())

    /** A force-stop or reboot cancels the alarm, so calls that survived it need a new one. */
    suspend fun purgeAfterRestart() {
        purgeExpired()
        armPurge(clock.instant())
    }

    // The same PendingIntent every time, so each call moves the one alarm instead of adding another.
    private fun armPurge(lastCallAt: Instant) = alarms.setAt(lastCallAt.plus(PURGE_DELAY), purgeOperation())

    private fun purgeOperation(): PendingIntent = PendingIntent.getBroadcast(
        context, 0, Intent(context, CallPurgeReceiver::class.java),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )
}
