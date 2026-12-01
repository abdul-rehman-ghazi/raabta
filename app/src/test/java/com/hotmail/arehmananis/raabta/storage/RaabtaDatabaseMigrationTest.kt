package com.hotmail.arehmananis.raabta.storage

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Room's MigrationTestHelper needs exported schemas, so the old-version files are built with raw SQLite. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class RaabtaDatabaseMigrationTest {

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val databaseName = "migration-test.db"
    private var migrated: RaabtaDatabase? = null

    @After
    fun closeDatabase() {
        migrated?.close()
        context.deleteDatabase(databaseName)
    }

    @Test
    fun migration_keeps_every_observation_row() = runTest {
        createVersionOneDatabase(
            "(1, 'ASR', 'WEEKDAY', 20400, 720, 'NAMAZ')",
            "(2, 'ASR', 'WEEKEND', 20401, 840, 'NOT_NAMAZ')",
        )

        val rows = migratedDatabase().observationDao().since(0)

        val expected = listOf(
            SilenceObservationEntity(id = 1, kind = "ASR", epochDay = 20400, offsetSeconds = 720, verdict = "NAMAZ"),
            SilenceObservationEntity(id = 2, kind = "ASR", epochDay = 20401, offsetSeconds = 840, verdict = "NOT_NAMAZ"),
        )
        assertEquals(expected, rows)
    }

    @Test
    fun migrated_table_accepts_new_observations_after_the_old_ids() = runTest {
        createVersionOneDatabase("(5, 'FAJR', 'WEEKDAY', 20400, 600, 'NAMAZ')")
        val dao = migratedDatabase().observationDao()

        val newId = dao.insert(SilenceObservationEntity(kind = "ISHA", epochDay = 20402, offsetSeconds = 300, verdict = "NAMAZ"))

        assertEquals(6L, newId)
    }

    @Test
    fun migration_2_3_keeps_every_observation_row() = runTest {
        createVersionTwoDatabase(
            "(1, 'ASR', 20400, 720, 'NAMAZ')",
            "(2, 'FAJR', 20401, 840, 'NOT_NAMAZ')",
        )

        val rows = migratedDatabase().observationDao().since(0)

        val expected = listOf(
            SilenceObservationEntity(id = 1, kind = "ASR", epochDay = 20400, offsetSeconds = 720, verdict = "NAMAZ"),
            SilenceObservationEntity(id = 2, kind = "FAJR", epochDay = 20401, offsetSeconds = 840, verdict = "NOT_NAMAZ"),
        )
        assertEquals(expected, rows)
    }

    @Test
    fun migration_2_3_drops_call_record() {
        createVersionTwoDatabase("(1, 'ASR', 20400, 720, 'NAMAZ')")

        val tableNames = tableNamesIn(migratedDatabase())

        assertFalse("call_record" in tableNames, "tables after migration: $tableNames")
    }

    private fun tableNamesIn(database: RaabtaDatabase): List<String> =
        database.openHelper.readableDatabase
            .query("SELECT name FROM sqlite_master WHERE type = 'table'")
            .use { cursor -> generateSequence { if (cursor.moveToNext()) cursor.getString(0) else null }.toList() }

    private fun createVersionTwoDatabase(vararg observationRows: String) {
        val file = context.getDatabasePath(databaseName)
        file.parentFile?.mkdirs()
        SQLiteDatabase.openOrCreateDatabase(file, null).use { database ->
            database.execSQL("CREATE TABLE `call_record` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `callerKeys` TEXT NOT NULL, `atMillis` INTEGER NOT NULL)")
            database.execSQL("INSERT INTO call_record (id, callerKeys, atMillis) VALUES (1, '+923001234567', 1000)")
            database.execSQL(
                "CREATE TABLE `silence_observation` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `kind` TEXT NOT NULL, " +
                    "`epochDay` INTEGER NOT NULL, `offsetSeconds` INTEGER NOT NULL, `verdict` TEXT NOT NULL)",
            )
            observationRows.forEach {
                database.execSQL("INSERT INTO silence_observation (id, kind, epochDay, offsetSeconds, verdict) VALUES $it")
            }
            database.version = 2
        }
    }

    private fun createVersionOneDatabase(vararg observationRows: String) {
        val file = context.getDatabasePath(databaseName)
        file.parentFile?.mkdirs()
        SQLiteDatabase.openOrCreateDatabase(file, null).use { database ->
            database.execSQL("CREATE TABLE `call_record` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `callerKeys` TEXT NOT NULL, `atMillis` INTEGER NOT NULL)")
            database.execSQL(
                "CREATE TABLE `silence_observation` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `kind` TEXT NOT NULL, " +
                    "`dayType` TEXT NOT NULL, `epochDay` INTEGER NOT NULL, `offsetSeconds` INTEGER NOT NULL, `verdict` TEXT NOT NULL)",
            )
            observationRows.forEach {
                database.execSQL("INSERT INTO silence_observation (id, kind, dayType, epochDay, offsetSeconds, verdict) VALUES $it")
            }
            database.version = 1
        }
    }

    private fun migratedDatabase(): RaabtaDatabase =
        Room.databaseBuilder(context, RaabtaDatabase::class.java, databaseName)
            .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
            .allowMainThreadQueries()
            .build()
            .also { migrated = it }
}
