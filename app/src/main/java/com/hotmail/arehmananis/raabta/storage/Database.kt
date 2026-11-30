package com.hotmail.arehmananis.raabta.storage

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase

@Entity(tableName = "call_record")
data class CallRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val callerKeys: String,
    val atMillis: Long,
)

@Entity(tableName = "silence_observation")
data class SilenceObservationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val kind: String,
    val dayType: String,
    val epochDay: Long,
    val offsetSeconds: Long,
    val verdict: String,
)

@Dao
interface CallRecordDao {
    @Insert suspend fun insert(entity: CallRecordEntity)
    @Query("SELECT * FROM call_record WHERE atMillis >= :fromMillis") suspend fun since(fromMillis: Long): List<CallRecordEntity>
    @Query("DELETE FROM call_record WHERE atMillis < :millis") suspend fun deleteBefore(millis: Long)
}

@Dao
interface ObservationDao {
    @Insert suspend fun insert(entity: SilenceObservationEntity): Long
    @Query("UPDATE silence_observation SET verdict = :verdict WHERE id = :id") suspend fun setVerdict(id: Long, verdict: String)
    @Query("SELECT * FROM silence_observation WHERE epochDay >= :epochDay") suspend fun since(epochDay: Long): List<SilenceObservationEntity>
    @Query("DELETE FROM silence_observation WHERE epochDay < :epochDay") suspend fun deleteBefore(epochDay: Long)
    @Query("DELETE FROM silence_observation WHERE kind = :kind AND dayType = :dayType") suspend fun deleteSlot(kind: String, dayType: String)
}

@Database(entities = [CallRecordEntity::class, SilenceObservationEntity::class], version = 1, exportSchema = false)
abstract class RaabtaDatabase : RoomDatabase() {
    abstract fun callRecordDao(): CallRecordDao
    abstract fun observationDao(): ObservationDao
}
