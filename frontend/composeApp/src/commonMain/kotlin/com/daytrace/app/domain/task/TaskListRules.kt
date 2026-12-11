package com.daytrace.app.domain.task

import com.daytrace.app.domain.model.Priority
import com.daytrace.app.domain.model.Task
import com.daytrace.app.domain.recurrence.nextOccurrence
import com.daytrace.app.domain.recurrence.occursOn
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus

enum class TaskFilter { INBOX, TODAY, UPCOMING, OVERDUE, DONE }

enum class TaskSort { MANUAL, DATE, PRIORITY }

/** Default sort per list: lists you plan in are manual, lists you review are by date. */
fun TaskFilter.defaultSort(): TaskSort = when (this) {
    TaskFilter.INBOX, TaskFilter.TODAY -> TaskSort.MANUAL
    TaskFilter.UPCOMING, TaskFilter.OVERDUE, TaskFilter.DONE -> TaskSort.DATE
}

/**
 * Overdue tasks stay on their original date until the user moves them (PLAN.md D5).
 * Missed occurrences of a repeating task never pile up as overdue (PLAN.md §1.6).
 */
fun Task.isOverdue(today: LocalDate): Boolean =
    !isRepeating && !isCompleted && dueDate != null && dueDate < today

/**
 * Turns a repeating task into the single occurrence a list shows, or null if that list has none:
 * Today → today's occurrence with today's completion; Upcoming → the next occurrence after today.
 * Repeating tasks are not listed in Inbox (they always have a date), Overdue, or Done.
 */
fun Task.occurrenceFor(filter: TaskFilter, today: LocalDate): Task? {
    if (!isRepeating) return this
    val start = seriesStartDate ?: return null
    return when (filter) {
        TaskFilter.TODAY ->
            if (recurrence.occursOn(start, today)) copy(dueDate = today, completedAt = occurrenceCompletions[today]) else null
        TaskFilter.UPCOMING ->
            recurrence.nextOccurrence(start, today.plus(1, DateTimeUnit.DAY))?.let { copy(dueDate = it, completedAt = null) }
        TaskFilter.INBOX, TaskFilter.OVERDUE, TaskFilter.DONE -> null
    }
}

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
    val filtered = tasks.mapNotNull { it.occurrenceFor(filter, today) }.filter { it.belongsTo(filter, today) }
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
