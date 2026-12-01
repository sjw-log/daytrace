package com.daytrace.app.data.task

import com.daytrace.app.data.local.task.TaskDao
import com.daytrace.app.data.local.task.TaskEntity
import com.daytrace.app.domain.model.Task
import com.daytrace.app.domain.model.TaskInput
import com.daytrace.app.domain.task.SortOrder
import com.daytrace.app.domain.task.validateTaskInput
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.datetime.Clock
import kotlinx.datetime.LocalDate
import kotlin.uuid.Uuid

/**
 * Local source of truth for tasks. Every write stamps `updatedAt` and marks the row
 * `pendingSync` so the sync layer (Phase 5) can upload it; deletes are soft (tombstones).
 */
class TaskRepository(
    private val taskDao: TaskDao,
    private val clock: Clock,
    private val newId: () -> String = { Uuid.random().toString() },
) {
    fun observeTasks(): Flow<List<Task>> =
        taskDao.observeActive().map { entities -> entities.map { it.toTask() } }

    suspend fun getTask(id: String): Task? =
        taskDao.findById(id)?.takeIf { it.deletedAt == null }?.toTask()

    suspend fun addTask(input: TaskInput): String {
        requireValid(input)
        val now = clock.now()
        val id = newId()
        taskDao.upsert(
            TaskEntity(
                id = id,
                title = input.title.trim(),
                memo = input.memo.normalizedMemo(),
                dueDate = input.dueDate,
                startTime = input.startTime,
                endTime = input.endTime,
                priority = input.priority,
                sortOrder = SortOrder.after(taskDao.maxSortOrder()),
                createdAt = now,
                updatedAt = now,
            ),
        )
        return id
    }

    suspend fun updateTask(id: String, input: TaskInput) {
        requireValid(input)
        modify(id) {
            it.copy(
                title = input.title.trim(),
                memo = input.memo.normalizedMemo(),
                dueDate = input.dueDate,
                startTime = input.startTime,
                endTime = input.endTime,
                priority = input.priority,
            )
        }
    }

    suspend fun setCompleted(id: String, completed: Boolean) {
        modify(id) { it.copy(completedAt = if (completed) clock.now() else null) }
    }

    /** Moving to another day keeps the time; clearing the date also clears times (they need a date). */
    suspend fun reschedule(id: String, date: LocalDate?) {
        modify(id) { entity ->
            if (date == null) {
                entity.copy(dueDate = null, startTime = null, endTime = null)
            } else {
                entity.copy(dueDate = date)
            }
        }
    }

    suspend fun setSortOrder(id: String, sortOrder: Double) {
        modify(id) { it.copy(sortOrder = sortOrder) }
    }

    suspend fun delete(id: String) {
        modify(id) { it.copy(deletedAt = clock.now()) }
    }

    suspend fun restore(id: String) {
        val entity = taskDao.findById(id) ?: return
        if (entity.deletedAt == null) return
        taskDao.upsert(entity.copy(deletedAt = null, updatedAt = clock.now(), pendingSync = true))
    }

    private suspend fun modify(id: String, change: (TaskEntity) -> TaskEntity) {
        val entity = taskDao.findById(id)?.takeIf { it.deletedAt == null } ?: return
        taskDao.upsert(change(entity).copy(updatedAt = clock.now(), pendingSync = true))
    }

    private fun requireValid(input: TaskInput) {
        val errors = validateTaskInput(input)
        require(errors.isEmpty()) { "Invalid task input: $errors" }
    }

    private fun String?.normalizedMemo(): String? = this?.trim()?.takeIf { it.isNotEmpty() }
}
