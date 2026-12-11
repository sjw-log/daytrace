package com.daytrace.app.ui.components

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.daytrace.app.domain.model.Event
import com.daytrace.app.domain.model.Task
import com.daytrace.app.domain.today.TimelineEntry
import kotlinx.datetime.LocalDate

/**
 * A day's events and timed tasks as one connected timeline (D36). Shared by Today and the calendar's day list,
 * so both tabs read the same way. Keys are prefixed with [keyPrefix] to stay unique within one list.
 */
fun LazyListScope.dayTimeline(
    timeline: List<TimelineEntry>,
    today: LocalDate,
    date: LocalDate,
    onOpenTask: (Task) -> Unit,
    onOpenEvent: (Event) -> Unit,
    onToggleCompleted: (Task) -> Unit,
    keyPrefix: String = "timeline",
) {
    itemsIndexed(timeline, key = { _, entry ->
        when (entry) {
            is TimelineEntry.EventEntry -> "$keyPrefix-event-${entry.event.id}"
            is TimelineEntry.TaskEntry -> "$keyPrefix-task-${entry.task.id}"
        }
    }) { index, entry ->
        val position = TimelinePosition.of(index, timeline.size)
        when (entry) {
            is TimelineEntry.EventEntry -> EventRow(
                event = entry.event,
                onClick = { onOpenEvent(entry.event) },
                position = position,
            )
            is TimelineEntry.TaskEntry -> TaskRow(
                task = entry.task,
                today = today,
                isDragging = false,
                onToggleCompleted = { onToggleCompleted(entry.task) },
                onClick = { onOpenTask(entry.task) },
                listDate = date,
                timelinePosition = position,
            )
        }
    }
}

/** Empty-section hint: smaller and quieter than the section title above it (D35). */
fun LazyListScope.sectionPlaceholder(key: String, message: String) {
    item(key = key) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(vertical = 8.dp),
        )
    }
}
