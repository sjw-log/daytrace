package com.daytrace.app.ui.calendar

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.daytrace.app.domain.calendar.DraggedTimes
import com.daytrace.app.domain.calendar.MINUTES_PER_DAY
import com.daytrace.app.domain.calendar.TimeBlock
import com.daytrace.app.domain.calendar.layoutTimeBlocks
import com.daytrace.app.domain.calendar.minuteOfDay
import com.daytrace.app.domain.calendar.moveBlock
import com.daytrace.app.domain.calendar.resizeBlock
import com.daytrace.app.domain.model.Event
import com.daytrace.app.domain.model.Task
import com.daytrace.app.domain.today.TimelineEntry
import com.daytrace.app.domain.today.TodayOverview
import com.daytrace.app.ui.formatKoreanDate
import com.daytrace.app.ui.theme.DaytraceTheme
import kotlinx.datetime.LocalDate
import kotlin.math.roundToInt

private val DayHourHeight = 64.dp

/**
 * One day on the hour grid. Long-press a block and drag to move it; drag its bottom edge to change the end.
 * Times snap to 15 minutes and are saved when the finger lifts (D37). Untimed tasks sit in the all-day row.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun DayView(
    date: LocalDate,
    day: TodayOverview,
    today: LocalDate,
    nowMinute: Int,
    onOpenTask: (Task) -> Unit,
    onOpenEvent: (Event) -> Unit,
    onMove: (TimelineEntry, DraggedTimes) -> Unit,
) {
    Column {
        Text(
            text = formatKoreanDate(date),
            style = MaterialTheme.typography.titleSmall,
            modifier = Modifier.padding(bottom = 2.dp),
        )
        Text(
            text = "길게 눌러 옮기고, 아래 끝을 끌어 시간을 늘려요",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (day.untimedTasks.isNotEmpty()) {
            FlowRow(
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = "종일",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.width(HourLabelWidth - 4.dp).padding(top = 2.dp),
                )
                day.untimedTasks.forEach { task -> AllDayChip(task, onClick = { onOpenTask(task) }) }
            }
        }
        HorizontalDivider(color = DaytraceTheme.stateColors.divider, modifier = Modifier.padding(top = 8.dp))

        val scrollState = rememberScrollState()
        val hourHeightPx = with(LocalDensity.current) { DayHourHeight.toPx() }
        LaunchedEffect(date) {
            // Today opens an hour before now; other days at their first item (or 8:00).
            val first = day.timeline.minOfOrNull { it.startTime.minuteOfDay }
            val minute = if (date == today) nowMinute - 60 else (first ?: (8 * 60)) - 30
            scrollState.scrollTo(scrollOffsetFor(minute, hourHeightPx))
        }
        HourGrid(hourHeight = DayHourHeight, scrollState = scrollState) {
            val columnWidth = maxWidth
            layoutTimeBlocks(day.timeline).forEach { block ->
                key(block.entry.key()) {
                    DraggableBlock(
                        block = block,
                        hourHeight = DayHourHeight,
                        hourHeightPx = hourHeightPx,
                        columnWidth = columnWidth,
                        onClick = { block.entry.open(onOpenTask, onOpenEvent) },
                        onMove = { times -> onMove(block.entry, times) },
                    )
                }
            }
        }
    }
}

private enum class DragKind { MOVE, RESIZE }

/**
 * A block that follows the finger while dragged and shows the snapped times live.
 * After the drop it keeps the new position until the saved data comes back (the block changes),
 * so it does not jump back for a frame.
 */
@Composable
private fun DraggableBlock(
    block: TimeBlock,
    hourHeight: Dp,
    hourHeightPx: Float,
    columnWidth: Dp,
    onClick: () -> Unit,
    onMove: (DraggedTimes) -> Unit,
) {
    val haptics = LocalHapticFeedback.current
    var kind by remember(block) { mutableStateOf<DragKind?>(null) }
    var dragPx by remember(block) { mutableFloatStateOf(0f) }
    var active by remember(block) { mutableStateOf(false) }

    val currentOnMove by rememberUpdatedState(onMove)

    // Read from state each time: gesture callbacks outlive the composition they were created in.
    fun currentPreview(): DraggedTimes? {
        val deltaMinutes = (dragPx * 60f / hourHeightPx).roundToInt()
        return when (kind) {
            DragKind.MOVE -> moveBlock(block, deltaMinutes)
            DragKind.RESIZE -> resizeBlock(block, deltaMinutes)
            null -> null
        }
    }

    val preview = currentPreview()
    val start = preview?.start?.minuteOfDay ?: block.startMinute
    val length = block.endMinute - block.startMinute
    val end = when {
        preview == null -> block.endMinute
        // 23:59 is how the end of the day is saved; draw it to the bottom edge.
        preview.end != null -> preview.end.minuteOfDay.let { if (it == MINUTES_PER_DAY - 1) MINUTES_PER_DAY else it }
        else -> start + length
    }

    fun finish() {
        active = false
        val times = currentPreview() ?: return
        val unchanged = times.start == block.entry.startTime && times.end == block.entry.endTime
        if (unchanged) {
            kind = null
            dragPx = 0f
        } else {
            currentOnMove(times)
        }
    }

    fun cancel() {
        active = false
        kind = null
        dragPx = 0f
    }

    Box(
        modifier = Modifier
            .placeBlock(start, end, block, hourHeight, columnWidth)
            .zIndex(if (active) 1f else 0f)
            .then(if (active) Modifier.shadow(6.dp, RoundedCornerShape(8.dp)) else Modifier),
    ) {
        BlockCard(
            entry = block.entry,
            start = preview?.start ?: block.entry.startTime,
            end = preview?.end ?: block.entry.endTime,
            showTime = end - start >= 40,
            onClick = onClick,
            modifier = Modifier
                .alpha(if (active) 0.9f else 1f)
                .pointerInput(block) {
                    detectDragGesturesAfterLongPress(
                        onDragStart = {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            kind = DragKind.MOVE
                            dragPx = 0f
                            active = true
                        },
                        onDragEnd = { finish() },
                        onDragCancel = { cancel() },
                        onDrag = { change, amount ->
                            change.consume()
                            dragPx += amount.y
                        },
                    )
                },
        )
        // Bottom-edge handle: a plain vertical drag changes the end time.
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(14.dp)
                .pointerInput(block) {
                    detectVerticalDragGestures(
                        onDragStart = {
                            kind = DragKind.RESIZE
                            dragPx = 0f
                            active = true
                        },
                        onDragEnd = { finish() },
                        onDragCancel = { cancel() },
                        onVerticalDrag = { change, amount ->
                            change.consume()
                            dragPx += amount
                        },
                    )
                },
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .width(20.dp)
                    .height(3.dp)
                    .background(MaterialTheme.colorScheme.outline, RoundedCornerShape(2.dp)),
            )
        }
    }
}
