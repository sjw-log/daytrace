package com.daytrace.app.ui.calendar

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.daytrace.app.domain.calendar.layoutTimeBlocks
import com.daytrace.app.domain.model.Event
import com.daytrace.app.domain.model.Task
import com.daytrace.app.domain.today.TimelineEntry
import com.daytrace.app.domain.today.TodayOverview
import com.daytrace.app.ui.theme.DaytraceTheme
import kotlinx.datetime.LocalDate

private val WeekHourHeight = 48.dp

/** Untimed tasks shown per day in the week's all-day row; the rest collapse into "+N" (D37). */
private const val MAX_ALL_DAY_CHIPS = 2

/**
 * Seven Sunday-first day columns: a header (tap → that day's day view), an all-day row for untimed tasks,
 * and the hour grid with events and timed tasks as blocks. Tap a block to edit it.
 */
@Composable
internal fun WeekView(
    week: List<Pair<LocalDate, TodayOverview>>,
    today: LocalDate,
    selected: LocalDate,
    nowMinute: Int,
    onOpenDay: (LocalDate) -> Unit,
    onOpenTask: (Task) -> Unit,
    onOpenEvent: (Event) -> Unit,
) {
    if (week.isEmpty()) return
    Column {
        Row(modifier = Modifier.fillMaxWidth().padding(start = HourLabelWidth)) {
            week.forEach { (date, _) ->
                WeekDayHeader(date, isToday = date == today, isSelected = date == selected, onClick = { onOpenDay(date) }, modifier = Modifier.weight(1f))
            }
        }
        if (week.any { it.second.untimedTasks.isNotEmpty() }) {
            Row(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.Top) {
                Text(
                    text = "종일",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.width(HourLabelWidth).padding(top = 2.dp),
                )
                week.forEach { (date, overview) ->
                    Column(modifier = Modifier.weight(1f).padding(horizontal = 1.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        val tasks = overview.untimedTasks
                        tasks.take(MAX_ALL_DAY_CHIPS).forEach { task -> AllDayChip(task, onClick = { onOpenTask(task) }) }
                        if (tasks.size > MAX_ALL_DAY_CHIPS) {
                            Text(
                                text = "+${tasks.size - MAX_ALL_DAY_CHIPS}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.clickable { onOpenDay(date) }.padding(horizontal = 4.dp),
                            )
                        }
                    }
                }
            }
        }
        HorizontalDivider(color = DaytraceTheme.stateColors.divider)

        val scrollState = rememberScrollState()
        val hourHeightPx = with(LocalDensity.current) { WeekHourHeight.toPx() }
        val weekStart = week.first().first
        LaunchedEffect(weekStart) {
            // Open an hour before now on the current week, otherwise at the week's first item (or 8:00).
            val first = week.flatMap { it.second.timeline }.minOfOrNull { it.startTime.hour * 60 + it.startTime.minute }
            val minute = if (today in week.map { it.first }) nowMinute - 60 else (first ?: (8 * 60)) - 30
            scrollState.scrollTo(scrollOffsetFor(minute, hourHeightPx))
        }
        HourGrid(hourHeight = WeekHourHeight, scrollState = scrollState, columns = 7) {
            val columnWidth = maxWidth / 7
            week.forEachIndexed { index, (_, overview) ->
                layoutTimeBlocks(overview.timeline).forEach { block ->
                    key(index, block.entry.key()) {
                        BlockCard(
                            entry = block.entry,
                            start = block.entry.startTime,
                            end = block.entry.endTime,
                            showTime = false,
                            onClick = { block.entry.open(onOpenTask, onOpenEvent) },
                            modifier = Modifier.placeBlock(
                                startMinute = block.startMinute,
                                endMinute = block.endMinute,
                                block = block,
                                hourHeight = WeekHourHeight,
                                columnWidth = columnWidth,
                                columnX = columnWidth * index,
                            ),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WeekDayHeader(date: LocalDate, isToday: Boolean, isSelected: Boolean, onClick: () -> Unit, modifier: Modifier) {
    val colors = MaterialTheme.colorScheme
    Column(
        modifier = modifier.clip(MaterialTheme.shapes.small).clickable(onClick = onClick).padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = weekdayLabel(date),
            style = MaterialTheme.typography.labelSmall,
            color = if (date.dayOfWeek == kotlinx.datetime.DayOfWeek.SUNDAY) DaytraceTheme.stateColors.overdue else colors.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(if (isSelected) colors.primary else Color.Transparent)
                .then(if (isToday && !isSelected) Modifier.border(1.5.dp, colors.primary, CircleShape) else Modifier),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = date.dayOfMonth.toString(),
                style = MaterialTheme.typography.bodySmall,
                fontWeight = if (isToday || isSelected) FontWeight.SemiBold else null,
                color = when {
                    isSelected -> colors.onPrimary
                    isToday -> colors.primary
                    else -> colors.onSurface
                },
            )
        }
    }
}

private val WeekdayShort = listOf("월", "화", "수", "목", "금", "토", "일")

internal fun weekdayLabel(date: LocalDate): String = WeekdayShort[date.dayOfWeek.ordinal]

/** Stable key for a timeline entry inside one day. */
internal fun TimelineEntry.key(): String = when (this) {
    is TimelineEntry.EventEntry -> "event-${event.id}"
    is TimelineEntry.TaskEntry -> "task-${task.id}"
}

internal fun TimelineEntry.open(onOpenTask: (Task) -> Unit, onOpenEvent: (Event) -> Unit) = when (this) {
    is TimelineEntry.EventEntry -> onOpenEvent(event)
    is TimelineEntry.TaskEntry -> onOpenTask(task)
}
