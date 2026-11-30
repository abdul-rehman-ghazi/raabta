package com.hotmail.arehmananis.raabta.storage

import com.hotmail.arehmananis.raabta.calls.CallRecord
import com.hotmail.arehmananis.raabta.calls.CallerIdentity
import com.hotmail.arehmananis.raabta.calls.CallerKey
import com.hotmail.arehmananis.raabta.calls.RecentCalls
import com.hotmail.arehmananis.raabta.namaz.DayType
import com.hotmail.arehmananis.raabta.namaz.NamazKind
import com.hotmail.arehmananis.raabta.namaz.SilenceObservation
import com.hotmail.arehmananis.raabta.namaz.SlotKey
import com.hotmail.arehmananis.raabta.namaz.Verdict
import java.time.Duration as JavaDuration
import java.time.Instant
import java.time.LocalDate
import kotlin.time.Duration.Companion.seconds

private val CALL_MEMORY: JavaDuration = JavaDuration.ofMinutes(15)
private const val LEARNING_DAYS = 28L

class CallHistoryRepository(private val dao: CallRecordDao) {

    suspend fun recent(now: Instant): RecentCalls =
        RecentCalls(dao.since(now.minus(CALL_MEMORY).toEpochMilli()).map(::toRecord))

    suspend fun save(record: CallRecord) {
        dao.insert(CallRecordEntity(callerKeys = record.caller.keys.joinToString("\n") { it.value }, atMillis = record.at.toEpochMilli()))
        dao.deleteBefore(record.at.minus(CALL_MEMORY).toEpochMilli())
    }

    private fun toRecord(entity: CallRecordEntity): CallRecord {
        val keys = entity.callerKeys.split("\n").filter(String::isNotEmpty).map(::CallerKey).toSet()
        return CallRecord(CallerIdentity(keys), Instant.ofEpochMilli(entity.atMillis))
    }
}

class ObservationRepository(private val dao: ObservationDao) {

    suspend fun record(observation: SilenceObservation): Long = dao.insert(
        SilenceObservationEntity(
            kind = observation.slot.kind.name,
            dayType = observation.slot.dayType.name,
            epochDay = observation.date.toEpochDay(),
            offsetSeconds = observation.offset.inWholeSeconds,
            verdict = observation.verdict.name,
        ),
    )

    suspend fun markNotNamaz(id: Long) = dao.setVerdict(id, Verdict.NOT_NAMAZ.name)

    suspend fun recent(today: LocalDate): List<SilenceObservation> =
        dao.since(firstLearningDay(today).toEpochDay()).map(::toObservation)

    suspend fun resetSlot(key: SlotKey) = dao.deleteSlot(key.kind.name, key.dayType.name)

    suspend fun prune(today: LocalDate) = dao.deleteBefore(firstLearningDay(today).toEpochDay())

    private fun firstLearningDay(today: LocalDate): LocalDate = today.minusDays(LEARNING_DAYS - 1)

    private fun toObservation(entity: SilenceObservationEntity) = SilenceObservation(
        slot = SlotKey(NamazKind.valueOf(entity.kind), DayType.valueOf(entity.dayType)),
        date = LocalDate.ofEpochDay(entity.epochDay),
        offset = entity.offsetSeconds.seconds,
        verdict = Verdict.valueOf(entity.verdict),
    )
}
