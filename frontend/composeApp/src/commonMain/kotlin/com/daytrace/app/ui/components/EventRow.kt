package com.daytrace.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Notes
import androidx.compose.material.icons.outlined.Repeat
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.daytrace.app.domain.model.Event
import com.daytrace.app.ui.formatRecurrence
import com.daytrace.app.ui.formatTimeRange

/**
 * An event on a timeline (DESIGN_SYSTEM.md `EventRow`): a dot on the rail and a softly tinted card
 * with the time above the title, so events read as fixed blocks next to checkable tasks (D36). Tap to edit.
 */
@Composable
fun EventRow(event: Event, onClick: () -> Unit, modifier: Modifier = Modifier, position: TimelinePosition? = null) {
    val secondary = MaterialTheme.colorScheme.onSurfaceVariant
    Row(
        modifier = modifier.fillMaxWidth().height(IntrinsicSize.Min),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TimelineRail(position) { EventDot() }
        Row(
            modifier = Modifier
                .weight(1f)
                .padding(start = 4.dp, top = 4.dp, bottom = 4.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.primaryContainer)
                .clickable(onClick = onClick)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = formatTimeRange(event.startTime, event.endTime),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(
                    text = event.title,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (event.isRepeating) {
                Icon(
                    Icons.Outlined.Repeat,
                    contentDescription = formatRecurrence(event.recurrence, event.seriesStartDate),
                    tint = secondary,
                    modifier = Modifier.padding(start = 8.dp).size(16.dp),
                )
            }
            if (event.memo != null) {
                Icon(
                    Icons.AutoMirrored.Outlined.Notes,
                    contentDescription = "메모 있음",
                    tint = secondary,
                    modifier = Modifier.padding(start = 8.dp).size(16.dp),
                )
            }
        }
    }
}
