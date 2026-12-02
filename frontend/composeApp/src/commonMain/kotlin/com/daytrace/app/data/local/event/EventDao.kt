package com.daytrace.app.data.local.event

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.LocalDate

@Dao
interface EventDao {
    @Query("SELECT * FROM events WHERE deletedAt IS NULL AND eventDate = :date ORDER BY startTime")
    fun observeOnDate(date: LocalDate): Flow<List<EventEntity>>

    /** Includes soft-deleted rows so a deletion can be undone. */
    @Query("SELECT * FROM events WHERE id = :id")
    suspend fun findById(id: String): EventEntity?

    @Upsert
    suspend fun upsert(event: EventEntity)
}
