package com.hotmail.arehmananis.raabta.storage

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase

/** The file name is listed in the backup rules; renaming it without updating them would put caller numbers back in backups. */
const val CALLS_DATABASE_NAME = "calls.db"

@Entity(tableName = "call_record")
data class CallRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val callerKeys: String,
    val atMillis: Long,
)

@Dao
interface CallRecordDao {
    @Insert suspend fun insert(entity: CallRecordEntity)
    @Query("SELECT * FROM call_record WHERE atMillis >= :fromMillis") suspend fun since(fromMillis: Long): List<CallRecordEntity>
    @Query("DELETE FROM call_record WHERE atMillis < :millis") suspend fun deleteBefore(millis: Long)
}

@Database(entities = [CallRecordEntity::class], version = 1, exportSchema = false)
abstract class CallsDatabase : RoomDatabase() {
    abstract fun callRecordDao(): CallRecordDao
}
