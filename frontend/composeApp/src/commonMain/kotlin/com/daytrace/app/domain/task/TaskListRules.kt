package com.daytrace.app.domain.task

import com.daytrace.app.domain.model.Priority
import com.daytrace.app.domain.model.Task
import kotlinx.datetime.LocalDate

enum class TaskFilter { INBOX, TODAY, UPCOMING, OVERDUE, DONE }

enum class TaskSort { MANUAL, DATE, PRIORITY }

/** Default sort per list: lists you plan in are manual, lists you review are by date. */
fun TaskFilter.defaultSort(): TaskSort = when (this) {
    TaskFilter.INBOX, TaskFilter.TODAY -> TaskSort.MANUAL
    TaskFilter.UPCOMING, TaskFilter.OVERDUE, TaskFilter.DONE -> TaskSort.DATE
}

/** Overdue tasks stay on their original date until the user moves them (PLAN.md D5). */
fun Task.isOverdue(today: LocalDate): Boolean =
    !isCompleted && dueDate != null && dueDate < today

/** Only untimed, unfinished tasks can be dragged; timed ones are pinned by their time. */
val Task.isReorderable: Boolean get() = !isCompleted && startTime == null

fun Task.belongsTo(filter: TaskFilter, today: LocalDate): Boolean = when (filter) {
    TaskFilter.INBOX -> dueDate == null && !isCompleted
    TaskFilter.TODAY -> dueDate == today
    TaskFilter.UPCOMING -> dueDate != null && dueDate > today && !isCompleted
    TaskFilter.OVERDUE -> isOverdue(today)
    TaskFilter.DONE -> isCompleted
}

fun buildTaskList(
    tasks: List<Task>,
    filter: TaskFilter,
    sort: TaskSort,
    today: LocalDate,
): List<Task> {
    val filtered = tasks.filter { it.belongsTo(filter, today) }
    if (filter == TaskFilter.DONE) {
        return filtered.sortedByDescending { it.completedAt }
    }
    val (done, open) = filtered.partition { it.isCompleted }
    return sortTasks(open, sort) + sortTasks(done, sort)
}

private fun sortTasks(tasks: List<Task>, sort: TaskSort): List<Task> = when (sort) {
    TaskSort.MANUAL -> tasks.sortedWith(manualOrder)
    TaskSort.DATE -> tasks.sortedWith(dateOrder)
    TaskSort.PRIORITY -> tasks.sortedWith(compareBy<Task> { it.priority.rank }.then(dateOrder))
}

/** Timed tasks first in time order, then the user's own order. */
private val manualOrder: Comparator<Task> =
    compareBy<Task> { it.startTime == null }
        .thenBy { it.dueDate }
        .thenBy { it.startTime }
        .thenBy { it.sortOrder }

private val dateOrder: Comparator<Task> =
    compareBy<Task> { it.dueDate == null }
        .thenBy { it.dueDate }
        .thenBy { it.startTime == null }
        .thenBy { it.startTime }
        .thenBy { it.sortOrder }

private val Priority.rank: Int
    get() = when (this) {
        Priority.HIGH -> 0
        Priority.MEDIUM -> 1
        Priority.LOW -> 2
    }
