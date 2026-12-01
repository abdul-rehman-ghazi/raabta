package com.hotmail.arehmananis.raabta.storage

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import kotlin.test.assertEquals
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ObservationDaoTest {

    private val database = Room.inMemoryDatabaseBuilder(
        ApplicationProvider.getApplicationContext(), RaabtaDatabase::class.java,
    ).allowMainThreadQueries().build()
    private val dao = database.observationDao()

    @After
    fun closeDatabase() = database.close()

    @Test
    fun not_namaz_verdict_is_persisted() = runTest {
        val id = dao.insert(observation(kind = "ASR"))

        dao.setVerdict(id, "NOT_NAMAZ")

        assertEquals("NOT_NAMAZ", dao.since(0).single().verdict)
    }

    @Test
    fun reset_slot_removes_only_that_slot() = runTest {
        dao.insert(observation(kind = "ASR"))
        dao.insert(observation(kind = "MAGHRIB"))

        dao.deleteSlot("ASR")

        assertEquals(listOf("MAGHRIB"), dao.since(0).map { it.kind })
    }

    private fun observation(kind: String) = SilenceObservationEntity(
        kind = kind, epochDay = 20_000, offsetSeconds = 600, verdict = "NAMAZ",
    )
}
