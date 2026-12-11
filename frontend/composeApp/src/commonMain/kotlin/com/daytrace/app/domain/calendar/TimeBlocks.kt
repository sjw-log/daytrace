package com.daytrace.app.domain.calendar

import com.daytrace.app.domain.today.TimelineEntry
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.minus
import kotlinx.datetime.plus

const val MINUTES_PER_DAY = 24 * 60

/** Drag results snap to this grid (PLAN.md D37). */
const val SNAP_MINUTES = 15

/** Items without an end time are drawn this long; nothing is saved for it. */
const val DEFAULT_BLOCK_MINUTES = 60

/** The Sunday-first week [date] is in (D20). */
fun weekOf(date: LocalDate): List<LocalDate> {
    val sunday = date.minus(date.dayOfWeek.isoDayNumber % 7, DateTimeUnit.DAY)
    return List(7) { sunday.plus(it, DateTimeUnit.DAY) }
}

val LocalTime.minuteOfDay: Int get() = hour * 60 + minute

/** Minute of day back to a time; the end of the day (24:00) is shown and saved as 23:59. */
fun timeAt(minuteOfDay: Int): LocalTime {
    val minutes = minuteOfDay.coerceIn(0, MINUTES_PER_DAY - 1)
    return LocalTime(minutes / 60, minutes % 60)
}

/**
 * One item placed on the hour grid. [startMinute]..[endMinute] is what is drawn;
 * overlapping blocks share the width: this one takes [column] of [columnCount] equal parts.
 */
data class TimeBlock(
    val entry: TimelineEntry,
    val startMinute: Int,
    val endMinute: Int,
    val column: Int,
    val columnCount: Int,
)

/** Drawn span of an entry: its own end, or [DEFAULT_BLOCK_MINUTES] when it has none, kept inside the day. */
private fun TimelineEntry.span(): Pair<Int, Int> {
    val start = startTime.minuteOfDay
    val end = endTime?.minuteOfDay?.takeIf { it > start } ?: (start + DEFAULT_BLOCK_MINUTES)
    return start to end.coerceAtMost(MINUTES_PER_DAY)
}

/**
 * Places a day's timed entries side by side where they overlap. Blocks that overlap directly or through
 * a chain form one cluster; each takes the first free column, and the whole cluster shares its column count.
 */
fun layoutTimeBlocks(entries: List<TimelineEntry>): List<TimeBlock> {
    val spans = entries.map { it to it.span() }.sortedWith(compareBy({ it.second.first }, { -it.second.second }))
    val result = mutableListOf<TimeBlock>()
    var cluster = mutableListOf<Triple<TimelineEntry, Pair<Int, Int>, Int>>()
    var columnEnds = mutableListOf<Int>()
    var clusterEnd = -1

    fun closeCluster() {
        cluster.forEach { (entry, span, column) -> result += TimeBlock(entry, span.first, span.second, column, columnEnds.size) }
        cluster = mutableListOf()
        columnEnds = mutableListOf()
    }

    for ((entry, span) in spans) {
        val (start, end) = span
        if (start >= clusterEnd) closeCluster()
        val free = columnEnds.indexOfFirst { it <= start }
        val column = if (free >= 0) free else columnEnds.size
        if (free >= 0) columnEnds[free] = end else columnEnds += end
        cluster += Triple(entry, span, column)
        clusterEnd = maxOf(clusterEnd, end)
    }
    closeCluster()
    return result
}

/** New start and end after a drag, both on the [SNAP_MINUTES] grid and inside the day. */
data class DraggedTimes(val start: LocalTime, val end: LocalTime?)

/**
 * Moving a block by [deltaMinutes]: the start snaps to the grid and the length stays the same.
 * An item without an end keeps having none (it is still drawn [DEFAULT_BLOCK_MINUTES] long).
 */
fun moveBlock(block: TimeBlock, deltaMinutes: Int): DraggedTimes {
    val length = block.endMinute - block.startMinute
    val start = snap(block.startMinute + deltaMinutes).coerceIn(0, MINUTES_PER_DAY - length)
    val end = if (block.entry.endTime == null) null else timeAt(start + length)
    return DraggedTimes(timeAt(start), end)
}

/** Dragging a block's bottom edge by [deltaMinutes]: the end snaps, at least [SNAP_MINUTES] after the start. */
fun resizeBlock(block: TimeBlock, deltaMinutes: Int): DraggedTimes {
    val end = snap(block.endMinute + deltaMinutes).coerceIn(block.startMinute + SNAP_MINUTES, MINUTES_PER_DAY)
    return DraggedTimes(block.entry.startTime, timeAt(end))
}

private fun snap(minutes: Int): Int = (minutes + SNAP_MINUTES / 2).floorDiv(SNAP_MINUTES) * SNAP_MINUTES
