package com.hotmail.arehmananis.raabta.storage

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.hotmail.arehmananis.raabta.calls.CallRecord
import com.hotmail.arehmananis.raabta.calls.CallerIdentity
import com.hotmail.arehmananis.raabta.calls.CallerKey
import java.time.Instant
import kotlin.test.assertEquals
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class CallsDatabaseTest {

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val database = Room.inMemoryDatabaseBuilder(context, CallsDatabase::class.java).allowMainThreadQueries().build()

    @After
    fun closeDatabase() = database.close()

    @Test
    fun calls_database_returns_saved_calls() = runTest {
        val repository = CallHistoryRepository(database.callRecordDao())
        val now = Instant.ofEpochSecond(1_700_000_000)
        val saved = CallRecord(CallerIdentity(setOf(CallerKey("+923001234567"))), now.minusSeconds(60))

        repository.save(saved)
        val recent = repository.recent(now)

        assertEquals(listOf(saved), recent.records)
    }

    @Test
    fun prune_deletes_calls_older_than_fifteen_minutes() = runTest {
        val repository = CallHistoryRepository(database.callRecordDao())
        val now = Instant.ofEpochSecond(1_700_000_000)
        repository.save(callAt(now.minusSeconds(16 * 60)))

        repository.prune(now)

        assertEquals(emptyList(), database.callRecordDao().since(0))
    }

    @Test
    fun prune_keeps_recent_calls() = runTest {
        val repository = CallHistoryRepository(database.callRecordDao())
        val now = Instant.ofEpochSecond(1_700_000_000)
        val recentCall = callAt(now.minusSeconds(14 * 60))
        repository.save(recentCall)

        repository.prune(now)

        assertEquals(listOf(recentCall), repository.recent(now).records)
    }

    private fun callAt(at: Instant) = CallRecord(CallerIdentity(setOf(CallerKey("+923001234567"))), at)
}
