package com.daytrace.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp

/** Where a row sits on a timeline, so its rail draws the line to the row above and/or below (D36). */
data class TimelinePosition(val hasPrevious: Boolean, val hasNext: Boolean) {
    companion object {
        fun of(index: Int, size: Int) = TimelinePosition(hasPrevious = index > 0, hasNext = index < size - 1)
    }
}

/** Width of the leading rail every list row shares, so checks and dots line up across sections (D36). */
internal val TimelineRailWidth = 44.dp

/**
 * Leading column of a list row: holds the row's node (a check or a dot) centered.
 * With a [position] it also draws the timeline line through the node. The row must give it a height
 * (`Modifier.height(IntrinsicSize.Min)` on the row) so the line can span the whole row.
 */
@Composable
fun TimelineRail(position: TimelinePosition?, modifier: Modifier = Modifier, node: @Composable () -> Unit) {
    val lineColor = MaterialTheme.colorScheme.outline
    Box(
        modifier = modifier
            .width(TimelineRailWidth)
            .fillMaxHeight()
            .drawBehind {
                if (position == null) return@drawBehind
                val x = size.width / 2
                val middle = size.height / 2
                val stroke = 1.5.dp.toPx()
                if (position.hasPrevious) drawLine(lineColor, Offset(x, 0f), Offset(x, middle), stroke)
                if (position.hasNext) drawLine(lineColor, Offset(x, middle), Offset(x, size.height), stroke)
            },
        contentAlignment = Alignment.Center,
    ) {
        node()
    }
}

/**
 * Round check for tasks (replaces the square Material checkbox, D36). The touch target is 40dp;
 * the visible circle is 22dp and filled with the background when empty, so a timeline line stops at its edge.
 */
@Composable
fun RoundCheck(
    checked: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.primary,
    outlineColor: Color = MaterialTheme.colorScheme.outline,
    background: Color = MaterialTheme.colorScheme.background,
) {
    Box(
        modifier = modifier
            .size(40.dp)
            .clip(CircleShape)
            .toggleable(value = checked, role = Role.Checkbox, onValueChange = { onToggle() }),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(22.dp)
                .clip(CircleShape)
                .background(if (checked) color else background)
                .border(1.5.dp, if (checked) color else outlineColor, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            if (checked) {
                Icon(
                    Icons.Outlined.Check,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(14.dp),
                )
            }
        }
    }
}

/** Event node on the rail: a small accent dot inside a background ring, so the line looks threaded through it. */
@Composable
fun EventDot(color: Color = MaterialTheme.colorScheme.primary) {
    Box(
        modifier = Modifier.size(16.dp).clip(CircleShape).background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.Center,
    ) {
        Box(Modifier.size(10.dp).clip(CircleShape).background(color))
    }
}
