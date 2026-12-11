package com.daytrace.app.data.local.event

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.LocalDate

@Dao
interface EventDao {
    /** One-off events on [date]. Repeating events come from [observeRepeatingStartedBy]. */
    @Query(
        "SELECT * FROM events WHERE deletedAt IS NULL AND recurrenceType = 'NONE' AND eventDate = :date ORDER BY startTime",
    )
    fun observeOnDate(date: LocalDate): Flow<List<EventEntity>>

    /** One-off events in [from]..[to] inclusive (the month grid). Repeating ones come from [observeRepeatingStartedBy]. */
    @Query(
        "SELECT * FROM events WHERE deletedAt IS NULL AND recurrenceType = 'NONE' " +
            "AND eventDate BETWEEN :from AND :to ORDER BY eventDate, startTime",
    )
    fun observeBetween(from: LocalDate, to: LocalDate): Flow<List<EventEntity>>

    /** Repeating series that have started on or before [date]; which of them occur on it is computed in code. */
    @Query("SELECT * FROM events WHERE deletedAt IS NULL AND recurrenceType != 'NONE' AND eventDate <= :date")
    fun observeRepeatingStartedBy(date: LocalDate): Flow<List<EventEntity>>

    /** Includes soft-deleted rows so a deletion can be undone. */
    @Query("SELECT * FROM events WHERE id = :id")
    suspend fun findById(id: String): EventEntity?

    @Upsert
    suspend fun upsert(event: EventEntity)
}
