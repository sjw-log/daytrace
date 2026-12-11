package com.daytrace.app.domain.task

import com.daytrace.app.domain.model.Recurrence
import com.daytrace.app.domain.model.RecurrenceType
import com.daytrace.app.domain.model.TaskInput
import com.daytrace.app.testing.BASE_INSTANT
import com.daytrace.app.testing.task
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class RepeatingTaskListTest {
    private val friday = LocalDate(2026, 12, 11)
    private val nextFriday = LocalDate(2026, 12, 18)
    private val weeklyFromLastFriday = task("weekly", dueDate = LocalDate(2026, 12, 4))
        .copy(recurrence = Recurrence(RecurrenceType.WEEKLY), seriesStartDate = LocalDate(2026, 12, 4))
    private val daily = task("daily", dueDate = LocalDate(2026, 12, 1))
        .copy(recurrence = Recurrence(RecurrenceType.DAILY), seriesStartDate = LocalDate(2026, 12, 1))

    private fun ids(filter: TaskFilter, on: LocalDate = friday, vararg tasks: com.daytrace.app.domain.model.Task) =
        buildTaskList(tasks.toList(), filter, filter.defaultSort(), on).map { it.id to it.dueDate }

    @Test
    fun todayShowsTheOccurrenceDatedToday() {
        assertEquals(listOf("weekly" to friday), ids(TaskFilter.TODAY, friday, weeklyFromLastFriday))
        assertTrue(ids(TaskFilter.TODAY, LocalDate(2026, 12, 12), weeklyFromLastFriday).isEmpty())
    }

    @Test
    fun completionCountsOnlyForThatDay() {
        val doneToday = daily.copy(occurrenceCompletions = mapOf(friday to BASE_INSTANT))
        assertTrue(buildTaskList(listOf(doneToday), TaskFilter.TODAY, TaskSort.MANUAL, friday).single().isCompleted)
        assertFalse(buildTaskList(listOf(doneToday), TaskFilter.TODAY, TaskSort.MANUAL, nextFriday).single().isCompleted)
    }

    @Test
    fun missedOccurrencesAreNeverOverdue() {
        assertTrue(ids(TaskFilter.OVERDUE, friday, daily, weeklyFromLastFriday).isEmpty())
        assertFalse(daily.isOverdue(friday))
    }

    @Test
    fun upcomingShowsOnlyTheNextOccurrence() {
        assertEquals(listOf("weekly" to nextFriday), ids(TaskFilter.UPCOMING, friday, weeklyFromLastFriday))
        assertEquals(listOf("daily" to LocalDate(2026, 12, 12)), ids(TaskFilter.UPCOMING, friday, daily))
    }

    @Test
    fun repeatingTasksStayOutOfInboxAndDone() {
        val doneToday = daily.copy(occurrenceCompletions = mapOf(friday to BASE_INSTANT))
        assertTrue(ids(TaskFilter.DONE, friday, doneToday).isEmpty())
        assertTrue(ids(TaskFilter.INBOX, friday, daily).isEmpty())
    }

    @Test
    fun repeatingNeedsADateAndAValidInterval() {
        val noDate = TaskInput("운동", recurrence = Recurrence(RecurrenceType.DAILY))
        assertEquals(setOf(TaskValidationError.REPEAT_WITHOUT_DATE), validateTaskInput(noDate))
        val badInterval = TaskInput("운동", dueDate = friday, recurrence = Recurrence(RecurrenceType.EVERY_N_DAYS, 1))
        assertEquals(setOf(TaskValidationError.INVALID_REPEAT_INTERVAL), validateTaskInput(badInterval))
    }
}
