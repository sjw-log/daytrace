package com.daytrace.app.ui.calendar

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.daytrace.app.domain.calendar.MINUTES_PER_DAY
import com.daytrace.app.domain.calendar.TimeBlock
import com.daytrace.app.domain.model.Task
import com.daytrace.app.domain.today.TimelineEntry
import com.daytrace.app.ui.formatTimeRange
import com.daytrace.app.ui.theme.DaytraceTheme
import kotlinx.datetime.LocalTime

/** Width of the hour labels at the left of the week and day grids. */
internal val HourLabelWidth = 44.dp

/** Pixel offset that puts [minute] of the day at the top of the viewport (opening the grid near a time). */
internal fun scrollOffsetFor(minute: Int, hourHeightPx: Float): Int = (minute.coerceIn(0, MINUTES_PER_DAY) * hourHeightPx / 60f).toInt()

/**
 * 24 hour rows with labels on the left and a line at each hour; [content] is laid over the area
 * right of the labels, as tall as the whole day, so blocks can be placed by minute.
 */
@Composable
internal fun HourGrid(
    hourHeight: Dp,
    scrollState: ScrollState,
    modifier: Modifier = Modifier,
    columns: Int = 1,
    content: @Composable BoxWithConstraintsScope.() -> Unit,
) {
    val lineColor = DaytraceTheme.stateColors.divider
    Box(modifier = modifier.fillMaxSize().verticalScroll(scrollState)) {
        Column {
            repeat(24) { hour ->
                Row(modifier = Modifier.height(hourHeight)) {
                    Text(
                        // No label at midnight: it would sit on the top edge.
                        text = if (hour == 0) "" else "${hour.toString().padStart(2, '0')}:00",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.width(HourLabelWidth).offset(y = (-7).dp),
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(hourHeight)
                            .drawBehind {
                                drawLine(lineColor, Offset(0f, 0f), Offset(size.width, 0f), 1.dp.toPx())
                                // Light column dividers for the week view.
                                for (i in 1 until columns) {
                                    val x = size.width * i / columns
                                    drawLine(lineColor, Offset(x, 0f), Offset(x, size.height), 1.dp.toPx())
                                }
                            },
                    )
                }
            }
        }
        BoxWithConstraints(
            modifier = Modifier
                .padding(start = HourLabelWidth)
                .fillMaxWidth()
                .height(hourHeight * 24),
            content = content,
        )
    }
}

/** Where a block sits inside one day column of [columnWidth], from its minutes and overlap column. */
internal fun Modifier.placeBlock(
    startMinute: Int,
    endMinute: Int,
    block: TimeBlock,
    hourHeight: Dp,
    columnWidth: Dp,
    columnX: Dp = 0.dp,
): Modifier {
    val width = columnWidth / block.columnCount
    return this
        .offset(x = columnX + width * block.column, y = hourHeight * startMinute / 60)
        .width(width)
        .height(hourHeight * (endMinute - startMinute) / 60)
        .padding(1.dp)
}

/**
 * The card drawn for a block: events in the soft accent tint, tasks outlined (done ones struck through).
 * [showTime] adds the time range on top when the block is tall enough to read it.
 */
@Composable
internal fun BlockCard(
    entry: TimelineEntry,
    start: LocalTime,
    end: LocalTime?,
    showTime: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val task: Task? = (entry as? TimelineEntry.TaskEntry)?.task
    val shape = RoundedCornerShape(8.dp)
    Column(
        modifier = modifier
            .fillMaxSize()
            .clip(shape)
            .background(if (task == null) colors.primaryContainer else colors.background)
            .then(if (task != null) Modifier.border(1.dp, colors.outline, shape) else Modifier)
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 3.dp),
    ) {
        if (showTime) {
            Text(
                text = formatTimeRange(start, end),
                style = MaterialTheme.typography.labelSmall,
                color = colors.primary,
                maxLines = 1,
            )
        }
        Text(
            text = when (entry) {
                is TimelineEntry.EventEntry -> entry.event.title
                is TimelineEntry.TaskEntry -> entry.task.title
            },
            style = MaterialTheme.typography.labelMedium,
            color = if (task?.isCompleted == true) colors.onSurfaceVariant else colors.onSurface,
            textDecoration = if (task?.isCompleted == true) TextDecoration.LineThrough else null,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** Small pill for an untimed task in the all-day row. */
@Composable
internal fun AllDayChip(task: Task, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    Text(
        text = task.title,
        style = MaterialTheme.typography.labelSmall,
        color = if (task.isCompleted) colors.onSurfaceVariant else colors.onSurface,
        textDecoration = if (task.isCompleted) TextDecoration.LineThrough else null,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .border(1.dp, colors.outline, RoundedCornerShape(6.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 2.dp),
    )
}
