package com.daytrace.app.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.daytrace.app.ui.formatTime
import kotlinx.datetime.LocalTime

/** Width of the time column, shared by event and timed-task rows so times line up (D35). */
internal val TimeColumnWidth = 64.dp

/** Start time (accent) over end time (muted) at the left of a timeline row. */
@Composable
fun TimeColumn(start: LocalTime, end: LocalTime?, modifier: Modifier = Modifier) {
    Column(modifier = modifier.width(TimeColumnWidth).padding(start = 4.dp)) {
        Text(text = formatTime(start), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
        end?.let {
            Text(text = formatTime(it), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
