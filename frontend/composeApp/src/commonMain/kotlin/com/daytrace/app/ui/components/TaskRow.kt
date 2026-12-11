package com.daytrace.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.automirrored.outlined.Notes
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Repeat
import androidx.compose.material3.Checkbox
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
 * [listDate]: the date the whole list is about (e.g. today); the row then omits that date.
 * [showTimeColumn]: put the time in a left column, aligned with events on the Today timeline.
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
    showTimeColumn: Boolean = false,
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
        Surface(
            color = if (isDragging) MaterialTheme.colorScheme.surfaceContainer else MaterialTheme.colorScheme.background,
            shadowElevation = if (isDragging) 4.dp else 0.dp,
        ) {
            Column(modifier = dragHandleModifier) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                        .clickable(onClick = onClick)
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val timeInColumn = showTimeColumn && task.startTime != null
                    if (timeInColumn) TimeColumn(task.startTime!!, task.endTime)
                    Checkbox(checked = task.isCompleted, onCheckedChange = { onToggleCompleted() })
                    TaskTexts(task, today, listDate, showTime = !timeInColumn, modifier = Modifier.weight(1f))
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

@Composable
private fun TaskTexts(task: Task, today: LocalDate, listDate: LocalDate?, showTime: Boolean, modifier: Modifier) {
    val secondary = MaterialTheme.colorScheme.onSurfaceVariant
    Column(modifier = modifier, verticalArrangement = Arrangement.Center) {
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
            if (showTime) task.startTime?.let { add(formatTimeRange(it, task.endTime)) }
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
