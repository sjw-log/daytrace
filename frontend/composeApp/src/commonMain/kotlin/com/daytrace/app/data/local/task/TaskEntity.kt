package com.daytrace.app.data.local.task

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.daytrace.app.domain.model.Priority
import com.daytrace.app.domain.model.RecurrenceType
import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime

/** Mirrors the `tasks` table in docs/DB_SCHEMA.md, plus the local-only `pendingSync` flag. */
@Entity(
    tableName = "tasks",
    indices = [Index("dueDate"), Index("completedAt")],
)
data class TaskEntity(
    @PrimaryKey val id: String,
    val title: String,
    val memo: String? = null,
    val dueDate: LocalDate? = null,
    val startTime: LocalTime? = null,
    val endTime: LocalTime? = null,
    val priority: Priority = Priority.MEDIUM,
    val sortOrder: Double,
    val completedAt: Instant? = null,
    val recurrenceType: RecurrenceType = RecurrenceType.NONE,
    val recurrenceInterval: Int? = null,
    val createdAt: Instant,
    val updatedAt: Instant,
    val deletedAt: Instant? = null,
    val version: Long = 0,
    val pendingSync: Boolean = true,
)
