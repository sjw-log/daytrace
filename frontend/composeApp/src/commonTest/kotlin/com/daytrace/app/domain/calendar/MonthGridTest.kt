package com.daytrace.app.domain.calendar

import com.daytrace.app.domain.model.Recurrence
import com.daytrace.app.domain.model.RecurrenceType
import com.daytrace.app.testing.event
import com.daytrace.app.testing.task
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class MonthGridTest {
    @Test
    fun gridStartsOnTheSundayBeforeTheFirstAndAlwaysHasSixWeeks() {
        val grid = monthGrid(LocalDate(2026, 12, 18))

        assertEquals(MONTH_GRID_DAYS, grid.size)
        assertEquals(LocalDate(2026, 11, 29), grid.first())
        assertEquals(DayOfWeek.SUNDAY, grid.first().dayOfWeek)
        assertEquals(LocalDate(2027, 1, 9), grid.last())
    }

    @Test
    fun monthStartingOnSundayStartsOnItsFirst() {
        // 2026-02-01 is a Sunday: no days from January in the first row.
        assertEquals(LocalDate(2026, 2, 1), monthGrid(LocalDate(2026, 2, 14)).first())
    }

    @Test
    fun countsTasksAndEventsPerDateIncludingEachRepeatingOccurrence() {
        val from = LocalDate(2026, 12, 1)
        val to = LocalDate(2026, 12, 14)
        val weekly = task("weekly", dueDate = LocalDate(2026, 12, 2)).copy(recurrence = Recurrence(RecurrenceType.WEEKLY))

        val counts = countItemsByDate(
            tasks = listOf(
                task("one-off", dueDate = LocalDate(2026, 12, 2)),
                weekly,
                task("inbox"),
                task("outside", dueDate = LocalDate(2026, 12, 20)),
            ),
            events = listOf(event("meeting", LocalDate(2026, 12, 9), LocalTime(10, 0))),
            from = from,
            to = to,
        )

        assertEquals(2, counts[LocalDate(2026, 12, 2)])
        assertEquals(2, counts[LocalDate(2026, 12, 9)])
        assertNull(counts[LocalDate(2026, 12, 20)])
        assertEquals(4, counts.values.sum())
    }
}
