package com.daytrace.app.domain.task

import com.daytrace.app.domain.model.Priority
import com.daytrace.app.testing.BASE_INSTANT
import com.daytrace.app.testing.task
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.hours

class TaskListRulesTest {
    private val today = LocalDate(2026, 12, 1)
    private val yesterday = LocalDate(2026, 11, 30)
    private val tomorrow = LocalDate(2026, 12, 2)

    private val inbox = task("inbox")
    private val todayOpen = task("today", dueDate = today)
    private val todayDone = task("todayDone", dueDate = today, completedAt = BASE_INSTANT)
    private val overdue = task("overdue", dueDate = yesterday)
    private val overdueDone = task("overdueDone", dueDate = yesterday, completedAt = BASE_INSTANT)
    private val upcoming = task("upcoming", dueDate = tomorrow)
    private val all = listOf(inbox, todayOpen, todayDone, overdue, overdueDone, upcoming)

    private fun ids(filter: TaskFilter, sort: TaskSort = filter.defaultSort(), on: LocalDate = today) =
        buildTaskList(all, filter, sort, on).map { it.id }

    @Test
    fun inboxHoldsOnlyUndatedOpenTasks() {
        assertEquals(listOf("inbox"), ids(TaskFilter.INBOX))
    }

    @Test
    fun todayShowsOpenThenCompleted() {
        assertEquals(listOf("today", "todayDone"), ids(TaskFilter.TODAY))
    }

    @Test
    fun overdueIsPastAndUnfinished() {
        assertEquals(listOf("overdue"), ids(TaskFilter.OVERDUE))
    }

    @Test
    fun upcomingIsFutureAndUnfinished() {
        assertEquals(listOf("upcoming"), ids(TaskFilter.UPCOMING))
    }

    @Test
    fun doneListsMostRecentlyCompletedFirst() {
        val earlier = task("earlier", completedAt = BASE_INSTANT)
        val later = task("later", completedAt = BASE_INSTANT + 1.hours)
        val result = buildTaskList(listOf(earlier, later), TaskFilter.DONE, TaskSort.DATE, today)
        assertEquals(listOf("later", "earlier"), result.map { it.id })
    }

    @Test
    fun todaysTaskBecomesOverdueAfterMidnight() {
        assertFalse(todayOpen.isOverdue(today))
        assertTrue(todayOpen.isOverdue(tomorrow))
        assertEquals(setOf("today", "overdue"), ids(TaskFilter.OVERDUE, on = tomorrow).toSet())
    }

    @Test
    fun manualSortPutsTimedTasksFirstThenUserOrder() {
        val tasks = listOf(
            task("second", dueDate = today, sortOrder = 2.0),
            task("afternoon", dueDate = today, startTime = LocalTime(15, 0)),
            task("first", dueDate = today, sortOrder = 1.0),
            task("morning", dueDate = today, startTime = LocalTime(9, 0)),
        )
        val result = buildTaskList(tasks, TaskFilter.TODAY, TaskSort.MANUAL, today)
        assertEquals(listOf("morning", "afternoon", "first", "second"), result.map { it.id })
    }

    @Test
    fun prioritySortPutsHighFirst() {
        val tasks = listOf(
            task("low", dueDate = today, priority = Priority.LOW),
            task("high", dueDate = today, priority = Priority.HIGH),
            task("medium", dueDate = today, priority = Priority.MEDIUM),
        )
        val result = buildTaskList(tasks, TaskFilter.TODAY, TaskSort.PRIORITY, today)
        assertEquals(listOf("high", "medium", "low"), result.map { it.id })
    }

    @Test
    fun onlyUntimedOpenTasksAreReorderable() {
        assertTrue(todayOpen.isReorderable)
        assertFalse(todayDone.isReorderable)
        assertFalse(task("timed", dueDate = today, startTime = LocalTime(9, 0)).isReorderable)
    }
}
