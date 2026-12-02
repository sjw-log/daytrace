package com.daytrace.app.data.local.event

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.daytrace.app.domain.model.RecurrenceType
import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime

/**
 * Mirrors the `events` table in docs/DB_SCHEMA.md, plus the local-only `pendingSync` flag.
 * Recurrence columns exist now so Phase 3 needs no schema change.
 */
@Entity(tableName = "events", indices = [Index("eventDate")])
data class EventEntity(
    @PrimaryKey val id: String,
    val title: String,
    val memo: String? = null,
    val eventDate: LocalDate,
    val startTime: LocalTime,
    val endTime: LocalTime? = null,
    val recurrenceType: RecurrenceType = RecurrenceType.NONE,
    val recurrenceInterval: Int? = null,
    val createdAt: Instant,
    val updatedAt: Instant,
    val deletedAt: Instant? = null,
    val version: Long = 0,
    val pendingSync: Boolean = true,
)
