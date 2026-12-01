package com.daytrace.app.data.local.task

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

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
}
