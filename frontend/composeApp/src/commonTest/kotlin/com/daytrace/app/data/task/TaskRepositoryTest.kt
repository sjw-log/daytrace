package com.daytrace.app.data.task

import com.daytrace.app.domain.model.Priority
import com.daytrace.app.domain.model.TaskInput
import com.daytrace.app.domain.task.SortOrder
import com.daytrace.app.testing.BASE_INSTANT
import com.daytrace.app.testing.FakeClock
import com.daytrace.app.testing.FakeTaskDao
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes

class TaskRepositoryTest {
    private val dao = FakeTaskDao()
    private val clock = FakeClock()
    private var nextId = 0
    private val repository = TaskRepository(dao, clock) { "id-${nextId++}" }
    private val date = LocalDate(2026, 12, 1)

    @Test
    fun addTrimsInputAndMarksForSync() = runTest {
        val id = repository.addTask(TaskInput(title = "  운동  ", memo = "   ", priority = Priority.HIGH))

        val entity = assertNotNull(dao.findById(id))
        assertEquals("운동", entity.title)
        assertNull(entity.memo)
        assertEquals(Priority.HIGH, entity.priority)
        assertEquals(BASE_INSTANT, entity.createdAt)
        assertTrue(entity.pendingSync)
    }

    @Test
    fun newTasksGoToTheEndOfTheManualOrder() = runTest {
        val first = repository.addTask(TaskInput("first"))
        val second = repository.addTask(TaskInput("second"))

        assertEquals(SortOrder.STEP, dao.findById(first)!!.sortOrder)
        assertEquals(SortOrder.STEP * 2, dao.findById(second)!!.sortOrder)
    }

    @Test
    fun invalidInputIsRejected() = runTest {
        assertFailsWith<IllegalArgumentException> { repository.addTask(TaskInput(" ")) }
    }

    @Test
    fun completingAndReopeningStampsTime() = runTest {
        val id = repository.addTask(TaskInput("운동"))
        clock.now = BASE_INSTANT + 5.minutes

        repository.setCompleted(id, true)
        assertEquals(BASE_INSTANT + 5.minutes, dao.findById(id)!!.completedAt)
        assertEquals(BASE_INSTANT + 5.minutes, dao.findById(id)!!.updatedAt)

        repository.setCompleted(id, false)
        assertNull(dao.findById(id)!!.completedAt)
    }

    @Test
    fun reschedulingKeepsTimeButClearingDateDropsIt() = runTest {
        val id = repository.addTask(TaskInput("운동", dueDate = date, startTime = LocalTime(14, 0)))
        val tomorrow = LocalDate(2026, 12, 2)

        repository.reschedule(id, tomorrow)
        assertEquals(tomorrow, dao.findById(id)!!.dueDate)
        assertEquals(LocalTime(14, 0), dao.findById(id)!!.startTime)

        repository.reschedule(id, null)
        assertNull(dao.findById(id)!!.dueDate)
        assertNull(dao.findById(id)!!.startTime)
    }

    @Test
    fun deleteIsSoftAndCanBeUndone() = runTest {
        val id = repository.addTask(TaskInput("운동"))

        repository.delete(id)
        assertTrue(repository.observeTasks().first().isEmpty())
        assertNotNull(dao.findById(id)!!.deletedAt)
        assertNull(repository.getTask(id))

        repository.restore(id)
        assertEquals(listOf(id), repository.observeTasks().first().map { it.id })
    }

    @Test
    fun deletedTasksCannotBeEdited() = runTest {
        val id = repository.addTask(TaskInput("운동"))
        repository.delete(id)

        repository.setCompleted(id, true)
        assertNull(dao.findById(id)!!.completedAt)
    }

    @Test
    fun setSortOrderMovesOnlyThatTask() = runTest {
        val a = repository.addTask(TaskInput("a"))
        val b = repository.addTask(TaskInput("b"))

        repository.setSortOrder(b, SortOrder.between(null, dao.findById(a)!!.sortOrder))

        assertEquals(listOf(b, a), repository.observeTasks().first().map { it.id })
    }

    @Test
    fun setTimesMovesTheTaskAndMarksItForSync() = runTest {
        val id = repository.addTask(TaskInput("운동", dueDate = date, startTime = LocalTime(9, 0)))
        dao.findById(id)!!.let { dao.upsert(it.copy(pendingSync = false)) }

        repository.setTimes(id, LocalTime(10, 15), LocalTime(11, 0))

        val entity = assertNotNull(dao.findById(id))
        assertEquals(LocalTime(10, 15), entity.startTime)
        assertEquals(LocalTime(11, 0), entity.endTime)
        assertEquals(date, entity.dueDate)
        assertTrue(entity.pendingSync)
        assertFailsWith<IllegalArgumentException> { repository.setTimes(id, LocalTime(11, 0), LocalTime(10, 0)) }
    }
}
