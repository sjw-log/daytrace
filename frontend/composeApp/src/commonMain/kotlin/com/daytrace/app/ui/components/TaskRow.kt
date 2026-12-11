package com.daytrace.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.automirrored.outlined.Notes
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Repeat
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.daytrace.app.domain.model.Priority
import com.daytrace.app.domain.model.Task
import com.daytrace.app.domain.task.isOverdue
import com.daytrace.app.ui.formatRecurrence
import com.daytrace.app.ui.formatShortDate
import com.daytrace.app.ui.formatTimeRange
import com.daytrace.app.ui.theme.DaytraceTheme
import kotlinx.datetime.LocalDate

/**
 * One task line (DESIGN_SYSTEM.md `TaskRow`): swipe right to toggle completion,
 * tap to edit. [dragHandleModifier] makes the row long-press draggable when reordering is allowed.
 *
 * The round check sits in the shared [TimelineRail], so checks line up with event dots in every section (D36).
 * [listDate]: the date the whole list is about (e.g. today); the row then omits that date.
 * [timelinePosition]: set on a timeline; draws the connecting line and shows the time above the title.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaskRow(
    task: Task,
    today: LocalDate,
    isDragging: Boolean,
    onToggleCompleted: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    dragHandleModifier: Modifier = Modifier,
    listDate: LocalDate? = null,
    timelinePosition: TimelinePosition? = null,
    footer: (@Composable () -> Unit)? = null,
) {
    val swipeState = rememberSwipeToDismissBoxState()
    LaunchedEffect(swipeState.currentValue) {
        if (swipeState.currentValue == SwipeToDismissBoxValue.StartToEnd) {
            onToggleCompleted()
            swipeState.reset()
        }
    }

    SwipeToDismissBox(
        state = swipeState,
        modifier = modifier,
        enableDismissFromEndToStart = false,
        backgroundContent = {
            Box(
                modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.CenterStart,
            ) {
                Icon(
                    Icons.Outlined.Check,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(start = 20.dp),
                )
            }
        },
    ) {
        val rowColor = if (isDragging) MaterialTheme.colorScheme.surfaceContainer else MaterialTheme.colorScheme.background
        Surface(color = rowColor, shadowElevation = if (isDragging) 4.dp else 0.dp) {
            Column(modifier = dragHandleModifier) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min)
                        .clickable(onClick = onClick),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val overdue = task.isOverdue(today)
                    TimelineRail(timelinePosition) {
                        RoundCheck(
                            checked = task.isCompleted,
                            onToggle = onToggleCompleted,
                            color = if (overdue) DaytraceTheme.stateColors.overdue else MaterialTheme.colorScheme.primary,
                            outlineColor = if (overdue) DaytraceTheme.stateColors.overdue else MaterialTheme.colorScheme.outline,
                            background = rowColor,
                        )
                    }
                    TaskTexts(
                        task = task,
                        today = today,
                        listDate = listDate,
                        timeAbove = timelinePosition != null,
                        modifier = Modifier.weight(1f).heightIn(min = 56.dp).padding(start = 4.dp, top = 8.dp, bottom = 8.dp),
                    )
                    if (task.priority == Priority.HIGH && !task.isCompleted) {
                        Text(
                            text = "!",
                            style = MaterialTheme.typography.titleLarge,
                            color = DaytraceTheme.stateColors.priorityHigh,
                            modifier = Modifier.padding(horizontal = 12.dp),
                        )
                    }
                }
                footer?.invoke()
            }
        }
    }
}

/** Title with a meta line; on a timeline ([timeAbove]) the time moves above the title in the accent color. */
@Composable
private fun TaskTexts(task: Task, today: LocalDate, listDate: LocalDate?, timeAbove: Boolean, modifier: Modifier) {
    val secondary = MaterialTheme.colorScheme.onSurfaceVariant
    Column(modifier = modifier, verticalArrangement = Arrangement.Center) {
        if (timeAbove) {
            task.startTime?.let {
                Text(
                    text = formatTimeRange(it, task.endTime),
                    style = MaterialTheme.typography.labelMedium,
                    color = if (task.isCompleted) secondary else MaterialTheme.colorScheme.primary,
                )
            }
        }
        Text(
            text = task.title,
            style = MaterialTheme.typography.bodyLarge,
            color = if (task.isCompleted) secondary else MaterialTheme.colorScheme.onSurface,
            textDecoration = if (task.isCompleted) TextDecoration.LineThrough else null,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        val meta = buildList {
            task.dueDate?.takeIf { it != listDate }?.let { add(formatShortDate(it, today)) }
            if (!timeAbove) task.startTime?.let { add(formatTimeRange(it, task.endTime)) }
        }.joinToString(" · ")
        if (meta.isNotEmpty() || task.memo != null || task.isRepeating) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (meta.isNotEmpty()) {
                    Text(
                        text = meta,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (task.isOverdue(today)) DaytraceTheme.stateColors.overdue else secondary,
                    )
                }
                if (task.isRepeating) {
                    Icon(
                        Icons.Outlined.Repeat,
                        contentDescription = formatRecurrence(task.recurrence, task.seriesStartDate),
                        tint = secondary,
                        modifier = Modifier.padding(start = 4.dp).size(14.dp),
                    )
                }
                if (task.memo != null) {
                    Icon(
                        Icons.AutoMirrored.Outlined.Notes,
                        contentDescription = "메모 있음",
                        tint = secondary,
                        modifier = Modifier.padding(start = 4.dp).size(14.dp),
                    )
                }
            }
        }
    }
}
