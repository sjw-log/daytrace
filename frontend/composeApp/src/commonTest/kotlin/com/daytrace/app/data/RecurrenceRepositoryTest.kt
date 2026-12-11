package com.daytrace.app.data

import com.daytrace.app.data.event.EventRepository
import com.daytrace.app.data.task.TaskRepository
import com.daytrace.app.domain.model.EventInput
import com.daytrace.app.domain.model.Recurrence
import com.daytrace.app.domain.model.RecurrenceType
import com.daytrace.app.domain.model.TaskInput
import com.daytrace.app.domain.task.TaskFilter
import com.daytrace.app.domain.task.TaskSort
import com.daytrace.app.domain.task.buildTaskList
import com.daytrace.app.testing.FakeClock
import com.daytrace.app.testing.FakeEventDao
import com.daytrace.app.testing.FakeTaskDao
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class RecurrenceRepositoryTest {
    private val friday = LocalDate(2026, 12, 11)
    private val saturday = LocalDate(2026, 12, 12)
    private val taskDao = FakeTaskDao()
    private val tasks = TaskRepository(taskDao, FakeClock())
    private val events = EventRepository(FakeEventDao(), FakeClock())

    private suspend fun todayList(on: LocalDate) =
        buildTaskList(tasks.observeTasks().first(), TaskFilter.TODAY, TaskSort.MANUAL, on)

    @Test
    fun checkingAnOccurrenceCompletesOnlyThatDay() = runTest {
        tasks.addTask(TaskInput("스트레칭", dueDate = friday, recurrence = Recurrence(RecurrenceType.DAILY)))

        tasks.toggleCompletion(todayList(friday).single())

        assertTrue(todayList(friday).single().isCompleted)
        assertFalse(todayList(saturday).single().isCompleted)
        assertEquals(null, taskDao.all.single().completedAt, "the series itself is never completed")
    }

    @Test
    fun uncheckingSoftDeletesAndRecheckingRevivesTheSameRow() = runTest {
        tasks.addTask(TaskInput("스트레칭", dueDate = friday, recurrence = Recurrence(RecurrenceType.DAILY)))

        tasks.toggleCompletion(todayList(friday).single())
        tasks.toggleCompletion(todayList(friday).single())
        assertFalse(todayList(friday).single().isCompleted)
        assertNotNull(taskDao.allCompletions.single().deletedAt)

        tasks.toggleCompletion(todayList(friday).single())
        assertTrue(todayList(friday).single().isCompleted)
        assertEquals(1, taskDao.allCompletions.size, "one row per task and date")
    }

    @Test
    fun repeatingEventsAppearOnEachMatchingDate() = runTest {
        events.addEvent(EventInput("요가", friday, LocalTime(19, 0), recurrence = Recurrence(RecurrenceType.WEEKLY)))
        events.addEvent(EventInput("병원", saturday, LocalTime(9, 0)))

        assertEquals(listOf("요가"), events.observeEventsOn(LocalDate(2026, 12, 18)).first().map { it.title })
        assertTrue(events.observeEventsOn(LocalDate(2026, 12, 4)).first().isEmpty(), "not before the series starts")

        val occurrence = events.observeEventsOn(LocalDate(2026, 12, 25)).first().single()
        assertEquals(LocalDate(2026, 12, 25), occurrence.eventDate)
        assertEquals(friday, occurrence.seriesStartDate)
    }
}
