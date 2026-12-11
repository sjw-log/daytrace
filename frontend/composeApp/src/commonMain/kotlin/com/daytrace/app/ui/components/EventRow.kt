package com.daytrace.app.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Notes
import androidx.compose.material.icons.outlined.Repeat
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.daytrace.app.domain.model.Event
import com.daytrace.app.ui.formatRecurrence

/** Time column + title, no checkbox (DESIGN_SYSTEM.md `EventRow`). Tap to edit. */
@Composable
fun EventRow(event: Event, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val secondary = MaterialTheme.colorScheme.onSurfaceVariant
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TimeColumn(event.startTime, event.endTime)
        Text(
            text = event.title,
            style = MaterialTheme.typography.bodyLarge,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        if (event.isRepeating) {
            Icon(
                Icons.Outlined.Repeat,
                contentDescription = formatRecurrence(event.recurrence, event.seriesStartDate),
                tint = secondary,
                modifier = Modifier.padding(start = 12.dp).size(16.dp),
            )
        }
        if (event.memo != null) {
            Icon(
                Icons.AutoMirrored.Outlined.Notes,
                contentDescription = "메모 있음",
                tint = secondary,
                modifier = Modifier.padding(horizontal = 12.dp).size(16.dp),
            )
        }
    }
}
