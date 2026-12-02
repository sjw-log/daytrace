package com.daytrace.app.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp

/** Editor option (date, time…). Shows a clear button when set and [onClear] is given. */
@Composable
fun OptionChip(
    label: String,
    selected: Boolean,
    icon: ImageVector,
    onClick: () -> Unit,
    onClear: (() -> Unit)? = null,
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(label) },
        leadingIcon = { Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp)) },
        trailingIcon = if (selected && onClear != null) {
            {
                Icon(
                    Icons.Outlined.Close,
                    contentDescription = "지우기",
                    modifier = Modifier.size(18.dp).clickable(onClick = onClear),
                )
            }
        } else {
            null
        },
    )
}
