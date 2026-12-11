package com.daytrace.app.domain.today

import com.daytrace.app.domain.model.Event
import com.daytrace.app.domain.model.Note
import com.daytrace.app.domain.model.Task
import com.daytrace.app.domain.note.sortNotes
import com.daytrace.app.domain.task.TaskFilter
import com.daytrace.app.domain.task.TaskSort
import com.daytrace.app.domain.task.buildTaskList
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime

/** One row of the Today timeline: anything with a start time today, in time order. */
sealed interface TimelineEntry {
    val startTime: LocalTime
    val endTime: LocalTime?

    data class EventEntry(val event: Event) : TimelineEntry {
        override val startTime: LocalTime get() = event.startTime
        override val endTime: LocalTime? get() = event.endTime
    }

    data class TaskEntry(val task: Task) : TimelineEntry {
        override val startTime: LocalTime get() = task.startTime!!
        override val endTime: LocalTime? get() = task.endTime
    }
}

/** What the Today tab shows, section by section (PLAN.md §1.2, D35). Habits come later. */
data class TodayOverview(
    val events: List<Event> = emptyList(),
    val overdueTasks: List<Task> = emptyList(),
    /** All of today's tasks (timed and untimed); drives progress. */
    val todayTasks: List<Task> = emptyList(),
    /** Notes linked to today; the screen shows the first few. */
    val notes: List<Note> = emptyList(),
) {
    /** Events and timed tasks together, so the day reads as a schedule. */
    val timeline: List<TimelineEntry>
        get() = (events.map { TimelineEntry.EventEntry(it) } +
            todayTasks.filter { it.startTime != null }.map { TimelineEntry.TaskEntry(it) })
            .sortedBy { it.startTime }

    /** Today's tasks without a time, in the user's own order (draggable). */
    val untimedTasks: List<Task> get() = todayTasks.filter { it.startTime == null }

    /** Progress counts only today's tasks; overdue ones belong to earlier days. */
    val completedCount: Int get() = todayTasks.count { it.isCompleted }
    val totalCount: Int get() = todayTasks.size
    val isEmpty: Boolean
        get() = events.isEmpty() && overdueTasks.isEmpty() && todayTasks.isEmpty() && notes.isEmpty()
}

/**
 * What is on [date]: its events, its tasks (with each repeating task's occurrence and that day's completion),
 * and notes linked to it. [includeOverdue] adds the overdue section, which only the Today tab shows.
 */
fun buildTodayOverview(
    tasks: List<Task>,
    events: List<Event>,
    date: LocalDate,
    notes: List<Note> = emptyList(),
    includeOverdue: Boolean = true,
) = TodayOverview(
    events = events.filter { it.eventDate == date }.sortedBy { it.startTime },
    overdueTasks = if (includeOverdue) buildTaskList(tasks, TaskFilter.OVERDUE, TaskSort.DATE, date) else emptyList(),
    // The TODAY list rules work for any date: "today" here is the date being shown.
    todayTasks = buildTaskList(tasks, TaskFilter.TODAY, TaskSort.MANUAL, date),
    notes = sortNotes(notes.filter { it.linkedDate == date }),
)
