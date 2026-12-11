package com.daytrace.app.ui.components

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/** `오늘로` / `날짜 변경` under an overdue task; completing is the checkbox or a swipe (PLAN.md §1.2). */
@Composable
fun OverdueActions(onMoveToToday: () -> Unit, onChangeDate: () -> Unit) {
    Row(modifier = Modifier.padding(start = TimelineRailWidth - 8.dp, bottom = 4.dp)) {
        TextButton(onClick = onMoveToToday) { Text("오늘로") }
        TextButton(onClick = onChangeDate) { Text("날짜 변경") }
    }
}
