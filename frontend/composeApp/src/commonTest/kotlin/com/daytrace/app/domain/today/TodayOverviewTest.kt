package com.daytrace.app.domain.today

import com.daytrace.app.testing.BASE_INSTANT
import com.daytrace.app.testing.event
import com.daytrace.app.testing.note
import com.daytrace.app.testing.task
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class TodayOverviewTest {
    private val today = LocalDate(2026, 12, 2)
    private val yesterday = LocalDate(2026, 12, 1)

    @Test
    fun sectionsSplitEventsOverdueAndTodayTasks() {
        val overview = buildTodayOverview(
            tasks = listOf(
                task("today", dueDate = today),
                task("overdue", dueDate = yesterday),
                task("inbox"),
            ),
            events = listOf(
                event("afternoon", today, LocalTime(15, 0)),
                event("morning", today, LocalTime(9, 0)),
                event("yesterday", yesterday, LocalTime(9, 0)),
            ),
            date = today,
        )

        assertEquals(listOf("morning", "afternoon"), overview.events.map { it.id })
        assertEquals(listOf("overdue"), overview.overdueTasks.map { it.id })
        assertEquals(listOf("today"), overview.todayTasks.map { it.id })
    }

    @Test
    fun progressCountsOnlyTodaysTasks() {
        val overview = buildTodayOverview(
            tasks = listOf(
                task("done", dueDate = today, completedAt = BASE_INSTANT),
                task("open", dueDate = today),
                task("overdue", dueDate = yesterday),
            ),
            events = emptyList(),
            date = today,
        )

        assertEquals(1, overview.completedCount)
        assertEquals(2, overview.totalCount)
    }

    @Test
    fun notesLinkedToTodayArePinnedFirst() {
        val overview = buildTodayOverview(
            tasks = emptyList(),
            events = emptyList(),
            date = today,
            notes = listOf(
                note("plain", linkedDate = today),
                note("pinned", linkedDate = today, pinned = true),
                note("yesterday", linkedDate = yesterday),
                note("undated"),
            ),
        )
        assertEquals(listOf("pinned", "plain"), overview.notes.map { it.id })
        assertFalse(overview.isEmpty)
    }

    @Test
    fun timelineMergesEventsAndTimedTasksByTime() {
        val overview = buildTodayOverview(
            tasks = listOf(
                task("timed", dueDate = today, startTime = LocalTime(10, 0)),
                task("untimed", dueDate = today),
            ),
            events = listOf(
                event("late", today, LocalTime(15, 0)),
                event("early", today, LocalTime(9, 0)),
            ),
            date = today,
        )

        val timelineIds = overview.timeline.map { entry ->
            when (entry) {
                is TimelineEntry.EventEntry -> entry.event.id
                is TimelineEntry.TaskEntry -> entry.task.id
            }
        }
        assertEquals(listOf("early", "timed", "late"), timelineIds)
        assertEquals(listOf("untimed"), overview.untimedTasks.map { it.id })
        assertEquals(2, overview.totalCount, "progress still counts timed and untimed tasks")
    }

    @Test
    fun emptyWhenNothingIsScheduled() {
        assertTrue(buildTodayOverview(listOf(task("inbox")), emptyList(), today).isEmpty)
    }

    @Test
    fun anotherDateShowsItsOwnOccurrenceAndNoOverdueSection() {
        val date = LocalDate(2026, 12, 9)
        val weekly = task("weekly", dueDate = today).copy(
            recurrence = com.daytrace.app.domain.model.Recurrence(com.daytrace.app.domain.model.RecurrenceType.WEEKLY),
            occurrenceCompletions = mapOf(date to BASE_INSTANT),
        )

        val overview = buildTodayOverview(
            tasks = listOf(weekly, task("overdue", dueDate = yesterday), task("that day", dueDate = date)),
            events = emptyList(),
            date = date,
            includeOverdue = false,
        )

        assertTrue(overview.overdueTasks.isEmpty())
        assertEquals(listOf("that day", "weekly"), overview.todayTasks.map { it.id })
        assertTrue(overview.todayTasks.single { it.id == "weekly" }.isCompleted)
        assertEquals(date, overview.todayTasks.single { it.id == "weekly" }.dueDate)
    }
}
