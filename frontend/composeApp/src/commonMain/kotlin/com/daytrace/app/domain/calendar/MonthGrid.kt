package com.daytrace.app.domain.calendar

import com.daytrace.app.domain.model.Event
import com.daytrace.app.domain.model.Task
import com.daytrace.app.domain.recurrence.occurrencesBetween
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.minus
import kotlinx.datetime.plus

/** Six weeks, so the month grid keeps the same height whatever the month (D20: weeks start on Sunday). */
const val MONTH_GRID_DAYS = 42

/** First day of the month [date] falls in. */
fun firstOfMonth(date: LocalDate): LocalDate = LocalDate(date.year, date.monthNumber, 1)

/** The 42 dates the month grid shows for [date]'s month, starting on the Sunday on or before the 1st. */
fun monthGrid(date: LocalDate): List<LocalDate> {
    val first = firstOfMonth(date)
    // isoDayNumber: Monday = 1 … Sunday = 7, so Sunday maps to 0 days back.
    val start = first.minus(first.dayOfWeek.isoDayNumber % 7, DateTimeUnit.DAY)
    return List(MONTH_GRID_DAYS) { start.plus(it, DateTimeUnit.DAY) }
}

/**
 * How many tasks and events fall on each date in [from]..[to] (the month grid's counts).
 * Each occurrence of a repeating task counts on its own date; undated (Inbox) tasks are not on the calendar.
 * [events] are already expanded into occurrences, one per date (EventRepository.observeEventsBetween).
 */
fun countItemsByDate(tasks: List<Task>, events: List<Event>, from: LocalDate, to: LocalDate): Map<LocalDate, Int> {
    val taskDates = tasks.flatMap { task ->
        val start = task.seriesStartDate
        when {
            task.isRepeating && start != null -> task.recurrence.occurrencesBetween(start, from, to)
            else -> listOfNotNull(task.dueDate?.takeIf { it in from..to })
        }
    }
    val eventDates = events.map { it.eventDate }.filter { it in from..to }
    return (taskDates + eventDates).groupingBy { it }.eachCount()
}
