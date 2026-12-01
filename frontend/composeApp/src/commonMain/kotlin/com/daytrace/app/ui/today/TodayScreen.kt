package com.daytrace.app.ui.today

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import com.daytrace.app.ui.components.EmptyState
import com.daytrace.app.ui.components.ScreenScaffold
import com.daytrace.app.ui.formatKoreanDate
import kotlinx.datetime.Clock
import kotlinx.datetime.TimeZone
import kotlinx.datetime.todayIn

@Composable
fun TodayScreen(onOpenSettings: () -> Unit) {
    val today = remember { Clock.System.todayIn(TimeZone.currentSystemDefault()) }

    ScreenScaffold(
        title = "오늘",
        subtitle = formatKoreanDate(today),
        trailingAction = {
            IconButton(onClick = onOpenSettings) {
                Icon(Icons.Outlined.Settings, contentDescription = "설정")
            }
        },
    ) {
        EmptyState("오늘 할 일이 아직 없어요")
    }
}
