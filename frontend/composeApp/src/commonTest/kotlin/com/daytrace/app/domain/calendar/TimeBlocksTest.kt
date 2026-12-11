package com.daytrace.app.domain.calendar

import com.daytrace.app.domain.today.TimelineEntry
import com.daytrace.app.testing.event
import com.daytrace.app.testing.task
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class TimeBlocksTest {
    private val day = LocalDate(2026, 12, 11)

    private fun ev(id: String, start: LocalTime, end: LocalTime? = null) = TimelineEntry.EventEntry(event(id, day, start, end))

    private fun List<TimeBlock>.byId() = associateBy { (it.entry as TimelineEntry.EventEntry).event.id }

    @Test
    fun weekStartsOnSunday() {
        val week = weekOf(day)
        assertEquals(LocalDate(2026, 12, 6), week.first())
        assertEquals(DayOfWeek.SUNDAY, week.first().dayOfWeek)
        assertEquals(LocalDate(2026, 12, 12), week.last())
        assertEquals(LocalDate(2026, 12, 6), weekOf(LocalDate(2026, 12, 6)).first())
    }

    @Test
    fun blockWithoutEndIsDrawnOneHourAndStopsAtMidnight() {
        val blocks = layoutTimeBlocks(listOf(ev("a", LocalTime(9, 0)), ev("late", LocalTime(23, 30)))).byId()

        assertEquals(9 * 60 + 60, blocks.getValue("a").endMinute)
        assertEquals(MINUTES_PER_DAY, blocks.getValue("late").endMinute)
    }

    @Test
    fun overlappingBlocksShareTheWidthAndSeparateOnesTakeItAll() {
        val blocks = layoutTimeBlocks(
            listOf(
                ev("a", LocalTime(9, 0), LocalTime(10, 0)),
                ev("b", LocalTime(9, 30), LocalTime(11, 0)),
                // Overlaps only b, but is in the same chain: reuses a's column.
                ev("c", LocalTime(10, 0), LocalTime(10, 30)),
                ev("d", LocalTime(13, 0), LocalTime(14, 0)),
            ),
        ).byId()

        assertEquals(0 to 2, blocks.getValue("a").let { it.column to it.columnCount })
        assertEquals(1 to 2, blocks.getValue("b").let { it.column to it.columnCount })
        assertEquals(0 to 2, blocks.getValue("c").let { it.column to it.columnCount })
        assertEquals(0 to 1, blocks.getValue("d").let { it.column to it.columnCount })
    }

    @Test
    fun touchingBlocksDoNotOverlap() {
        val blocks = layoutTimeBlocks(listOf(ev("a", LocalTime(9, 0), LocalTime(10, 0)), ev("b", LocalTime(10, 0), LocalTime(11, 0))))
        assertEquals(listOf(1, 1), blocks.map { it.columnCount })
    }

    @Test
    fun movingSnapsToFifteenMinutesAndKeepsTheLength() {
        val block = layoutTimeBlocks(listOf(ev("a", LocalTime(9, 0), LocalTime(10, 30)))).single()

        assertEquals(DraggedTimes(LocalTime(10, 15), LocalTime(11, 45)), moveBlock(block, 80))
        assertEquals(DraggedTimes(LocalTime(8, 45), LocalTime(10, 15)), moveBlock(block, -20))
    }

    @Test
    fun movingStaysInsideTheDay() {
        val block = layoutTimeBlocks(listOf(ev("a", LocalTime(1, 0), LocalTime(2, 0)))).single()

        assertEquals(LocalTime(0, 0), moveBlock(block, -300).start)
        // Pushed past midnight: the block ends at the end of the day (saved as 23:59).
        assertEquals(DraggedTimes(LocalTime(23, 0), LocalTime(23, 59)), moveBlock(block, 30 * 60))
    }

    @Test
    fun movingAnItemWithoutEndKeepsItWithoutEnd() {
        val block = layoutTimeBlocks(listOf(TimelineEntry.TaskEntry(task("t", dueDate = day, startTime = LocalTime(14, 0))))).single()

        val moved = moveBlock(block, 60)
        assertEquals(LocalTime(15, 0), moved.start)
        assertNull(moved.end)
    }

    @Test
    fun resizingSnapsTheEndAndKeepsAtLeastFifteenMinutes() {
        val block = layoutTimeBlocks(listOf(ev("a", LocalTime(9, 0), LocalTime(10, 0)))).single()

        assertEquals(DraggedTimes(LocalTime(9, 0), LocalTime(10, 45)), resizeBlock(block, 50))
        assertEquals(DraggedTimes(LocalTime(9, 0), LocalTime(9, 15)), resizeBlock(block, -120))
    }

    @Test
    fun resizingAnItemWithoutEndGivesItOne() {
        val block = layoutTimeBlocks(listOf(ev("a", LocalTime(9, 0)))).single()
        assertEquals(LocalTime(10, 30), resizeBlock(block, 30).end)
    }
}
