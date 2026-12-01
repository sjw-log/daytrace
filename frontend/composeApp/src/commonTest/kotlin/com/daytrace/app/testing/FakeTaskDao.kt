package com.daytrace.app.testing

import com.daytrace.app.data.local.task.TaskDao
import com.daytrace.app.data.local.task.TaskEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

/** In-memory TaskDao with the same visible behavior as the Room queries. */
class FakeTaskDao : TaskDao {
    private val rows = MutableStateFlow<Map<String, TaskEntity>>(emptyMap())

    val all: Collection<TaskEntity> get() = rows.value.values

    override fun observeActive(): Flow<List<TaskEntity>> =
        rows.map { map -> map.values.filter { it.deletedAt == null }.sortedBy { it.sortOrder } }

    override suspend fun findById(id: String): TaskEntity? = rows.value[id]

    override suspend fun maxSortOrder(): Double? =
        rows.value.values.filter { it.deletedAt == null }.maxOfOrNull { it.sortOrder }

    override suspend fun upsert(task: TaskEntity) {
        rows.value = rows.value + (task.id to task)
    }
}
