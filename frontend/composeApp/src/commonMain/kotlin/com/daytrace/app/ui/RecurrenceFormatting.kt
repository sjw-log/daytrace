package com.daytrace.app.ui

import com.daytrace.app.domain.model.Recurrence
import com.daytrace.app.domain.model.RecurrenceType
import kotlinx.datetime.LocalDate

/** "매일", "매주 금요일", "매월 11일", "3일마다". Weekly/monthly need the series start to say which day. */
fun formatRecurrence(recurrence: Recurrence, start: LocalDate?): String = when (recurrence.type) {
    RecurrenceType.NONE -> "반복 안 함"
    RecurrenceType.DAILY -> "매일"
    RecurrenceType.WEEKLY -> start?.let { "매주 ${it.dayOfWeek.koreanName()}" } ?: "매주"
    RecurrenceType.MONTHLY -> start?.let { "매월 ${it.dayOfMonth}일" } ?: "매월"
    RecurrenceType.EVERY_N_DAYS -> "${recurrence.interval ?: "N"}일마다"
}
