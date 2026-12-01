package com.daytrace.app.data.local.task

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface TaskDao {
    @Query("SELECT * FROM tasks WHERE deletedAt IS NULL ORDER BY sortOrder")
    fun observeActive(): Flow<List<TaskEntity>>

    @Upsert
    suspend fun upsert(task: TaskEntity)
}
