package com.daytrace.app.data.task

import com.daytrace.app.data.local.task.TaskCompletionEntity
import com.daytrace.app.data.local.task.TaskDao
import com.daytrace.app.data.local.task.TaskEntity
import com.daytrace.app.domain.model.Task
import com.daytrace.app.domain.model.TaskInput
import com.daytrace.app.domain.task.SortOrder
import com.daytrace.app.domain.task.validateTaskInput
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.datetime.Clock
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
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
        combine(taskDao.observeActive(), taskDao.observeCompletions()) { entities, completions ->
            val completionsByTask = completions.groupBy { it.taskId }
            entities.map { it.toTask(completionsByTask[it.id].orEmpty()) }
        }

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
                recurrenceType = input.recurrence.type,
                recurrenceInterval = input.recurrence.interval,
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
                recurrenceType = input.recurrence.type,
                recurrenceInterval = input.recurrence.interval,
            )
        }
    }

    suspend fun setCompleted(id: String, completed: Boolean) {
        modify(id) { it.copy(completedAt = if (completed) clock.now() else null) }
    }

    /**
     * Checks or unchecks what a list row shows: the whole task, or for a repeating task only the
     * occurrence on the row's date.
     */
    suspend fun toggleCompletion(task: Task) {
        val occurrenceDate = task.dueDate
        if (task.isRepeating && occurrenceDate != null) {
            setOccurrenceCompleted(task.id, occurrenceDate, !task.isCompleted)
        } else {
            setCompleted(task.id, !task.isCompleted)
        }
    }

    suspend fun setOccurrenceCompleted(taskId: String, date: LocalDate, completed: Boolean) {
        if (taskDao.findById(taskId)?.deletedAt != null) return
        val now = clock.now()
        val existing = taskDao.findCompletion(taskId, date)
        val row = when {
            completed && existing == null -> TaskCompletionEntity(
                id = newId(),
                taskId = taskId,
                occurrenceDate = date,
                completedAt = now,
                createdAt = now,
                updatedAt = now,
            )
            completed -> existing!!.copy(completedAt = now, deletedAt = null, updatedAt = now, pendingSync = true)
            existing == null || existing.deletedAt != null -> return
            else -> existing.copy(deletedAt = now, updatedAt = now, pendingSync = true)
        }
        taskDao.upsertCompletion(row)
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

    /** New times from a calendar drag. A repeating task moves as a whole series (PLAN.md D19). */
    suspend fun setTimes(id: String, start: LocalTime, end: LocalTime?) {
        require(end == null || end > start) { "End must be after start" }
        modify(id) { it.copy(startTime = start, endTime = end) }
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
