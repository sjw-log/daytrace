package com.daytrace.app.data.local.task

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.LocalDate

@Dao
interface TaskDao {
    @Query("SELECT * FROM tasks WHERE deletedAt IS NULL ORDER BY sortOrder")
    fun observeActive(): Flow<List<TaskEntity>>

    /** Includes soft-deleted rows so a deletion can be undone. */
    @Query("SELECT * FROM tasks WHERE id = :id")
    suspend fun findById(id: String): TaskEntity?

    @Query("SELECT MAX(sortOrder) FROM tasks WHERE deletedAt IS NULL")
    suspend fun maxSortOrder(): Double?

    @Upsert
    suspend fun upsert(task: TaskEntity)

    @Query("SELECT * FROM task_completions WHERE deletedAt IS NULL")
    fun observeCompletions(): Flow<List<TaskCompletionEntity>>

    /** Includes soft-deleted rows: re-completing an occurrence revives its row (unique per task and date). */
    @Query("SELECT * FROM task_completions WHERE taskId = :taskId AND occurrenceDate = :date")
    suspend fun findCompletion(taskId: String, date: LocalDate): TaskCompletionEntity?

    @Upsert
    suspend fun upsertCompletion(completion: TaskCompletionEntity)
}
