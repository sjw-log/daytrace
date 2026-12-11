package com.daytrace.app.data.local.task

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDate

/**
 * Mirrors `task_completions` in docs/DB_SCHEMA.md: one row per completed occurrence of a repeating
 * task. Un-completing soft-deletes the row so the change syncs.
 */
@Entity(
    tableName = "task_completions",
    foreignKeys = [
        ForeignKey(
            entity = TaskEntity::class,
            parentColumns = ["id"],
            childColumns = ["taskId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index(value = ["taskId", "occurrenceDate"], unique = true)],
)
data class TaskCompletionEntity(
    @PrimaryKey val id: String,
    val taskId: String,
    val occurrenceDate: LocalDate,
    val completedAt: Instant,
    val createdAt: Instant,
    val updatedAt: Instant,
    val deletedAt: Instant? = null,
    val version: Long = 0,
    val pendingSync: Boolean = true,
)
