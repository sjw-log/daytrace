package com.daytrace.app.data.event

import com.daytrace.app.domain.model.EventInput
import com.daytrace.app.domain.model.Recurrence
import com.daytrace.app.domain.model.RecurrenceType
import com.daytrace.app.testing.FakeClock
import com.daytrace.app.testing.FakeEventDao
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

class EventRepositoryTest {
    private val dao = FakeEventDao()
    private var nextId = 0
    private val repository = EventRepository(dao, FakeClock()) { "event-${nextId++}" }
    private val today = LocalDate(2026, 12, 2)

    @Test
    fun addedEventsAppearOnTheirDateInTimeOrder() = runTest {
        repository.addEvent(EventInput("회의", today, LocalTime(15, 0)))
        repository.addEvent(EventInput("병원", today, LocalTime(9, 30)))
        repository.addEvent(EventInput("내일 일정", LocalDate(2026, 12, 3), LocalTime(9, 0)))

        assertEquals(listOf("병원", "회의"), repository.observeEventsOn(today).first().map { it.title })
    }

    @Test
    fun addTrimsInputAndMarksForSync() = runTest {
        val id = repository.addEvent(EventInput("  회의  ", today, LocalTime(15, 0), memo = " "))
        val entity = assertNotNull(dao.findById(id))
        assertEquals("회의", entity.title)
        assertNull(entity.memo)
        assertTrue(entity.pendingSync)
    }

    @Test
    fun invalidInputIsRejected() = runTest {
        assertFailsWith<IllegalArgumentException> {
            repository.addEvent(EventInput("회의", today, startTime = null))
        }
    }

    @Test
    fun updateMovesEventToAnotherDay() = runTest {
        val id = repository.addEvent(EventInput("회의", today, LocalTime(15, 0)))
        val tomorrow = LocalDate(2026, 12, 3)

        repository.updateEvent(id, EventInput("회의", tomorrow, LocalTime(10, 0)))

        assertTrue(repository.observeEventsOn(today).first().isEmpty())
        assertEquals(LocalTime(10, 0), repository.observeEventsOn(tomorrow).first().single().startTime)
    }

    @Test
    fun deleteIsSoftAndCanBeUndone() = runTest {
        val id = repository.addEvent(EventInput("회의", today, LocalTime(15, 0)))

        repository.delete(id)
        assertTrue(repository.observeEventsOn(today).first().isEmpty())
        assertNotNull(dao.findById(id)!!.deletedAt)

        repository.restore(id)
        assertEquals(1, repository.observeEventsOn(today).first().size)
    }

    @Test
    fun eventsBetweenExpandRepeatingSeriesIntoOccurrences() = runTest {
        repository.addEvent(EventInput("주간 회의", LocalDate(2026, 11, 25), LocalTime(10, 0), recurrence = Recurrence(RecurrenceType.WEEKLY)))
        repository.addEvent(EventInput("병원", LocalDate(2026, 12, 3), LocalTime(9, 0)))
        repository.addEvent(EventInput("범위 밖", LocalDate(2026, 12, 20), LocalTime(9, 0)))

        val events = repository.observeEventsBetween(LocalDate(2026, 12, 1), LocalDate(2026, 12, 10)).first()

        assertEquals(
            listOf("주간 회의" to LocalDate(2026, 12, 2), "병원" to LocalDate(2026, 12, 3), "주간 회의" to LocalDate(2026, 12, 9)),
            events.map { it.title to it.eventDate },
        )
    }

    @Test
    fun setTimesMovesEveryOccurrenceOfARepeatingEvent() = runTest {
        val id = repository.addEvent(EventInput("주간 회의", today, LocalTime(10, 0), LocalTime(11, 0), recurrence = Recurrence(RecurrenceType.WEEKLY)))

        repository.setTimes(id, LocalTime(14, 0), LocalTime(15, 30))

        val nextWeek = repository.observeEventsOn(LocalDate(2026, 12, 9)).first().single()
        assertEquals(LocalTime(14, 0) to LocalTime(15, 30), nextWeek.startTime to nextWeek.endTime)
        assertEquals(today, dao.findById(id)!!.eventDate)
    }
}
