package com.daytrace.app.domain.today

import com.daytrace.app.domain.model.Event
import com.daytrace.app.domain.model.Note
import com.daytrace.app.domain.model.Task
import com.daytrace.app.domain.note.sortNotes
import com.daytrace.app.domain.task.TaskFilter
import com.daytrace.app.domain.task.TaskSort
import com.daytrace.app.domain.task.buildTaskList
import kotlinx.datetime.LocalDate

/** What the Today tab shows, section by section (PLAN.md §1.2). Habits come later. */
data class TodayOverview(
    val events: List<Event> = emptyList(),
    val overdueTasks: List<Task> = emptyList(),
    val todayTasks: List<Task> = emptyList(),
    /** Notes linked to today; the screen shows the first few. */
    val notes: List<Note> = emptyList(),
) {
    /** Progress counts only today's tasks; overdue ones belong to earlier days. */
    val completedCount: Int get() = todayTasks.count { it.isCompleted }
    val totalCount: Int get() = todayTasks.size
    val isEmpty: Boolean
        get() = events.isEmpty() && overdueTasks.isEmpty() && todayTasks.isEmpty() && notes.isEmpty()
}

fun buildTodayOverview(
    tasks: List<Task>,
    events: List<Event>,
    today: LocalDate,
    notes: List<Note> = emptyList(),
) = TodayOverview(
    events = events.filter { it.eventDate == today }.sortedBy { it.startTime },
    overdueTasks = buildTaskList(tasks, TaskFilter.OVERDUE, TaskSort.DATE, today),
    todayTasks = buildTaskList(tasks, TaskFilter.TODAY, TaskSort.MANUAL, today),
    notes = sortNotes(notes.filter { it.linkedDate == today }),
)
