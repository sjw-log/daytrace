package com.daytrace.app.domain.today

import com.daytrace.app.testing.BASE_INSTANT
import com.daytrace.app.testing.event
import com.daytrace.app.testing.task
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals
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
            today = today,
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
            today = today,
        )

        assertEquals(1, overview.completedCount)
        assertEquals(2, overview.totalCount)
    }

    @Test
    fun emptyWhenNothingIsScheduled() {
        assertTrue(buildTodayOverview(listOf(task("inbox")), emptyList(), today).isEmpty)
    }
}
